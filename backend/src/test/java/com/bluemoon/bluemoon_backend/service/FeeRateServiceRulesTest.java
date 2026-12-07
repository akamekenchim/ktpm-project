package com.bluemoon.bluemoon_backend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.bluemoon.bluemoon_backend.dto.fee.AddFeeRateRequest;
import com.bluemoon.bluemoon_backend.dto.fee.FeeRateResponse;
import com.bluemoon.bluemoon_backend.dto.fee.UpdateFeeRateRequest;
import com.bluemoon.bluemoon_backend.entity.Fee;
import com.bluemoon.bluemoon_backend.entity.FeeRate;
import com.bluemoon.bluemoon_backend.exception.BusinessException;
import com.bluemoon.bluemoon_backend.exception.NotFoundException;
import com.bluemoon.bluemoon_backend.repository.ChargeRepository;
import com.bluemoon.bluemoon_backend.repository.FeeRateRepository;
import com.bluemoon.bluemoon_backend.repository.FeeRepository;

/** Quy tắc nghiệp vụ của FeeRateService (bổ sung cho FeeRateServiceTest có sẵn). */
@ExtendWith(MockitoExtension.class)
class FeeRateServiceRulesTest {

    @Mock FeeRateRepository feeRateRepo;
    @Mock FeeRepository feeRepo;
    @Mock ChargeRepository chargeRepo;
    @InjectMocks FeeRateService service;

    Fee fee(int id, String method, String status) {
        Fee f = new Fee();
        f.setFeeId(id);
        f.setCalcMethod(method);
        f.setStatus(status);
        return f;
    }

    FeeRate rate(Fee f, String appliesTo, long amount, LocalDate from) {
        FeeRate r = new FeeRate();
        r.setFee(f);
        r.setAppliesTo(appliesTo);
        r.setAmount(amount);
        r.setEffectiveFrom(from);
        return r;
    }

    @Test
    void firstRateForPerM2_isSavedWithoutEffectiveTo() {
        Fee f = fee(1, "PER_M2", "ACTIVE");
        when(feeRepo.findById(1)).thenReturn(Optional.of(f));
        when(feeRateRepo.findByFee_FeeIdAndAppliesToAndEffectiveToIsNullOrderByEffectiveFromDesc(1, "ALL"))
                .thenReturn(List.of());
        when(feeRateRepo.save(any(FeeRate.class))).thenAnswer(i -> i.getArgument(0));

        FeeRateResponse res = service.addRate(1, new AddFeeRateRequest("ALL", 7_000L, LocalDate.of(2024, 1, 1)));

        assertThat(res.amount()).isEqualTo(7_000L);
        assertThat(res.appliesTo()).isEqualTo("ALL");
        assertThat(res.effectiveTo()).isNull();
    }

    @Test
    void rateForManualFee_throwsBusiness() {
        when(feeRepo.findById(1)).thenReturn(Optional.of(fee(1, "MANUAL", "ACTIVE")));

        assertThatThrownBy(() -> service.addRate(1, new AddFeeRateRequest("ALL", 1L, LocalDate.of(2024, 1, 1))))
                .isInstanceOf(BusinessException.class);
        verify(feeRateRepo, never()).save(any());
    }

    @ParameterizedTest
    @CsvSource({
        "PER_M2,CAR", "PER_M2,MOTORBIKE", "FIXED,CAR", "FIXED,MOTORBIKE",
        "PER_VEHICLE,ALL", "PER_VEHICLE,TRUCK", "PER_M2,TRUCK"
    })
    void appliesToNotMatchingCalcMethod_throwsBusiness(String method, String appliesTo) {
        when(feeRepo.findById(1)).thenReturn(Optional.of(fee(1, method, "ACTIVE")));

        assertThatThrownBy(() -> service.addRate(1, new AddFeeRateRequest(appliesTo, 1L, LocalDate.of(2024, 1, 1))))
                .isInstanceOf(BusinessException.class);
        verify(feeRateRepo, never()).save(any());
    }

    @ParameterizedTest
    @CsvSource({"PER_M2,ALL", "FIXED,ALL", "PER_VEHICLE,MOTORBIKE", "PER_VEHICLE,CAR"})
    void appliesToMatchingCalcMethod_isAccepted(String method, String appliesTo) {
        when(feeRepo.findById(1)).thenReturn(Optional.of(fee(1, method, "ACTIVE")));
        when(feeRateRepo.findByFee_FeeIdAndAppliesToAndEffectiveToIsNullOrderByEffectiveFromDesc(1, appliesTo))
                .thenReturn(List.of());
        when(feeRateRepo.save(any(FeeRate.class))).thenAnswer(i -> i.getArgument(0));

        assertThat(service.addRate(1, new AddFeeRateRequest(appliesTo, 1L, LocalDate.of(2024, 1, 1))).appliesTo())
                .isEqualTo(appliesTo);
    }

