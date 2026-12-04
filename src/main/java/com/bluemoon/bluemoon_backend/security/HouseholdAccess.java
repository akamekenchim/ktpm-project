package com.bluemoon.bluemoon_backend.security;

import java.util.Objects;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.bluemoon.bluemoon_backend.entity.Resident;
import com.bluemoon.bluemoon_backend.entity.UserAccount;
import com.bluemoon.bluemoon_backend.repository.ChargeRepository;
import com.bluemoon.bluemoon_backend.repository.PaymentRepository;
import com.bluemoon.bluemoon_backend.repository.UserAccountRepository;

/**
 * Kiểm tra quyền "chỉ xem dữ liệu của hộ mình" cho tài khoản RESIDENT, dùng trong
 * {@code @PreAuthorize("hasRole('ADMIN') or @householdAccess....")} ở controller.
 *
 * Chỉ phụ thuộc repository (chỉ đọc), không phụ thuộc service nào -> không tạo vòng phụ thuộc,
 * và không ném NotFoundException: mọi trường hợp không xác định được (không có tài khoản,
 * tài khoản bị khóa, không gắn nhân khẩu, charge/biên lai không tồn tại, của hộ khác) đều trả false
 * -> 403, không lộ việc charge/biên lai có tồn tại hay không.
 */
@Component("householdAccess")
public class HouseholdAccess {

    private final UserAccountRepository userRepo;
    private final ChargeRepository chargeRepo;
    private final PaymentRepository paymentRepo;

    public HouseholdAccess(UserAccountRepository userRepo, ChargeRepository chargeRepo,
                           PaymentRepository paymentRepo) {
        this.userRepo = userRepo;
        this.chargeRepo = chargeRepo;
        this.paymentRepo = paymentRepo;
    }

    /** Hộ {@code householdId} có phải hộ của người đang đăng nhập không. */
    @Transactional(readOnly = true)
    public boolean canViewHousehold(int householdId, Authentication auth) {
        Integer own = ownHouseholdId(auth);
        return own != null && own == householdId;
    }

    /** Charge {@code chargeId} có thuộc hộ của người đang đăng nhập không (không tồn tại -> false). */
    @Transactional(readOnly = true)
    public boolean canViewCharge(int chargeId, Authentication auth) {
        Integer own = ownHouseholdId(auth);
        if (own == null) {
            return false;
        }
        return chargeRepo.findById(chargeId)
                .map(c -> c.getHousehold() != null && Objects.equals(c.getHousehold().getHouseholdId(), own))
                .orElse(false);
    }

    /** Biên lai {@code receiptNo} có thuộc hộ của người đang đăng nhập không (không tồn tại -> false). */
    @Transactional(readOnly = true)
    public boolean canViewReceipt(String receiptNo, Authentication auth) {
        Integer own = ownHouseholdId(auth);
        if (own == null || receiptNo == null) {
            return false;
        }
        return paymentRepo.findByReceiptNo(receiptNo)
                .map(p -> p.getCharge() != null && p.getCharge().getHousehold() != null
                        && Objects.equals(p.getCharge().getHousehold().getHouseholdId(), own))
                .orElse(false);
    }

    /** householdId của tài khoản đang đăng nhập (qua resident); null nếu không xác định được. */
    private Integer ownHouseholdId(Authentication auth) {
        if (auth == null || !auth.isAuthenticated() || auth.getName() == null) {
            return null;
        }
        UserAccount u = userRepo.findByUsername(auth.getName()).orElse(null);
        // Tài khoản bị khóa sau khi đã phát token: không cho xem nữa
        if (u == null || !Boolean.TRUE.equals(u.getEnabled())) {
            return null;
        }
        Resident r = u.getResident();
        if (r == null || r.getHousehold() == null) {
            return null;
        }
        return r.getHousehold().getHouseholdId();
    }
}
