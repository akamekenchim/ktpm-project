package com.bluemoon.bluemoon_backend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.bluemoon.bluemoon_backend.dto.vehicle.AddVehicleRequest;
import com.bluemoon.bluemoon_backend.dto.vehicle.UpdateVehicleRequest;
import com.bluemoon.bluemoon_backend.dto.vehicle.VehicleResponse;
import com.bluemoon.bluemoon_backend.entity.Household;
import com.bluemoon.bluemoon_backend.entity.Vehicle;
import com.bluemoon.bluemoon_backend.exception.BusinessException;
import com.bluemoon.bluemoon_backend.exception.NotFoundException;
import com.bluemoon.bluemoon_backend.repository.HouseholdRepository;
import com.bluemoon.bluemoon_backend.repository.VehicleRepository;

/** Unit test VehicleService: repository đều là mock, không chạy Spring, không đụng DB. */
@ExtendWith(MockitoExtension.class)
class VehicleServiceTest {

    @Mock VehicleRepository vehicleRepo;
    @Mock HouseholdRepository householdRepo;
    @InjectMocks VehicleService service;

    Household household(int id, String code, String status) {
        Household h = new Household();
        h.setHouseholdId(id);
        h.setHouseholdCode(code);
        h.setHouseholdStatus(status);
        return h;
    }

    Vehicle vehicle(int id, Household h, String plate, String type, String status) {
        Vehicle v = new Vehicle();
        v.setVehicleId(id);
        v.setHousehold(h);
        v.setPlateNumber(plate);
        v.setVehicleType(type);
        v.setBrand("Honda");
        v.setVehicleStatus(status);
        return v;
    }

    AddVehicleRequest add(int householdId, String plate, String type) {
        return new AddVehicleRequest(householdId, plate, type, "Honda", LocalDate.of(2024, 1, 1));
    }

    @Nested
    class Add {
        @Test
        void activeHousehold_createsActiveVehicle() {
            Household h = household(1, "H01", "ACTIVE");
            when(householdRepo.findById(1)).thenReturn(Optional.of(h));
            when(vehicleRepo.findByPlateNumber("59A-1")).thenReturn(Optional.empty());
            when(vehicleRepo.save(any(Vehicle.class))).thenAnswer(i -> i.getArgument(0));

            VehicleResponse res = service.add(add(1, "59A-1", "MOTORBIKE"));

            assertThat(res.vehicleStatus()).isEqualTo("ACTIVE");
            assertThat(res.householdId()).isEqualTo(1);
            assertThat(res.householdCode()).isEqualTo("H01");
            assertThat(res.plateNumber()).isEqualTo("59A-1");
            assertThat(res.vehicleType()).isEqualTo("MOTORBIKE");
            assertThat(res.registeredDate()).isEqualTo(LocalDate.of(2024, 1, 1));
        }

        @Test
        void missingRegisteredDate_defaultsToToday() {
            when(householdRepo.findById(1)).thenReturn(Optional.of(household(1, "H01", "ACTIVE")));
            when(vehicleRepo.findByPlateNumber("59A-1")).thenReturn(Optional.empty());
            when(vehicleRepo.save(any(Vehicle.class))).thenAnswer(i -> i.getArgument(0));

            VehicleResponse res = service.add(new AddVehicleRequest(1, "59A-1", "CAR", null, null));

            assertThat(res.registeredDate()).isEqualTo(LocalDate.now());
        }

        @Test
        void unknownHousehold_throwsNotFound() {
            when(householdRepo.findById(9)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.add(add(9, "59A-1", "CAR"))).isInstanceOf(NotFoundException.class);
            verify(vehicleRepo, never()).save(any());
        }

        @Test
        void movedOutHousehold_throwsBusiness() {
            when(householdRepo.findById(1)).thenReturn(Optional.of(household(1, "H01", "MOVED_OUT")));

            assertThatThrownBy(() -> service.add(add(1, "59A-1", "CAR"))).isInstanceOf(BusinessException.class);
            verify(vehicleRepo, never()).save(any());
        }

        @Test
        void duplicateActivePlate_throwsBusiness() {
            Household h = household(1, "H01", "ACTIVE");
            when(householdRepo.findById(1)).thenReturn(Optional.of(h));
            when(vehicleRepo.findByPlateNumber("59A-1"))
                    .thenReturn(Optional.of(vehicle(5, household(2, "H02", "ACTIVE"), "59A-1", "CAR", "ACTIVE")));

            assertThatThrownBy(() -> service.add(add(1, "59A-1", "CAR"))).isInstanceOf(BusinessException.class);
            verify(vehicleRepo, never()).save(any());
        }

