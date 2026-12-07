package com.bluemoon.bluemoon_backend.service;

import com.bluemoon.bluemoon_backend.dto.resident.AddResidentRequest;
import com.bluemoon.bluemoon_backend.dto.resident.ResidentResponse;
import com.bluemoon.bluemoon_backend.dto.resident.UpdateResidentRequest;
import com.bluemoon.bluemoon_backend.entity.Household;
import com.bluemoon.bluemoon_backend.entity.Resident;
import com.bluemoon.bluemoon_backend.entity.ResidentChangeLog;
import com.bluemoon.bluemoon_backend.exception.BusinessException;
import com.bluemoon.bluemoon_backend.exception.NotFoundException;
import com.bluemoon.bluemoon_backend.repository.HouseholdRepository;
import com.bluemoon.bluemoon_backend.repository.ResidentChangeLogRepository;
import com.bluemoon.bluemoon_backend.repository.ResidentRepository;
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
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit test cho ResidentService.
 * Không chạy Spring, không đụng DB: repository đều là mock.
 */
@ExtendWith(MockitoExtension.class)
class ResidentServiceTest {

    @Mock ResidentRepository residentRepo;
    @Mock HouseholdRepository householdRepo;
    @Mock ResidentChangeLogRepository changeLogRepo;
    @InjectMocks ResidentService service;

    static final LocalDate DOB = LocalDate.of(1990, 5, 20);

    Household household(int id, String code, String status) {
        Household h = new Household();
        h.setHouseholdId(id);
        h.setHouseholdCode(code);
        h.setHouseholdStatus(status);
        h.setMoveInDate(LocalDate.of(2024, 1, 1));
        return h;
    }

    Resident resident(int id, Household h, String name, String idNumber, String status) {
        Resident r = new Resident();
        r.setResidentId(id);
        r.setHousehold(h);
        r.setFullName(name);
        r.setDateOfBirth(DOB);
        r.setGender("MALE");
        r.setIdNumber(idNumber);
        r.setPhoneNumber("0901234567");
        r.setRelationToOwner("Chủ hộ");
        r.setResidentStatus(status);
        return r;
    }

    AddResidentRequest addRequest(Integer householdId, String idNumber, String residentStatus) {
        return new AddResidentRequest(householdId, "Nguyễn Văn A", DOB, "MALE",
                idNumber, "0901234567", "Chủ hộ", residentStatus);
    }

    // =================================================================
    // add
    // =================================================================
    @Nested
    class Add {

        @Test
        void validInActiveHousehold_savesPermanentByDefault() {
            Household h = household(10, "H01", "ACTIVE");
            when(householdRepo.findById(10)).thenReturn(Optional.of(h));
            when(residentRepo.existsByIdNumber("012345678901")).thenReturn(false);
            when(residentRepo.save(any(Resident.class))).thenAnswer(inv -> {
                Resident r = inv.getArgument(0);
                r.setResidentId(100);
                return r;
            });

            ResidentResponse res = service.add(addRequest(10, "012345678901", null));

            ArgumentCaptor<Resident> saved = ArgumentCaptor.forClass(Resident.class);
            verify(residentRepo).save(saved.capture());
            assertThat(saved.getValue().getResidentStatus()).isEqualTo("PERMANENT");
            assertThat(saved.getValue().getHousehold()).isSameAs(h);
            assertThat(saved.getValue().getFullName()).isEqualTo("Nguyễn Văn A");
            assertThat(saved.getValue().getDateOfBirth()).isEqualTo(DOB);
            assertThat(saved.getValue().getGender()).isEqualTo("MALE");
            assertThat(saved.getValue().getPhoneNumber()).isEqualTo("0901234567");
            assertThat(saved.getValue().getRelationToOwner()).isEqualTo("Chủ hộ");

            assertThat(res.residentId()).isEqualTo(100);
            assertThat(res.householdId()).isEqualTo(10);
            assertThat(res.householdCode()).isEqualTo("H01");
            assertThat(res.residentStatus()).isEqualTo("PERMANENT");
        }

