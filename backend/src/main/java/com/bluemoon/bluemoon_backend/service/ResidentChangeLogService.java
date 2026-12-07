package com.bluemoon.bluemoon_backend.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.bluemoon.bluemoon_backend.dto.residentchangelog.AddChangeLogRequest;
import com.bluemoon.bluemoon_backend.dto.residentchangelog.ChangeLogResponse;
import com.bluemoon.bluemoon_backend.dto.residentchangelog.EndChangeLogRequest;
import com.bluemoon.bluemoon_backend.entity.Resident;
import com.bluemoon.bluemoon_backend.entity.ResidentChangeLog;
import com.bluemoon.bluemoon_backend.exception.BusinessException;
import com.bluemoon.bluemoon_backend.exception.NotFoundException;
import com.bluemoon.bluemoon_backend.repository.ResidentChangeLogRepository;

/**
 * Nghiệp vụ biến đổi nhân khẩu: mỗi lần tạm vắng, tạm trú, chuyển đến, chuyển đi là một
 * bản ghi; tạo/kết thúc bản ghi đồng thời đổi trạng thái nhân khẩu trong cùng transaction.
 * Chỉ inject ResidentService một chiều (ResidentService không inject ngược lại).
 */
@Service
public class ResidentChangeLogService {

    public static final String TAM_VANG = "TAM_VANG";
    public static final String TAM_TRU = "TAM_TRU";
    public static final String CHUYEN_DEN = "CHUYEN_DEN";
    public static final String CHUYEN_DI = "CHUYEN_DI";

    private final ResidentChangeLogRepository logRepo;
    private final ResidentService residentService;

    public ResidentChangeLogService(ResidentChangeLogRepository l, ResidentService r){
        this.logRepo = l;
        this.residentService = r;
    }

    // =================================================================
    // Ghi nhận biến đổi
    // =================================================================
    @Transactional
    public ChangeLogResponse add(AddChangeLogRequest req){
        Resident resident = residentService.getEntityById(req.residentId());
        ensureResidentStillInHouse(resident);
        validateChangeType(req.changeType());
        validatePeriod(req.fromDate(), req.toDate());

        if(TAM_VANG.equals(req.changeType())){
            if(!ResidentService.PERMANENT.equals(resident.getResidentStatus())){
                throw new BusinessException("Chỉ nhân khẩu thường trú mới được ghi nhận tạm vắng");
            }
            if(logRepo.existsByResident_ResidentIdAndChangeTypeAndToDateIsNull(
                    resident.getResidentId(), TAM_VANG)){
                throw new BusinessException("Nhân khẩu đang có tạm vắng chưa kết thúc");
            }
        }

        ResidentChangeLog log = new ResidentChangeLog();
        log.setResident(resident);
        log.setChangeType(req.changeType());
        log.setFromDate(req.fromDate());
        log.setToDate(req.toDate());
        log.setNote(req.note());

        ResidentChangeLog saved = logRepo.save(log);
        residentService.changeStatus(resident, statusWhenAdded(req.changeType()));
        return ChangeLogResponse.from(saved);
    }

    // =================================================================
    // Kết thúc tạm vắng / tạm trú
    // =================================================================
    @Transactional
    public ChangeLogResponse end(int residentLogId, EndChangeLogRequest req){
        ResidentChangeLog log = logRepo.findById(residentLogId).orElseThrow(() ->
            new NotFoundException("Không tìm thấy bản ghi biến đổi nhân khẩu")
        );

        String changeType = log.getChangeType();
        if(!TAM_VANG.equals(changeType) && !TAM_TRU.equals(changeType)){
            throw new BusinessException("Chỉ có thể kết thúc bản ghi tạm vắng hoặc tạm trú");
        }
        if(log.getToDate() != null){
            throw new BusinessException("Bản ghi này đã được kết thúc");
        }
        validatePeriod(log.getFromDate(), req.toDate());

        Resident resident = log.getResident();
        ensureResidentStillInHouse(resident);

        log.setToDate(req.toDate());
        // Về nhà sau tạm vắng -> thường trú; hết tạm trú -> chuyển đi (đã chốt trong phân việc)
        residentService.changeStatus(resident,
                TAM_VANG.equals(changeType) ? ResidentService.PERMANENT : ResidentService.MOVED_OUT);

        return ChangeLogResponse.from(log);
    }

    // =================================================================
    // Lịch sử biến đổi
    // =================================================================
    @Transactional(readOnly = true)
    public List<ChangeLogResponse> getHistory(int residentId, String changeType){
        // Nhân khẩu không tồn tại phải trả 404, không trả danh sách rỗng
        residentService.getEntityById(residentId);

        // "?type=" (chuỗi rỗng) coi như không lọc, giống cách search() xử lý name rỗng
        String type = (changeType == null || changeType.isBlank()) ? null : changeType;

        List<ResidentChangeLog> list;
        if(type == null){
            list = logRepo.findByResident_ResidentIdOrderByFromDateDesc(residentId);
        } else {
            validateChangeType(type);
            // Repository không sắp xếp cho hàm lọc theo loại; sắp mới nhất trước tại đây
            list = new ArrayList<>(logRepo.findByResident_ResidentIdAndChangeType(residentId, type));
            list.sort(Comparator.comparing(ResidentChangeLog::getFromDate).reversed()
                    .thenComparing(ResidentChangeLog::getResidentLogId,
                            Comparator.nullsLast(Comparator.reverseOrder())));
        }

        return list.stream().map(ChangeLogResponse::from).toList();
    }

    // =================================================================
    // utilities
    // =================================================================

    /** Nhân khẩu phải còn trong hộ mới được ghi nhận/kết thúc biến đổi. */
    private void ensureResidentStillInHouse(Resident resident){
        if(ResidentService.MOVED_OUT.equals(resident.getResidentStatus())){
            throw new BusinessException("Nhân khẩu đã chuyển đi, không thể ghi nhận biến đổi");
        }
    }

    private void validateChangeType(String changeType){
        if(!TAM_VANG.equals(changeType) && !TAM_TRU.equals(changeType)
                && !CHUYEN_DEN.equals(changeType) && !CHUYEN_DI.equals(changeType)){
            throw new BusinessException(
                "Loại biến đổi chỉ có thể là TAM_VANG, TAM_TRU, CHUYEN_DEN hoặc CHUYEN_DI");
        }
    }

    private void validatePeriod(LocalDate fromDate, LocalDate toDate){
        if(toDate != null && toDate.isBefore(fromDate)){
            throw new BusinessException("Ngày kết thúc không được trước ngày bắt đầu");
        }
    }

    /** Trạng thái nhân khẩu sau khi tạo bản ghi. */
    private String statusWhenAdded(String changeType){
        return switch (changeType) {
            case TAM_VANG -> ResidentService.ABSENT;
            case TAM_TRU -> ResidentService.TEMPORARY;
            case CHUYEN_DEN -> ResidentService.PERMANENT;
            case CHUYEN_DI -> ResidentService.MOVED_OUT;
            default -> throw new BusinessException("Loại biến đổi không hợp lệ");
        };
    }
}
