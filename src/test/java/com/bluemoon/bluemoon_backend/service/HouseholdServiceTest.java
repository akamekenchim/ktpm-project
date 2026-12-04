package com.bluemoon.bluemoon_backend.service;

import com.bluemoon.bluemoon_backend.dto.household.AddHouseholdRequest;
import com.bluemoon.bluemoon_backend.dto.household.HouseholdResponse;
import com.bluemoon.bluemoon_backend.dto.household.MoveOutRequest;
import com.bluemoon.bluemoon_backend.dto.household.UndoMoveOutRequest;
import com.bluemoon.bluemoon_backend.dto.household.UpdateHouseholdRequest;
import com.bluemoon.bluemoon_backend.entity.Apartment;
import com.bluemoon.bluemoon_backend.entity.Household;
import com.bluemoon.bluemoon_backend.exception.BusinessException;
import com.bluemoon.bluemoon_backend.exception.NotFoundException;
import com.bluemoon.bluemoon_backend.repository.HouseholdRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit test cho HouseholdService.
 * Không chạy Spring, không đụng DB: repository và ApartmentService đều là mock.
 * File nằm cùng package "service" để gọi được các hàm package-private của ApartmentService.
 */
@ExtendWith(MockitoExtension.class)
class HouseholdServiceTest {

    @Mock HouseholdRepository householdRepo;
    @Mock ApartmentService apartmentService;
    @Mock ResidentService residentService;
    @Mock VehicleService vehicleService;
    @InjectMocks HouseholdService service;

    static final LocalDate JAN_1 = LocalDate.of(2024, 1, 1);
    static final LocalDate JUN_30 = LocalDate.of(2024, 6, 30);
    static final LocalDate JUL_15 = LocalDate.of(2024, 7, 15);

    Apartment apt;

    @BeforeEach
    void setUp() {
        apt = new Apartment();
        apt.setApartmentId(10);
        apt.setApartmentCode("A101");
        apt.setApartmentStatus("VACANT");
    }

    Household household(int id, String code, String status, LocalDate in, LocalDate out) {
        Household h = new Household();
        h.setHouseholdId(id);
        h.setApartment(apt);
        h.setHouseholdCode(code);
        h.setHouseholdStatus(status);
        h.setMoveInDate(in);
        h.setMoveOutDate(out);
        return h;
    }

    // =================================================================
    // add
    // =================================================================
    @Nested
    class Add {

        AddHouseholdRequest req = new AddHouseholdRequest(10, "H01", JUL_15);

        @Test
        void emptyApartment_savesActiveHousehold_andMarksOccupied() {
            when(apartmentService.getEntityById(10)).thenReturn(apt);
            when(householdRepo.existsByHouseholdCode("H01")).thenReturn(false);
            when(householdRepo.existsByApartment_ApartmentIdAndHouseholdStatus(10, "ACTIVE")).thenReturn(false);
            when(householdRepo.findByApartment_ApartmentIdOrderByMoveInDateDesc(10)).thenReturn(List.of());
            when(householdRepo.save(any(Household.class))).thenAnswer(inv -> {
                Household h = inv.getArgument(0);
                h.setHouseholdId(1);
                return h;
            });

            HouseholdResponse res = service.add(req);

            ArgumentCaptor<Household> saved = ArgumentCaptor.forClass(Household.class);
            verify(householdRepo).save(saved.capture());
            assertThat(saved.getValue().getHouseholdStatus()).isEqualTo("ACTIVE");
            assertThat(saved.getValue().getMoveOutDate()).isNull();
            assertThat(saved.getValue().getApartment()).isSameAs(apt);

            verify(apartmentService).markOccupied(apt);
            assertThat(res.householdId()).isEqualTo(1);
            assertThat(res.householdStatus()).isEqualTo("ACTIVE");
        }

        @Test
        void afterPreviousHouseholdMovedOut_isAllowed() {
            Household old = household(5, "H00", "MOVED_OUT", JAN_1, JUN_30);
            when(apartmentService.getEntityById(10)).thenReturn(apt);
            when(householdRepo.findByApartment_ApartmentIdOrderByMoveInDateDesc(10)).thenReturn(List.of(old));
            when(householdRepo.save(any(Household.class))).thenAnswer(inv -> inv.getArgument(0));

            service.add(req);

            verify(apartmentService).markOccupied(apt);
        }

