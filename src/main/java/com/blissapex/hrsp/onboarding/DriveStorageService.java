package com.blissapex.hrsp.onboarding;

public interface DriveStorageService {

    boolean isConfigured();

    DriveUploadResult uploadFile(
            String existingFolderId,
            String employeeFolderName,
            String fileName,
            String mimeType,
            byte[] content
    );

    byte[] downloadFile(String driveFileId);

    void deleteFile(String driveFileId);

    record DriveUploadResult(String fileId, String folderId, String webViewLink) {
    }
}
