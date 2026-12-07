package com.bluemoon.bluemoon_backend.dto.useraccount;
import jakarta.validation.constraints.*;

public record RegisterRequest(
    @NotBlank @Size (max = 30)
    String username,

    @NotBlank @Size (min = 7, max = 72) @MaxUtf8Bytes (72)
    String password,

    @Size(max = 50) 
    String fullName,

    @Email @Size (max = 50)
    String email,

    @Size(max = 17) 
    String phoneNumber,

    @Pattern(regexp = "^(ADMIN|RESIDENT)$") @NotNull
    String role,

    Integer residentId   // null nếu là ADMIN
) {
    /** Email trắng = không có email (lưu NULL), để nhiều người không có email không vi phạm UNIQUE. */
    public RegisterRequest {
        email = (email == null || email.isBlank()) ? null : email;
    }
} 