        @Test
        void moveInOnSameDayPreviousMovedOut_isAllowed() {
            Household old = household(5, "H00", "MOVED_OUT", JAN_1, JUN_30);
            when(apartmentService.getEntityById(10)).thenReturn(apt);
            when(householdRepo.findByApartment_ApartmentIdOrderByMoveInDateDesc(10)).thenReturn(List.of(old));
            when(householdRepo.save(any(Household.class))).thenAnswer(inv -> inv.getArgument(0));

            service.add(new AddHouseholdRequest(10, "H01", JUN_30));

            verify(householdRepo).save(any(Household.class));
        }

        @Test
        void apartmentNotFound_throws404_andSavesNothing() {
            when(apartmentService.getEntityById(10)).thenThrow(new NotFoundException("not found"));

            assertThatThrownBy(() -> service.add(req)).isInstanceOf(NotFoundException.class);
            verify(householdRepo, never()).save(any());
        }

        @Test
        void duplicateCode_throws() {
            when(apartmentService.getEntityById(10)).thenReturn(apt);
            when(householdRepo.existsByHouseholdCode("H01")).thenReturn(true);

            assertThatThrownBy(() -> service.add(req)).isInstanceOf(BusinessException.class);
            verify(householdRepo, never()).save(any());
            verify(apartmentService, never()).markOccupied(any());
        }

        @Test
        void apartmentAlreadyHasActiveHousehold_throws() {
            when(apartmentService.getEntityById(10)).thenReturn(apt);
            when(householdRepo.existsByApartment_ApartmentIdAndHouseholdStatus(10, "ACTIVE")).thenReturn(true);

            assertThatThrownBy(() -> service.add(req)).isInstanceOf(BusinessException.class);
            verify(householdRepo, never()).save(any());
        }

        @Test
        void moveInBeforePreviousMoveOut_throws() {
            Household old = household(5, "H00", "MOVED_OUT", JAN_1, JUN_30);
            when(apartmentService.getEntityById(10)).thenReturn(apt);
            when(householdRepo.findByApartment_ApartmentIdOrderByMoveInDateDesc(10)).thenReturn(List.of(old));

            assertThatThrownBy(() -> service.add(new AddHouseholdRequest(10, "H01", LocalDate.of(2024, 6, 15))))
                    .isInstanceOf(BusinessException.class);
            verify(householdRepo, never()).save(any());
        }
    }

    // =================================================================
    // tra cứu
    // =================================================================
    @Nested
    class Lookup {

        @Test
        void getById_foundAndNotFound() {
            when(householdRepo.findById(1)).thenReturn(Optional.of(household(1, "H01", "ACTIVE", JAN_1, null)));
            when(householdRepo.findById(2)).thenReturn(Optional.empty());

            assertThat(service.getById(1).householdCode()).isEqualTo("H01");
            assertThatThrownBy(() -> service.getById(2)).isInstanceOf(NotFoundException.class);
        }

        @Test
        void getByCode_foundAndNotFound() {
            when(householdRepo.findByHouseholdCode("H01"))
                    .thenReturn(Optional.of(household(1, "H01", "ACTIVE", JAN_1, null)));
            when(householdRepo.findByHouseholdCode("XX")).thenReturn(Optional.empty());

            assertThat(service.getByCode("H01").householdId()).isEqualTo(1);
            assertThatThrownBy(() -> service.getByCode("XX")).isInstanceOf(NotFoundException.class);
        }

        @Test
        void getAll_nullStatus_returnsEverything() {
            when(householdRepo.findAll()).thenReturn(List.of(
                    household(1, "H01", "ACTIVE", JAN_1, null),
                    household(2, "H02", "MOVED_OUT", JAN_1, JUN_30)));

            assertThat(service.getAll(null)).hasSize(2);
            verify(householdRepo, never()).findByHouseholdStatus(anyString());
        }

        @Test
        void getAll_withStatus_filters() {
            when(householdRepo.findByHouseholdStatus("ACTIVE"))
                    .thenReturn(List.of(household(1, "H01", "ACTIVE", JAN_1, null)));

            assertThat(service.getAll("ACTIVE")).extracting(HouseholdResponse::householdCode).containsExactly("H01");
        }

        @Test
        void getAll_invalidStatus_throws() {
            assertThatThrownBy(() -> service.getAll("ABC")).isInstanceOf(BusinessException.class);
        }

