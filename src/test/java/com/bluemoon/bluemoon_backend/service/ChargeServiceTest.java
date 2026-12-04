package com.bluemoon.bluemoon_backend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.bluemoon.bluemoon_backend.dto.charge.AddManualChargeRequest;
import com.bluemoon.bluemoon_backend.dto.charge.ChargeResponse;
import com.bluemoon.bluemoon_backend.dto.charge.GenerateChargesRequest;
import com.bluemoon.bluemoon_backend.dto.charge.GenerateChargesResult;
import com.bluemoon.bluemoon_backend.dto.charge.UpdateChargeRequest;
import com.bluemoon.bluemoon_backend.entity.Apartment;
import com.bluemoon.bluemoon_backend.entity.Charge;
import com.bluemoon.bluemoon_backend.entity.Fee;
import com.bluemoon.bluemoon_backend.entity.Household;
import com.bluemoon.bluemoon_backend.entity.UserAccount;
import com.bluemoon.bluemoon_backend.exception.BusinessException;
import com.bluemoon.bluemoon_backend.exception.NotFoundException;
import com.bluemoon.bluemoon_backend.repository.ChargeRepository;
import com.bluemoon.bluemoon_backend.repository.HouseholdRepository;
import com.bluemoon.bluemoon_backend.repository.PaymentRepository;

/** Unit test ChargeService: lệnh sinh charge, nhập tay, sửa, truy vấn. Mọi phụ thuộc là mock. */
@ExtendWith(MockitoExtension.class)
class ChargeServiceTest {

    @Mock ChargeRepository chargeRepo;
    @Mock FeeService feeService;
    @Mock FeeRateService feeRateService;
    @Mock VehicleService vehicleService;
    @Mock HouseholdRepository householdRepo;
    @Mock PaymentRepository paymentRepo;
    @Mock UserAccountService userAccountService;
    @InjectMocks ChargeService service;

    static final LocalDate JUNE = LocalDate.of(2024, 6, 1);
    static final LocalDate JUNE_END = LocalDate.of(2024, 6, 30);

    UserAccount admin() {
        UserAccount u = new UserAccount();
        u.setUserId(3);
        u.setUsername("admin");
        return u;
    }

    Household household(int id, String code, String area) {
        Apartment a = new Apartment();
        a.setApartmentArea(new BigDecimal(area));
        Household h = new Household();
        h.setHouseholdId(id);
        h.setHouseholdCode(code);
        h.setApartment(a);
        h.setMoveInDate(LocalDate.of(2024, 1, 1));
        return h;
    }

    Fee fee(int id, String name, String category, String method) {
        Fee f = new Fee();
        f.setFeeId(id);
        f.setFeeName(name);
        f.setFeeCategory(category);
        f.setCalcMethod(method);
        f.setStatus("ACTIVE");
        return f;
    }

    GenerateChargesRequest generateReq() {
        return new GenerateChargesRequest(JUNE, LocalDate.of(2024, 6, 15));
    }

    @SuppressWarnings("unchecked")
    List<Charge> savedCharges() {
        ArgumentCaptor<List<Charge>> captor = ArgumentCaptor.forClass(List.class);
        verify(chargeRepo).saveAll(captor.capture());
        return captor.getValue();
    }

    // =================================================================
    @Nested
    class Generate {

        @Test
        void perM2_60sqm_at7000_gives420000() {
            Household h = household(1, "H01", "60.00");
            Fee f = fee(10, "Phi dich vu", "MANDATORY", "PER_M2");
            when(userAccountService.getEntityByUsername("admin")).thenReturn(admin());
            when(householdRepo.findResidingBetween(JUNE, JUNE_END)).thenReturn(List.of(h));
            when(feeService.findActiveBetween(JUNE, JUNE_END)).thenReturn(List.of(f));
            when(feeRateService.findEffectiveAmount(10, "ALL", JUNE)).thenReturn(Optional.of(7_000L));
            when(chargeRepo.existsByHousehold_HouseholdIdAndFee_FeeIdAndPeriod(1, 10, JUNE)).thenReturn(false);

            GenerateChargesResult res = service.generate(generateReq(), "admin");

            assertThat(res.created()).isEqualTo(1);
            assertThat(res.skippedExisting()).isZero();
            assertThat(res.skippedFees()).isEmpty();
            assertThat(res.period()).isEqualTo(JUNE);
            Charge c = savedCharges().get(0);
            assertThat(c.getAmountDue()).isEqualTo(420_000L);
            assertThat(c.getPeriod()).isEqualTo(JUNE);
            assertThat(c.getDueDate()).isEqualTo(LocalDate.of(2024, 6, 15));
            assertThat(c.getHousehold()).isSameAs(h);
            assertThat(c.getFee()).isSameAs(f);
        }

