package com.bluemoon.bluemoon_backend.service;

import com.bluemoon.bluemoon_backend.dto.residentchangelog.AddChangeLogRequest;
import com.bluemoon.bluemoon_backend.dto.residentchangelog.ChangeLogResponse;
import com.bluemoon.bluemoon_backend.dto.residentchangelog.EndChangeLogRequest;
import com.bluemoon.bluemoon_backend.entity.Household;
import com.bluemoon.bluemoon_backend.entity.Resident;
import com.bluemoon.bluemoon_backend.entity.ResidentChangeLog;
import com.bluemoon.bluemoon_backend.exception.BusinessException;
import com.bluemoon.bluemoon_backend.exception.NotFoundException;
import com.bluemoon.bluemoon_backend.repository.ResidentChangeLogRepository;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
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
 * Unit test cho ResidentChangeLogService.
 * ResidentService và repository đều là mock; chỉ kiểm tra luật nghiệp vụ và việc đổi
 * trạng thái nhân khẩu tương ứng với từng loại biến đổi.
 */
@ExtendWith(MockitoExtension.class)
class ResidentChangeLogServiceTest {

    @Mock ResidentChangeLogRepository logRepo;
    @Mock ResidentService residentService;
    @InjectMocks ResidentChangeLogService service;

    static final LocalDate FROM = LocalDate.of(2024, 6, 1);
    static final LocalDate TO = LocalDate.of(2024, 6, 30);

    Resident resident(int id, String name, String status) {
        Household h = new Household();
        h.setHouseholdId(10);
        h.setHouseholdCode("H01");

        Resident r = new Resident();
        r.setResidentId(id);
        r.setHousehold(h);
        r.setFullName(name);
        r.setResidentStatus(status);
        return r;
    }

    ResidentChangeLog log(int id, Resident resident, String type, LocalDate from, LocalDate to) {
        ResidentChangeLog l = new ResidentChangeLog();
        l.setResidentLogId(id);
        l.setResident(resident);
        l.setChangeType(type);
        l.setFromDate(from);
        l.setToDate(to);
        return l;
    }

    AddChangeLogRequest addRequest(String type, LocalDate from, LocalDate to) {
        return new AddChangeLogRequest(5, type, from, to, "Ghi chú");
    }

    // =================================================================
    // add
    // =================================================================
    @Nested
    class Add {

        @Test
        void tamVang_permanentResident_becomesAbsent() {
            Resident r = resident(5, "Nguyễn Văn A", "PERMANENT");
            when(residentService.getEntityById(5)).thenReturn(r);
            when(logRepo.existsByResident_ResidentIdAndChangeTypeAndToDateIsNull(5, "TAM_VANG"))
                    .thenReturn(false);
            when(logRepo.save(any(ResidentChangeLog.class))).thenAnswer(inv -> {
                ResidentChangeLog l = inv.getArgument(0);
                l.setResidentLogId(9);
                return l;
            });

            ChangeLogResponse res = service.add(addRequest("TAM_VANG", FROM, TO));

            verify(residentService).changeStatus(r, "ABSENT");
            assertThat(res.residentLogId()).isEqualTo(9);
            assertThat(res.residentId()).isEqualTo(5);
            assertThat(res.residentName()).isEqualTo("Nguyễn Văn A");
            assertThat(res.changeType()).isEqualTo("TAM_VANG");
            assertThat(res.fromDate()).isEqualTo(FROM);
            assertThat(res.toDate()).isEqualTo(TO);
            assertThat(res.note()).isEqualTo("Ghi chú");
        }

        @Test
        void tamTru_becomesTemporary() {
            Resident r = resident(5, "Nguyễn Văn A", "PERMANENT");
            when(residentService.getEntityById(5)).thenReturn(r);
            when(logRepo.save(any(ResidentChangeLog.class))).thenAnswer(inv -> inv.getArgument(0));

            service.add(addRequest("TAM_TRU", FROM, null));

            verify(residentService).changeStatus(r, "TEMPORARY");
            // Chỉ tạm vắng mới phải kiểm tra bản ghi chưa kết thúc
            verify(logRepo, never())
                    .existsByResident_ResidentIdAndChangeTypeAndToDateIsNull(anyInt(), anyString());
        }

        @Test
        void chuyenDen_becomesPermanent() {
            Resident r = resident(5, "Nguyễn Văn A", "TEMPORARY");
            when(residentService.getEntityById(5)).thenReturn(r);
            when(logRepo.save(any(ResidentChangeLog.class))).thenAnswer(inv -> inv.getArgument(0));

            service.add(addRequest("CHUYEN_DEN", FROM, null));

            verify(residentService).changeStatus(r, "PERMANENT");
        }