        @Test
        void countByStatus_validAndInvalid() {
            when(householdRepo.countByHouseholdStatus("ACTIVE")).thenReturn(3L);

            assertThat(service.countByStatus("ACTIVE")).isEqualTo(3L);
            assertThatThrownBy(() -> service.countByStatus("ABC")).isInstanceOf(BusinessException.class);
        }

        @Test
        void history_checksApartmentExists_thenReturnsNewestFirst() {
            when(apartmentService.getEntityById(10)).thenReturn(apt);
            when(householdRepo.findByApartment_ApartmentIdOrderByMoveInDateDesc(10)).thenReturn(List.of(
                    household(2, "H02", "ACTIVE", JUL_15, null),
                    household(1, "H01", "MOVED_OUT", JAN_1, JUN_30)));

            assertThat(service.getHistoryByApartment(10))
                    .extracting(HouseholdResponse::householdCode).containsExactly("H02", "H01");
        }

        @Test
        void history_apartmentNotFound_throws404() {
            when(apartmentService.getEntityById(99)).thenThrow(new NotFoundException("not found"));

            assertThatThrownBy(() -> service.getHistoryByApartment(99)).isInstanceOf(NotFoundException.class);
        }

        @Test
        void current_foundAndEmptyApartment() {
            when(apartmentService.getEntityById(10)).thenReturn(apt);
            when(householdRepo.findByApartment_ApartmentIdAndHouseholdStatus(10, "ACTIVE"))
                    .thenReturn(Optional.of(household(2, "H02", "ACTIVE", JUL_15, null)))
                    .thenReturn(Optional.empty());

            assertThat(service.getCurrentByApartment(10).householdCode()).isEqualTo("H02");
            assertThatThrownBy(() -> service.getCurrentByApartment(10)).isInstanceOf(NotFoundException.class);
        }
    }

    // =================================================================
    // moveOut
    // =================================================================
    @Nested
    class MoveOut {

        @Test
        void activeHousehold_becomesMovedOut_andApartmentVacant() {
            Household h = household(1, "H01", "ACTIVE", JAN_1, null);
            when(householdRepo.findById(1)).thenReturn(Optional.of(h));

            HouseholdResponse res = service.moveOut(1, new MoveOutRequest(JUN_30));

            assertThat(h.getHouseholdStatus()).isEqualTo("MOVED_OUT");
            assertThat(h.getMoveOutDate()).isEqualTo(JUN_30);
            assertThat(res.householdStatus()).isEqualTo("MOVED_OUT");
            verify(apartmentService).markVacant(apt);
            // Hộ chuyển đi thì toàn bộ nhân khẩu của hộ cũng phải chuyển đi theo
            verify(residentService).markMovedOutByHousehold(1);
            verify(vehicleService).cancelByHousehold(1);
        }

        @Test
        void moveOutOnMoveInDay_isAllowed() {
            Household h = household(1, "H01", "ACTIVE", JAN_1, null);
            when(householdRepo.findById(1)).thenReturn(Optional.of(h));

            service.moveOut(1, new MoveOutRequest(JAN_1));

            assertThat(h.getHouseholdStatus()).isEqualTo("MOVED_OUT");
        }

        @Test
        void notFound_throws404() {
            when(householdRepo.findById(1)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.moveOut(1, new MoveOutRequest(JUN_30)))
                    .isInstanceOf(NotFoundException.class);
        }

        @Test
        void alreadyMovedOut_throws_andKeepsOldDate() {
            Household h = household(1, "H01", "MOVED_OUT", JAN_1, JUN_30);
            when(householdRepo.findById(1)).thenReturn(Optional.of(h));

            assertThatThrownBy(() -> service.moveOut(1, new MoveOutRequest(JUL_15)))
                    .isInstanceOf(BusinessException.class);
            assertThat(h.getMoveOutDate()).isEqualTo(JUN_30);
            verify(apartmentService, never()).markVacant(any());
        }

        @Test
        void moveOutBeforeMoveIn_throws_andChangesNothing() {
            Household h = household(1, "H01", "ACTIVE", JAN_1, null);
            when(householdRepo.findById(1)).thenReturn(Optional.of(h));

            assertThatThrownBy(() -> service.moveOut(1, new MoveOutRequest(LocalDate.of(2023, 12, 31))))
                    .isInstanceOf(BusinessException.class);
            assertThat(h.getHouseholdStatus()).isEqualTo("ACTIVE");
            assertThat(h.getMoveOutDate()).isNull();
            verify(apartmentService, never()).markVacant(any());
        }
    }

