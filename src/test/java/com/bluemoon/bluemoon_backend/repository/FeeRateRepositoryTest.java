package com.bluemoon.bluemoon_backend.repository;

import com.bluemoon.bluemoon_backend.entity.Fee;
import com.bluemoon.bluemoon_backend.entity.FeeRate;
import com.bluemoon.bluemoon_backend.entity.UserAccount;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.dao.DataIntegrityViolationException;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class FeeRateRepositoryTest {

    @Autowired private FeeRateRepository feeRateRepository;
    @Autowired private FeeRepository feeRepository;
    @Autowired private UserAccountRepository userAccountRepository;

    private Fee parking;   // phí gửi xe, ACTIVE, có 3 mức giá
    private Fee service;   // phí dịch vụ, ACTIVE, 1 mức giá
    private Fee closedFee; // khoản đã CLOSED, 1 mức giá

    private Fee newFee(String name, String calc, String status, UserAccount creator) {
        Fee f = new Fee();
        f.setFeeName(name);
        f.setFeeCategory("MANDATORY");
        f.setCalcMethod(calc);
        f.setStatus(status);
        f.setStartDate(LocalDate.of(2023, 1, 1));
        f.setCreatedBy(creator);
        return feeRepository.save(f);
    }

    private FeeRate newRate(Fee fee, String appliesTo, long amount, LocalDate from, LocalDate to) {
        FeeRate r = new FeeRate();
        r.setFee(fee);
        r.setAppliesTo(appliesTo);
        r.setAmount(amount);
        r.setEffectiveFrom(from);
        r.setEffectiveTo(to);
        return feeRateRepository.save(r);
    }

    @BeforeEach
    void seed() {
        UserAccount admin = new UserAccount();
        admin.setUsername("TST-rate-admin");
        admin.setPasswordHash("hash-test");
        admin.setRole("ADMIN");
        admin = userAccountRepository.save(admin);

        parking   = newFee("TST-fee-xe",  "PER_VEHICLE", "ACTIVE", admin);
        service   = newFee("TST-fee-dv",  "PER_M2",      "ACTIVE", admin);
        closedFee = newFee("TST-fee-cu",  "FIXED",       "CLOSED", admin);

        newRate(parking, "MOTORBIKE", 70000,   LocalDate.of(2024, 1, 1), LocalDate.of(2024, 12, 31));
        newRate(parking, "MOTORBIKE", 80000,   LocalDate.of(2025, 1, 1), null);
        newRate(parking, "CAR",       1200000, LocalDate.of(2024, 1, 1), null);
        newRate(service, "ALL",       7000,    LocalDate.of(2024, 1, 1), null);
        newRate(closedFee, "ALL",     5000,    LocalDate.of(2023, 1, 1), null);
    }

    @Test
    void findByFee_returnsAllRatesOfThatFeeOnly() {
        List<FeeRate> rates = feeRateRepository.findByFee_FeeId(parking.getFeeId());

        assertThat(rates).hasSize(3);
        assertThat(rates).allMatch(r -> r.getFee().getFeeId().equals(parking.getFeeId()));
    }

    @Test
    void history_forOneTarget_newestFirst() {
        List<FeeRate> history = feeRateRepository
                .findByAppliesToAndFee_FeeIdOrderByEffectiveFromDesc("MOTORBIKE", parking.getFeeId());

        assertThat(history)
                .extracting(FeeRate::getAmount)
                .containsExactly(80000L, 70000L); // mới nhất trước, không lẫn CAR
    }

    @Test
    void findEffectiveRates_picksRateValidOnThatDate() {
        List<FeeRate> in2024 = feeRateRepository.findEffectiveRates(
                parking.getFeeId(), "MOTORBIKE", LocalDate.of(2024, 6, 15));
        assertThat(in2024).extracting(FeeRate::getAmount).containsExactly(70000L);

        List<FeeRate> in2025 = feeRateRepository.findEffectiveRates(
                parking.getFeeId(), "MOTORBIKE", LocalDate.of(2025, 3, 1));
        assertThat(in2025).extracting(FeeRate::getAmount).containsExactly(80000L);
    }

    @Test
    void findEffectiveRates_boundaryDaysAreInclusive() {
        // 31/12/2024: ngày cuối của mức 70000 -> vẫn còn hiệu lực
        assertThat(feeRateRepository.findEffectiveRates(
                parking.getFeeId(), "MOTORBIKE", LocalDate.of(2024, 12, 31)))
                .extracting(FeeRate::getAmount).containsExactly(70000L);

        // 1/1/2025: ngày đầu của mức 80000 -> đã đổi giá
        assertThat(feeRateRepository.findEffectiveRates(
                parking.getFeeId(), "MOTORBIKE", LocalDate.of(2025, 1, 1)))
                .extracting(FeeRate::getAmount).containsExactly(80000L);
    }

    @Test
    void findEffectiveRates_beforeAnyRate_returnsEmpty() {
        assertThat(feeRateRepository.findEffectiveRates(
                parking.getFeeId(), "MOTORBIKE", LocalDate.of(2023, 12, 31))).isEmpty();
    }

    @Test
    void findEffectiveRates_doesNotMixTargets() {
        List<FeeRate> car = feeRateRepository.findEffectiveRates(
                parking.getFeeId(), "CAR", LocalDate.of(2024, 6, 15));

        assertThat(car).extracting(FeeRate::getAmount).containsExactly(1200000L);
    }

    @Test
    void findEffectiveRates_closedFeeIsExcluded() {
        // Rate của khoản CLOSED vẫn trong khoảng ngày, nhưng điều kiện fee.status = 'ACTIVE' loại nó
        assertThat(feeRateRepository.findEffectiveRates(
                closedFee.getFeeId(), "ALL", LocalDate.of(2024, 6, 15))).isEmpty();

        // Lịch sử (TODO 1) không lọc trạng thái nên vẫn xem lại được
        assertThat(feeRateRepository.findByFee_FeeId(closedFee.getFeeId())).hasSize(1);
    }

    @Test
    void existsByFeeAndAppliesToAndEffectiveFrom() {
        assertThat(feeRateRepository.existsByFee_FeeIdAndAppliesToAndEffectiveFrom(
                parking.getFeeId(), "MOTORBIKE", LocalDate.of(2025, 1, 1))).isTrue();

        // Khác ngày bắt đầu -> chưa tồn tại
        assertThat(feeRateRepository.existsByFee_FeeIdAndAppliesToAndEffectiveFrom(
                parking.getFeeId(), "MOTORBIKE", LocalDate.of(2025, 2, 1))).isFalse();

        // Khác đối tượng -> chưa tồn tại
        assertThat(feeRateRepository.existsByFee_FeeIdAndAppliesToAndEffectiveFrom(
                parking.getFeeId(), "CAR", LocalDate.of(2025, 1, 1))).isFalse();
    }

    @Test
    void findEffectiveRatesOfFee_returnsAllTargetsValidOnDate() {
        List<FeeRate> on2025 = feeRateRepository.findEffectiveRatesOfFee(
                parking.getFeeId(), LocalDate.of(2025, 3, 1));

        // Xe máy 80000 và ô tô 1200000, không gồm mức 70000 đã hết hạn
        assertThat(on2025)
                .extracting(FeeRate::getAmount)
                .containsExactlyInAnyOrder(80000L, 1200000L);
    }

    @Test
    void duplicateFeeAppliesToEffectiveFrom_isRejectedByDatabase() {
        FeeRate dup = new FeeRate();
        dup.setFee(parking);
        dup.setAppliesTo("MOTORBIKE");
        dup.setAmount(99999L);
        dup.setEffectiveFrom(LocalDate.of(2025, 1, 1)); // trùng bộ ba đã seed

        assertThatThrownBy(() -> feeRateRepository.saveAndFlush(dup))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}