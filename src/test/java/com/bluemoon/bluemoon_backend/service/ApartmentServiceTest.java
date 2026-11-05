package com.bluemoon.bluemoon_backend.service;

import com.bluemoon.bluemoon_backend.dto.apartment.AddApartmentRequest;
import com.bluemoon.bluemoon_backend.dto.apartment.ApartmentResponse;
import com.bluemoon.bluemoon_backend.dto.apartment.UpdateApartmentRequest;
import com.bluemoon.bluemoon_backend.entity.Apartment;
import com.bluemoon.bluemoon_backend.exception.BusinessException;
import com.bluemoon.bluemoon_backend.exception.NotFoundException;
import com.bluemoon.bluemoon_backend.repository.ApartmentRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ApartmentServiceTest {

    @Mock ApartmentRepository apartmentRepo;
    @InjectMocks ApartmentService service;

    // ---------- helper ----------

    Apartment apartment(int id, String code, int floor, String area, String type, String status) {
        Apartment a = new Apartment();
        a.setApartmentId(id);
        a.setApartmentCode(code);
        a.setApartmentFloor(floor);
        a.setApartmentArea(new BigDecimal(area));
        a.setApartmentType(type);
        a.setApartmentStatus(status);
        return a;
    }

    AddApartmentRequest addReq(String code, int floor, String type, String status) {
        return new AddApartmentRequest(code, floor, new BigDecimal("60.00"), type, status, "ghi chu");
    }

    // ---------- add ----------

    @Nested
    @DisplayName("add")
    class AddTests {

        @Test
        void add_success_mapsAllFields() {
            when(apartmentRepo.existsByApartmentCode("A1001")).thenReturn(false);
            when(apartmentRepo.save(any(Apartment.class))).thenAnswer(i -> i.getArgument(0));

            ApartmentResponse res = service.add(addReq("A1001", 10, "RESIDENTIAL", "OCCUPIED"));

            assertThat(res.apartmentCode()).isEqualTo("A1001");
            assertThat(res.apartmentType()).isEqualTo("RESIDENTIAL");
            assertThat(res.apartmentStatus()).isEqualTo("OCCUPIED");
            assertThat(res.apartmentArea()).isEqualByComparingTo("60.00");
            assertThat(res.note()).isEqualTo("ghi chu");
        }

        @Test
        void add_statusNull_defaultsToVacant() {
            when(apartmentRepo.existsByApartmentCode("A1002")).thenReturn(false);
            when(apartmentRepo.save(any(Apartment.class))).thenAnswer(i -> i.getArgument(0));

            ApartmentResponse res = service.add(addReq("A1002", 10, "RESIDENTIAL", null));

            assertThat(res.apartmentStatus()).isEqualTo("VACANT");
        }

        @Test
        void add_duplicateCode_throwsBusinessException_andDoesNotSave() {
            when(apartmentRepo.existsByApartmentCode("A1001")).thenReturn(true);

            assertThatThrownBy(() -> service.add(addReq("A1001", 10, "RESIDENTIAL", null)))
                    .isInstanceOf(BusinessException.class);

            verify(apartmentRepo, never()).save(any());
        }

        // Bỏ test này nếu bạn CHƯA gọi validateTypeByFloor trong add()
        @Test
        void add_typeNotMatchingFloor_throwsBusinessException() {
            when(apartmentRepo.existsByApartmentCode("A1003")).thenReturn(false);

            assertThatThrownBy(() -> service.add(addReq("A1003", 10, "KIOT", null)))
                    .isInstanceOf(BusinessException.class);

            verify(apartmentRepo, never()).save(any());
        }
    }

    // ---------- getById ----------

    @Nested
    @DisplayName("getById")
    class GetByIdTests {

        @Test
        void getById_found() {
            when(apartmentRepo.findById(1))
                    .thenReturn(Optional.of(apartment(1, "A1001", 10, "60.00", "RESIDENTIAL", "VACANT")));

            assertThat(service.getById(1).apartmentCode()).isEqualTo("A1001");
        }

        @Test
        void getById_notFound_throwsNotFoundException() {
            when(apartmentRepo.findById(999999)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.getById(999999))
                    .isInstanceOf(NotFoundException.class);
        }
    }

    // ---------- getByCode ----------

    @Nested
    @DisplayName("getByCode")
    class GetByCodeTests {

        @Test
        void getByCode_found() {
            when(apartmentRepo.findByApartmentCode("A1001"))
                    .thenReturn(Optional.of(apartment(1, "A1001", 10, "60.00", "RESIDENTIAL", "VACANT")));

            assertThat(service.getByCode("A1001").apartmentId()).isEqualTo(1);
        }

        @Test
        void getByCode_notFound_throwsNotFoundException() {
            when(apartmentRepo.findByApartmentCode("KHONG_TON_TAI")).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.getByCode("KHONG_TON_TAI"))
                    .isInstanceOf(NotFoundException.class);
        }
    }

    // ---------- getAll ----------

    @Nested
    @DisplayName("getAll")
    class GetAllTests {

        // Test này giả định getAll(null) dùng findAll(). Nếu bạn vẫn merge 2 list thì đổi stub tương ứng.
        @Test
        void getAll_statusNull_returnsEverything() {
            when(apartmentRepo.findAll()).thenReturn(List.of(
                    apartment(1, "A1", 10, "60.00", "RESIDENTIAL", "VACANT"),
                    apartment(2, "A2", 11, "70.00", "RESIDENTIAL", "OCCUPIED")));

            assertThat(service.getAll(null))
                    .extracting(ApartmentResponse::apartmentCode)
                    .containsExactlyInAnyOrder("A1", "A2");
        }

        @Test
        void getAll_withStatus_returnsOnlyThatStatus() {
            when(apartmentRepo.findByApartmentStatus("VACANT")).thenReturn(List.of(
                    apartment(1, "A1", 10, "60.00", "RESIDENTIAL", "VACANT")));

            List<ApartmentResponse> res = service.getAll("VACANT");

            assertThat(res).hasSize(1);
            assertThat(res.get(0).apartmentStatus()).isEqualTo("VACANT");
        }

        @Test
        void getAll_noMatch_returnsEmptyListNotNull() {
            when(apartmentRepo.findByApartmentStatus("OCCUPIED")).thenReturn(List.of());

            assertThat(service.getAll("OCCUPIED")).isNotNull().isEmpty();
        }

        @Test
        void getAll_invalidStatus_throwsBusinessException() {
            assertThatThrownBy(() -> service.getAll("ABC"))
                    .isInstanceOf(BusinessException.class);

            verify(apartmentRepo, never()).findByApartmentStatus(any());
        }
    }

    // ---------- updateApartment ----------

    @Nested
    @DisplayName("updateApartment")
    class UpdateTests {

        @Test
        void updateApartment_onlyNote_keepsOtherFields() {
            Apartment a = apartment(1, "A1", 10, "60.00", "RESIDENTIAL", "VACANT");
            when(apartmentRepo.findById(1)).thenReturn(Optional.of(a));

            ApartmentResponse res = service.updateApartment(1, new UpdateApartmentRequest(null, null, "tang cao"));

            assertThat(res.note()).isEqualTo("tang cao");
            assertThat(res.apartmentArea()).isEqualByComparingTo("60.00");
            assertThat(res.apartmentType()).isEqualTo("RESIDENTIAL");
        }

        @Test
        void updateApartment_allFields() {
            Apartment a = apartment(1, "A1", 10, "60.00", "RESIDENTIAL", "VACANT");
            when(apartmentRepo.findById(1)).thenReturn(Optional.of(a));

            ApartmentResponse res = service.updateApartment(1,
                    new UpdateApartmentRequest(new BigDecimal("85.50"), "RESIDENTIAL", "moi"));

            assertThat(res.apartmentArea()).isEqualByComparingTo("85.50");
            assertThat(res.note()).isEqualTo("moi");
        }

        @Test
        void updateApartment_allNull_changesNothing() {
            Apartment a = apartment(1, "A1", 10, "60.00", "RESIDENTIAL", "VACANT");
            a.setNote("cu");
            when(apartmentRepo.findById(1)).thenReturn(Optional.of(a));

            ApartmentResponse res = service.updateApartment(1, new UpdateApartmentRequest(null, null, null));

            assertThat(res.apartmentArea()).isEqualByComparingTo("60.00");
            assertThat(res.apartmentType()).isEqualTo("RESIDENTIAL");
            assertThat(res.note()).isEqualTo("cu");
        }

        @Test
        void updateApartment_notFound_throwsNotFoundException() {
            when(apartmentRepo.findById(999999)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.updateApartment(999999, new UpdateApartmentRequest(null, null, "x")))
                    .isInstanceOf(NotFoundException.class);
        }

        // Bỏ test này nếu bạn CHƯA thêm validateTypeByFloor vào updateApartment
        @Test
        void updateApartment_typeNotMatchingFloor_throwsBusinessException() {
            Apartment a = apartment(1, "A1", 10, "60.00", "RESIDENTIAL", "VACANT");
            when(apartmentRepo.findById(1)).thenReturn(Optional.of(a));

            assertThatThrownBy(() -> service.updateApartment(1, new UpdateApartmentRequest(null, "KIOT", null)))
                    .isInstanceOf(BusinessException.class);
        }
    }

    // ---------- countByStatus ----------

    @Nested
    @DisplayName("countByStatus")
    class CountTests {

        @Test
        void countByStatus_validStatus() {
            when(apartmentRepo.countByApartmentStatus("VACANT")).thenReturn(5L);

            assertThat(service.countByStatus("VACANT")).isEqualTo(5L);
        }

        @Test
        void countByStatus_invalidStatus_throwsBusinessException() {
            assertThatThrownBy(() -> service.countByStatus("ABC"))
                    .isInstanceOf(BusinessException.class);

            verify(apartmentRepo, never()).countByApartmentStatus(any());
        }
    }
}