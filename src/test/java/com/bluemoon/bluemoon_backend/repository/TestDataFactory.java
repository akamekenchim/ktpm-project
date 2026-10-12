package com.bluemoon.bluemoon_backend.repository;

import com.bluemoon.bluemoon_backend.entity.*;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Tạo nhanh dữ liệu seed dùng chung cho các test repository.
 * Mọi mã/tên truyền vào nên bắt đầu bằng "TST-" để lọc khỏi dữ liệu thật.
 * Đặt ở src/test/java (KHÔNG đặt ở src/main).
 */
public class TestDataFactory {

    private final ApartmentRepository apartmentRepository;
    private final HouseholdRepository householdRepository;
    private final UserAccountRepository userAccountRepository;
    private final FeeRepository feeRepository;
    private final ChargeRepository chargeRepository;

    public TestDataFactory(ApartmentRepository apartmentRepository,
                           HouseholdRepository householdRepository,
                           UserAccountRepository userAccountRepository,
                           FeeRepository feeRepository,
                           ChargeRepository chargeRepository) {
        this.apartmentRepository = apartmentRepository;
        this.householdRepository = householdRepository;
        this.userAccountRepository = userAccountRepository;
        this.feeRepository = feeRepository;
        this.chargeRepository = chargeRepository;
    }

    /** Tạo một căn hộ kèm một hộ ACTIVE đang ở. */
    public Household household(String householdCode, String apartmentCode) {
        Apartment a = new Apartment();
        a.setApartmentCode(apartmentCode);
        a.setApartmentFloor(1);
        a.setApartmentArea(new BigDecimal("60.00"));
        a.setApartmentType("RESIDENTIAL");
        a.setApartmentStatus("OCCUPIED");
        a = apartmentRepository.save(a);

        Household h = new Household();
        h.setHouseholdCode(householdCode);
        h.setApartment(a);
        h.setHouseholdStatus("ACTIVE");
        h.setMoveInDate(LocalDate.of(2024, 1, 1));
        return householdRepository.save(h);
    }

    public UserAccount admin(String username) {
        UserAccount u = new UserAccount();
        u.setUsername(username);
        u.setPasswordHash("hash-test"); // chuỗi giả, không phải mật khẩu thật
        u.setRole("ADMIN");
        return userAccountRepository.save(u);
    }

    public Fee fee(String name, String calcMethod, UserAccount creator) {
        Fee f = new Fee();
        f.setFeeName(name);
        f.setFeeCategory("MANDATORY");
        f.setCalcMethod(calcMethod);
        f.setStatus("ACTIVE");
        f.setStartDate(LocalDate.of(2024, 1, 1));
        f.setCreatedBy(creator);
        return feeRepository.save(f);
    }

    public Charge charge(Household household, Fee fee, LocalDate period, long amountDue) {
        Charge c = new Charge();
        c.setHousehold(household);
        c.setFee(fee);
        c.setPeriod(period);
        c.setAmountDue(amountDue);
        return chargeRepository.save(c);
    }
}
