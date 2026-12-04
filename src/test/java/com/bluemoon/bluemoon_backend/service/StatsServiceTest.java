package com.bluemoon.bluemoon_backend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.bluemoon.bluemoon_backend.dto.stats.CollectedResponse;
import com.bluemoon.bluemoon_backend.dto.stats.ContributionTableResponse;
import com.bluemoon.bluemoon_backend.dto.stats.FeeStatsResponse;
import com.bluemoon.bluemoon_backend.dto.stats.OverviewResponse;
import com.bluemoon.bluemoon_backend.dto.stats.PeriodStatsResponse;
import com.bluemoon.bluemoon_backend.entity.Charge;
import com.bluemoon.bluemoon_backend.entity.Fee;
import com.bluemoon.bluemoon_backend.entity.Household;
import com.bluemoon.bluemoon_backend.exception.NotFoundException;
import com.bluemoon.bluemoon_backend.repository.ChargeRepository;
import com.bluemoon.bluemoon_backend.repository.PaymentRepository;

/** Unit test StatsService: chỉ đọc, mọi nguồn số liệu là mock. */
@ExtendWith(MockitoExtension.class)
class StatsServiceTest {

    @Mock ApartmentService apartmentService;
    @Mock HouseholdService householdService;
    @Mock ResidentService residentService;
    @Mock FeeService feeService;
    @Mock ChargeRepository chargeRepo;
    @Mock PaymentRepository paymentRepo;
    @InjectMocks StatsService service;

    static final LocalDate JUNE = LocalDate.of(2024, 6, 1);

    Fee fee(int id, String name) {
        Fee f = new Fee();
        f.setFeeId(id);
        f.setFeeName(name);
        return f;
    }

    Household household(int id, String code) {
        Household h = new Household();
        h.setHouseholdId(id);
        h.setHouseholdCode(code);
        return h;
    }

    Charge charge(int id, Household h, Fee f, long due) {
        Charge c = new Charge();
        c.setChargeId(id);
        c.setHousehold(h);
        c.setFee(f);
        c.setPeriod(JUNE);
        c.setAmountDue(due);
        return c;
    }

    @Nested
    class Overview {
        @Test
        void collectsCountsFromApartmentHouseholdAndResidentServices() {
            when(apartmentService.countByStatus("VACANT")).thenReturn(5L);
            when(apartmentService.countByStatus("OCCUPIED")).thenReturn(20L);
            when(householdService.countByStatus("ACTIVE")).thenReturn(18L);
            when(householdService.countByStatus("MOVED_OUT")).thenReturn(4L);
            when(residentService.countByStatus("PERMANENT")).thenReturn(60L);
            when(residentService.countByStatus("TEMPORARY")).thenReturn(3L);
            when(residentService.countByStatus("ABSENT")).thenReturn(2L);
            when(residentService.countByStatus("MOVED_OUT")).thenReturn(7L);

            assertThat(service.overview()).isEqualTo(new OverviewResponse(5, 20, 18, 4, 60, 3, 2, 7));
        }

        @Test
        void oneMoreVacantApartment_increasesVacantByExactlyOne() {
            when(apartmentService.countByStatus("VACANT")).thenReturn(5L, 6L);
            when(apartmentService.countByStatus("OCCUPIED")).thenReturn(20L);
            when(householdService.countByStatus("ACTIVE")).thenReturn(18L);
            when(householdService.countByStatus("MOVED_OUT")).thenReturn(4L);
            when(residentService.countByStatus("PERMANENT")).thenReturn(60L);
            when(residentService.countByStatus("TEMPORARY")).thenReturn(3L);
            when(residentService.countByStatus("ABSENT")).thenReturn(2L);
            when(residentService.countByStatus("MOVED_OUT")).thenReturn(7L);

            OverviewResponse before = service.overview();
            OverviewResponse after = service.overview();

            assertThat(after.vacantApartments() - before.vacantApartments()).isEqualTo(1);
            assertThat(after.occupiedApartments()).isEqualTo(before.occupiedApartments());
            assertThat(after.activeHouseholds()).isEqualTo(before.activeHouseholds());
        }
    }

