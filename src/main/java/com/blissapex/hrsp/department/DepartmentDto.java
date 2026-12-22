package com.blissapex.hrsp.department;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DepartmentDto {
    private Long id;
    private String code;
    private String name;
    private String description;
    private Long managerId;
    private String managerName;
    private String managerCode;
    private long employeeCount;
    private boolean active;
    private LocalDateTime createdAt;

    public static DepartmentDto from(Department d, long employeeCount) {
        return DepartmentDto.builder()
                .id(d.getId())
                .code(d.getCode())
                .name(d.getName())
                .description(d.getDescription())
                .managerId(d.getManager() != null ? d.getManager().getId() : null)
                .managerName(d.getManager() != null ? d.getManager().getFullName() : null)
                .managerCode(d.getManager() != null ? d.getManager().getEmployeeCode() : null)
                .employeeCount(employeeCount)
                .active(d.isActive())
                .createdAt(d.getCreatedAt())
                .build();
    }
}