        @Test
        void chuyenDi_becomesMovedOut() {
            Resident r = resident(5, "Nguyễn Văn A", "PERMANENT");
            when(residentService.getEntityById(5)).thenReturn(r);
            when(logRepo.save(any(ResidentChangeLog.class))).thenAnswer(inv -> inv.getArgument(0));

            service.add(addRequest("CHUYEN_DI", FROM, null));

            verify(residentService).changeStatus(r, "MOVED_OUT");
        }

        @Test
        void residentNotFound_throws404_andSavesNothing() {
            when(residentService.getEntityById(5)).thenThrow(new NotFoundException("not found"));

            assertThatThrownBy(() -> service.add(addRequest("TAM_VANG", FROM, null)))
                    .isInstanceOf(NotFoundException.class);
            verify(logRepo, never()).save(any());
        }

        @Test
        void movedOutResident_throws409_andSavesNothing() {
            when(residentService.getEntityById(5)).thenReturn(resident(5, "A", "MOVED_OUT"));

            assertThatThrownBy(() -> service.add(addRequest("CHUYEN_DEN", FROM, null)))
                    .isInstanceOf(BusinessException.class);
            verify(logRepo, never()).save(any());
        }

        @Test
        void toDateBeforeFromDate_throws409_andSavesNothing() {
            when(residentService.getEntityById(5)).thenReturn(resident(5, "A", "PERMANENT"));

            assertThatThrownBy(() -> service.add(
                    addRequest("TAM_TRU", TO, FROM)))
                    .isInstanceOf(BusinessException.class);
            verify(logRepo, never()).save(any());
        }

        @Test
        void toDateEqualsFromDate_isAllowed() {
            Resident r = resident(5, "A", "PERMANENT");
            when(residentService.getEntityById(5)).thenReturn(r);
            when(logRepo.save(any(ResidentChangeLog.class))).thenAnswer(inv -> inv.getArgument(0));

            assertThat(service.add(addRequest("TAM_TRU", FROM, FROM)).toDate()).isEqualTo(FROM);
        }

        @Test
        void tamVangForTemporaryResident_throws409() {
            when(residentService.getEntityById(5)).thenReturn(resident(5, "A", "TEMPORARY"));

            assertThatThrownBy(() -> service.add(addRequest("TAM_VANG", FROM, null)))
                    .isInstanceOf(BusinessException.class);
            verify(logRepo, never()).save(any());
        }

        @Test
        void secondTamVangWhileOneStillOpen_throws409() {
            when(residentService.getEntityById(5)).thenReturn(resident(5, "A", "PERMANENT"));
            when(logRepo.existsByResident_ResidentIdAndChangeTypeAndToDateIsNull(5, "TAM_VANG"))
                    .thenReturn(true);

            assertThatThrownBy(() -> service.add(addRequest("TAM_VANG", FROM, null)))
                    .isInstanceOf(BusinessException.class);
            verify(logRepo, never()).save(any());
        }

        @Test
        void unknownChangeType_throws409_andSavesNothing() {
            when(residentService.getEntityById(5)).thenReturn(resident(5, "A", "PERMANENT"));

            assertThatThrownBy(() -> service.add(addRequest("TAM_BAY", FROM, null)))
                    .isInstanceOf(BusinessException.class);
            verify(logRepo, never()).save(any());
        }
    }

    // =================================================================
    // end
    // =================================================================
    @Nested
    class End {

        @Test
        void endTamVang_setsToDate_andResidentBackToPermanent() {
            Resident r = resident(5, "A", "ABSENT");
            ResidentChangeLog l = log(9, r, "TAM_VANG", FROM, null);
            when(logRepo.findById(9)).thenReturn(Optional.of(l));

            ChangeLogResponse res = service.end(9, new EndChangeLogRequest(TO));

            assertThat(l.getToDate()).isEqualTo(TO);
            assertThat(res.toDate()).isEqualTo(TO);
            verify(residentService).changeStatus(r, "PERMANENT");
        }

        @Test
        void endTamTru_residentBecomesMovedOut() {
            Resident r = resident(5, "A", "TEMPORARY");
            ResidentChangeLog l = log(9, r, "TAM_TRU", FROM, null);
            when(logRepo.findById(9)).thenReturn(Optional.of(l));

            service.end(9, new EndChangeLogRequest(TO));

            verify(residentService).changeStatus(r, "MOVED_OUT");
        }