        @Test
        void perM2_75_5sqm_at7000_gives528500() {
            when(userAccountService.getEntityByUsername("admin")).thenReturn(admin());
            when(householdRepo.findResidingBetween(JUNE, JUNE_END)).thenReturn(List.of(household(1, "H01", "75.50")));
            when(feeService.findActiveBetween(JUNE, JUNE_END))
                    .thenReturn(List.of(fee(10, "Phi dich vu", "MANDATORY", "PER_M2")));
            when(feeRateService.findEffectiveAmount(10, "ALL", JUNE)).thenReturn(Optional.of(7_000L));

            service.generate(generateReq(), "admin");

            assertThat(savedCharges().get(0).getAmountDue()).isEqualTo(528_500L);
        }

        @Test
        void perM2_roundsHalfUp_notHalfEven() {
            // 10,5 m2 x 2.501 = 26.260,5 -> HALF_UP cho 26.261 (HALF_EVEN sẽ cho 26.260)
            when(userAccountService.getEntityByUsername("admin")).thenReturn(admin());
            when(householdRepo.findResidingBetween(JUNE, JUNE_END)).thenReturn(List.of(household(1, "H01", "10.50")));
            when(feeService.findActiveBetween(JUNE, JUNE_END))
                    .thenReturn(List.of(fee(10, "Phi dich vu", "MANDATORY", "PER_M2")));
            when(feeRateService.findEffectiveAmount(10, "ALL", JUNE)).thenReturn(Optional.of(2_501L));

            service.generate(generateReq(), "admin");

            assertThat(savedCharges().get(0).getAmountDue()).isEqualTo(26_261L);
        }

        @Test
        void perM2_roundsDownBelowHalf() {
            // 10,4 m2 x 2.501 = 26.010,4 -> 26.010
            when(userAccountService.getEntityByUsername("admin")).thenReturn(admin());
            when(householdRepo.findResidingBetween(JUNE, JUNE_END)).thenReturn(List.of(household(1, "H01", "10.40")));
            when(feeService.findActiveBetween(JUNE, JUNE_END))
                    .thenReturn(List.of(fee(10, "Phi dich vu", "MANDATORY", "PER_M2")));
            when(feeRateService.findEffectiveAmount(10, "ALL", JUNE)).thenReturn(Optional.of(2_501L));

            service.generate(generateReq(), "admin");

            assertThat(savedCharges().get(0).getAmountDue()).isEqualTo(26_010L);
        }

        @Test
        void perVehicle_2motorbikes1car_gives1340000() {
            Household h = household(1, "H01", "60.00");
            when(userAccountService.getEntityByUsername("admin")).thenReturn(admin());
            when(householdRepo.findResidingBetween(JUNE, JUNE_END)).thenReturn(List.of(h));
            when(feeService.findActiveBetween(JUNE, JUNE_END))
                    .thenReturn(List.of(fee(11, "Phi gui xe", "MANDATORY", "PER_VEHICLE")));
            when(feeRateService.findEffectiveAmount(11, "MOTORBIKE", JUNE)).thenReturn(Optional.of(70_000L));
            when(feeRateService.findEffectiveAmount(11, "CAR", JUNE)).thenReturn(Optional.of(1_200_000L));
            when(vehicleService.countActive(1, "MOTORBIKE")).thenReturn(2L);
            when(vehicleService.countActive(1, "CAR")).thenReturn(1L);

            GenerateChargesResult res = service.generate(generateReq(), "admin");

            assertThat(res.created()).isEqualTo(1);
            assertThat(savedCharges().get(0).getAmountDue()).isEqualTo(1_340_000L);
        }

