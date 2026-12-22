package com.blissapex.hrsp.leave;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LeaveTypeDto {
    private Long id;
    private String code;
    private String name;
    private Integer defaultDaysPerYear;
    private boolean paid;
    private boolean carryForward;
    private String description;
    private boolean active;

    public static LeaveTypeDto from(LeaveType lt) {
        return LeaveTypeDto.builder()
                .id(lt.getId())
                .code(lt.getCode())
                .name(lt.getName())
                .defaultDaysPerYear(lt.getDefaultDaysPerYear())
                .paid(lt.isPaid())
                .carryForward(lt.isCarryForward())
                .description(lt.getDescription())
                .active(lt.isActive())
                .build();
    }

    @Data
    public static class Request {
        @NotBlank(message = "Leave type code is required")
        @Size(max = 20)
        private String code;

        @NotBlank(message = "Leave type name is required")
        @Size(max = 80)
        private String name;

        @NotNull(message = "Default days per year is required")
        @Min(0)
        private Integer defaultDaysPerYear;

        private boolean paid = true;
        private boolean carryForward = false;

        @Size(max = 400)
        private String description;

        private boolean active = true;
    }
}
