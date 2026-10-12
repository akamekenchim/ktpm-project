package com.bluemoon.bluemoon_backend.repository;

import com.bluemoon.bluemoon_backend.entity.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.function.Function;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Test toàn bộ tầng Repository, mỗi repository là một lớp @Nested.
 *
 * - Chạy trên MySQL thật (replace = NONE), mỗi test tự rollback sau khi chạy.
 * - Dữ liệu seed dùng tiền tố "TST-" để lọc khỏi dữ liệu thật trong DB.
 * - Các phép đếm/tổng trên toàn bảng so sánh CHÊNH LỆCH trước/sau khi seed.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class RepositoryLayerTest {

    @Autowired ApartmentRepository apartmentRepository;
    @Autowired HouseholdRepository householdRepository;
    @Autowired ResidentRepository residentRepository;
    @Autowired ResidentChangeLogRepository changeLogRepository;
    @Autowired UserAccountRepository userAccountRepository;
    @Autowired FeeRepository feeRepository;
    @Autowired FeeRateRepository feeRateRepository;
    @Autowired ChargeRepository chargeRepository;
    @Autowired PaymentRepository paymentRepository;
    @Autowired VehicleRepository vehicleRepository;
    @Autowired PaymentRequestRepository paymentRequestRepository;
    @Autowired BankTransactionRepository bankTransactionRepository;

    static final LocalDate JUNE = LocalDate.of(2024, 6, 1);
    static final LocalDate JULY = LocalDate.of(2024, 7, 1);

    // =================================================================
    // Hàm tạo dữ liệu seed dùng chung
    // =================================================================

    Apartment apartment(String code, int floor, String area, String type, String status) {
        Apartment a = new Apartment();
        a.setApartmentCode(code);
        a.setApartmentFloor(floor);
        a.setApartmentArea(new BigDecimal(area));
        a.setApartmentType(type);
        a.setApartmentStatus(status);
        return apartmentRepository.save(a);
    }

    Household household(String code, Apartment apt, String status, LocalDate in, LocalDate out) {
        Household h = new Household();
        h.setHouseholdCode(code);
        h.setApartment(apt);
        h.setHouseholdStatus(status);
        h.setMoveInDate(in);
        h.setMoveOutDate(out);
        return householdRepository.save(h);
    }

    /** Tạo nhanh một căn hộ kèm một hộ ACTIVE đang ở từ 2024-01-01. */
    Household household(String householdCode, String apartmentCode) {
        Apartment a = apartment(apartmentCode, 1, "60.00", "RESIDENTIAL", "OCCUPIED");
        return household(householdCode, a, "ACTIVE", LocalDate.of(2024, 1, 1), null);
    }

    Resident resident(String name, Household h, String status, String idNumber) {
        Resident r = new Resident();
        r.setFullName(name);
        r.setHousehold(h);
        r.setResidentStatus(status);
        r.setIdNumber(idNumber);
        r.setRelationToOwner("OWNER");
        r.setGender("OTHER");
        return residentRepository.save(r);
    }

    UserAccount user(String username, String role, boolean enabled, String email, Resident resident) {
        UserAccount u = new UserAccount();
        u.setUsername(username);
        u.setPasswordHash("hash-test"); // chuỗi giả, không phải mật khẩu thật
        u.setFullName("Test " + username);
        u.setEmail(email);
        u.setRole(role);
        u.setEnabled(enabled);
        u.setResident(resident);
        return userAccountRepository.save(u);
    }

    UserAccount admin(String username) {
        return user(username, "ADMIN", true, null, null);
    }

    Fee fee(String name, String category, String calcMethod, String status,
            LocalDate start, LocalDate end, UserAccount creator) {
        Fee f = new Fee();
        f.setFeeName(name);
        f.setFeeCategory(category);
        f.setCalcMethod(calcMethod);
        f.setStatus(status);
        f.setStartDate(start);
        f.setEndDate(end);
        f.setCreatedBy(creator);
        return feeRepository.save(f);
    }

    /** Khoản thu bắt buộc, ACTIVE, hiệu lực từ 2024-01-01, không có ngày kết thúc. */
    Fee fee(String name, String calcMethod, UserAccount creator) {
        return fee(name, "MANDATORY", calcMethod, "ACTIVE", LocalDate.of(2024, 1, 1), null, creator);
    }

    FeeRate rate(Fee fee, String appliesTo, long amount, LocalDate from, LocalDate to) {
        FeeRate r = new FeeRate();
        r.setFee(fee);
        r.setAppliesTo(appliesTo);
        r.setAmount(amount);
        r.setEffectiveFrom(from);
        r.setEffectiveTo(to);
        return feeRateRepository.save(r);
    }

    Charge charge(Household h, Fee f, LocalDate period, long amountDue, LocalDate dueDate) {
        Charge c = new Charge();
        c.setHousehold(h);
        c.setFee(f);
        c.setPeriod(period);
        c.setAmountDue(amountDue);
        c.setDueDate(dueDate);
        return chargeRepository.save(c);
    }

    Payment payment(Charge c, long amount, LocalDateTime paidAt, String receiptNo,
                    String method, BankTransaction tx) {
        Payment p = new Payment();
        p.setCharge(c);
        p.setAmount(amount);
        if (paidAt != null) {
            p.setPaidAt(paidAt);
        }
        p.setMethod(method);
        p.setReceiptNo(receiptNo);
        p.setBankTransaction(tx);
        return paymentRepository.save(p);
    }

    BankTransaction bankTx(String providerTxId, String status,
                           LocalDateTime transactionDate, LocalDateTime receivedAt) {
        BankTransaction t = new BankTransaction();
        t.setProviderTxId(providerTxId);
        t.setGateway("TestBank");
        t.setAmount(420_000L);
        t.setContent("BLUEMOON " + providerTxId);
        t.setTransactionDate(transactionDate);
        t.setTransferType("in");
        t.setMatchStatus(status);
        t.setReceivedAt(receivedAt);
        return bankTransactionRepository.save(t);
    }

    Vehicle vehicle(Household h, String plate, String type, String status) {
        Vehicle v = new Vehicle();
        v.setHousehold(h);
        v.setPlateNumber(plate);
        v.setVehicleType(type);
        v.setVehicleStatus(status);
        v.setBrand("TestBrand");
        v.setRegisteredDate(LocalDate.of(2024, 1, 1));
        return vehicleRepository.save(v);
    }

    PaymentRequest paymentRequest(Charge c, String code, String status,
                                  LocalDateTime createdAt, LocalDateTime expiresAt) {
        PaymentRequest r = new PaymentRequest();
        r.setCharge(c);
        r.setPaymentCode(code);
        r.setAmount(c.getAmountDue());
        r.setQrContent("qr-test-" + code);
        r.setRequestStatus(status);
        r.setCreatedAt(createdAt);
        r.setExpiresAt(expiresAt);
        return paymentRequestRepository.save(r);
    }

    /** Lấy "khóa" của từng phần tử (mã, tên...) và chỉ giữ các khóa bắt đầu bằng "TST-". */
    static <T> List<String> tstKeys(List<T> list, Function<T, String> key) {
        return list.stream()
                .map(key)
                .filter(k -> k != null && k.startsWith("TST-"))
                .toList();
    }

    // =================================================================
    // APARTMENT
    // =================================================================

    @Nested
    @DisplayName("ApartmentRepository")
    class ApartmentTests {

        long baseOccupied;
        long baseVacant;

        @BeforeEach
        void seed() {
            baseOccupied = apartmentRepository.countByApartmentStatus("OCCUPIED");
            baseVacant = apartmentRepository.countByApartmentStatus("VACANT");

            apartment("TST-A101", 1, "60.00", "RESIDENTIAL", "OCCUPIED");
            apartment("TST-A102", 1, "75.50", "RESIDENTIAL", "VACANT");
            apartment("TST-K001", 1, "30.00", "KIOT",        "VACANT");
        }

        @Test
        void findByApartmentCode_foundAndNotFound() {
            assertThat(apartmentRepository.findByApartmentCode("TST-A101"))
                    .hasValueSatisfying(a -> assertThat(a.getApartmentStatus()).isEqualTo("OCCUPIED"));
            assertThat(apartmentRepository.findByApartmentCode("KHONG_TON_TAI")).isEmpty();
        }

        @Test
        void existsByApartmentCode() {
            assertThat(apartmentRepository.existsByApartmentCode("TST-A101")).isTrue();
            assertThat(apartmentRepository.existsByApartmentCode("ZZZ-999")).isFalse();
        }

        @Test
        void findByApartmentStatus_returnsOnlyThatStatus() {
            List<Apartment> vacant = apartmentRepository.findByApartmentStatus("VACANT");

            assertThat(vacant).allMatch(a -> a.getApartmentStatus().equals("VACANT"));
            assertThat(tstKeys(vacant, Apartment::getApartmentCode))
                    .containsExactlyInAnyOrder("TST-A102", "TST-K001");
        }

        @Test
        void countByApartmentStatus_deltaMatchesSeed() {
            assertThat(apartmentRepository.countByApartmentStatus("OCCUPIED")).isEqualTo(baseOccupied + 1);
            assertThat(apartmentRepository.countByApartmentStatus("VACANT")).isEqualTo(baseVacant + 2);
        }

        @Test
        void duplicateApartmentCode_isRejectedByDatabase() {
            Apartment dup = new Apartment();
            dup.setApartmentCode("TST-A101");
            dup.setApartmentFloor(2);
            dup.setApartmentArea(new BigDecimal("50.00"));
            dup.setApartmentType("RESIDENTIAL");
            dup.setApartmentStatus("VACANT");

            assertThatThrownBy(() -> apartmentRepository.saveAndFlush(dup))
                    .isInstanceOf(DataIntegrityViolationException.class);
        }
    }

    // =================================================================
    // HOUSEHOLD
    // =================================================================

    @Nested
    @DisplayName("HouseholdRepository")
    class HouseholdTests {

        Apartment apt1;
        Apartment apt2;
        long baseActive;
        long baseMovedOut;

        @BeforeEach
        void seed() {
            baseActive = householdRepository.countByHouseholdStatus("ACTIVE");
            baseMovedOut = householdRepository.countByHouseholdStatus("MOVED_OUT");

            apt1 = apartment("TST-A1", 1, "60.00", "RESIDENTIAL", "OCCUPIED");
            apt2 = apartment("TST-A2", 2, "60.00", "RESIDENTIAL", "OCCUPIED");

            // A1: một hộ đang ở
            household("TST-H1", apt1, "ACTIVE", LocalDate.of(2024, 1, 10), null);
            // A2: hộ cũ chuyển đi đúng 30/6, hộ mới chuyển vào 15/7
            household("TST-H2", apt2, "MOVED_OUT", LocalDate.of(2023, 3, 1), LocalDate.of(2024, 6, 30));
            household("TST-H3", apt2, "ACTIVE", LocalDate.of(2024, 7, 15), null);
        }

        @Test
        void findByHouseholdCode_foundAndNotFound() {
            assertThat(householdRepository.findByHouseholdCode("TST-H1"))
                    .hasValueSatisfying(h ->
                            assertThat(h.getApartment().getApartmentCode()).isEqualTo("TST-A1"));
            assertThat(householdRepository.findByHouseholdCode("KHONG_TON_TAI")).isEmpty();
        }

        @Test
        void existsByHouseholdCode() {
            assertThat(householdRepository.existsByHouseholdCode("TST-H1")).isTrue();
            assertThat(householdRepository.existsByHouseholdCode("ZZZ-999")).isFalse();
        }

        @Test
        void findByHouseholdStatus() {
            assertThat(tstKeys(householdRepository.findByHouseholdStatus("ACTIVE"), Household::getHouseholdCode))
                    .containsExactlyInAnyOrder("TST-H1", "TST-H3");
            assertThat(tstKeys(householdRepository.findByHouseholdStatus("MOVED_OUT"), Household::getHouseholdCode))
                    .containsExactly("TST-H2");
        }

        @Test
        void countByHouseholdStatus_deltaMatchesSeed() {
            assertThat(householdRepository.countByHouseholdStatus("ACTIVE")).isEqualTo(baseActive + 2);
            assertThat(householdRepository.countByHouseholdStatus("MOVED_OUT")).isEqualTo(baseMovedOut + 1);
        }

        @Test
        void currentHouseholdOfApartment_returnsOnlyActiveOne() {
            assertThat(householdRepository.findByApartment_ApartmentIdAndHouseholdStatus(apt2.getApartmentId(), "ACTIVE"))
                    .hasValueSatisfying(h -> assertThat(h.getHouseholdCode()).isEqualTo("TST-H3"));

            assertThat(householdRepository.existsByApartment_ApartmentIdAndHouseholdStatus(
                    apt2.getApartmentId(), "ACTIVE")).isTrue();
            assertThat(householdRepository.existsByApartment_ApartmentIdAndHouseholdStatus(
                    apt1.getApartmentId(), "MOVED_OUT")).isFalse();
        }

        @Test
        void historyOfApartment_newestMoveInFirst() {
            assertThat(householdRepository.findByApartment_ApartmentIdOrderByMoveInDateDesc(apt2.getApartmentId()))
                    .extracting(Household::getHouseholdCode)
                    .containsExactly("TST-H3", "TST-H2");
        }

        @Test
        void findByApartmentCode_returnsAllHouseholdsOfThatApartment() {
            assertThat(tstKeys(householdRepository.findByApartment_ApartmentCode("TST-A2"), Household::getHouseholdCode))
                    .containsExactlyInAnyOrder("TST-H2", "TST-H3");
        }

        @Test
        void residingBetween_july_excludesMovedOutInJune() {
            List<Household> july = householdRepository.findResidingBetween(
                    LocalDate.of(2024, 7, 1), LocalDate.of(2024, 7, 31));

            assertThat(tstKeys(july, Household::getHouseholdCode))
                    .containsExactlyInAnyOrder("TST-H1", "TST-H3");
        }

        @Test
        void residingBetween_june_includesMoveOutOnLastDay() {
            List<Household> june = householdRepository.findResidingBetween(
                    LocalDate.of(2024, 6, 1), LocalDate.of(2024, 6, 30));

            // H2 chuyển đi đúng 30/6 -> vẫn tính; H3 chưa chuyển vào
            assertThat(tstKeys(june, Household::getHouseholdCode))
                    .containsExactlyInAnyOrder("TST-H1", "TST-H2");
        }

        @Test
        void residingBetween_beforeAnyMoveIn_isEmpty() {
            List<Household> y2020 = householdRepository.findResidingBetween(
                    LocalDate.of(2020, 1, 1), LocalDate.of(2020, 12, 31));

            assertThat(tstKeys(y2020, Household::getHouseholdCode)).isEmpty();
        }

        @Test
        void duplicateHouseholdCode_isRejectedByDatabase() {
            Household dup = new Household();
            dup.setHouseholdCode("TST-H1");
            dup.setApartment(apt2);
            dup.setHouseholdStatus("ACTIVE");

            assertThatThrownBy(() -> householdRepository.saveAndFlush(dup))
                    .isInstanceOf(DataIntegrityViolationException.class);
        }
    }

    // =================================================================
    // RESIDENT
    // =================================================================

    @Nested
    @DisplayName("ResidentRepository")
    class ResidentTests {

        Household h1;
        Household h2;

        @BeforeEach
        void seed() {
            h1 = household("TST-H1", "TST-A1");
            h2 = household("TST-H2", "TST-A2");

            resident("Nguyen Van A",    h1, "PERMANENT", "TST-001");
            resident("Nguyen Thi B",    h1, "PERMANENT", "TST-002");
            resident("Tran Van C",      h1, "TEMPORARY", "TST-003");
            resident("Le Van D",        h2, "PERMANENT", "TST-004");
            resident("Pham Thi Nguyen", h2, "ABSENT",    "TST-005");
        }

        @Test
        void findByHousehold_returnsOnlyThatHousehold() {
            assertThat(residentRepository.findByHousehold_HouseholdId(h1.getHouseholdId()))
                    .extracting(Resident::getFullName)
                    .containsExactlyInAnyOrder("Nguyen Van A", "Nguyen Thi B", "Tran Van C");
        }

        @Test
        void findByResidentStatus_acrossHouseholds() {
            assertThat(tstKeys(residentRepository.findByResidentStatus("PERMANENT"), Resident::getIdNumber))
                    .containsExactlyInAnyOrder("TST-001", "TST-002", "TST-004");
        }

        @Test
        void searchByName_partialAndCaseInsensitive() {
            // "nguyen" khớp cả họ (Nguyen Van A, Nguyen Thi B) lẫn tên (Pham Thi Nguyen)
            assertThat(tstKeys(residentRepository.findByFullNameContainingIgnoreCase("nguyen"), Resident::getIdNumber))
                    .containsExactlyInAnyOrder("TST-001", "TST-002", "TST-005");

            assertThat(tstKeys(residentRepository.findByFullNameContainingIgnoreCase("TRAN"), Resident::getIdNumber))
                    .containsExactly("TST-003");
        }

        @Test
        void findAndExistsByIdNumber() {
            assertThat(residentRepository.findByIdNumber("TST-001"))
                    .hasValueSatisfying(r -> assertThat(r.getFullName()).isEqualTo("Nguyen Van A"));
            assertThat(residentRepository.findByIdNumber("KHONG_TON_TAI")).isEmpty();

            assertThat(residentRepository.existsByIdNumber("TST-001")).isTrue();
            assertThat(residentRepository.existsByIdNumber("ZZZ-999")).isFalse();
        }

        @Test
        void duplicateIdNumber_isRejectedByDatabase() {
            Resident dup = new Resident();
            dup.setFullName("Trung CCCD");
            dup.setHousehold(h2);
            dup.setResidentStatus("PERMANENT");
            dup.setRelationToOwner("OTHER");
            dup.setIdNumber("TST-001");

            assertThatThrownBy(() -> residentRepository.saveAndFlush(dup))
                    .isInstanceOf(DataIntegrityViolationException.class);
        }
    }

    // =================================================================
    // RESIDENT_CHANGE_LOG
    // =================================================================

    @Nested
    @DisplayName("ResidentChangeLogRepository")
    class ResidentChangeLogTests {

        Resident residentA;
        Resident residentB;

        ResidentChangeLog log(Resident r, String type, LocalDate from, LocalDate to) {
            ResidentChangeLog l = new ResidentChangeLog();
            l.setResident(r);
            l.setChangeType(type);
            l.setFromDate(from);
            l.setToDate(to);
            return changeLogRepository.save(l);
        }

        @BeforeEach
        void seed() {
            Household h = household("TST-H1", "TST-A1");
            residentA = resident("Nguyen Van A", h, "PERMANENT", "TST-CL-001");
            residentB = resident("Tran Thi B",   h, "PERMANENT", "TST-CL-002");

            log(residentA, "TAM_VANG",   LocalDate.of(2024, 3, 1),  LocalDate.of(2024, 5, 1));
            log(residentA, "TAM_TRU",    LocalDate.of(2024, 6, 1),  null);
            log(residentA, "TAM_VANG",   LocalDate.of(2024, 8, 1),  LocalDate.of(2024, 9, 1));
            log(residentB, "CHUYEN_DEN", LocalDate.of(2024, 7, 15), null);
        }

        @Test
        void historyOfResident_newestFirst() {
            assertThat(changeLogRepository.findByResident_ResidentIdOrderByFromDateDesc(residentA.getResidentId()))
                    .extracting(ResidentChangeLog::getFromDate)
                    .containsExactly(LocalDate.of(2024, 8, 1), LocalDate.of(2024, 6, 1), LocalDate.of(2024, 3, 1));
        }

        @Test
        void historyOfResident_doesNotMixOtherResidents() {
            assertThat(changeLogRepository.findByResident_ResidentIdOrderByFromDateDesc(residentB.getResidentId()))
                    .extracting(ResidentChangeLog::getChangeType)
                    .containsExactly("CHUYEN_DEN");
        }

        @Test
        void historyOfResident_filteredByChangeType() {
            assertThat(changeLogRepository.findByResident_ResidentIdAndChangeType(residentA.getResidentId(), "TAM_VANG"))
                    .extracting(ResidentChangeLog::getFromDate)
                    .containsExactlyInAnyOrder(LocalDate.of(2024, 3, 1), LocalDate.of(2024, 8, 1));

            assertThat(changeLogRepository.findByResident_ResidentIdAndChangeType(residentA.getResidentId(), "CHUYEN_DI"))
                    .isEmpty();
        }
    }

    // =================================================================
    // USER_ACCOUNT
    // =================================================================

    @Nested
    @DisplayName("UserAccountRepository")
    class UserAccountTests {

        Resident residentWithAccount;
        Resident residentWithoutAccount;

        @BeforeEach
        void seed() {
            Household h = household("TST-H1", "TST-A1");
            residentWithAccount = resident("Nguyen Van A", h, "PERMANENT", "TST-UA-001");
            residentWithoutAccount = resident("Tran Thi B", h, "PERMANENT", "TST-UA-002");

            user("TST-admin",  "ADMIN",    true,  "tst-admin@test.local",  null);
            user("TST-res1",   "RESIDENT", true,  "tst-res1@test.local",   residentWithAccount);
            user("TST-locked", "RESIDENT", false, "tst-locked@test.local", null);
        }

        @Test
        void findByUsername_foundAndNotFound() {
            assertThat(userAccountRepository.findByUsername("TST-admin"))
                    .hasValueSatisfying(u -> assertThat(u.getRole()).isEqualTo("ADMIN"));
            assertThat(userAccountRepository.findByUsername("KHONG_TON_TAI")).isEmpty();
        }

        @Test
        void existsByUsernameAndEmail() {
            assertThat(userAccountRepository.existsByUsername("TST-admin")).isTrue();
            assertThat(userAccountRepository.existsByUsername("ZZZ-999")).isFalse();

            assertThat(userAccountRepository.existsByEmail("tst-admin@test.local")).isTrue();
            assertThat(userAccountRepository.existsByEmail("nobody@test.local")).isFalse();
        }

        @Test
        void accountOfResident() {
            assertThat(userAccountRepository.findByResident_ResidentId(residentWithAccount.getResidentId()))
                    .hasValueSatisfying(u -> assertThat(u.getUsername()).isEqualTo("TST-res1"));
            assertThat(userAccountRepository.findByResident_ResidentId(residentWithoutAccount.getResidentId()))
                    .isEmpty();

            assertThat(userAccountRepository.existsByResident_ResidentId(residentWithAccount.getResidentId())).isTrue();
            assertThat(userAccountRepository.existsByResident_ResidentId(residentWithoutAccount.getResidentId())).isFalse();
        }

        @Test
        void findByRole() {
            assertThat(tstKeys(userAccountRepository.findByRole("RESIDENT"), UserAccount::getUsername))
                    .containsExactlyInAnyOrder("TST-res1", "TST-locked");
            assertThat(tstKeys(userAccountRepository.findByRole("ADMIN"), UserAccount::getUsername))
                    .containsExactly("TST-admin");
        }

        @Test
        void findByUsernameAndEnabledTrue_treatsDisabledAsMissing() {
            assertThat(userAccountRepository.findByUsernameAndEnabledTrue("TST-admin")).isPresent();
            assertThat(userAccountRepository.findByUsernameAndEnabledTrue("TST-locked")).isEmpty();
            // Tìm thường vẫn thấy tài khoản bị khóa
            assertThat(userAccountRepository.findByUsername("TST-locked")).isPresent();
        }

        @Test
        void duplicateUsername_isRejectedByDatabase() {
            UserAccount dup = new UserAccount();
            dup.setUsername("TST-admin");
            dup.setPasswordHash("hash-test");
            dup.setRole("ADMIN");

            assertThatThrownBy(() -> userAccountRepository.saveAndFlush(dup))
                    .isInstanceOf(DataIntegrityViolationException.class);
        }
    }

    // =================================================================
    // FEE
    // =================================================================

    @Nested
    @DisplayName("FeeRepository")
    class FeeTests {

        UserAccount user1;
        UserAccount user2;
        long baseMandatory;
        long baseVoluntary;

        @BeforeEach
        void seed() {
            baseMandatory = feeRepository.countByFeeCategory("MANDATORY");
            baseVoluntary = feeRepository.countByFeeCategory("VOLUNTARY");

            user1 = admin("TST-fee-admin1");
            user2 = admin("TST-fee-admin2");

            fee("TST-Phi dich vu",  "MANDATORY", "PER_M2", "ACTIVE",
                    LocalDate.of(2024, 1, 1),  null, user1);
            fee("TST-Quy tu thien", "VOLUNTARY", "FIXED",  "ACTIVE",
                    LocalDate.of(2024, 6, 10), LocalDate.of(2024, 6, 30), user1);
            fee("TST-Quy cu",       "VOLUNTARY", "FIXED",  "CLOSED",
                    LocalDate.of(2023, 1, 1),  LocalDate.of(2023, 12, 31), user1);
            // Đã đóng nhưng không ghi ngày kết thúc -> chỉ điều kiện status mới loại được
            fee("TST-Quy dong som", "VOLUNTARY", "FIXED",  "CLOSED",
                    LocalDate.of(2024, 5, 1),  null, user2);
        }

        @Test
        void searchByName_partialAndCaseInsensitive() {
            assertThat(tstKeys(feeRepository.findByFeeNameContainingIgnoreCase("tst-quy"), Fee::getFeeName))
                    .containsExactlyInAnyOrder("TST-Quy tu thien", "TST-Quy cu", "TST-Quy dong som");
            assertThat(tstKeys(feeRepository.findByFeeNameContainingIgnoreCase("QUY TU"), Fee::getFeeName))
                    .containsExactly("TST-Quy tu thien");
        }

        @Test
        void existsByFeeName_ignoresCase() {
            assertThat(feeRepository.existsByFeeNameIgnoreCase("tst-phi dich vu")).isTrue();
            assertThat(feeRepository.existsByFeeNameIgnoreCase("TST-PHI DICH VU")).isTrue();
            assertThat(feeRepository.existsByFeeNameIgnoreCase("khong ton tai")).isFalse();
        }

        @Test
        void findByStatus() {
            assertThat(tstKeys(feeRepository.findByStatus("ACTIVE"), Fee::getFeeName))
                    .containsExactlyInAnyOrder("TST-Phi dich vu", "TST-Quy tu thien");
            assertThat(tstKeys(feeRepository.findByStatus("CLOSED"), Fee::getFeeName))
                    .containsExactlyInAnyOrder("TST-Quy cu", "TST-Quy dong som");
        }

        @Test
        void findByCategory_andByCategoryAndStatus() {
            assertThat(tstKeys(feeRepository.findByFeeCategory("MANDATORY"), Fee::getFeeName))
                    .containsExactly("TST-Phi dich vu");
            assertThat(tstKeys(feeRepository.findByFeeCategoryAndStatus("VOLUNTARY", "ACTIVE"), Fee::getFeeName))
                    .containsExactly("TST-Quy tu thien");
            assertThat(tstKeys(feeRepository.findByFeeCategoryAndStatus("MANDATORY", "CLOSED"), Fee::getFeeName))
                    .isEmpty();
        }

        @Test
        void countByFeeCategory_deltaMatchesSeed() {
            assertThat(feeRepository.countByFeeCategory("MANDATORY")).isEqualTo(baseMandatory + 1);
            assertThat(feeRepository.countByFeeCategory("VOLUNTARY")).isEqualTo(baseVoluntary + 3);
        }

        @Test
        void activeBetween_june_includesFeeThatOnlyOverlapsThePeriod() {
            // Quỹ từ thiện chỉ thu 10/6-30/6 nhưng vẫn giao với tháng 6 -> có.
            // Quỹ đóng sớm CLOSED dù endDate null -> không có.
            assertThat(tstKeys(feeRepository.findActiveBetween(JUNE, LocalDate.of(2024, 6, 30)), Fee::getFeeName))
                    .containsExactlyInAnyOrder("TST-Phi dich vu", "TST-Quy tu thien");
        }

        @Test
        void activeBetween_july_excludesFeeEndedInJune() {
            assertThat(tstKeys(feeRepository.findActiveBetween(JULY, LocalDate.of(2024, 7, 31)), Fee::getFeeName))
                    .containsExactly("TST-Phi dich vu");
        }

        @Test
        void activeBetween_boundaryDayIsInclusive() {
            LocalDate lastDay = LocalDate.of(2024, 6, 30);
            assertThat(tstKeys(feeRepository.findActiveBetween(lastDay, lastDay), Fee::getFeeName))
                    .containsExactlyInAnyOrder("TST-Phi dich vu", "TST-Quy tu thien");
            assertThat(tstKeys(feeRepository.findActiveBetween(JULY, JULY), Fee::getFeeName))
                    .containsExactly("TST-Phi dich vu");
        }

        @Test
        void findByCreator() {
            assertThat(feeRepository.findByCreatedBy_UserId(user1.getUserId()))
                    .extracting(Fee::getFeeName)
                    .containsExactlyInAnyOrder("TST-Phi dich vu", "TST-Quy tu thien", "TST-Quy cu");
            assertThat(feeRepository.findByCreatedBy_UserId(user2.getUserId()))
                    .extracting(Fee::getFeeName)
                    .containsExactly("TST-Quy dong som");
        }
    }

    // =================================================================
    // FEE_RATE
    // =================================================================

    @Nested
    @DisplayName("FeeRateRepository")
    class FeeRateTests {

        Fee parking;
        Fee service;
        Fee closedFee;

        @BeforeEach
        void seed() {
            UserAccount admin = admin("TST-rate-admin");
            parking = fee("TST-fee-xe", "PER_VEHICLE", admin);
            service = fee("TST-fee-dv", "PER_M2", admin);
            closedFee = fee("TST-fee-cu", "MANDATORY", "FIXED", "CLOSED",
                    LocalDate.of(2023, 1, 1), null, admin);

            rate(parking, "MOTORBIKE", 70_000,    LocalDate.of(2024, 1, 1), LocalDate.of(2024, 12, 31));
            rate(parking, "MOTORBIKE", 80_000,    LocalDate.of(2025, 1, 1), null);
            rate(parking, "CAR",       1_200_000, LocalDate.of(2024, 1, 1), null);
            rate(service, "ALL",       7_000,     LocalDate.of(2024, 1, 1), null);
            rate(closedFee, "ALL",     5_000,     LocalDate.of(2023, 1, 1), null);
        }

        @Test
        void findByFee_returnsAllRatesOfThatFee() {
            assertThat(feeRateRepository.findByFee_FeeId(parking.getFeeId()))
                    .extracting(FeeRate::getAmount)
                    .containsExactlyInAnyOrder(70_000L, 80_000L, 1_200_000L);
        }

        @Test
        void effectiveRates_pickRateValidOnDate() {
            assertThat(feeRateRepository.findEffectiveRates(parking.getFeeId(), "MOTORBIKE", LocalDate.of(2024, 6, 15)))
                    .extracting(FeeRate::getAmount).containsExactly(70_000L);
            assertThat(feeRateRepository.findEffectiveRates(parking.getFeeId(), "MOTORBIKE", LocalDate.of(2025, 3, 1)))
                    .extracting(FeeRate::getAmount).containsExactly(80_000L);
        }

        @Test
        void effectiveRates_boundaryDaysAreInclusive() {
            assertThat(feeRateRepository.findEffectiveRates(parking.getFeeId(), "MOTORBIKE", LocalDate.of(2024, 12, 31)))
                    .extracting(FeeRate::getAmount).containsExactly(70_000L);
            assertThat(feeRateRepository.findEffectiveRates(parking.getFeeId(), "MOTORBIKE", LocalDate.of(2025, 1, 1)))
                    .extracting(FeeRate::getAmount).containsExactly(80_000L);
        }

        @Test
        void effectiveRates_beforeAnyRate_isEmpty() {
            assertThat(feeRateRepository.findEffectiveRates(parking.getFeeId(), "MOTORBIKE", LocalDate.of(2023, 12, 31)))
                    .isEmpty();
        }

        @Test
        void effectiveRates_doNotMixTargets() {
            assertThat(feeRateRepository.findEffectiveRates(parking.getFeeId(), "CAR", LocalDate.of(2024, 6, 15)))
                    .extracting(FeeRate::getAmount).containsExactly(1_200_000L);
        }

        @Test
        void effectiveRates_closedFeeIsExcluded() {
            assertThat(feeRateRepository.findEffectiveRates(closedFee.getFeeId(), "ALL", LocalDate.of(2024, 6, 15)))
                    .isEmpty();
            // Lịch sử vẫn xem lại được
            assertThat(feeRateRepository.findByFee_FeeId(closedFee.getFeeId())).hasSize(1);
        }

        @Test
        void effectiveRates_overlappingRows_newestFirst() {
            // Dữ liệu chồng lấn: thêm giá mới mà quên đóng giá cũ
            rate(service, "ALL", 9_000, LocalDate.of(2024, 6, 1), null);

            assertThat(feeRateRepository.findEffectiveRates(service.getFeeId(), "ALL", LocalDate.of(2024, 7, 1)))
                    .extracting(FeeRate::getAmount)
                    .containsExactly(9_000L, 7_000L);
        }

        @Test
        void duplicateFeeAppliesToEffectiveFrom_isRejectedByDatabase() {
            FeeRate dup = new FeeRate();
            dup.setFee(parking);
            dup.setAppliesTo("MOTORBIKE");
            dup.setAmount(99_999L);
            dup.setEffectiveFrom(LocalDate.of(2025, 1, 1));

            assertThatThrownBy(() -> feeRateRepository.saveAndFlush(dup))
                    .isInstanceOf(DataIntegrityViolationException.class);
        }
    }

    // =================================================================
    // CHARGE
    // =================================================================

    @Nested
    @DisplayName("ChargeRepository")
    class ChargeTests {

        Household h1;
        Household h2;
        Fee serviceFee;
        Fee parkingFee;
        long baseJuneSum;

        /** Nhãn dạng "H1/service/2024-06-01" cho dễ đọc khi assert. */
        List<String> labels(List<Charge> list) {
            return list.stream()
                    .filter(c -> c.getHousehold().getHouseholdCode().startsWith("TST-"))
                    .map(c -> c.getHousehold().getHouseholdCode().substring(4) + "/"
                            + c.getFee().getFeeName().substring(4) + "/" + c.getPeriod())
                    .toList();
        }

        @BeforeEach
        void seed() {
            baseJuneSum = chargeRepository.sumAmountDueByPeriod(JUNE);

            UserAccount admin = admin("TST-charge-admin");
            h1 = household("TST-H1", "TST-A1");
            h2 = household("TST-H2", "TST-A2");
            serviceFee = fee("TST-service", "PER_M2", admin);
            parkingFee = fee("TST-parking", "PER_VEHICLE", admin);

            LocalDate due = LocalDate.of(2024, 6, 15);
            Charge c1 = charge(h1, serviceFee, JUNE, 420_000, due);
            Charge c2 = charge(h2, serviceFee, JUNE, 300_000, due);
            charge(h1, parkingFee, JUNE, 70_000, due);       // c3: chưa nộp
            charge(h1, serviceFee, JULY, 420_000, null);     // c4: không có hạn nộp

            payment(c1, 200_000, null, null, "CASH", null);
            payment(c1, 220_000, null, null, "CASH", null);  // c1 nộp đủ qua 2 lần
            payment(c2, 100_000, null, null, "CASH", null);  // c2 mới nộp một phần
        }

        @Test
        void findByHousehold_newestPeriodFirst() {
            assertThat(chargeRepository.findByHousehold_HouseholdIdOrderByPeriodDesc(h1.getHouseholdId()))
                    .extracting(Charge::getPeriod)
                    .containsExactly(JULY, JUNE, JUNE);
        }

        @Test
        void findByPeriod() {
            assertThat(labels(chargeRepository.findByPeriod(JUNE)))
                    .containsExactlyInAnyOrder("H1/service/2024-06-01", "H2/service/2024-06-01", "H1/parking/2024-06-01");
        }

        @Test
        void existsAndFindByHouseholdFeePeriod() {
            assertThat(chargeRepository.existsByHousehold_HouseholdIdAndFee_FeeIdAndPeriod(
                    h1.getHouseholdId(), serviceFee.getFeeId(), JUNE)).isTrue();
            assertThat(chargeRepository.existsByHousehold_HouseholdIdAndFee_FeeIdAndPeriod(
                    h2.getHouseholdId(), parkingFee.getFeeId(), JUNE)).isFalse();

            assertThat(chargeRepository.findByHousehold_HouseholdIdAndFee_FeeIdAndPeriod(
                    h2.getHouseholdId(), serviceFee.getFeeId(), JUNE))
                    .hasValueSatisfying(c -> assertThat(c.getAmountDue()).isEqualTo(300_000L));
        }

        @Test
        void findByFee() {
            assertThat(chargeRepository.findByFee_FeeId(serviceFee.getFeeId())).hasSize(3);
            assertThat(chargeRepository.findByFee_FeeId(parkingFee.getFeeId())).hasSize(1);
        }

        @Test
        void sumAmountDueByPeriod_deltaAndEmptyPeriod() {
            assertThat(chargeRepository.sumAmountDueByPeriod(JUNE)).isEqualTo(baseJuneSum + 790_000L);
            // Kỳ chưa có charge nào -> 0 chứ không phải null (nhờ COALESCE)
            assertThat(chargeRepository.sumAmountDueByPeriod(LocalDate.of(2099, 1, 1))).isZero();
        }

        @Test
        void findUnpaidByPeriod_excludesFullyPaidInInstallments() {
            assertThat(labels(chargeRepository.findUnpaidByPeriod(JUNE)))
                    .containsExactlyInAnyOrder("H2/service/2024-06-01", "H1/parking/2024-06-01");
            // Charge chưa có payment nào vẫn là chưa đóng
            assertThat(labels(chargeRepository.findUnpaidByPeriod(JULY)))
                    .containsExactly("H1/service/2024-07-01");
        }

        @Test
        void findOverdueUnpaid() {
            assertThat(labels(chargeRepository.findOverdueUnpaid(LocalDate.of(2024, 6, 16))))
                    .containsExactlyInAnyOrder("H2/service/2024-06-01", "H1/parking/2024-06-01");
            // Đúng ngày hạn nộp chưa tính là quá hạn
            assertThat(labels(chargeRepository.findOverdueUnpaid(LocalDate.of(2024, 6, 15)))).isEmpty();
        }

        @Test
        void duplicateHouseholdFeePeriod_isRejectedByDatabase() {
            Charge dup = new Charge();
            dup.setHousehold(h1);
            dup.setFee(serviceFee);
            dup.setPeriod(JUNE);
            dup.setAmountDue(1L);

            assertThatThrownBy(() -> chargeRepository.saveAndFlush(dup))
                    .isInstanceOf(DataIntegrityViolationException.class);
        }
    }

    // =================================================================
    // PAYMENT (+ trigger chống nộp vượt trong 05_trigger.sql)
    // =================================================================

    @Nested
    @DisplayName("PaymentRepository")
    class PaymentTests {

        final LocalDateTime juneStart = JUNE.atStartOfDay();
        final LocalDateTime julyStart = JULY.atStartOfDay();

        Household h1;
        Fee serviceFee;
        Fee parkingFee;
        Charge c1;
        Charge cNoPay;
        BankTransaction usedTx;
        BankTransaction freeTx;
        long baseJuneSum;

        @BeforeEach
        void seed() {
            baseJuneSum = paymentRepository.sumPaidBetween(juneStart, julyStart);

            UserAccount admin = admin("TST-pay-admin");
            h1 = household("TST-H1", "TST-A1");
            Household h2 = household("TST-H2", "TST-A2");
            serviceFee = fee("TST-service", "PER_M2", admin);
            parkingFee = fee("TST-parking", "PER_VEHICLE", admin);

            c1 = charge(h1, serviceFee, JUNE, 420_000, null);
            Charge c2 = charge(h2, serviceFee, JUNE, 300_000, null);
            Charge c3 = charge(h1, serviceFee, JULY, 420_000, null);
            cNoPay = charge(h2, parkingFee, JUNE, 70_000, null);

            LocalDateTime txTime = LocalDateTime.of(2024, 6, 30, 23, 0);
            usedTx = bankTx("TST-TX-USED", "MATCHED", txTime, txTime);
            freeTx = bankTx("TST-TX-FREE", "UNPROCESSED", txTime, txTime);

            payment(c1, 200_000, LocalDateTime.of(2024, 6, 5, 10, 0),       "TST-R1", "CASH", null);
            payment(c1, 220_000, LocalDateTime.of(2024, 6, 20, 9, 0),       "TST-R2", "CASH", null);
            // Giây cuối của tháng 6 -> thuộc tháng 6
            payment(c2, 100_000, LocalDateTime.of(2024, 6, 30, 23, 59, 59), "TST-R3", "BANK_TRANSFER", usedTx);
            // Đúng 00:00 ngày 1/7 -> thuộc tháng 7
            payment(c3, 420_000, julyStart,                                  "TST-R4", "CASH", null);
        }

        @Test
        void findByCharge_newestFirst() {
            assertThat(paymentRepository.findByCharge_ChargeIdOrderByPaidAtDesc(c1.getChargeId()))
                    .extracting(Payment::getAmount)
                    .containsExactly(220_000L, 200_000L);
        }

        @Test
        void findByHousehold_coversAllChargesOfHousehold() {
            assertThat(paymentRepository.findByCharge_Household_HouseholdIdOrderByPaidAtDesc(h1.getHouseholdId()))
                    .extracting(Payment::getReceiptNo)
                    .containsExactly("TST-R4", "TST-R2", "TST-R1");
        }

        @Test
        void findAndExistsByReceiptNo() {
            assertThat(paymentRepository.findByReceiptNo("TST-R3"))
                    .hasValueSatisfying(p -> assertThat(p.getAmount()).isEqualTo(100_000L));
            assertThat(paymentRepository.findByReceiptNo("KHONG_TON_TAI")).isEmpty();

            assertThat(paymentRepository.existsByReceiptNo("TST-R1")).isTrue();
            assertThat(paymentRepository.existsByReceiptNo("ZZZ-999")).isFalse();
        }

        @Test
        void existsByBankTransaction() {
            assertThat(paymentRepository.existsByBankTransaction_BankTransactionId(usedTx.getBankTransactionId())).isTrue();
            assertThat(paymentRepository.existsByBankTransaction_BankTransactionId(freeTx.getBankTransactionId())).isFalse();
        }

        @Test
        void paymentsInJune_halfOpenInterval() {
            List<Payment> june = paymentRepository
                    .findByPaidAtGreaterThanEqualAndPaidAtLessThanOrderByPaidAtAsc(juneStart, julyStart);

            assertThat(tstKeys(june, Payment::getReceiptNo)).containsExactly("TST-R1", "TST-R2", "TST-R3");
        }

        @Test
        void sumPaidByCharge() {
            assertThat(paymentRepository.sumPaidByCharge(c1.getChargeId())).isEqualTo(420_000L);
            assertThat(paymentRepository.sumPaidByCharge(cNoPay.getChargeId())).isZero();
        }

        @Test
        void sumPaidBetween_june_deltaMatchesSeed() {
            assertThat(paymentRepository.sumPaidBetween(juneStart, julyStart)).isEqualTo(baseJuneSum + 520_000L);
        }

        @Test
        void sumPaidByFee_andByFeeAndPeriod() {
            assertThat(paymentRepository.sumPaidByFee(serviceFee.getFeeId())).isEqualTo(940_000L);
            assertThat(paymentRepository.sumPaidByFee(parkingFee.getFeeId())).isZero();

            assertThat(paymentRepository.sumPaidByFeeAndPeriod(serviceFee.getFeeId(), JUNE)).isEqualTo(520_000L);
            assertThat(paymentRepository.sumPaidByFeeAndPeriod(serviceFee.getFeeId(), JULY)).isEqualTo(420_000L);
        }

        @Test
        void overpay_isRejectedByTrigger() {
            // c1 đã nộp đủ 420.000, nộp thêm 1 đồng -> trg_payment_check_overpay chặn
            Payment extra = new Payment();
            extra.setCharge(c1);
            extra.setAmount(1L);
            extra.setMethod("CASH");

            assertThatThrownBy(() -> paymentRepository.saveAndFlush(extra))
                    .isInstanceOf(DataAccessException.class);
        }

        @Test
        void sameBankTransactionCannotBeUsedTwice() {
            Payment dup = new Payment();
            dup.setCharge(cNoPay);
            dup.setAmount(70_000L); // không vượt nợ, để chỉ ràng buộc UNIQUE gây lỗi
            dup.setMethod("BANK_TRANSFER");
            dup.setBankTransaction(usedTx);

            assertThatThrownBy(() -> paymentRepository.saveAndFlush(dup))
                    .isInstanceOf(DataIntegrityViolationException.class);
        }

        @Test
        void duplicateReceiptNo_isRejectedByDatabase() {
            Payment dup = new Payment();
            dup.setCharge(cNoPay);
            dup.setAmount(70_000L);
            dup.setMethod("CASH");
            dup.setReceiptNo("TST-R1");

            assertThatThrownBy(() -> paymentRepository.saveAndFlush(dup))
                    .isInstanceOf(DataIntegrityViolationException.class);
        }
    }

    // =================================================================
    // VEHICLE
    // =================================================================

    @Nested
    @DisplayName("VehicleRepository")
    class VehicleTests {

        Household h1;
        Household h2;

        @BeforeEach
        void seed() {
            h1 = household("TST-H1", "TST-A1");
            h2 = household("TST-H2", "TST-A2");

            vehicle(h1, "TST-29A-001", "MOTORBIKE", "ACTIVE");
            vehicle(h1, "TST-29A-002", "MOTORBIKE", "ACTIVE");
            vehicle(h1, "TST-30G-003", "CAR",       "ACTIVE");
            vehicle(h1, "TST-29A-004", "MOTORBIKE", "CANCELLED"); // đã hủy, không tính phí
            vehicle(h2, "TST-29A-005", "MOTORBIKE", "ACTIVE");
        }

        @Test
        void findAndExistsByPlateNumber() {
            assertThat(vehicleRepository.findByPlateNumber("TST-30G-003"))
                    .hasValueSatisfying(v -> assertThat(v.getVehicleType()).isEqualTo("CAR"));
            assertThat(vehicleRepository.findByPlateNumber("KHONG_TON_TAI")).isEmpty();

            assertThat(vehicleRepository.existsByPlateNumber("TST-29A-001")).isTrue();
            assertThat(vehicleRepository.existsByPlateNumber("ZZZ-999")).isFalse();
        }

        @Test
        void findByHouseholdAndStatus() {
            assertThat(vehicleRepository.findByHousehold_HouseholdIdAndVehicleStatus(h1.getHouseholdId(), "ACTIVE"))
                    .extracting(Vehicle::getPlateNumber)
                    .containsExactlyInAnyOrder("TST-29A-001", "TST-29A-002", "TST-30G-003");
            assertThat(vehicleRepository.findByHousehold_HouseholdIdAndVehicleStatus(h1.getHouseholdId(), "CANCELLED"))
                    .extracting(Vehicle::getPlateNumber)
                    .containsExactly("TST-29A-004");
        }

        @Test
        void countActiveVehiclesByType_forParkingFee() {
            assertThat(vehicleRepository.countByHousehold_HouseholdIdAndVehicleTypeAndVehicleStatus(
                    h1.getHouseholdId(), "MOTORBIKE", "ACTIVE")).isEqualTo(2);
            assertThat(vehicleRepository.countByHousehold_HouseholdIdAndVehicleTypeAndVehicleStatus(
                    h1.getHouseholdId(), "CAR", "ACTIVE")).isEqualTo(1);
            assertThat(vehicleRepository.countByHousehold_HouseholdIdAndVehicleTypeAndVehicleStatus(
                    h2.getHouseholdId(), "CAR", "ACTIVE")).isZero();
        }

        @Test
        void duplicatePlateNumber_isRejectedByDatabase() {
            Vehicle dup = new Vehicle();
            dup.setHousehold(h2);
            dup.setPlateNumber("TST-29A-001");
            dup.setVehicleType("MOTORBIKE");

            assertThatThrownBy(() -> vehicleRepository.saveAndFlush(dup))
                    .isInstanceOf(DataIntegrityViolationException.class);
        }
    }

    // =================================================================
    // PAYMENT_REQUEST
    // =================================================================

    @Nested
    @DisplayName("PaymentRequestRepository")
    class PaymentRequestTests {

        Charge c1;
        Charge c2;

        @BeforeEach
        void seed() {
            UserAccount admin = admin("TST-pr-admin");
            Household h1 = household("TST-H1", "TST-A1");
            Fee fee = fee("TST-service", "PER_M2", admin);
            c1 = charge(h1, fee, JUNE, 420_000, null);
            c2 = charge(h1, fee, JULY, 420_000, null);

            paymentRequest(c1, "TST-PR1", "EXPIRED",
                    LocalDateTime.of(2024, 6, 1, 8, 0), LocalDateTime.of(2024, 6, 1, 8, 15));
            paymentRequest(c1, "TST-PR2", "PENDING",
                    LocalDateTime.of(2024, 6, 2, 9, 0), LocalDateTime.of(2024, 6, 2, 9, 15));
            paymentRequest(c2, "TST-PR3", "PAID",
                    LocalDateTime.of(2024, 7, 1, 8, 0), LocalDateTime.of(2024, 7, 1, 8, 15));
            paymentRequest(c2, "TST-PR4", "PENDING",
                    LocalDateTime.of(2024, 7, 2, 8, 0), LocalDateTime.of(2099, 1, 1, 0, 0));
        }

        @Test
        void findAndExistsByPaymentCode() {
            assertThat(paymentRequestRepository.findByPaymentCode("TST-PR2"))
                    .hasValueSatisfying(r -> assertThat(r.getRequestStatus()).isEqualTo("PENDING"));
            assertThat(paymentRequestRepository.findByPaymentCode("KHONG_TON_TAI")).isEmpty();

            assertThat(paymentRequestRepository.existsByPaymentCode("TST-PR1")).isTrue();
            assertThat(paymentRequestRepository.existsByPaymentCode("ZZZ-999")).isFalse();
        }

        @Test
        void historyOfCharge_newestFirst() {
            assertThat(paymentRequestRepository.findByCharge_ChargeIdOrderByCreatedAtDesc(c1.getChargeId()))
                    .extracting(PaymentRequest::getPaymentCode)
                    .containsExactly("TST-PR2", "TST-PR1");
        }

        @Test
        void latestRequestOfChargeByStatus() {
            assertThat(paymentRequestRepository
                    .findFirstByCharge_ChargeIdAndRequestStatusOrderByCreatedAtDesc(c1.getChargeId(), "PENDING"))
                    .hasValueSatisfying(r -> assertThat(r.getPaymentCode()).isEqualTo("TST-PR2"));
            assertThat(paymentRequestRepository
                    .findFirstByCharge_ChargeIdAndRequestStatusOrderByCreatedAtDesc(c1.getChargeId(), "PAID"))
                    .isEmpty();
        }

        @Test
        void expiredPendingRequests() {
            // 9h30 ngày 2/6: chỉ PR2 là PENDING đã quá hạn
            assertThat(tstKeys(paymentRequestRepository.findByRequestStatusAndExpiresAtBefore(
                    "PENDING", LocalDateTime.of(2024, 6, 2, 9, 30)), PaymentRequest::getPaymentCode))
                    .containsExactly("TST-PR2");
            // Đúng thời điểm hết hạn chưa tính là quá hạn ("Before" là so sánh ngặt)
            assertThat(tstKeys(paymentRequestRepository.findByRequestStatusAndExpiresAtBefore(
                    "PENDING", LocalDateTime.of(2024, 6, 2, 9, 15)), PaymentRequest::getPaymentCode))
                    .isEmpty();
        }

        @Test
        void duplicatePaymentCode_isRejectedByDatabase() {
            PaymentRequest dup = new PaymentRequest();
            dup.setCharge(c2);
            dup.setPaymentCode("TST-PR1");
            dup.setAmount(1L);

            assertThatThrownBy(() -> paymentRequestRepository.saveAndFlush(dup))
                    .isInstanceOf(DataIntegrityViolationException.class);
        }
    }

    // =================================================================
    // BANK_TRANSACTION
    // =================================================================

    @Nested
    @DisplayName("BankTransactionRepository")
    class BankTransactionTests {

        long baseUnprocessed;
        long baseUnmatched;

        @BeforeEach
        void seed() {
            baseUnprocessed = bankTransactionRepository.countByMatchStatus("UNPROCESSED");
            baseUnmatched = bankTransactionRepository.countByMatchStatus("UNMATCHED");

            // TX1 được lưu trước nhưng đến sau TX2 -> kiểm tra thứ tự theo receivedAt
            bankTx("TST-TX1", "UNPROCESSED",
                    LocalDateTime.of(2024, 6, 1, 9, 59),  LocalDateTime.of(2024, 6, 1, 10, 0));
            bankTx("TST-TX2", "UNPROCESSED",
                    LocalDateTime.of(2024, 6, 1, 8, 59),  LocalDateTime.of(2024, 6, 1, 9, 0));
            bankTx("TST-TX3", "MATCHED",
                    LocalDateTime.of(2024, 6, 15, 12, 0), LocalDateTime.of(2024, 6, 15, 12, 0));
            bankTx("TST-TX4", "UNMATCHED",
                    LocalDateTime.of(2024, 7, 1, 0, 0),   LocalDateTime.of(2024, 7, 1, 0, 1));
        }

        @Test
        void findAndExistsByProviderTxId() {
            assertThat(bankTransactionRepository.findByProviderTxId("TST-TX3"))
                    .hasValueSatisfying(t -> assertThat(t.getMatchStatus()).isEqualTo("MATCHED"));
            assertThat(bankTransactionRepository.findByProviderTxId("KHONG_TON_TAI")).isEmpty();

            assertThat(bankTransactionRepository.existsByProviderTxId("TST-TX1")).isTrue();
            assertThat(bankTransactionRepository.existsByProviderTxId("ZZZ-999")).isFalse();
        }

        @Test
        void reconciliationQueue_oldestReceivedFirst() {
            assertThat(tstKeys(bankTransactionRepository.findByMatchStatusOrderByReceivedAtAsc("UNPROCESSED"),
                    BankTransaction::getProviderTxId))
                    .containsExactly("TST-TX2", "TST-TX1");
        }

        @Test
        void countByMatchStatus_deltaMatchesSeed() {
            assertThat(bankTransactionRepository.countByMatchStatus("UNPROCESSED")).isEqualTo(baseUnprocessed + 2);
            assertThat(bankTransactionRepository.countByMatchStatus("UNMATCHED")).isEqualTo(baseUnmatched + 1);
        }

        @Test
        void transactionsInJune_halfOpenInterval() {
            List<BankTransaction> june = bankTransactionRepository
                    .findByTransactionDateGreaterThanEqualAndTransactionDateLessThanOrderByTransactionDateAsc(
                            JUNE.atStartOfDay(), JULY.atStartOfDay());

            assertThat(tstKeys(june, BankTransaction::getProviderTxId))
                    .containsExactly("TST-TX2", "TST-TX1", "TST-TX3");
        }

        @Test
        void duplicateProviderTxId_isRejectedByDatabase() {
            BankTransaction dup = new BankTransaction();
            dup.setProviderTxId("TST-TX1"); // webhook gửi lại cùng giao dịch
            dup.setAmount(420_000L);
            dup.setTransactionDate(LocalDateTime.of(2024, 6, 1, 9, 59));

            assertThatThrownBy(() -> bankTransactionRepository.saveAndFlush(dup))
                    .isInstanceOf(DataIntegrityViolationException.class);
        }
    }
}