        @Test
        void perVehicle_householdWithoutVehicles_getsNoCharge() {
            when(userAccountService.getEntityByUsername("admin")).thenReturn(admin());
            when(householdRepo.findResidingBetween(JUNE, JUNE_END)).thenReturn(List.of(household(1, "H01", "60.00")));
            when(feeService.findActiveBetween(JUNE, JUNE_END))
                    .thenReturn(List.of(fee(11, "Phi gui xe", "MANDATORY", "PER_VEHICLE")));
            when(feeRateService.findEffectiveAmount(11, "MOTORBIKE", JUNE)).thenReturn(Optional.of(70_000L));
            when(feeRateService.findEffectiveAmount(11, "CAR", JUNE)).thenReturn(Optional.of(1_200_000L));
            when(vehicleService.countActive(1, "MOTORBIKE")).thenReturn(0L);
            when(vehicleService.countActive(1, "CAR")).thenReturn(0L);

            GenerateChargesResult res = service.generate(generateReq(), "admin");

            assertThat(res.created()).isZero();
            assertThat(res.skippedFees()).isEmpty();
            verify(chargeRepo, never()).saveAll(any());
        }

        @Test
        void perVehicle_onlyHouseholdsWithVehiclesGetCharge() {
            Household withCar = household(1, "H01", "60.00");
            Household without = household(2, "H02", "60.00");
            when(userAccountService.getEntityByUsername("admin")).thenReturn(admin());
            when(householdRepo.findResidingBetween(JUNE, JUNE_END)).thenReturn(List.of(withCar, without));
            when(feeService.findActiveBetween(JUNE, JUNE_END))
                    .thenReturn(List.of(fee(11, "Phi gui xe", "MANDATORY", "PER_VEHICLE")));
            when(feeRateService.findEffectiveAmount(11, "MOTORBIKE", JUNE)).thenReturn(Optional.of(70_000L));
            when(feeRateService.findEffectiveAmount(11, "CAR", JUNE)).thenReturn(Optional.of(1_200_000L));
            when(vehicleService.countActive(1, "MOTORBIKE")).thenReturn(0L);
            when(vehicleService.countActive(1, "CAR")).thenReturn(1L);
            when(vehicleService.countActive(2, "MOTORBIKE")).thenReturn(0L);
            when(vehicleService.countActive(2, "CAR")).thenReturn(0L);

            GenerateChargesResult res = service.generate(generateReq(), "admin");

            assertThat(res.created()).isEqualTo(1);
            List<Charge> saved = savedCharges();
            assertThat(saved).hasSize(1);
            assertThat(saved.get(0).getHousehold()).isSameAs(withCar);
            assertThat(saved.get(0).getAmountDue()).isEqualTo(1_200_000L);
        }

        @Test
        void perVehicle_missingRateForVehicleTypeInUse_skipsFeeAndReportsIt() {
            when(userAccountService.getEntityByUsername("admin")).thenReturn(admin());
            when(householdRepo.findResidingBetween(JUNE, JUNE_END)).thenReturn(List.of(household(1, "H01", "60.00")));
            when(feeService.findActiveBetween(JUNE, JUNE_END))
                    .thenReturn(List.of(fee(11, "Phi gui xe", "MANDATORY", "PER_VEHICLE")));
            when(feeRateService.findEffectiveAmount(11, "MOTORBIKE", JUNE)).thenReturn(Optional.empty());
            when(feeRateService.findEffectiveAmount(11, "CAR", JUNE)).thenReturn(Optional.of(1_200_000L));
            when(vehicleService.countActive(1, "MOTORBIKE")).thenReturn(1L);
            when(vehicleService.countActive(1, "CAR")).thenReturn(0L);

            GenerateChargesResult res = service.generate(generateReq(), "admin");

            assertThat(res.created()).isZero();
            assertThat(res.skippedFees()).containsExactly("Phi gui xe");
        }

        @Test
        void fixed_usesRateAllAsIs() {
            when(userAccountService.getEntityByUsername("admin")).thenReturn(admin());
            when(householdRepo.findResidingBetween(JUNE, JUNE_END)).thenReturn(List.of(household(1, "H01", "60.00")));
            when(feeService.findActiveBetween(JUNE, JUNE_END))
                    .thenReturn(List.of(fee(12, "Phi co dinh", "MANDATORY", "FIXED")));
            when(feeRateService.findEffectiveAmount(12, "ALL", JUNE)).thenReturn(Optional.of(150_000L));

            service.generate(generateReq(), "admin");

            assertThat(savedCharges().get(0).getAmountDue()).isEqualTo(150_000L);
        }