    @Test
    void closedFee_throwsBusiness() {
        when(feeRepo.findById(1)).thenReturn(Optional.of(fee(1, "PER_M2", "CLOSED")));

        assertThatThrownBy(() -> service.addRate(1, new AddFeeRateRequest("ALL", 1L, LocalDate.of(2024, 1, 1))))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void missingFee_throwsNotFound() {
        when(feeRepo.findById(1)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.addRate(1, new AddFeeRateRequest("ALL", 1L, LocalDate.of(2024, 1, 1))))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void newRateStartingBeforeOpenRate_throwsBusinessAndLeavesOpenRateUntouched() {
        Fee f = fee(1, "PER_VEHICLE", "ACTIVE");
        FeeRate open = rate(f, "CAR", 1_200_000L, LocalDate.of(2025, 1, 1));
        when(feeRepo.findById(1)).thenReturn(Optional.of(f));
        when(feeRateRepo.findByFee_FeeIdAndAppliesToAndEffectiveToIsNullOrderByEffectiveFromDesc(1, "CAR"))
                .thenReturn(List.of(open));

        assertThatThrownBy(() -> service.addRate(1, new AddFeeRateRequest("CAR", 1L, LocalDate.of(2024, 6, 1))))
                .isInstanceOf(BusinessException.class);
        assertThat(open.getEffectiveTo()).isNull();
        verify(feeRateRepo, never()).save(any());
    }

    @Test
    void newRateStartingOnSameDayAsOpenRate_throwsBusiness() {
        Fee f = fee(1, "PER_VEHICLE", "ACTIVE");
        FeeRate open = rate(f, "CAR", 1_200_000L, LocalDate.of(2025, 1, 1));
        when(feeRepo.findById(1)).thenReturn(Optional.of(f));
        when(feeRateRepo.findByFee_FeeIdAndAppliesToAndEffectiveToIsNullOrderByEffectiveFromDesc(1, "CAR"))
                .thenReturn(List.of(open));

        assertThatThrownBy(() -> service.addRate(1, new AddFeeRateRequest("CAR", 1L, LocalDate.of(2025, 1, 1))))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void newRateOnlyClosesOpenRateOfSameAppliesTo() {
        Fee f = fee(1, "PER_VEHICLE", "ACTIVE");
        FeeRate openCar = rate(f, "CAR", 1_200_000L, LocalDate.of(2024, 1, 1));
        when(feeRepo.findById(1)).thenReturn(Optional.of(f));
        when(feeRateRepo.findByFee_FeeIdAndAppliesToAndEffectiveToIsNullOrderByEffectiveFromDesc(1, "CAR"))
                .thenReturn(List.of(openCar));
        when(feeRateRepo.save(any(FeeRate.class))).thenAnswer(i -> i.getArgument(0));

        service.addRate(1, new AddFeeRateRequest("CAR", 1_500_000L, LocalDate.of(2025, 3, 1)));

        assertThat(openCar.getEffectiveTo()).isEqualTo(LocalDate.of(2025, 2, 28));
        verify(feeRateRepo, never())
                .findByFee_FeeIdAndAppliesToAndEffectiveToIsNullOrderByEffectiveFromDesc(1, "MOTORBIKE");
    }

    @Test
    void getRates_unknownFee_throwsNotFound() {
        when(feeRepo.findById(1)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.getRates(1)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void getRates_returnsHistoryFromRepository() {
        Fee f = fee(1, "PER_M2", "ACTIVE");
        when(feeRepo.findById(1)).thenReturn(Optional.of(f));
        when(feeRateRepo.findByFee_FeeIdOrderByEffectiveFromDesc(1))
                .thenReturn(List.of(rate(f, "ALL", 8_000L, LocalDate.of(2025, 1, 1)),
                        rate(f, "ALL", 7_000L, LocalDate.of(2024, 1, 1))));

        assertThat(service.getRates(1)).extracting(FeeRateResponse::amount).containsExactly(8_000L, 7_000L);
    }

    @Test
    void getEffectiveAmount_withoutRate_throwsBusiness() {
        when(feeRateRepo.findEffectiveRates(1, "ALL", LocalDate.of(2024, 6, 1))).thenReturn(List.of());

        assertThatThrownBy(() -> service.getEffectiveAmount(1, "ALL", LocalDate.of(2024, 6, 1)))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void findEffectiveAmount_takesFirstRateOfRepository() {
        Fee f = fee(1, "PER_M2", "ACTIVE");
        when(feeRateRepo.findEffectiveRates(1, "ALL", LocalDate.of(2024, 6, 1)))
                .thenReturn(List.of(rate(f, "ALL", 7_000L, LocalDate.of(2024, 1, 1))));

        assertThat(service.findEffectiveAmount(1, "ALL", LocalDate.of(2024, 6, 1))).contains(7_000L);
    }

    // ---------------- updateRate ----------------
    @Nested
    class UpdateRate {
        static final LocalDate FOREVER = LocalDate.of(9999, 12, 31);
        final LocalDate jan = LocalDate.of(2024, 1, 1);
        final LocalDate jun = LocalDate.of(2024, 6, 1);
        final LocalDate sep = LocalDate.of(2024, 9, 1);
        final Fee f = fee(1, "PER_VEHICLE", "ACTIVE");
        final FeeRate previous = rate(f, "CAR", 100L, jan);
        final FeeRate open = rate(f, "CAR", 200L, jun);

        @BeforeEach
        void seed() {
            previous.setEffectiveTo(jun.minusDays(1));
            lenient().when(feeRepo.findById(1)).thenReturn(Optional.of(f));
            lenient().when(feeRateRepo.findById(7)).thenReturn(Optional.of(open));
            lenient().when(feeRateRepo.findById(6)).thenReturn(Optional.of(previous));
            // Mức của MOTORBIKE nằm giữa, không được coi là mức liền trước của CAR
            lenient().when(feeRateRepo.findByFee_FeeIdOrderByEffectiveFromDesc(1))
                    .thenReturn(List.of(open, rate(f, "MOTORBIKE", 1L, LocalDate.of(2024, 3, 1)), previous));
        }

        void assertConflict(int rateId, Long amount, LocalDate from) {
            assertThatThrownBy(() -> service.updateRate(1, rateId, new UpdateFeeRateRequest(amount, from)))
                    .isInstanceOf(BusinessException.class);
            assertThat(open.getAmount()).isEqualTo(200L);
            assertThat(open.getEffectiveFrom()).isEqualTo(jun);
            assertThat(previous.getAmount()).isEqualTo(100L);
            assertThat(previous.getEffectiveFrom()).isEqualTo(jan);
            assertThat(previous.getEffectiveTo()).isEqualTo(jun.minusDays(1));
        }

        @Test
        void amountOnly_keepsDates() {
            FeeRateResponse res = service.updateRate(1, 7, new UpdateFeeRateRequest(0L, null));
            assertThat(res.amount()).isZero();
            assertThat(res.effectiveFrom()).isEqualTo(jun);
            assertThat(previous.getEffectiveTo()).isEqualTo(jun.minusDays(1));
        }

        @Test
        void dateOnly_keepsAmount_andMovesEndOfPreviousRate() {
            FeeRateResponse res = service.updateRate(1, 7, new UpdateFeeRateRequest(null, sep));
            assertThat(res.amount()).isEqualTo(200L);
            assertThat(res.effectiveFrom()).isEqualTo(sep);
            assertThat(previous.getEffectiveTo()).isEqualTo(sep.minusDays(1));
            verify(chargeRepo).existsByFee_FeeIdAndPeriodBetween(1, jun, FOREVER);
        }

        @Test
        void firstRate_hasNoPreviousToAdjust() {
            when(feeRateRepo.findByFee_FeeIdOrderByEffectiveFromDesc(1)).thenReturn(List.of(open));
            assertThat(service.updateRate(1, 7, new UpdateFeeRateRequest(null, jan)).effectiveFrom()).isEqualTo(jan);
        }

        @Test
        void unknownFeeOrRate_orRateOfOtherFee_throwsNotFound() {
            lenient().when(feeRepo.findById(2)).thenReturn(Optional.of(fee(2, "FIXED", "ACTIVE")));
            UpdateFeeRateRequest req = new UpdateFeeRateRequest(1L, null);
            assertThatThrownBy(() -> service.updateRate(9, 7, req)).isInstanceOf(NotFoundException.class);
            assertThatThrownBy(() -> service.updateRate(1, 99, req)).isInstanceOf(NotFoundException.class);
            assertThatThrownBy(() -> service.updateRate(2, 7, req)).isInstanceOf(NotFoundException.class);
        }

        @Test
        void closedFee_throws() {
            f.setStatus("CLOSED");
            assertConflict(7, 1L, null);
        }

        @Test
        void rateAlreadyUsed_throws_rangeStartsAtEarlierDate() {
            LocalDate mar = LocalDate.of(2024, 3, 1);
            when(chargeRepo.existsByFee_FeeIdAndPeriodBetween(1, mar, FOREVER)).thenReturn(true);
            assertConflict(7, 1L, mar);
        }

        @Test
        void closedRate_usedRangeEndsAtEffectiveTo() {
            when(chargeRepo.existsByFee_FeeIdAndPeriodBetween(1, jan, jun.minusDays(1))).thenReturn(true);
            assertConflict(6, 1L, null);
        }

        @Test
        void closedRate_amountEditable_dateNot() {
            assertConflict(6, 1L, LocalDate.of(2024, 2, 1));
            // Gửi lại đúng ngày cũ không tính là đổi ngày
            assertThat(service.updateRate(1, 6, new UpdateFeeRateRequest(150L, jan)).amount()).isEqualTo(150L);
        }

        @Test
        void dateNotAfterPreviousRate_throws() {
            assertConflict(7, 1L, jan);
            assertConflict(7, 1L, jan.minusDays(1));
        }
    }
}