    @Nested
    class Period {
        @Test
        void dueAndPaid_giveRateAbout72_2percent() {
            // Kỳ có charge 420.000 + 300.000, đã thu 420.000 + 100.000
            Charge a = charge(1, household(1, "H01"), fee(10, "A"), 420_000L);
            Charge b = charge(2, household(2, "H02"), fee(10, "A"), 300_000L);
            when(chargeRepo.sumAmountDueByPeriod(JUNE)).thenReturn(720_000L);
            when(paymentRepo.sumPaidByPeriod(JUNE)).thenReturn(520_000L);
            when(chargeRepo.findUnpaidByPeriod(JUNE)).thenReturn(List.of(b));

            PeriodStatsResponse res = service.period(JUNE);

            assertThat(res.totalDue()).isEqualTo(720_000L);
            assertThat(res.totalPaid()).isEqualTo(520_000L);
            assertThat(res.collectionRate()).isEqualByComparingTo(new BigDecimal("0.7222"));
            assertThat(res.unpaidCount()).isEqualTo(1);
            assertThat(res.period()).isEqualTo(JUNE);
            assertThat(a).isNotNull();
        }

        @Test
        void periodWithoutCharges_hasZeroRateAndNoDivisionByZero() {
            when(chargeRepo.sumAmountDueByPeriod(JUNE)).thenReturn(0L);
            when(paymentRepo.sumPaidByPeriod(JUNE)).thenReturn(0L);
            when(chargeRepo.findUnpaidByPeriod(JUNE)).thenReturn(List.of());

            PeriodStatsResponse res = service.period(JUNE);

            assertThat(res.totalDue()).isZero();
            assertThat(res.totalPaid()).isZero();
            assertThat(res.collectionRate()).isEqualByComparingTo(BigDecimal.ZERO);
            assertThat(res.unpaidCount()).isZero();
        }

        @Test
        void fullyPaid_rateIsOne() {
            when(chargeRepo.sumAmountDueByPeriod(JUNE)).thenReturn(300_000L);
            when(paymentRepo.sumPaidByPeriod(JUNE)).thenReturn(300_000L);
            when(chargeRepo.findUnpaidByPeriod(JUNE)).thenReturn(List.of());

            assertThat(service.period(JUNE).collectionRate()).isEqualByComparingTo(BigDecimal.ONE);
        }