    // =================================================================
    // update
    // =================================================================
    @Nested
    class Update {

        Household previous;
        Household current;

        @BeforeEach
        void seed() {
            previous = household(1, "H01", "MOVED_OUT", JAN_1, JUN_30);
            current = household(2, "H02", "ACTIVE", JUL_15, null);
        }

        @Test
        void emptyRequest_changesNothing() {
            when(householdRepo.findById(2)).thenReturn(Optional.of(current));

            service.update(2, new UpdateHouseholdRequest(null, null));

            assertThat(current.getHouseholdCode()).isEqualTo("H02");
            assertThat(current.getMoveInDate()).isEqualTo(JUL_15);
        }

        @Test
        void sameCode_doesNotCheckDuplicate() {
            when(householdRepo.findById(2)).thenReturn(Optional.of(current));

            service.update(2, new UpdateHouseholdRequest("H02", null));

            verify(householdRepo, never()).existsByHouseholdCode(anyString());
        }

        @Test
        void newUniqueCode_isApplied() {
            when(householdRepo.findById(2)).thenReturn(Optional.of(current));
            when(householdRepo.existsByHouseholdCode("H99")).thenReturn(false);

            assertThat(service.update(2, new UpdateHouseholdRequest("H99", null)).householdCode()).isEqualTo("H99");
        }

        @Test
        void codeOfAnotherHousehold_throws() {
            when(householdRepo.findById(2)).thenReturn(Optional.of(current));
            when(householdRepo.existsByHouseholdCode("H01")).thenReturn(true);

            assertThatThrownBy(() -> service.update(2, new UpdateHouseholdRequest("H01", null)))
                    .isInstanceOf(BusinessException.class);
            assertThat(current.getHouseholdCode()).isEqualTo("H02");
        }

        @Test
        void moveInAfterPreviousMoveOut_isApplied() {
            when(householdRepo.findById(2)).thenReturn(Optional.of(current));
            when(householdRepo.findByApartment_ApartmentIdOrderByMoveInDateDesc(anyInt()))
                    .thenReturn(List.of(current, previous));

            LocalDate aug1 = LocalDate.of(2024, 8, 1);
            service.update(2, new UpdateHouseholdRequest(null, aug1));

            assertThat(current.getMoveInDate()).isEqualTo(aug1);
        }

        @Test
        void moveInOverlapsPreviousHousehold_throws() {
            when(householdRepo.findById(2)).thenReturn(Optional.of(current));
            when(householdRepo.findByApartment_ApartmentIdOrderByMoveInDateDesc(anyInt()))
                    .thenReturn(List.of(current, previous));

            assertThatThrownBy(() -> service.update(2, new UpdateHouseholdRequest(null, LocalDate.of(2024, 6, 15))))
                    .isInstanceOf(BusinessException.class);
            assertThat(current.getMoveInDate()).isEqualTo(JUL_15);
        }

        @Test
        void firstHouseholdOfApartment_hasNoPreviousToCheck() {
            when(householdRepo.findById(1)).thenReturn(Optional.of(previous));
            when(householdRepo.findByApartment_ApartmentIdOrderByMoveInDateDesc(anyInt()))
                    .thenReturn(List.of(current, previous));

            LocalDate early = LocalDate.of(2023, 1, 1);
            service.update(1, new UpdateHouseholdRequest(null, early));

            assertThat(previous.getMoveInDate()).isEqualTo(early);
        }

        @Test
        void moveInAfterOwnMoveOut_throws() {
            when(householdRepo.findById(1)).thenReturn(Optional.of(previous));

            assertThatThrownBy(() -> service.update(1, new UpdateHouseholdRequest(null, JUL_15)))
                    .isInstanceOf(BusinessException.class);
            assertThat(previous.getMoveInDate()).isEqualTo(JAN_1);
        }

        @Test
        void notFound_throws404() {
            when(householdRepo.findById(9)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.update(9, new UpdateHouseholdRequest("H99", null)))
                    .isInstanceOf(NotFoundException.class);
        }
    }

    // =================================================================
    // undoMoveOut
    // =================================================================
    @Nested
    class UndoMoveOut {