        @Test
        void cancelledPlate_reactivatesSameRecordForNewHousehold() {
            Household newOwner = household(1, "H01", "ACTIVE");
            Vehicle old = vehicle(5, household(2, "H02", "ACTIVE"), "59A-1", "CAR", "CANCELLED");
            when(householdRepo.findById(1)).thenReturn(Optional.of(newOwner));
            when(vehicleRepo.findByPlateNumber("59A-1")).thenReturn(Optional.of(old));
            when(vehicleRepo.save(any(Vehicle.class))).thenAnswer(i -> i.getArgument(0));

            VehicleResponse res = service.add(add(1, "59A-1", "MOTORBIKE"));

            assertThat(res.vehicleId()).isEqualTo(5);
            assertThat(res.vehicleStatus()).isEqualTo("ACTIVE");
            assertThat(res.householdId()).isEqualTo(1);
            assertThat(res.vehicleType()).isEqualTo("MOTORBIKE");
            assertThat(old.getHousehold()).isSameAs(newOwner);
        }
    }

    @Nested
    class Queries {
        @Test
        void getById_found() {
            Household h = household(1, "H01", "ACTIVE");
            when(vehicleRepo.findById(5)).thenReturn(Optional.of(vehicle(5, h, "59A-1", "CAR", "ACTIVE")));

            assertThat(service.getById(5).plateNumber()).isEqualTo("59A-1");
        }

        @Test
        void getById_missing_throwsNotFound() {
            when(vehicleRepo.findById(5)).thenReturn(Optional.empty());
            assertThatThrownBy(() -> service.getById(5)).isInstanceOf(NotFoundException.class);
        }

        @Test
        void getByPlate_foundAndMissing() {
            Household h = household(1, "H01", "ACTIVE");
            when(vehicleRepo.findByPlateNumber("59A-1"))
                    .thenReturn(Optional.of(vehicle(5, h, "59A-1", "CAR", "ACTIVE")));
            when(vehicleRepo.findByPlateNumber("NOPE")).thenReturn(Optional.empty());

            assertThat(service.getByPlate("59A-1").vehicleId()).isEqualTo(5);
            assertThatThrownBy(() -> service.getByPlate("NOPE")).isInstanceOf(NotFoundException.class);
        }

        @Test
        void getByHousehold_withStatus_filtersByThatStatus() {
            Household h = household(1, "H01", "ACTIVE");
            when(householdRepo.existsById(1)).thenReturn(true);
            when(vehicleRepo.findByHousehold_HouseholdIdAndVehicleStatus(1, "ACTIVE"))
                    .thenReturn(List.of(vehicle(5, h, "A", "CAR", "ACTIVE")));

            List<VehicleResponse> list = service.getByHousehold(1, "ACTIVE");

            assertThat(list).hasSize(1);
            verify(vehicleRepo, never()).findByHousehold_HouseholdIdAndVehicleStatus(1, "CANCELLED");
        }

        @Test
        void getByHousehold_withoutStatus_returnsActiveAndCancelled() {
            Household h = household(1, "H01", "ACTIVE");
            when(householdRepo.existsById(1)).thenReturn(true);
            when(vehicleRepo.findByHousehold_HouseholdIdAndVehicleStatus(1, "ACTIVE"))
                    .thenReturn(List.of(vehicle(5, h, "A", "CAR", "ACTIVE")));
            when(vehicleRepo.findByHousehold_HouseholdIdAndVehicleStatus(1, "CANCELLED"))
                    .thenReturn(List.of(vehicle(6, h, "B", "CAR", "CANCELLED")));

            assertThat(service.getByHousehold(1, null)).extracting(VehicleResponse::vehicleId)
                    .containsExactlyInAnyOrder(5, 6);
        }

        @Test
        void getByHousehold_unknownHousehold_throwsNotFound() {
            when(householdRepo.existsById(1)).thenReturn(false);
            assertThatThrownBy(() -> service.getByHousehold(1, null)).isInstanceOf(NotFoundException.class);
        }
    }

    @Nested
    class Update {
        @Test
        void changesBrand() {
            Vehicle v = vehicle(5, household(1, "H01", "ACTIVE"), "A", "CAR", "ACTIVE");
            when(vehicleRepo.findById(5)).thenReturn(Optional.of(v));

            VehicleResponse res = service.update(5, new UpdateVehicleRequest("Yamaha"));

            assertThat(res.brand()).isEqualTo("Yamaha");
            assertThat(v.getBrand()).isEqualTo("Yamaha");
        }

        @Test
        void nullBrand_keepsOldBrand() {
            Vehicle v = vehicle(5, household(1, "H01", "ACTIVE"), "A", "CAR", "ACTIVE");
            when(vehicleRepo.findById(5)).thenReturn(Optional.of(v));

            service.update(5, new UpdateVehicleRequest(null));

            assertThat(v.getBrand()).isEqualTo("Honda");
        }

        @Test
        void missing_throwsNotFound() {
            when(vehicleRepo.findById(5)).thenReturn(Optional.empty());
            assertThatThrownBy(() -> service.update(5, new UpdateVehicleRequest("X")))
                    .isInstanceOf(NotFoundException.class);
        }
    }

