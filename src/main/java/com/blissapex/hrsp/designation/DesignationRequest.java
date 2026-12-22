package com.blissapex.hrsp.designation;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class DesignationRequest {
    @NotBlank(message = "Designation code is required")
    @Size(max = 20)
    private String code;

    @NotBlank(message = "Designation title is required")
    @Size(max = 100)
    private String title;

    @Size(max = 50)
    private String level;

    @Size(max = 500)
    private String description;

    private Long departmentId;

    private boolean active = true;
}