        @Test
        void explicitTemporaryStatus_isKept() {
            Household h = household(10, "H01", "ACTIVE");
            when(householdRepo.findById(10)).thenReturn(Optional.of(h));
            when(residentRepo.save(any(Resident.class))).thenAnswer(inv -> inv.getArgument(0));

            ResidentResponse res = service.add(addRequest(10, null, "TEMPORARY"));

            assertThat(res.residentStatus()).isEqualTo("TEMPORARY");
            verify(residentRepo, never()).existsByIdNumber(anyString());
        }

        @Test
        void blankIdNumber_isStoredAsNull_andSkipsDuplicateCheck() {
            Household h = household(10, "H01", "ACTIVE");
            when(householdRepo.findById(10)).thenReturn(Optional.of(h));
            when(residentRepo.save(any(Resident.class))).thenAnswer(inv -> inv.getArgument(0));

            ResidentResponse res = service.add(addRequest(10, "   ", null));

            assertThat(res.idNumber()).isNull();
            verify(residentRepo, never()).existsByIdNumber(anyString());
        }

        @Test
        void householdNotFound_throws404_andSavesNothing() {
            when(householdRepo.findById(10)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.add(addRequest(10, null, null)))
                    .isInstanceOf(NotFoundException.class);
            verify(residentRepo, never()).save(any());
        }

        @Test
        void movedOutHousehold_throws409_andSavesNothing() {
            when(householdRepo.findById(10)).thenReturn(Optional.of(household(10, "H01", "MOVED_OUT")));

            assertThatThrownBy(() -> service.add(addRequest(10, null, null)))
                    .isInstanceOf(BusinessException.class);
            verify(residentRepo, never()).save(any());
        }

        @Test
        void duplicateIdNumber_throws409_andSavesNothing() {
            when(householdRepo.findById(10)).thenReturn(Optional.of(household(10, "H01", "ACTIVE")));
            when(residentRepo.existsByIdNumber("012345678901")).thenReturn(true);

            assertThatThrownBy(() -> service.add(addRequest(10, "012345678901", null)))
                    .isInstanceOf(BusinessException.class);
            verify(residentRepo, never()).save(any());
        }
    }

    // =================================================================
    // tra cứu
    // =================================================================
    @Nested
    class Lookup {

        Household h = household(10, "H01", "ACTIVE");

        @Test
        void getById_foundAndNotFound() {
            when(residentRepo.findById(1)).thenReturn(Optional.of(resident(1, h, "A", null, "PERMANENT")));
            when(residentRepo.findById(2)).thenReturn(Optional.empty());

            assertThat(service.getById(1).residentId()).isEqualTo(1);
            assertThatThrownBy(() -> service.getById(2)).isInstanceOf(NotFoundException.class);
        }

        @Test
        void getByIdNumber_foundAndNotFound() {
            when(residentRepo.findByIdNumber("012345678901"))
                    .thenReturn(Optional.of(resident(1, h, "A", "012345678901", "PERMANENT")));
            when(residentRepo.findByIdNumber("999")).thenReturn(Optional.empty());

            assertThat(service.getByIdNumber("012345678901").fullName()).isEqualTo("A");
            assertThatThrownBy(() -> service.getByIdNumber("999")).isInstanceOf(NotFoundException.class);
        }

        @Test
        void getByHousehold_mapsEveryResident() {
            when(residentRepo.findByHousehold_HouseholdId(10)).thenReturn(List.of(
                    resident(1, h, "A", null, "PERMANENT"),
                    resident(2, h, "B", null, "TEMPORARY")));

            assertThat(service.getByHousehold(10))
                    .extracting(ResidentResponse::fullName)
                    .containsExactly("A", "B");
        }
    }

