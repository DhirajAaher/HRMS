package com.blissapex.hrsp.attendance;

import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class CheckInRequest {
    @Size(max = 300)
    private String remarks;
}
