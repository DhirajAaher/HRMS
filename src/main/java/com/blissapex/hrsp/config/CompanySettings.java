package com.blissapex.hrsp.config;

import com.blissapex.hrsp.common.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalTime;

@Entity
@Table(name = "company_settings")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CompanySettings extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "company_name", nullable = false, length = 150)
    private String companyName;

    @Column(name = "company_email", length = 120)
    private String companyEmail;

    @Column(name = "company_phone", length = 30)
    private String companyPhone;

    @Column(length = 300)
    private String address;

    @Column(length = 150)
    private String website;

    @Column(name = "work_start_time", nullable = false)
    private LocalTime workStartTime;

    @Column(name = "work_end_time", nullable = false)
    private LocalTime workEndTime;

    @Column(name = "grace_period_minutes", nullable = false)
    private Integer gracePeriodMinutes;

    @Column(name = "half_day_hours_threshold", nullable = false, precision = 4, scale = 2)
    private BigDecimal halfDayHoursThreshold;

    @Column(name = "standard_working_days", nullable = false)
    private Integer standardWorkingDays;

    @Column(name = "currency_code", nullable = false, length = 10)
    private String currencyCode;
}