        @Test
        void periodNotFirstDay_returns400() {
            assertThatThrownBy(() -> service.period(LocalDate.of(2024, 6, 15)))
                    .isInstanceOfSatisfying(ResponseStatusException.class,
                            e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST));
            verify(chargeRepo, never()).sumAmountDueByPeriod(LocalDate.of(2024, 6, 15));
        }
    }

    @Nested
    class FeeStats {
        @Test
        void withoutPeriod_sumsAllPeriods() {
            when(feeService.getEntityById(10)).thenReturn(fee(10, "Phi dich vu"));
            when(paymentRepo.sumPaidByFee(10)).thenReturn(900_000L);

            FeeStatsResponse res = service.fee(10, null);

            assertThat(res.totalPaid()).isEqualTo(900_000L);
            assertThat(res.period()).isNull();
            assertThat(res.feeName()).isEqualTo("Phi dich vu");
            verify(paymentRepo, never()).sumPaidByFeeAndPeriod(10, JUNE);
        }

        @Test
        void withPeriod_sumsOnlyThatPeriod() {
            when(feeService.getEntityById(10)).thenReturn(fee(10, "Phi dich vu"));
            when(paymentRepo.sumPaidByFeeAndPeriod(10, JUNE)).thenReturn(420_000L);

            FeeStatsResponse res = service.fee(10, JUNE);

            assertThat(res.totalPaid()).isEqualTo(420_000L);
            assertThat(res.period()).isEqualTo(JUNE);
            verify(paymentRepo, never()).sumPaidByFee(10);
        }

        @Test
        void unknownFee_throwsNotFound() {
            when(feeService.getEntityById(10)).thenThrow(new NotFoundException("no fee"));
            assertThatThrownBy(() -> service.fee(10, null)).isInstanceOf(NotFoundException.class);
        }

        @Test
        void periodNotFirstDay_returns400() {
            when(feeService.getEntityById(10)).thenReturn(fee(10, "Phi dich vu"));
            assertThatThrownBy(() -> service.fee(10, LocalDate.of(2024, 6, 15)))
                    .isInstanceOf(ResponseStatusException.class);
        }
    }

    @Nested
    class Contributions {
        @Test
        void buildsHouseholdByFeeTableWithTotalsAndNullCells() {
            Household h1 = household(1, "H01");
            Household h2 = household(2, "H02");
            Fee service1 = fee(10, "Phi dich vu");
            Fee parking = fee(11, "Phi gui xe");
            // H1 có cả hai khoản; H2 chỉ có phí dịch vụ (không có xe)
            Charge c1 = charge(1, h1, service1, 420_000L);
            Charge c2 = charge(2, h1, parking, 140_000L);
            Charge c3 = charge(3, h2, service1, 300_000L);
            when(chargeRepo.findByPeriod(JUNE)).thenReturn(List.of(c3, c2, c1));
            when(paymentRepo.sumPaidByCharge(1)).thenReturn(420_000L);
            when(paymentRepo.sumPaidByCharge(2)).thenReturn(0L);
            when(paymentRepo.sumPaidByCharge(3)).thenReturn(100_000L);

            ContributionTableResponse res = service.contributions(JUNE);

            // Cột sắp theo tên khoản: "Phi dich vu" < "Phi gui xe"
            assertThat(res.fees()).extracting(ContributionTableResponse.FeeColumn::feeName)
                    .containsExactly("Phi dich vu", "Phi gui xe");
            // Hàng sắp theo mã hộ
            assertThat(res.rows()).extracting(ContributionTableResponse.Row::householdCode)
                    .containsExactly("H01", "H02");
            assertThat(res.rows().get(0).paid()).containsExactly(420_000L, 0L);
            assertThat(res.rows().get(0).total()).isEqualTo(420_000L);
            assertThat(res.rows().get(1).paid()).containsExactly(100_000L, null);
            assertThat(res.rows().get(1).total()).isEqualTo(100_000L);
            assertThat(res.columnTotals()).containsExactly(520_000L, 0L);
            assertThat(res.grandTotal()).isEqualTo(520_000L);
        }

        @Test
        void periodWithoutCharges_givesEmptyTable() {
            when(chargeRepo.findByPeriod(JUNE)).thenReturn(List.of());

            ContributionTableResponse res = service.contributions(JUNE);

            assertThat(res.fees()).isEmpty();
            assertThat(res.rows()).isEmpty();
            assertThat(res.columnTotals()).isEmpty();
            assertThat(res.grandTotal()).isZero();
        }

        @Test
        void periodNotFirstDay_returns400() {
            assertThatThrownBy(() -> service.contributions(LocalDate.of(2024, 6, 15)))
                    .isInstanceOf(ResponseStatusException.class);
        }
    }

    @Nested
    class Collected {
        @Test
        void sumsActualCollectionInHalfOpenRange() {
            LocalDateTime from = LocalDateTime.of(2024, 6, 1, 0, 0);
            LocalDateTime to = LocalDateTime.of(2024, 7, 1, 0, 0);
            when(paymentRepo.sumPaidBetween(from, to)).thenReturn(1_234_000L);

            CollectedResponse res = service.collected(from, to);

            assertThat(res.total()).isEqualTo(1_234_000L);
            assertThat(res.from()).isEqualTo(from);
            assertThat(res.to()).isEqualTo(to);
        }

        @Test
        void fromNotBeforeTo_returns400() {
            LocalDateTime t = LocalDateTime.of(2024, 6, 1, 0, 0);

            assertThatThrownBy(() -> service.collected(t, t)).isInstanceOfSatisfying(ResponseStatusException.class,
                    e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST));
            assertThatThrownBy(() -> service.collected(t.plusDays(1), t)).isInstanceOf(ResponseStatusException.class);
            assertThatThrownBy(() -> service.collected(null, t)).isInstanceOf(ResponseStatusException.class);
        }
    }

    @Test
    void rate_isScaleFourHalfUp() {
        assertThat(StatsService.rate(2, 3)).isEqualByComparingTo(new BigDecimal("0.6667"));
        assertThat(StatsService.rate(1, 0)).isEqualByComparingTo(BigDecimal.ZERO);
    }
}
