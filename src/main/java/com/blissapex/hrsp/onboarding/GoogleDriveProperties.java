package com.blissapex.hrsp.onboarding;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Getter
@Setter
@Configuration
@ConfigurationProperties(prefix = "app.google-drive")
public class GoogleDriveProperties {
    private boolean enabled = false;
    private String clientId = "";
    private String clientSecret = "";
    private String refreshToken = "";
    private String rootFolderId = "";
    private String shareHrEmails = "";
    private String tokenUrl = "https://oauth2.googleapis.com/token";
    private String apiBaseUrl = "https://www.googleapis.com/drive/v3";
    private String uploadBaseUrl = "https://www.googleapis.com/upload/drive/v3";
}
