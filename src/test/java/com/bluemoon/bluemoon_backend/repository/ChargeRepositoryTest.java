package com.bluemoon.bluemoon_backend.repository;

import com.bluemoon.bluemoon_backend.entity.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.dao.DataIntegrityViolationException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class ChargeRepositoryTest {

    @Autowired private ChargeRepository chargeRepository;
    @Autowired private PaymentRepository paymentRepository;
    @Autowired private FeeRepository feeRepository;
    @Autowired private HouseholdRepository householdRepository;
    @Autowired private ApartmentRepository apartmentRepository;
    @Autowired private UserAccountRepository userAccountRepository;

    private static final LocalDate JUNE = LocalDate.of(2024, 6, 1);
    private static final LocalDate JULY = LocalDate.of(2024, 7, 1);

    private Household h1;
    private Household h2;
    private Fee serviceFee;
    private Fee parkingFee;
    private long baseJuneSum;

    private Household newHousehold(String code, String aptCode) {
        Apartment a = new Apartment();
        a.setApartmentCode(aptCode);
        a.setApartmentFloor(1);
        a.setApartmentArea(new BigDecimal("60.00"));
        a.setApartmentType("RESIDENTIAL");
        a.setApartmentStatus("OCCUPIED");
        a = apartmentRepository.save(a);

        Household h = new Household();
        h.setHouseholdCode(code);
        h.setApartment(a);
        h.setHouseholdStatus("ACTIVE");
        h.setMoveInDate(LocalDate.of(2024, 1, 1));
        return householdRepository.save(h);
    }

    private Fee newFee(String name, String calc, UserAccount creator) {
        Fee f = new Fee();
        f.setFeeName(name);
        f.setFeeCategory("MANDATORY");
        f.setCalcMethod(calc);
        f.setStatus("ACTIVE");
        f.setStartDate(LocalDate.of(2024, 1, 1));
        f.setCreatedBy(creator);
        return feeRepository.save(f);
    }

    private Charge newCharge(Household h, Fee f, LocalDate period, long due, LocalDate dueDate) {
        Charge c = new Charge();
        c.setHousehold(h);
        c.setFee(f);
        c.setPeriod(period);
        c.setAmountDue(due);
        c.setDueDate(dueDate);
        return chargeRepository.save(c);
    }

    private void pay(Charge c, long amount) {
        Payment p = new Payment();
        p.setCharge(c);
        p.setAmount(amount);
        p.setMethod("CASH");
        paymentRepository.save(p);
    }

    /** Chỉ giữ lại các charge của hộ do test tạo ra (mã hộ bắt đầu bằng "TST-"). */
    private List<Charge> onlySeed(List<Charge> list) {
        return list.stream()
                .filter(c -> c.getHousehold().getHouseholdCode().startsWith("TST-"))
                .toList();
    }

    private List<String> labels(List<Charge> list) {
        // nhãn dạng "H1/service/2024-06-01" cho dễ đọc khi assert
        return onlySeed(list).stream()
                .map(c -> c.getHousehold().getHouseholdCode().substring(4) + "/"
                        + c.getFee().getFeeName().substring(4) + "/" + c.getPeriod())
                .toList();
    }

    @BeforeEach
    void seed() {
        baseJuneSum = chargeRepository.sumAmountDueByPeriod(JUNE);

        UserAccount admin = new UserAccount();
        admin.setUsername("TST-charge-admin");
        admin.setPasswordHash("hash-test");
        admin.setRole("ADMIN");
        admin = userAccountRepository.save(admin);

        h1 = newHousehold("TST-H1", "TST-A1");
        h2 = newHousehold("TST-H2", "TST-A2");
        serviceFee = newFee("TST-service", "PER_M2", admin);
        parkingFee = newFee("TST-parking", "PER_VEHICLE", admin);

        LocalDate due = LocalDate.of(2024, 6, 15);
        Charge c1 = newCharge(h1, serviceFee, JUNE, 420_000, due);
        Charge c2 = newCharge(h2, serviceFee, JUNE, 300_000, due);
        newCharge(h1, parkingFee, JUNE, 70_000, due);       // c3: chưa đóng
        newCharge(h1, serviceFee, JULY, 420_000, null);     // c4: không có hạn nộp

        pay(c1, 200_000);
        pay(c1, 220_000);   // c1 đóng đủ qua 2 lần
        pay(c2, 100_000);   // c2 mới đóng một phần
    }

    @Test
    void findByHousehold_newestPeriodFirst() {
        List<Charge> list = chargeRepository
                .findByHousehold_HouseholdIdOrderByPeriodDesc(h1.getHouseholdId());

        assertThat(list).extracting(Charge::getPeriod)
                .containsExactly(JULY, JUNE, JUNE);
    }

    @Test
    void findByPeriod_returnsAllHouseholdsOfThatPeriod() {
        assertThat(labels(chargeRepository.findByPeriod(JUNE)))
                .containsExactlyInAnyOrder(
                        "H1/service/2024-06-01", "H2/service/2024-06-01", "H1/parking/2024-06-01");
    }

    @Test
    void existsByHouseholdFeePeriod() {
        assertThat(chargeRepository.existsByHousehold_HouseholdIdAndFee_FeeIdAndPeriod(
                h1.getHouseholdId(), serviceFee.getFeeId(), JUNE)).isTrue();
        // H2 không có phí gửi xe
        assertThat(chargeRepository.existsByHousehold_HouseholdIdAndFee_FeeIdAndPeriod(
                h2.getHouseholdId(), parkingFee.getFeeId(), JUNE)).isFalse();
        // H1 không có phí dịch vụ tháng 8
        assertThat(chargeRepository.existsByHousehold_HouseholdIdAndFee_FeeIdAndPeriod(
                h1.getHouseholdId(), serviceFee.getFeeId(), LocalDate.of(2024, 8, 1))).isFalse();
    }

    @Test
    void findByHouseholdFeePeriod_returnsTheExactCharge() {
        var found = chargeRepository.findByHousehold_HouseholdIdAndFee_FeeIdAndPeriod(
                h2.getHouseholdId(), serviceFee.getFeeId(), JUNE);

        assertThat(found).isPresent();
        assertThat(found.get().getAmountDue()).isEqualTo(300_000L);

        assertThat(chargeRepository.findByHousehold_HouseholdIdAndFee_FeeIdAndPeriod(
                h2.getHouseholdId(), parkingFee.getFeeId(), JUNE)).isEmpty();
    }

    @Test
    void findByFee_returnsOnlyChargesOfThatFee() {
        assertThat(chargeRepository.findByFee_FeeId(serviceFee.getFeeId())).hasSize(3);
        assertThat(chargeRepository.findByFee_FeeId(parkingFee.getFeeId())).hasSize(1);
    }

    @Test
    void sumAmountDueByPeriod_deltaMatchesSeed() {
        // 420.000 + 300.000 + 70.000
        assertThat(chargeRepository.sumAmountDueByPeriod(JUNE)).isEqualTo(baseJuneSum + 790_000L);
    }

    @Test
    void sumAmountDueByPeriod_emptyPeriodReturnsZeroNotNull() {
        // Năm 2099 chắc chắn chưa có dữ liệu. Nếu thiếu COALESCE, test này sẽ ném exception
        assertThat(chargeRepository.sumAmountDueByPeriod(LocalDate.of(2099, 1, 1))).isZero();
    }

    @Test
    void findUnpaidByPeriod_june_excludesFullyPaidChargeEvenWhenPaidInTwoInstallments() {
        // c1 đã đóng đủ (200.000 + 220.000), c2 thiếu, c3 chưa đóng đồng nào
        assertThat(labels(chargeRepository.findUnpaidByPeriod(JUNE)))
                .containsExactlyInAnyOrder("H2/service/2024-06-01", "H1/parking/2024-06-01");
    }

    @Test
    void findUnpaidByPeriod_chargeWithNoPaymentAtAllIsUnpaid() {
        // c4 (tháng 7) chưa có payment nào, vẫn phải được tính là chưa đóng
        assertThat(labels(chargeRepository.findUnpaidByPeriod(JULY)))
                .containsExactly("H1/service/2024-07-01");
    }

    @Test
    void findOverdueUnpaid_dayAfterDueDate() {
        // Ngày 16/6: c2 và c3 quá hạn. c1 đã đóng đủ. c4 không có hạn nộp
        assertThat(labels(chargeRepository.findOverdueUnpaid(LocalDate.of(2024, 6, 16))))
                .containsExactlyInAnyOrder("H2/service/2024-06-01", "H1/parking/2024-06-01");
    }

    @Test
    void findOverdueUnpaid_dueDateItselfIsNotOverdue() {
        // Đúng ngày 15/6 vẫn còn được nộp, chưa tính là quá hạn
        assertThat(onlySeed(chargeRepository.findOverdueUnpaid(LocalDate.of(2024, 6, 15)))).isEmpty();
    }

    @Test
    void duplicateHouseholdFeePeriod_isRejectedByDatabase() {
        Charge dup = new Charge();
        dup.setHousehold(h1);
        dup.setFee(serviceFee);
        dup.setPeriod(JUNE);          // trùng bộ ba đã seed
        dup.setAmountDue(1L);

        assertThatThrownBy(() -> chargeRepository.saveAndFlush(dup))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}