        @Test
        void runningTwice_secondRunCreatesNothingAndCountsSkippedExisting() {
            Household h1 = household(1, "H01", "60.00");
            Household h2 = household(2, "H02", "80.00");
            when(userAccountService.getEntityByUsername("admin")).thenReturn(admin());
            when(householdRepo.findResidingBetween(JUNE, JUNE_END)).thenReturn(List.of(h1, h2));
            when(feeService.findActiveBetween(JUNE, JUNE_END))
                    .thenReturn(List.of(fee(10, "Phi dich vu", "MANDATORY", "PER_M2")));
            when(feeRateService.findEffectiveAmount(10, "ALL", JUNE)).thenReturn(Optional.of(7_000L));
            when(chargeRepo.existsByHousehold_HouseholdIdAndFee_FeeIdAndPeriod(anyInt(), anyInt(), any()))
                    .thenReturn(true);

            GenerateChargesResult res = service.generate(generateReq(), "admin");

            assertThat(res.created()).isZero();
            assertThat(res.skippedExisting()).isEqualTo(2);
            verify(chargeRepo, never()).saveAll(any());
            verify(chargeRepo, never()).save(any());
        }

        @Test
        void partiallyGenerated_onlyMissingPairsAreCreated() {
            Household h1 = household(1, "H01", "60.00");
            Household h2 = household(2, "H02", "80.00");
            when(userAccountService.getEntityByUsername("admin")).thenReturn(admin());
            when(householdRepo.findResidingBetween(JUNE, JUNE_END)).thenReturn(List.of(h1, h2));
            when(feeService.findActiveBetween(JUNE, JUNE_END))
                    .thenReturn(List.of(fee(10, "Phi dich vu", "MANDATORY", "PER_M2")));
            when(feeRateService.findEffectiveAmount(10, "ALL", JUNE)).thenReturn(Optional.of(7_000L));
            when(chargeRepo.existsByHousehold_HouseholdIdAndFee_FeeIdAndPeriod(1, 10, JUNE)).thenReturn(true);
            when(chargeRepo.existsByHousehold_HouseholdIdAndFee_FeeIdAndPeriod(2, 10, JUNE)).thenReturn(false);

            GenerateChargesResult res = service.generate(generateReq(), "admin");

            assertThat(res.created()).isEqualTo(1);
            assertThat(res.skippedExisting()).isEqualTo(1);
            assertThat(savedCharges().get(0).getAmountDue()).isEqualTo(560_000L);
        }

        @Test
        void feeWithoutRate_isSkippedAndReported_otherFeesStillCreated_withoutThrowingVariant() {
            Household h = household(1, "H01", "60.00");
            when(userAccountService.getEntityByUsername("admin")).thenReturn(admin());
            when(householdRepo.findResidingBetween(JUNE, JUNE_END)).thenReturn(List.of(h));
            when(feeService.findActiveBetween(JUNE, JUNE_END)).thenReturn(List.of(
                    fee(10, "Phi dich vu", "MANDATORY", "PER_M2"),
                    fee(12, "Phi quan ly", "MANDATORY", "PER_M2")));
            when(feeRateService.findEffectiveAmount(10, "ALL", JUNE)).thenReturn(Optional.empty());
            when(feeRateService.findEffectiveAmount(12, "ALL", JUNE)).thenReturn(Optional.of(7_000L));

            GenerateChargesResult res = service.generate(generateReq(), "admin");

            assertThat(res.created()).isEqualTo(1);
            assertThat(res.skippedFees()).containsExactly("Phi dich vu");
            assertThat(savedCharges().get(0).getFee().getFeeName()).isEqualTo("Phi quan ly");
            // Bẫy transaction: không được gọi biến thể ném BusinessException trong lệnh sinh
            verify(feeRateService, never()).getEffectiveAmount(anyInt(), anyString(), any());
        }

        @Test
        void skippedFeeNameIsReportedOnceEvenWithManyHouseholds() {
            when(userAccountService.getEntityByUsername("admin")).thenReturn(admin());
            when(householdRepo.findResidingBetween(JUNE, JUNE_END))
                    .thenReturn(List.of(household(1, "H01", "60.00"), household(2, "H02", "70.00")));
            when(feeService.findActiveBetween(JUNE, JUNE_END))
                    .thenReturn(List.of(fee(10, "Phi dich vu", "MANDATORY", "PER_M2")));
            when(feeRateService.findEffectiveAmount(10, "ALL", JUNE)).thenReturn(Optional.empty());

            GenerateChargesResult res = service.generate(generateReq(), "admin");

            assertThat(res.skippedFees()).containsExactly("Phi dich vu");
            assertThat(res.created()).isZero();
        }

