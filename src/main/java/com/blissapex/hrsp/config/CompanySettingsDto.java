package com.blissapex.hrsp.config;

import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CompanySettingsDto {
    private Long id;

    @NotBlank(message = "Company name is required")
    @Size(max = 150)
    private String companyName;

    @Email(message = "Invalid company email")
    private String companyEmail;

    private String companyPhone;
    private String address;
    private String website;

    @NotNull(message = "Work start time is required")
    private LocalTime workStartTime;

    @NotNull(message = "Work end time is required")
    private LocalTime workEndTime;

    @NotNull
    @Min(0)
    @Max(120)
    private Integer gracePeriodMinutes;

    @NotNull
    @DecimalMin("1.0")
    @DecimalMax("12.0")
    private BigDecimal halfDayHoursThreshold;

    @NotNull
    @Min(15)
    @Max(31)
    private Integer standardWorkingDays;

    @NotBlank
    @Size(max = 10)
    private String currencyCode;

    public static CompanySettingsDto from(CompanySettings s) {
        return CompanySettingsDto.builder()
                .id(s.getId())
                .companyName(s.getCompanyName())
                .companyEmail(s.getCompanyEmail())
                .companyPhone(s.getCompanyPhone())
                .address(s.getAddress())
                .website(s.getWebsite())
                .workStartTime(s.getWorkStartTime())
                .workEndTime(s.getWorkEndTime())
                .gracePeriodMinutes(s.getGracePeriodMinutes())
                .halfDayHoursThreshold(s.getHalfDayHoursThreshold())
                .standardWorkingDays(s.getStandardWorkingDays())
                .currencyCode(s.getCurrencyCode())
                .build();
    }
}
