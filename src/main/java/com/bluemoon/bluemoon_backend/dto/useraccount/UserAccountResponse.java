package com.bluemoon.bluemoon_backend.dto.useraccount;

import com.bluemoon.bluemoon_backend.entity.Apartment;
import com.bluemoon.bluemoon_backend.entity.Household;
import com.bluemoon.bluemoon_backend.entity.Resident;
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
        Integer householdId,      // 3 field hộ: null nếu tài khoản không gắn nhân khẩu
        String householdCode,
        String apartmentCode,
        Boolean enabled,
        LocalDateTime createdAt
) {
    /** Gọi trong transaction (open-in-view=false) vì resident/household/apartment là LAZY. */
    public static UserAccountResponse from(UserAccount u){

        Resident r = u.getResident();
        Household h = (r == null) ? null : r.getHousehold();
        Apartment a = (h == null) ? null : h.getApartment();

        return new UserAccountResponse(
                u.getUserId(), u.getUsername(), u.getFullName(), u.getEmail(),
                u.getPhoneNumber(), u.getRole(),
                (r == null) ? null : r.getResidentId(),
                (h == null) ? null : h.getHouseholdId(),
                (h == null) ? null : h.getHouseholdCode(),
                (a == null) ? null : a.getApartmentCode(),
                u.getEnabled(), u.getCreatedAt());
    }
}