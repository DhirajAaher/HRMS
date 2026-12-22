package com.blissapex.hrsp.config;

import com.blissapex.hrsp.common.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/settings")
@RequiredArgsConstructor
public class CompanySettingsController {

    private final CompanySettingsService companySettingsService;

    @GetMapping
    public ResponseEntity<ApiResponse<CompanySettingsDto>> getSettings() {
        return ResponseEntity.ok(ApiResponse.ok(companySettingsService.getSettings()));
    }

    @PutMapping
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<CompanySettingsDto>> updateSettings(
            @Valid @RequestBody CompanySettingsDto request
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Company settings updated successfully",
                companySettingsService.updateSettings(request)));
    }
}