        @Test
        void onlyMandatoryNonManualFeesAreGenerated() {
            when(userAccountService.getEntityByUsername("admin")).thenReturn(admin());
            when(householdRepo.findResidingBetween(JUNE, JUNE_END)).thenReturn(List.of(household(1, "H01", "60.00")));
            when(feeService.findActiveBetween(JUNE, JUNE_END)).thenReturn(List.of(
                    fee(20, "Quy tu nguyen", "VOLUNTARY", "MANUAL"),
                    fee(21, "Tien dien", "COLLECTION_ON_BEHALF", "MANUAL")));

            GenerateChargesResult res = service.generate(generateReq(), "admin");

            assertThat(res.created()).isZero();
            assertThat(res.skippedFees()).isEmpty();
            verify(feeRateService, never()).findEffectiveAmount(anyInt(), anyString(), any());
            verify(chargeRepo, never()).saveAll(any());
        }

        @Test
        void residingHouseholdsAreQueriedForWholeMonth_andOnlyThoseReturnedGetCharges() {
            // Hộ chuyển đi trước ngày 1 không nằm trong kết quả findResidingBetween(ngày 1, ngày cuối tháng)
            Household stays = household(1, "H01", "60.00");
            LocalDate feb1 = LocalDate.of(2024, 2, 1);
            LocalDate feb29 = LocalDate.of(2024, 2, 29);
            when(userAccountService.getEntityByUsername("admin")).thenReturn(admin());
            when(householdRepo.findResidingBetween(feb1, feb29)).thenReturn(List.of(stays));
            when(feeService.findActiveBetween(feb1, feb29))
                    .thenReturn(List.of(fee(10, "Phi dich vu", "MANDATORY", "PER_M2")));
            when(feeRateService.findEffectiveAmount(10, "ALL", feb1)).thenReturn(Optional.of(7_000L));

            GenerateChargesResult res = service.generate(new GenerateChargesRequest(feb1, null), "admin");

            assertThat(res.created()).isEqualTo(1);
            verify(householdRepo).findResidingBetween(feb1, feb29);
            verify(feeService).findActiveBetween(feb1, feb29);
            assertThat(savedCharges()).extracting(c -> c.getHousehold().getHouseholdId()).containsExactly(1);
        }

        @Test
        void createdByComesFromUsername() {
            UserAccount kim = new UserAccount();
            kim.setUserId(9);
            kim.setUsername("kim");
            when(userAccountService.getEntityByUsername("kim")).thenReturn(kim);
            when(householdRepo.findResidingBetween(JUNE, JUNE_END)).thenReturn(List.of(household(1, "H01", "60.00")));
            when(feeService.findActiveBetween(JUNE, JUNE_END))
                    .thenReturn(List.of(fee(10, "Phi dich vu", "MANDATORY", "PER_M2")));
            when(feeRateService.findEffectiveAmount(10, "ALL", JUNE)).thenReturn(Optional.of(7_000L));

            service.generate(generateReq(), "kim");

            assertThat(savedCharges().get(0).getCreatedBy()).isSameAs(kim);
            verify(userAccountService).getEntityByUsername("kim");
        }

        @Test
        void unknownUsername_throwsNotFoundBeforeGeneratingAnything() {
            when(userAccountService.getEntityByUsername("ghost")).thenThrow(new NotFoundException("no user"));

            assertThatThrownBy(() -> service.generate(generateReq(), "ghost")).isInstanceOf(NotFoundException.class);
            verify(chargeRepo, never()).saveAll(any());
        }

        @Test
        void periodNotFirstDay_returns400() {
            assertThatThrownBy(() -> service.generate(new GenerateChargesRequest(LocalDate.of(2024, 6, 15), null), "admin"))
                    .isInstanceOfSatisfying(ResponseStatusException.class,
                            e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST));
            verify(chargeRepo, never()).saveAll(any());
        }

        @Test
        void nullPeriod_returns400() {
            assertThatThrownBy(() -> service.generate(new GenerateChargesRequest(null, null), "admin"))
                    .isInstanceOf(ResponseStatusException.class);
        }

        @Test
        void dueDateBeforePeriod_throwsBusiness() {
            assertThatThrownBy(() -> service.generate(new GenerateChargesRequest(JUNE, LocalDate.of(2024, 5, 31)), "admin"))
                    .isInstanceOf(BusinessException.class);
        }

