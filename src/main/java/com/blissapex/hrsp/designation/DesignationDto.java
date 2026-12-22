package com.blissapex.hrsp.designation;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DesignationDto {
    private Long id;
    private String code;
    private String title;
    private String level;
    private String description;
    private Long departmentId;
    private String departmentName;
    private boolean active;
    private LocalDateTime createdAt;

    public static DesignationDto from(Designation d) {
        return DesignationDto.builder()
                .id(d.getId())
                .code(d.getCode())
                .title(d.getTitle())
                .level(d.getLevel())
                .description(d.getDescription())
                .departmentId(d.getDepartment() != null ? d.getDepartment().getId() : null)
                .departmentName(d.getDepartment() != null ? d.getDepartment().getName() : null)
                .active(d.isActive())
                .createdAt(d.getCreatedAt())
                .build();
    }
}