        @Test
        void endChuyenDi_throws409() {
            Resident r = resident(5, "A", "MOVED_OUT");
            when(logRepo.findById(9)).thenReturn(Optional.of(log(9, r, "CHUYEN_DI", FROM, null)));

            assertThatThrownBy(() -> service.end(9, new EndChangeLogRequest(TO)))
                    .isInstanceOf(BusinessException.class);
            verify(residentService, never()).changeStatus(any(), any());
        }

        @Test
        void alreadyEnded_throws409_andKeepsOldToDate() {
            Resident r = resident(5, "A", "PERMANENT");
            ResidentChangeLog l = log(9, r, "TAM_VANG", FROM, TO);
            when(logRepo.findById(9)).thenReturn(Optional.of(l));

            assertThatThrownBy(() -> service.end(9, new EndChangeLogRequest(LocalDate.of(2024, 7, 31))))
                    .isInstanceOf(BusinessException.class);
            assertThat(l.getToDate()).isEqualTo(TO);
            verify(residentService, never()).changeStatus(any(), any());
        }

        @Test
        void toDateBeforeFromDate_throws409() {
            Resident r = resident(5, "A", "ABSENT");
            ResidentChangeLog l = log(9, r, "TAM_VANG", TO, null);
            when(logRepo.findById(9)).thenReturn(Optional.of(l));

            assertThatThrownBy(() -> service.end(9, new EndChangeLogRequest(FROM)))
                    .isInstanceOf(BusinessException.class);
            assertThat(l.getToDate()).isNull();
        }

        @Test
        void notFound_throws404() {
            when(logRepo.findById(9)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.end(9, new EndChangeLogRequest(TO)))
                    .isInstanceOf(NotFoundException.class);
        }

        @Test
        void residentAlreadyMovedOut_throws409() {
            Resident r = resident(5, "A", "MOVED_OUT");
            ResidentChangeLog l = log(9, r, "TAM_VANG", FROM, null);
            when(logRepo.findById(9)).thenReturn(Optional.of(l));

            assertThatThrownBy(() -> service.end(9, new EndChangeLogRequest(TO)))
                    .isInstanceOf(BusinessException.class);
            assertThat(l.getToDate()).isNull();
        }
    }

    // =================================================================
    // getHistory
    // =================================================================
    @Nested
    class History {

        @Test
        void withoutType_returnsRepositoryOrder() {
            Resident r = resident(5, "A", "PERMANENT");
            when(residentService.getEntityById(5)).thenReturn(r);
            when(logRepo.findByResident_ResidentIdOrderByFromDateDesc(5)).thenReturn(List.of(
                    log(2, r, "TAM_TRU", TO, null),
                    log(1, r, "TAM_VANG", FROM, TO)));

            assertThat(service.getHistory(5, null))
                    .extracting(ChangeLogResponse::residentLogId)
                    .containsExactly(2, 1);
        }

        @Test
        void withType_filtersAndSortsNewestFirst() {
            Resident r = resident(5, "A", "PERMANENT");
            when(residentService.getEntityById(5)).thenReturn(r);
            when(logRepo.findByResident_ResidentIdAndChangeType(5, "TAM_VANG")).thenReturn(List.of(
                    log(1, r, "TAM_VANG", FROM, TO),
                    log(2, r, "TAM_VANG", TO, null)));

            assertThat(service.getHistory(5, "TAM_VANG"))
                    .extracting(ChangeLogResponse::residentLogId)
                    .containsExactly(2, 1);
        }

        @Test
        void blankType_isTreatedAsNoFilter() {
            Resident r = resident(5, "A", "PERMANENT");
            when(residentService.getEntityById(5)).thenReturn(r);
            when(logRepo.findByResident_ResidentIdOrderByFromDateDesc(5)).thenReturn(List.of(
                    log(2, r, "TAM_TRU", TO, null)));

            assertThat(service.getHistory(5, "   "))
                    .extracting(ChangeLogResponse::residentLogId)
                    .containsExactly(2);
        }

        @Test
        void invalidType_throws409() {
            when(residentService.getEntityById(5)).thenReturn(resident(5, "A", "PERMANENT"));

            assertThatThrownBy(() -> service.getHistory(5, "TAM_BAY"))
                    .isInstanceOf(BusinessException.class);
        }

        @Test
        void residentNotFound_throws404() {
            when(residentService.getEntityById(5)).thenThrow(new NotFoundException("not found"));

            assertThatThrownBy(() -> service.getHistory(5, null))
                    .isInstanceOf(NotFoundException.class);
        }
    }
}
