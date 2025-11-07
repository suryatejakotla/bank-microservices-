package com.bankapplicationmicroservices.api_gateway.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.Set;

@Data
public class RegisterRequest {


    @NotBlank
    //@Size(min = 4, max = 30, message = "Username must be between 4 and 30 characters")
    //@Pattern(regexp = "^[a-zA-Z0-9_.-]+$", message = "Username can only contain letters, numbers, dots, underscores, or hyphens")
    private String username;
    @NotBlank
    //@Size(min = 8, max = 64, message = "Password must be between 8 and 64 characters")
   // @Pattern(
           // regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[@$!%*?&])[A-Za-z\\d@$!%*?&]+$",
           // message = "Password must contain uppercase, lowercase, number, and special character")
    private String password;
    private Set<String> roles;
}