    @Nested
    class Cancel {
        @Test
        void activeVehicle_becomesCancelled() {
            Vehicle v = vehicle(5, household(1, "H01", "ACTIVE"), "A", "CAR", "ACTIVE");
            when(vehicleRepo.findById(5)).thenReturn(Optional.of(v));

            assertThat(service.cancel(5).vehicleStatus()).isEqualTo("CANCELLED");
            assertThat(v.getVehicleStatus()).isEqualTo("CANCELLED");
        }

        @Test
        void cancellingTwice_secondTimeThrowsBusiness() {
            Vehicle v = vehicle(5, household(1, "H01", "ACTIVE"), "A", "CAR", "ACTIVE");
            when(vehicleRepo.findById(5)).thenReturn(Optional.of(v));

            service.cancel(5);
            assertThatThrownBy(() -> service.cancel(5)).isInstanceOf(BusinessException.class);
        }

        @Test
        void missing_throwsNotFound() {
            when(vehicleRepo.findById(5)).thenReturn(Optional.empty());
            assertThatThrownBy(() -> service.cancel(5)).isInstanceOf(NotFoundException.class);
        }
    }

    @Nested
    class ForOtherModules {
        // Cách đếm "2 xe máy ACTIVE + 1 CANCELLED -> 2" được bảo đảm bằng việc luôn truyền status "ACTIVE" vào repository.
        @Test
        void countActive_asksRepositoryForActiveOnly() {
            when(vehicleRepo.countByHousehold_HouseholdIdAndVehicleTypeAndVehicleStatus(1, "MOTORBIKE", "ACTIVE"))
                    .thenReturn(2L);

            assertThat(service.countActive(1, "MOTORBIKE")).isEqualTo(2L);
            verify(vehicleRepo).countByHousehold_HouseholdIdAndVehicleTypeAndVehicleStatus(1, "MOTORBIKE", "ACTIVE");
        }

        @Test
        void cancelByHousehold_cancelsEveryActiveVehicle() {
            Household h = household(1, "H01", "ACTIVE");
            Vehicle a = vehicle(5, h, "A", "CAR", "ACTIVE");
            Vehicle b = vehicle(6, h, "B", "MOTORBIKE", "ACTIVE");
            when(vehicleRepo.findByHousehold_HouseholdIdAndVehicleStatus(1, "ACTIVE")).thenReturn(List.of(a, b));

            service.cancelByHousehold(1);

            assertThat(a.getVehicleStatus()).isEqualTo("CANCELLED");
            assertThat(b.getVehicleStatus()).isEqualTo("CANCELLED");
        }
    }

    @Nested
    class Search {
        @Test
        void blankParams_meanNoFilter() {
            when(vehicleRepo.search(null, null, null))
                    .thenReturn(List.of(vehicle(5, household(1, "H01", "ACTIVE"), "59A-1", "CAR", "ACTIVE")));

            assertThat(service.search("", " ", null)).extracting(VehicleResponse::householdCode).containsExactly("H01");
        }

        @Test
        void params_areTrimmedAndPassed() {
            service.search("ACTIVE", "CAR", " 59a ");
            verify(vehicleRepo).search("ACTIVE", "CAR", "59a");
        }

        @Test
        void unknownStatusOrType_throws() {
            assertThatThrownBy(() -> service.search("SOLD", null, null)).isInstanceOf(BusinessException.class);
            assertThatThrownBy(() -> service.search(null, "BICYCLE", null)).isInstanceOf(BusinessException.class);
        }
    }

    @Nested
    class RestoreByHousehold {
        final Household h = household(1, "H01", "MOVED_OUT");
        final Vehicle a = vehicle(5, h, "59A-1", "CAR", "CANCELLED");
        final Vehicle b = vehicle(6, h, "59A-2", "CAR", "CANCELLED");

        @Test
        void onlySelectedVehicles_becomeActive_duplicatesIgnored() {
            when(vehicleRepo.findByHousehold_HouseholdIdAndVehicleStatus(1, "CANCELLED")).thenReturn(List.of(a, b));
            service.restoreByHousehold(1, List.of(5, 5));
            assertThat(a.getVehicleStatus()).isEqualTo("ACTIVE");
            assertThat(b.getVehicleStatus()).isEqualTo("CANCELLED");
        }

        /** Xe của hộ khác hoặc xe đang ACTIVE đều không nằm trong danh sách CANCELLED của hộ. */
        @Test
        void vehicleNotCancelledInHousehold_throwsAndChangesNothing() {
            when(vehicleRepo.findByHousehold_HouseholdIdAndVehicleStatus(1, "CANCELLED")).thenReturn(List.of(a, b));
            assertThatThrownBy(() -> service.restoreByHousehold(1, List.of(5, 99)))
                    .isInstanceOf(BusinessException.class);
            assertThat(a.getVehicleStatus()).isEqualTo("CANCELLED");
        }
    }
}
