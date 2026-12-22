package com.blissapex.hrsp.config;

import com.blissapex.hrsp.common.AuditLogService;
import com.blissapex.hrsp.exception.BadRequestException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalTime;

@Service
@RequiredArgsConstructor
public class CompanySettingsService {

    private final CompanySettingsRepository companySettingsRepository;
    private final AuditLogService auditLogService;

    @Transactional
    public CompanySettings getOrCreateEntity() {
        return companySettingsRepository.findAll().stream()
                .findFirst()
                .orElseGet(() -> companySettingsRepository.save(CompanySettings.builder()
                        .companyName("BlissApex Technologies Pvt. Ltd.")
                        .companyEmail("hr@blissapex.com")
                        .companyPhone("+91 80 4123 8900")
                        .address("Tech Park Tower B, Bengaluru, India")
                        .website("https://www.blissapex.com")
                        .workStartTime(LocalTime.of(9, 30))
                        .workEndTime(LocalTime.of(18, 30))
                        .gracePeriodMinutes(15)
                        .halfDayHoursThreshold(new BigDecimal("4.00"))
                        .standardWorkingDays(22)
                        .currencyCode("INR")
                        .build()));
    }

    @Transactional
    public CompanySettingsDto getSettings() {
        return CompanySettingsDto.from(getOrCreateEntity());
    }

    @Transactional
    public CompanySettingsDto updateSettings(CompanySettingsDto request) {
        if (!request.getWorkEndTime().isAfter(request.getWorkStartTime())) {
            throw new BadRequestException("Work end time must be after work start time");
        }
        CompanySettings settings = getOrCreateEntity();
        settings.setCompanyName(request.getCompanyName().trim());
        settings.setCompanyEmail(request.getCompanyEmail());
        settings.setCompanyPhone(request.getCompanyPhone());
        settings.setAddress(request.getAddress());
        settings.setWebsite(request.getWebsite());
        settings.setWorkStartTime(request.getWorkStartTime());
        settings.setWorkEndTime(request.getWorkEndTime());
        settings.setGracePeriodMinutes(request.getGracePeriodMinutes());
        settings.setHalfDayHoursThreshold(request.getHalfDayHoursThreshold());
        settings.setStandardWorkingDays(request.getStandardWorkingDays());
        settings.setCurrencyCode(request.getCurrencyCode().trim().toUpperCase());

        CompanySettings saved = companySettingsRepository.save(settings);
        auditLogService.log("UPDATE_COMPANY_SETTINGS", "CompanySettings", saved.getId(),
                "Updated company settings for " + saved.getCompanyName());
        return CompanySettingsDto.from(saved);
    }
}
