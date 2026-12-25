package com.blissapex.hrsp.onboarding;

import com.blissapex.hrsp.exception.BadRequestException;
import org.springframework.stereotype.Service;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class GoogleDriveStorageService implements DriveStorageService {

    private final GoogleDriveProperties props;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    private String cachedAccessToken;
    private Instant tokenExpiresAt = Instant.EPOCH;

    public GoogleDriveStorageService(GoogleDriveProperties props, ObjectMapper objectMapper) {
        this.props = props;
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(15))
                .build();
    }

    @Override
    public boolean isConfigured() {
        return props.isEnabled()
                && hasText(props.getClientId())
                && hasText(props.getClientSecret())
                && hasText(props.getRefreshToken());
    }

    @Override
    public DriveUploadResult uploadFile(
            String existingFolderId,
            String employeeFolderName,
            String fileName,
            String mimeType,
            byte[] content
    ) {
        ensureConfigured();
        String accessToken = getAccessToken();

        try {
            String folderId = ensureEmployeeFolder(existingFolderId, employeeFolderName, accessToken);
            String boundary = "hrspDriveBoundary_" + UUID.randomUUID().toString().replace("-", "");
            Map<String, Object> metadata = new LinkedHashMap<>();
            metadata.put("name", fileName);
            metadata.put("parents", List.of(folderId));
            String metadataJson = objectMapper.writeValueAsString(metadata);

            ByteArrayOutputStream bodyStream = new ByteArrayOutputStream();
            bodyStream.write(("--" + boundary + "\r\n").getBytes(StandardCharsets.UTF_8));
            bodyStream.write("Content-Type: application/json; charset=UTF-8\r\n\r\n".getBytes(StandardCharsets.UTF_8));
            bodyStream.write(metadataJson.getBytes(StandardCharsets.UTF_8));
            bodyStream.write("\r\n".getBytes(StandardCharsets.UTF_8));

            bodyStream.write(("--" + boundary + "\r\n").getBytes(StandardCharsets.UTF_8));
            bodyStream.write(("Content-Type: " + mimeType + "\r\n\r\n").getBytes(StandardCharsets.UTF_8));
            bodyStream.write(content);
            bodyStream.write(("\r\n--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8));

            String uploadUrl = props.getUploadBaseUrl()
                    + "/files?uploadType=multipart&fields=id,name,webViewLink&supportsAllDrives=true";

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(uploadUrl))
                    .timeout(Duration.ofSeconds(60))
                    .header("Authorization", "Bearer " + accessToken)
                    .header("Content-Type", "multipart/related; boundary=" + boundary)
                    .POST(HttpRequest.BodyPublishers.ofByteArray(bodyStream.toByteArray()))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new IllegalStateException("Google Drive upload failed (HTTP " + response.statusCode() + ")");
            }

            JsonNode root = objectMapper.readTree(response.body());
            String fileId = root.path("id").asText("");
            if (!hasText(fileId)) {
                throw new IllegalStateException("Google Drive did not return a file ID");
            }
            String webViewLink = root.path("webViewLink").asText("");
            if (!hasText(webViewLink)) {
                webViewLink = "https://drive.google.com/file/d/" + fileId + "/view";
            }

            shareWithConfiguredHrEmails(fileId, accessToken);
            return new DriveUploadResult(fileId, folderId, webViewLink);
        } catch (BadRequestException ex) {
            throw ex;
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Google Drive upload was interrupted");
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to store document in Google Drive: " + ex.getMessage());
        }
    }

    @Override
    public byte[] downloadFile(String driveFileId) {
        ensureConfigured();
        String accessToken = getAccessToken();
        try {
            String url = props.getApiBaseUrl() + "/files/" + encodeUrl(driveFileId)
                    + "?alt=media&supportsAllDrives=true";
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(60))
                    .header("Authorization", "Bearer " + accessToken)
                    .GET()
                    .build();
            HttpResponse<byte[]> response = httpClient.send(request, HttpResponse.BodyHandlers.ofByteArray());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new IllegalStateException("Failed to fetch document from Google Drive (HTTP " + response.statusCode() + ")");
            }
            return response.body();
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Google Drive download was interrupted");
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to download document from Google Drive");
        }
    }

    @Override
    public void deleteFile(String driveFileId) {
        if (!isConfigured() || !hasText(driveFileId)) {
            return;
        }
        String accessToken = getAccessToken();
        try {
            String url = props.getApiBaseUrl() + "/files/" + encodeUrl(driveFileId) + "?supportsAllDrives=true";
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(20))
                    .header("Authorization", "Bearer " + accessToken)
                    .DELETE()
                    .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 404 && (response.statusCode() < 200 || response.statusCode() >= 300)) {
                throw new IllegalStateException("Failed to remove file from Google Drive (HTTP " + response.statusCode() + ")");
            }
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Google Drive delete was interrupted");
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to delete file from Google Drive");
        }
    }

    private synchronized String getAccessToken() {
        if (cachedAccessToken != null && Instant.now().isBefore(tokenExpiresAt.minusSeconds(60))) {
            return cachedAccessToken;
        }
        try {
            String form = "grant_type=refresh_token"
                    + "&client_id=" + encodeUrl(props.getClientId().trim())
                    + "&client_secret=" + encodeUrl(props.getClientSecret().trim())
                    + "&refresh_token=" + encodeUrl(props.getRefreshToken().trim());

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(props.getTokenUrl()))
                    .timeout(Duration.ofSeconds(20))
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .POST(HttpRequest.BodyPublishers.ofString(form))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new IllegalStateException("Google OAuth token refresh failed (HTTP " + response.statusCode() + ")");
            }

            JsonNode root = objectMapper.readTree(response.body());
            String token = root.path("access_token").asText("");
            long expiresIn = root.path("expires_in").asLong(3600);
            if (!hasText(token)) {
                throw new IllegalStateException("Google OAuth response did not include an access token");
            }
            cachedAccessToken = token;
            tokenExpiresAt = Instant.now().plusSeconds(expiresIn);
            return cachedAccessToken;
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Google OAuth request was interrupted");
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to authenticate with Google Drive");
        }
    }

    private String ensureEmployeeFolder(String existingFolderId, String folderName, String accessToken)
            throws IOException, InterruptedException {
        if (hasText(existingFolderId) && folderExists(existingFolderId, accessToken)) {
            return existingFolderId;
        }

        String escapedName = folderName.replace("\\", "\\\\").replace("'", "\\'");
        StringBuilder q = new StringBuilder();
        q.append("name = '").append(escapedName)
                .append("' and mimeType = 'application/vnd.google-apps.folder' and trashed = false");
        if (hasText(props.getRootFolderId())) {
            String escapedRoot = props.getRootFolderId().trim().replace("'", "\\'");
            q.append(" and '").append(escapedRoot).append("' in parents");
        }

        String searchUrl = props.getApiBaseUrl() + "/files?q=" + encodeUrl(q.toString())
                + "&fields=files(id,name)&supportsAllDrives=true&includeItemsFromAllDrives=true";
        HttpRequest searchReq = HttpRequest.newBuilder()
                .uri(URI.create(searchUrl))
                .timeout(Duration.ofSeconds(20))
                .header("Authorization", "Bearer " + accessToken)
                .GET()
                .build();
        HttpResponse<String> searchRes = httpClient.send(searchReq, HttpResponse.BodyHandlers.ofString());
        if (searchRes.statusCode() >= 200 && searchRes.statusCode() < 300) {
            JsonNode files = objectMapper.readTree(searchRes.body()).path("files");
            if (files.isArray() && !files.isEmpty()) {
                return files.get(0).path("id").asText();
            }
        }

        Map<String, Object> folderMeta = new LinkedHashMap<>();
        folderMeta.put("name", folderName);
        folderMeta.put("mimeType", "application/vnd.google-apps.folder");
        if (hasText(props.getRootFolderId())) {
            folderMeta.put("parents", List.of(props.getRootFolderId().trim()));
        }

        String createUrl = props.getApiBaseUrl() + "/files?fields=id&supportsAllDrives=true";
        HttpRequest createReq = HttpRequest.newBuilder()
                .uri(URI.create(createUrl))
                .timeout(Duration.ofSeconds(20))
                .header("Authorization", "Bearer " + accessToken)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(folderMeta)))
                .build();
        HttpResponse<String> createRes = httpClient.send(createReq, HttpResponse.BodyHandlers.ofString());
        if (createRes.statusCode() < 200 || createRes.statusCode() >= 300) {
            throw new IllegalStateException("Failed to create employee Drive folder (HTTP " + createRes.statusCode() + ")");
        }
        return objectMapper.readTree(createRes.body()).path("id").asText();
    }

    private boolean folderExists(String folderId, String accessToken) throws IOException, InterruptedException {
        String url = props.getApiBaseUrl() + "/files/" + encodeUrl(folderId)
                + "?fields=id,trashed&supportsAllDrives=true";
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(15))
                .header("Authorization", "Bearer " + accessToken)
                .GET()
                .build();
        HttpResponse<String> res = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
        if (res.statusCode() < 200 || res.statusCode() >= 300) {
            return false;
        }
        return !objectMapper.readTree(res.body()).path("trashed").asBoolean(false);
    }

    private void shareWithConfiguredHrEmails(String fileId, String accessToken) {
        if (!hasText(props.getShareHrEmails())) {
            return;
        }
        List<String> emails = Arrays.stream(props.getShareHrEmails().split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty() && s.contains("@"))
                .toList();
        for (String email : emails) {
            try {
                Map<String, Object> perm = Map.of(
                        "type", "user",
                        "role", "reader",
                        "emailAddress", email
                );
                String url = props.getApiBaseUrl() + "/files/" + encodeUrl(fileId)
                        + "/permissions?sendNotificationEmail=false&supportsAllDrives=true";
                HttpRequest req = HttpRequest.newBuilder()
                        .uri(URI.create(url))
                        .timeout(Duration.ofSeconds(15))
                        .header("Authorization", "Bearer " + accessToken)
                        .header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(perm)))
                        .build();
                httpClient.send(req, HttpResponse.BodyHandlers.ofString());
            } catch (Exception ignored) {
                // Non-blocking: HR can still preview/download through backend JWT proxy
            }
        }
    }

    private void ensureConfigured() {
        if (!isConfigured()) {
            throw new BadRequestException(
                    "Google Drive document storage is not configured yet. Please set GOOGLE_DRIVE_ENABLED=true, "
                            + "GOOGLE_DRIVE_CLIENT_ID, GOOGLE_DRIVE_CLIENT_SECRET, and GOOGLE_DRIVE_REFRESH_TOKEN.");
        }
    }

    private static String encodeUrl(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    private static boolean hasText(String value) {
        return value != null && !value.trim().isEmpty();
    }
}