    // =================================================================
    // search
    // =================================================================
    @Nested
    class Search {

        Household h = household(10, "H01", "ACTIVE");

        @Test
        void noCondition_returnsAll() {
            when(residentRepo.findAll()).thenReturn(List.of(
                    resident(1, h, "Nguyễn Văn A", null, "PERMANENT"),
                    resident(2, h, "Trần Thị B", null, "ABSENT")));

            assertThat(service.search(null, null)).hasSize(2);
            verify(residentRepo, never()).findByFullNameContainingIgnoreCase(anyString());
        }

        @Test
        void blankName_isTreatedAsNoNameFilter() {
            when(residentRepo.findAll()).thenReturn(List.of());

            service.search("   ", null);

            verify(residentRepo).findAll();
        }

        @Test
        void nameOnly_searchesByName_andTrimsKeyword() {
            when(residentRepo.findByFullNameContainingIgnoreCase("Nguyễn"))
                    .thenReturn(List.of(resident(1, h, "Nguyễn Văn A", null, "PERMANENT")));

            assertThat(service.search("  Nguyễn  ", null))
                    .extracting(ResidentResponse::fullName)
                    .containsExactly("Nguyễn Văn A");
        }

        @Test
        void statusOnly_filtersByStatus() {
            when(residentRepo.findByResidentStatus("ABSENT"))
                    .thenReturn(List.of(resident(2, h, "Trần Thị B", null, "ABSENT")));

            assertThat(service.search(null, "ABSENT"))
                    .extracting(ResidentResponse::residentStatus)
                    .containsExactly("ABSENT");
        }

        @Test
        void nameAndStatus_searchesByNameThenFiltersStatus() {
            when(residentRepo.findByFullNameContainingIgnoreCase("Nguyễn")).thenReturn(List.of(
                    resident(1, h, "Nguyễn Văn A", null, "PERMANENT"),
                    resident(2, h, "Nguyễn Thị B", null, "ABSENT")));

            List<ResidentResponse> res = service.search("Nguyễn", "PERMANENT");

            assertThat(res).extracting(ResidentResponse::residentStatus).containsExactly("PERMANENT");
            verify(residentRepo, never()).findByResidentStatus(anyString());
        }

        @Test
        void invalidStatus_throws409() {
            assertThatThrownBy(() -> service.search(null, "ABC")).isInstanceOf(BusinessException.class);
        }
    }

    // =================================================================
    // update
    // =================================================================
    @Nested
    class Update {

        Household h = household(10, "H01", "ACTIVE");
        Resident current;

        @BeforeEach
        void seed() {
            current = resident(1, h, "Nguyễn Văn A", "012345678901", "PERMANENT");
        }

        @Test
        void emptyRequest_changesNothing() {
            when(residentRepo.findById(1)).thenReturn(Optional.of(current));

            service.update(1, new UpdateResidentRequest(null, null, null, null, null, null));

            assertThat(current.getFullName()).isEqualTo("Nguyễn Văn A");
            assertThat(current.getRelationToOwner()).isEqualTo("Chủ hộ");
            verify(residentRepo, never()).existsByIdNumber(anyString());
        }

        @Test
        void everyField_isApplied() {
            when(residentRepo.findById(1)).thenReturn(Optional.of(current));

            LocalDate dob = LocalDate.of(1995, 2, 2);
            ResidentResponse res = service.update(1, new UpdateResidentRequest(
                    "Trần Thị B", dob, "FEMALE", "111", "0912345678", "Vợ"));

            assertThat(res.fullName()).isEqualTo("Trần Thị B");
            assertThat(res.dateOfBirth()).isEqualTo(dob);
            assertThat(res.gender()).isEqualTo("FEMALE");
            assertThat(res.idNumber()).isEqualTo("111");
            assertThat(res.phoneNumber()).isEqualTo("0912345678");
            assertThat(res.relationToOwner()).isEqualTo("Vợ");
        }

