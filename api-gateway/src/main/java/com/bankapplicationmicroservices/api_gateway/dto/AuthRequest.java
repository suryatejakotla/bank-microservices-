package com.bankapplicationmicroservices.api_gateway.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class AuthRequest {
    @NotBlank
    //@Size(min = 4, max = 30, message = "Username must be between 4 and 30 characters")
    private String username;

    @NotBlank
    //@Size(min = 8, max = 64, message = "Password must be between 8 and 64 characters")
    private String password;
}
