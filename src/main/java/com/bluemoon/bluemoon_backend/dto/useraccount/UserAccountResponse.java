package com.bluemoon.bluemoon_backend.dto.useraccount;

import com.bluemoon.bluemoon_backend.entity.UserAccount;
import java.time.LocalDateTime;

public record UserAccountResponse(
        Integer userId,
        String username,
        String fullName,
        String email,
        String phoneNumber,
        String role,
        Integer residentId,
        Boolean enabled,
        LocalDateTime createdAt
) {
    public static UserAccountResponse from(UserAccount u){

        Integer residentId = (u.getResident() == null) ? null : (u.getResident()).getResidentId();

        return new UserAccountResponse(
                u.getUserId(), u.getUsername(), u.getFullName(), u.getEmail(),
                u.getPhoneNumber(), u.getRole(), residentId,
                u.getEnabled(), u.getCreatedAt());
    }
}