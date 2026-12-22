package com.blissapex.hrsp.notification;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class AnnouncementRequest {
    @NotBlank(message = "Announcement title is required")
    @Size(max = 150)
    private String title;

    @NotBlank(message = "Announcement message is required")
    @Size(max = 1000)
    private String message;

    private Long departmentId;
}