        final UndoMoveOutRequest req = new UndoMoveOutRequest(List.of(1, 2), List.of(3));

        void assertRejected(Household h) {
            LocalDate out = h.getMoveOutDate();
            assertThatThrownBy(() -> service.undoMoveOut(h.getHouseholdId(), req))
                    .isInstanceOf(BusinessException.class);
            assertThat(h.getMoveOutDate()).isEqualTo(out);
            verify(apartmentService, never()).markOccupied(any());
            verify(residentService, never()).restoreByHousehold(anyInt(), any());
            verify(vehicleService, never()).restoreByHousehold(anyInt(), any());
        }

        @Test
        void lastHouseholdOfApartment_isRestored() {
            Household before = household(1, "H01", "MOVED_OUT", JAN_1, JUN_30);
            Household h = household(2, "H02", "MOVED_OUT", JUN_30, JUL_15);
            when(householdRepo.findById(2)).thenReturn(Optional.of(h));
            when(householdRepo.findByApartment_ApartmentIdOrderByMoveInDateDesc(10)).thenReturn(List.of(h, before));

            HouseholdResponse res = service.undoMoveOut(2, req);

            assertThat(res.householdStatus()).isEqualTo("ACTIVE");
            assertThat(res.moveOutDate()).isNull();
            verify(apartmentService).markOccupied(apt);
            verify(residentService).restoreByHousehold(2, List.of(1, 2));
            verify(vehicleService).restoreByHousehold(2, List.of(3));
        }

        @Test
        void notFound_throws404() {
            when(householdRepo.findById(9)).thenReturn(Optional.empty());
            assertThatThrownBy(() -> service.undoMoveOut(9, req)).isInstanceOf(NotFoundException.class);
        }

        @Test
        void activeHousehold_throws() {
            Household h = household(1, "H01", "ACTIVE", JAN_1, null);
            when(householdRepo.findById(1)).thenReturn(Optional.of(h));
            assertRejected(h);
        }

        @Test
        void apartmentHasActiveHousehold_throws() {
            Household h = household(1, "H01", "MOVED_OUT", JAN_1, JUN_30);
            when(householdRepo.findById(1)).thenReturn(Optional.of(h));
            when(householdRepo.existsByApartment_ApartmentIdAndHouseholdStatus(10, "ACTIVE")).thenReturn(true);
            assertRejected(h);
        }

        @Test
        void laterHouseholdAlreadyGone_stillThrows() {
            Household h = household(1, "H01", "MOVED_OUT", JAN_1, JUN_30);
            Household later = household(2, "H02", "MOVED_OUT", JUN_30, JUL_15); // vào đúng ngày hộ trước đi
            when(householdRepo.findById(1)).thenReturn(Optional.of(h));
            when(householdRepo.findByApartment_ApartmentIdOrderByMoveInDateDesc(10)).thenReturn(List.of(later, h));
            assertRejected(h);
        }

        @Test
        void sameMoveInDay_householdCreatedLaterCountsAsLater() {
            Household first = household(1, "H01", "MOVED_OUT", JAN_1, JAN_1);
            Household second = household(2, "H02", "MOVED_OUT", JAN_1, JAN_1);
            when(householdRepo.findById(1)).thenReturn(Optional.of(first));
            when(householdRepo.findById(2)).thenReturn(Optional.of(second));
            when(householdRepo.findByApartment_ApartmentIdOrderByMoveInDateDesc(10)).thenReturn(List.of(first, second));

            assertRejected(first);
            assertThat(service.undoMoveOut(2, req).householdStatus()).isEqualTo("ACTIVE");
        }

        @Test
        void invalidVehicle_propagatesSoTransactionRollsBack() {
            Household h = household(1, "H01", "MOVED_OUT", JAN_1, JUN_30);
            when(householdRepo.findById(1)).thenReturn(Optional.of(h));
            when(householdRepo.findByApartment_ApartmentIdOrderByMoveInDateDesc(10)).thenReturn(List.of(h));
            doThrow(new BusinessException("x")).when(vehicleService).restoreByHousehold(1, List.of(3));

            assertThatThrownBy(() -> service.undoMoveOut(1, req)).isInstanceOf(BusinessException.class);
            assertThat(h.getHouseholdStatus()).isEqualTo("MOVED_OUT");
        }
    }
}