        @Test
        void sameIdNumber_doesNotCheckDuplicate() {
            when(residentRepo.findById(1)).thenReturn(Optional.of(current));

            ResidentResponse res = service.update(1,
                    new UpdateResidentRequest(null, null, null, "012345678901", null, null));

            assertThat(res.idNumber()).isEqualTo("012345678901");
            verify(residentRepo, never()).existsByIdNumber(anyString());
        }

        @Test
        void idNumberOfAnotherResident_throws409_andKeepsOldValue() {
            when(residentRepo.findById(1)).thenReturn(Optional.of(current));
            when(residentRepo.existsByIdNumber("222")).thenReturn(true);

            assertThatThrownBy(() -> service.update(1,
                    new UpdateResidentRequest(null, null, null, "222", null, null)))
                    .isInstanceOf(BusinessException.class);
            assertThat(current.getIdNumber()).isEqualTo("012345678901");
        }

        @Test
        void newIdNumber_isApplied() {
            when(residentRepo.findById(1)).thenReturn(Optional.of(current));
            when(residentRepo.existsByIdNumber("222")).thenReturn(false);

            service.update(1, new UpdateResidentRequest(null, null, null, "222", null, null));

            assertThat(current.getIdNumber()).isEqualTo("222");
        }

        @Test
        void notFound_throws404() {
            when(residentRepo.findById(9)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.update(9,
                    new UpdateResidentRequest("X", null, null, null, null, null)))
                    .isInstanceOf(NotFoundException.class);
        }
    }

    // =================================================================
    // dùng cho luồng khác
    // =================================================================
    @Nested
    class OtherFlows {

        @Test
        void getEntityById_returnsEntityOr404() {
            Household h = household(10, "H01", "ACTIVE");
            when(residentRepo.findById(1)).thenReturn(Optional.of(resident(1, h, "A", null, "PERMANENT")));
            when(residentRepo.findById(2)).thenReturn(Optional.empty());

            assertThat(service.getEntityById(1).getFullName()).isEqualTo("A");
            assertThatThrownBy(() -> service.getEntityById(2)).isInstanceOf(NotFoundException.class);
        }

        @Test
        void changeStatus_setsStatusOnEntity() {
            Resident r = resident(1, household(10, "H01", "ACTIVE"), "A", null, "PERMANENT");

            service.changeStatus(r, "ABSENT");

            assertThat(r.getResidentStatus()).isEqualTo("ABSENT");
            verify(residentRepo, never()).save(any());
        }

        @Test
        void markMovedOutByHousehold_setsEveryResidentMovedOut() {
            Household h = household(10, "H01", "ACTIVE");
            Resident active = resident(1, h, "A", null, "PERMANENT");
            Resident absent = resident(2, h, "B", null, "ABSENT");
            Resident alreadyOut = resident(3, h, "C", null, "MOVED_OUT");
            when(residentRepo.findByHousehold_HouseholdId(10))
                    .thenReturn(List.of(active, absent, alreadyOut));

            service.markMovedOutByHousehold(10);

            assertThat(active.getResidentStatus()).isEqualTo("MOVED_OUT");
            assertThat(absent.getResidentStatus()).isEqualTo("MOVED_OUT");
            assertThat(alreadyOut.getResidentStatus()).isEqualTo("MOVED_OUT");
            verify(residentRepo, never()).save(any());
        }

        @Test
        void markMovedOutByHousehold_emptyHousehold_doesNothing() {
            when(residentRepo.findByHousehold_HouseholdId(10)).thenReturn(List.of());

            service.markMovedOutByHousehold(10);

            verify(residentRepo).findByHousehold_HouseholdId(anyInt());
        }
    }

    // =================================================================
    // add: kích hoạt lại nhân khẩu đã MOVED_OUT cùng CCCD
    // =================================================================
    @Nested
    class Reactivate {

