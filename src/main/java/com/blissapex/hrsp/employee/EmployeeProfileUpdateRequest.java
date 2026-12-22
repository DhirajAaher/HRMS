package com.blissapex.hrsp.employee;

import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class EmployeeProfileUpdateRequest {
    @Size(max = 25)
    private String phone;

    @Size(max = 300)
    private String address;

    @Size(max = 100)
    private String emergencyContactName;

    @Size(max = 25)
    private String emergencyContactPhone;
}