        @Test
        void dueDateEqualToPeriod_isAllowed() {
            when(userAccountService.getEntityByUsername("admin")).thenReturn(admin());
            when(householdRepo.findResidingBetween(JUNE, JUNE_END)).thenReturn(List.of());
            when(feeService.findActiveBetween(JUNE, JUNE_END)).thenReturn(List.of());

            assertThat(service.generate(new GenerateChargesRequest(JUNE, JUNE), "admin").created()).isZero();
        }
    }

    // =================================================================
    @Nested
    class AddManual {

        Household residing() {
            return household(1, "H01", "60.00");
        }

        AddManualChargeRequest req(LocalDate period, LocalDate dueDate) {
            return new AddManualChargeRequest(1, 20, period, 350_000L, dueDate);
        }

        @Test
        void manualActiveFee_createsCharge_createdByFromUsername() {
            Fee f = fee(20, "Tien dien", "COLLECTION_ON_BEHALF", "MANUAL");
            UserAccount kim = new UserAccount();
            kim.setUsername("kim");
            when(feeService.getEntityById(20)).thenReturn(f);
            when(householdRepo.findById(1)).thenReturn(Optional.of(residing()));
            when(chargeRepo.existsByHousehold_HouseholdIdAndFee_FeeIdAndPeriod(1, 20, JUNE)).thenReturn(false);
            when(userAccountService.getEntityByUsername("kim")).thenReturn(kim);
            when(chargeRepo.save(any(Charge.class))).thenAnswer(i -> i.getArgument(0));

            ChargeResponse res = service.addManual(req(JUNE, LocalDate.of(2024, 6, 20)), "kim");

            assertThat(res.amountDue()).isEqualTo(350_000L);
            assertThat(res.paidAmount()).isZero();
            assertThat(res.remaining()).isEqualTo(350_000L);
            assertThat(res.householdCode()).isEqualTo("H01");
            assertThat(res.feeName()).isEqualTo("Tien dien");
            ArgumentCaptor<Charge> saved = ArgumentCaptor.forClass(Charge.class);
            verify(chargeRepo).save(saved.capture());
            assertThat(saved.getValue().getCreatedBy()).isSameAs(kim);
        }

        @Test
        void nonManualFee_throwsBusiness() {
            when(feeService.getEntityById(20)).thenReturn(fee(20, "Phi dich vu", "MANDATORY", "PER_M2"));

            assertThatThrownBy(() -> service.addManual(req(JUNE, null), "admin")).isInstanceOf(BusinessException.class);
            verify(chargeRepo, never()).save(any());
        }

        @Test
        void closedFee_throwsBusiness() {
            Fee f = fee(20, "Quy", "VOLUNTARY", "MANUAL");
            f.setStatus("CLOSED");
            when(feeService.getEntityById(20)).thenReturn(f);

            assertThatThrownBy(() -> service.addManual(req(JUNE, null), "admin")).isInstanceOf(BusinessException.class);
        }

        @Test
        void unknownFee_throwsNotFound() {
            when(feeService.getEntityById(20)).thenThrow(new NotFoundException("no fee"));

            assertThatThrownBy(() -> service.addManual(req(JUNE, null), "admin")).isInstanceOf(NotFoundException.class);
        }

        @Test
        void unknownHousehold_throwsNotFound() {
            when(feeService.getEntityById(20)).thenReturn(fee(20, "Tien dien", "COLLECTION_ON_BEHALF", "MANUAL"));
            when(householdRepo.findById(1)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.addManual(req(JUNE, null), "admin")).isInstanceOf(NotFoundException.class);
        }

        @Test
        void householdMovedOutBeforePeriod_throwsBusiness() {
            Household h = residing();
            h.setMoveOutDate(LocalDate.of(2024, 5, 31));
            when(feeService.getEntityById(20)).thenReturn(fee(20, "Tien dien", "COLLECTION_ON_BEHALF", "MANUAL"));
            when(householdRepo.findById(1)).thenReturn(Optional.of(h));

            assertThatThrownBy(() -> service.addManual(req(JUNE, null), "admin")).isInstanceOf(BusinessException.class);
            verify(chargeRepo, never()).save(any());
        }

        @Test
        void householdMovedInAfterPeriod_throwsBusiness() {
            Household h = residing();
            h.setMoveInDate(LocalDate.of(2024, 7, 1));
            when(feeService.getEntityById(20)).thenReturn(fee(20, "Tien dien", "COLLECTION_ON_BEHALF", "MANUAL"));
            when(householdRepo.findById(1)).thenReturn(Optional.of(h));

            assertThatThrownBy(() -> service.addManual(req(JUNE, null), "admin")).isInstanceOf(BusinessException.class);
        }

        @Test
        void householdMovedOutOnFirstDayOfPeriod_stillCounts() {
            Household h = residing();
            h.setMoveOutDate(JUNE);
            when(feeService.getEntityById(20)).thenReturn(fee(20, "Tien dien", "COLLECTION_ON_BEHALF", "MANUAL"));
            when(householdRepo.findById(1)).thenReturn(Optional.of(h));
            when(chargeRepo.existsByHousehold_HouseholdIdAndFee_FeeIdAndPeriod(1, 20, JUNE)).thenReturn(false);
            when(userAccountService.getEntityByUsername("admin")).thenReturn(admin());
            when(chargeRepo.save(any(Charge.class))).thenAnswer(i -> i.getArgument(0));

            assertThat(service.addManual(req(JUNE, null), "admin").period()).isEqualTo(JUNE);
        }

        @Test
        void duplicateChargeForSameHouseholdFeePeriod_throwsBusiness() {
            when(feeService.getEntityById(20)).thenReturn(fee(20, "Tien dien", "COLLECTION_ON_BEHALF", "MANUAL"));
            when(householdRepo.findById(1)).thenReturn(Optional.of(residing()));
            when(chargeRepo.existsByHousehold_HouseholdIdAndFee_FeeIdAndPeriod(1, 20, JUNE)).thenReturn(true);

            assertThatThrownBy(() -> service.addManual(req(JUNE, null), "admin")).isInstanceOf(BusinessException.class);
            verify(chargeRepo, never()).save(any());
        }

        @Test
        void periodNotFirstDay_returns400() {
            assertThatThrownBy(() -> service.addManual(req(LocalDate.of(2024, 6, 15), null), "admin"))
                    .isInstanceOfSatisfying(ResponseStatusException.class,
                            e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST));
        }

        @Test
        void dueDateBeforePeriod_throwsBusiness() {
            assertThatThrownBy(() -> service.addManual(req(JUNE, LocalDate.of(2024, 5, 1)), "admin"))
                    .isInstanceOf(BusinessException.class);
        }
    }

    // =================================================================
    @Nested
    class Update {

        Charge charge() {
            Charge c = new Charge();
            c.setChargeId(5);
            c.setHousehold(household(1, "H01", "60.00"));
            c.setFee(fee(10, "Phi dich vu", "MANDATORY", "PER_M2"));
            c.setPeriod(JUNE);
            c.setAmountDue(420_000L);
            c.setDueDate(LocalDate.of(2024, 6, 15));
            return c;
        }

        @Test
        void noPayments_updatesAmountAndDueDate() {
            Charge c = charge();
            when(chargeRepo.findById(5)).thenReturn(Optional.of(c));
            when(paymentRepo.sumPaidByCharge(5)).thenReturn(0L);

            ChargeResponse res = service.update(5, new UpdateChargeRequest(500_000L, LocalDate.of(2024, 6, 25)));

            assertThat(c.getAmountDue()).isEqualTo(500_000L);
            assertThat(c.getDueDate()).isEqualTo(LocalDate.of(2024, 6, 25));
            assertThat(res.amountDue()).isEqualTo(500_000L);
        }

        @Test
        void nullFields_keepOldValues() {
            Charge c = charge();
            when(chargeRepo.findById(5)).thenReturn(Optional.of(c));
            when(paymentRepo.sumPaidByCharge(5)).thenReturn(0L);

            service.update(5, new UpdateChargeRequest(null, null));

            assertThat(c.getAmountDue()).isEqualTo(420_000L);
            assertThat(c.getDueDate()).isEqualTo(LocalDate.of(2024, 6, 15));
        }

        @Test
        void chargeWithPayment_throwsBusinessAndKeepsData() {
            Charge c = charge();
            when(chargeRepo.findById(5)).thenReturn(Optional.of(c));
            when(paymentRepo.sumPaidByCharge(5)).thenReturn(1L);

            assertThatThrownBy(() -> service.update(5, new UpdateChargeRequest(1L, null)))
                    .isInstanceOf(BusinessException.class);
            assertThat(c.getAmountDue()).isEqualTo(420_000L);
        }

        @Test
        void missingCharge_throwsNotFound() {
            when(chargeRepo.findById(5)).thenReturn(Optional.empty());
            assertThatThrownBy(() -> service.update(5, new UpdateChargeRequest(1L, null)))
                    .isInstanceOf(NotFoundException.class);
        }

        @Test
        void dueDateBeforePeriod_throwsBusiness() {
            when(chargeRepo.findById(5)).thenReturn(Optional.of(charge()));
            when(paymentRepo.sumPaidByCharge(5)).thenReturn(0L);

            assertThatThrownBy(() -> service.update(5, new UpdateChargeRequest(null, LocalDate.of(2024, 5, 31))))
                    .isInstanceOf(BusinessException.class);
        }

        @Test
        void negativeAmountReachingService_throwsBusiness() {
            when(chargeRepo.findById(5)).thenReturn(Optional.of(charge()));
            when(paymentRepo.sumPaidByCharge(5)).thenReturn(0L);

            assertThatThrownBy(() -> service.update(5, new UpdateChargeRequest(-1L, null)))
                    .isInstanceOf(BusinessException.class);
        }
    }

    // =================================================================
    @Nested
    class Queries {

        Charge charge(int id, long due) {
            Charge c = new Charge();
            c.setChargeId(id);
            c.setHousehold(household(1, "H01", "60.00"));
            c.setFee(fee(10, "Phi dich vu", "MANDATORY", "PER_M2"));
            c.setPeriod(JUNE);
            c.setAmountDue(due);
            return c;
        }

        @Test
        void getByHousehold_includesPaidAndRemaining() {
            when(householdRepo.existsById(1)).thenReturn(true);
            when(chargeRepo.findByHousehold_HouseholdIdOrderByPeriodDesc(1)).thenReturn(List.of(charge(5, 420_000L)));
            when(paymentRepo.sumPaidByCharge(5)).thenReturn(200_000L);

            List<ChargeResponse> list = service.getByHousehold(1);

            assertThat(list).hasSize(1);
            assertThat(list.get(0).paidAmount()).isEqualTo(200_000L);
            assertThat(list.get(0).remaining()).isEqualTo(220_000L);
        }

        @Test
        void getByHousehold_unknownHousehold_throwsNotFound() {
            when(householdRepo.existsById(1)).thenReturn(false);
            assertThatThrownBy(() -> service.getByHousehold(1)).isInstanceOf(NotFoundException.class);
        }

        @Test
        void getByPeriod_delegatesAndRejectsNonFirstDay() {
            when(chargeRepo.findByPeriod(JUNE)).thenReturn(List.of(charge(5, 100L)));
            when(paymentRepo.sumPaidByCharge(5)).thenReturn(0L);

            assertThat(service.getByPeriod(JUNE)).hasSize(1);
            assertThatThrownBy(() -> service.getByPeriod(LocalDate.of(2024, 6, 15)))
                    .isInstanceOf(ResponseStatusException.class);
        }

        @Test
        void getUnpaid_delegatesAndRejectsNonFirstDay() {
            when(chargeRepo.findUnpaidByPeriod(JUNE)).thenReturn(List.of(charge(5, 100L)));
            when(paymentRepo.sumPaidByCharge(5)).thenReturn(40L);

            List<ChargeResponse> list = service.getUnpaid(JUNE);

            assertThat(list.get(0).remaining()).isEqualTo(60L);
            assertThatThrownBy(() -> service.getUnpaid(LocalDate.of(2024, 6, 2)))
                    .isInstanceOf(ResponseStatusException.class);
        }

        @Test
        void getOverdue_usesGivenToday() {
            LocalDate today = LocalDate.of(2024, 7, 1);
            when(chargeRepo.findOverdueUnpaid(today)).thenReturn(List.of(charge(5, 100L)));
            when(paymentRepo.sumPaidByCharge(5)).thenReturn(0L);

            assertThat(service.getOverdue(today)).hasSize(1);
            verify(chargeRepo).findOverdueUnpaid(today);
        }

        @Test
        void getEntityById_foundAndMissing() {
            Charge c = charge(5, 100L);
            when(chargeRepo.findById(5)).thenReturn(Optional.of(c));
            when(chargeRepo.findById(6)).thenReturn(Optional.empty());

            assertThat(service.getEntityById(5)).isSameAs(c);
            assertThatThrownBy(() -> service.getEntityById(6)).isInstanceOf(NotFoundException.class);
        }
    }
}