        Resident movedOut(Household oldHousehold) {
            Resident r = resident(7, oldHousehold, "Nguyễn Văn A", "012345678901", "MOVED_OUT");
            r.setPhoneNumber("0900000000");
            return r;
        }

        void stubFind(Resident existing) {
            when(residentRepo.existsByIdNumber("012345678901")).thenReturn(true);
            when(residentRepo.findByIdNumber("012345678901")).thenReturn(Optional.of(existing));
            when(residentRepo.save(any(Resident.class))).thenAnswer(inv -> inv.getArgument(0));
        }

        @Test
        void returningToSameHousehold_reusesSameRecord() {
            Household h = household(10, "H01", "ACTIVE");
            Resident old = movedOut(h);
            when(householdRepo.findById(10)).thenReturn(Optional.of(h));
            stubFind(old);

            ResidentResponse res = service.add(addRequest(10, "012345678901", null));

            assertThat(res.residentId()).isEqualTo(7);
            assertThat(old.getResidentStatus()).isEqualTo("PERMANENT");
            assertThat(old.getHousehold()).isSameAs(h);
        }

        @Test
        void movingToAnotherHousehold_reusesRecordAndUpdatesFromRequest() {
            Household oldH = household(10, "H01", "MOVED_OUT");
            Household newH = household(11, "H02", "ACTIVE");
            Resident old = movedOut(oldH);
            when(householdRepo.findById(11)).thenReturn(Optional.of(newH));
            stubFind(old);

            AddResidentRequest req = new AddResidentRequest(11, "Nguyễn Văn B", null, null,
                    "012345678901", null, "Con", "TEMPORARY");
            ResidentResponse res = service.add(req);

            assertThat(res.residentId()).isEqualTo(7);
            assertThat(old.getHousehold()).isSameAs(newH);
            assertThat(old.getFullName()).isEqualTo("Nguyễn Văn B");
            assertThat(old.getRelationToOwner()).isEqualTo("Con");
            assertThat(old.getResidentStatus()).isEqualTo("TEMPORARY");
            // Trường tùy chọn không gửi thì giữ giá trị cũ
            assertThat(old.getDateOfBirth()).isEqualTo(DOB);
            assertThat(old.getGender()).isEqualTo("MALE");
            assertThat(old.getPhoneNumber()).isEqualTo("0900000000");
        }

        @Test
        void idNumberOfPersonStillLiving_throwsBusiness() {
            Household h = household(10, "H01", "ACTIVE");
            Resident living = resident(7, h, "Nguyễn Văn A", "012345678901", "PERMANENT");
            when(householdRepo.findById(11)).thenReturn(Optional.of(household(11, "H02", "ACTIVE")));
            when(residentRepo.existsByIdNumber("012345678901")).thenReturn(true);
            when(residentRepo.findByIdNumber("012345678901")).thenReturn(Optional.of(living));

            assertThatThrownBy(() -> service.add(addRequest(11, "012345678901", null)))
                    .isInstanceOf(BusinessException.class).hasMessage("Số CCCD đã tồn tại");
            verify(residentRepo, never()).save(any());
            assertThat(living.getHousehold().getHouseholdId()).isEqualTo(10);
        }

        @Test
        void movedOutTargetHousehold_throwsBusinessAndLeavesOldRecordUntouched() {
            Household oldH = household(10, "H01", "MOVED_OUT");
            Household movedOutTarget = household(11, "H02", "MOVED_OUT");
            Resident old = movedOut(oldH);
            when(householdRepo.findById(11)).thenReturn(Optional.of(movedOutTarget));

            assertThatThrownBy(() -> service.add(addRequest(11, "012345678901", null)))
                    .isInstanceOf(BusinessException.class);
            verify(residentRepo, never()).save(any());
            assertThat(old.getResidentStatus()).isEqualTo("MOVED_OUT");
            assertThat(old.getHousehold()).isSameAs(oldH);
            assertThat(old.getFullName()).isEqualTo("Nguyễn Văn A");
        }
    }

