package com.bluemoon.bluemoon_backend.dto.useraccount;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;

public record UpdateAccountRequest(
        @Size(max = 50)
        String fullName,

        @Email @Size (max = 50)
        String email,

        @Size(max = 17)
        String phoneNumber
){
    /** email null = không đổi; chuỗi trắng = xóa email (đưa về "" để không bị @Email từ chối). */
    public UpdateAccountRequest {
        email = (email != null && email.isBlank()) ? "" : email;
    }
}