    // =================================================================
    // restoreByHousehold (hoàn tác chuyển đi)
    // =================================================================
    @Nested
    class RestoreByHousehold {

        final Household h = household(10, "H01", "MOVED_OUT");
        final Resident a = resident(1, h, "A", null, "MOVED_OUT");
        final Resident b = resident(2, h, "B", null, "MOVED_OUT");

        ResidentChangeLog log(int id, String type, LocalDate from, LocalDate to) {
            ResidentChangeLog l = new ResidentChangeLog();
            l.setResidentLogId(id);
            l.setChangeType(type);
            l.setFromDate(from);
            l.setToDate(to);
            return l;
        }

        String statusAfterRestore(ResidentChangeLog... logs) {
            a.setResidentStatus("MOVED_OUT");
            when(residentRepo.findByHousehold_HouseholdId(10)).thenReturn(List.of(a, b));
            when(changeLogRepo.findByResident_ResidentIdOrderByFromDateDesc(1)).thenReturn(List.of(logs));
            service.restoreByHousehold(10, List.of(1, 1)); // trùng id coi như một
            assertThat(b.getResidentStatus()).isEqualTo("MOVED_OUT"); // không chọn thì giữ nguyên
            return a.getResidentStatus();
        }

        @Test
        void statusComesFromNewestOpenLog() {
            LocalDate d = LocalDate.of(2024, 1, 1);
            LocalDate today = LocalDate.now();
            assertThat(statusAfterRestore()).isEqualTo("PERMANENT");
            assertThat(statusAfterRestore(log(1, "CHUYEN_DEN", d, null))).isEqualTo("PERMANENT");
            assertThat(statusAfterRestore(log(1, "TAM_VANG", d, null))).isEqualTo("ABSENT");
            assertThat(statusAfterRestore(log(1, "TAM_TRU", d, null))).isEqualTo("TEMPORARY");
            assertThat(statusAfterRestore(log(1, "TAM_VANG", d, today))).isEqualTo("PERMANENT");
            assertThat(statusAfterRestore(log(1, "TAM_VANG", d, today.plusDays(1)))).isEqualTo("ABSENT");
            // Có cả hai: theo bản ghi mới nhất; cùng ngày thì bản ghi tạo sau
            assertThat(statusAfterRestore(log(1, "TAM_TRU", d.plusDays(1), null), log(2, "TAM_VANG", d, null)))
                    .isEqualTo("TEMPORARY");
            assertThat(statusAfterRestore(log(1, "TAM_TRU", d, null), log(2, "TAM_VANG", d, null)))
                    .isEqualTo("ABSENT");
        }

        @Test
        void residentOfOtherHousehold_throwsAndChangesNobody() {
            when(residentRepo.findByHousehold_HouseholdId(10)).thenReturn(List.of(a, b));
            assertThatThrownBy(() -> service.restoreByHousehold(10, List.of(1, 99)))
                    .isInstanceOf(BusinessException.class);
            assertThat(a.getResidentStatus()).isEqualTo("MOVED_OUT");
        }

        @Test
        void residentNotMovedOut_throwsAndChangesNobody() {
            b.setResidentStatus("PERMANENT");
            when(residentRepo.findByHousehold_HouseholdId(10)).thenReturn(List.of(a, b));
            assertThatThrownBy(() -> service.restoreByHousehold(10, List.of(1, 2)))
                    .isInstanceOf(BusinessException.class);
            assertThat(a.getResidentStatus()).isEqualTo("MOVED_OUT");
        }

        @Test
        void emptySelection_changesNobody() {
            when(residentRepo.findByHousehold_HouseholdId(10)).thenReturn(List.of(a, b));
            service.restoreByHousehold(10, List.of());
            assertThat(a.getResidentStatus()).isEqualTo("MOVED_OUT");
        }
    }
}
