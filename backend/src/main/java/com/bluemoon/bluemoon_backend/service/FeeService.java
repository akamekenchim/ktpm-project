package com.bluemoon.bluemoon_backend.service;

import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.bluemoon.bluemoon_backend.dto.fee.AddFeeRequest;
import com.bluemoon.bluemoon_backend.dto.fee.FeeResponse;
import com.bluemoon.bluemoon_backend.dto.fee.UpdateFeeRequest;
import com.bluemoon.bluemoon_backend.entity.Fee;
import com.bluemoon.bluemoon_backend.entity.UserAccount;
import com.bluemoon.bluemoon_backend.exception.BusinessException;
import com.bluemoon.bluemoon_backend.exception.NotFoundException;
import com.bluemoon.bluemoon_backend.repository.FeeRepository;

@Service
public class FeeService {
    private final FeeRepository feeRepo;
    private final UserAccountService userAccountService;

    public FeeService(FeeRepository feeRepo, UserAccountService userAccountService) {
        this.feeRepo = feeRepo;
        this.userAccountService = userAccountService;
    }

    /** username: người đang đăng nhập (từ token) -> created_by. */
    @Transactional
    public FeeResponse add(AddFeeRequest req, String username) {
        String feeName = req.feeName().trim();
        if (feeRepo.existsByFeeNameIgnoreCase(feeName)) {
            throw new BusinessException("Tên khoản thu đã tồn tại");
        }
        validateCategoryAndMethod(req.feeCategory(), req.calcMethod());
        validateEndDate(req.startDate(), req.endDate());

        UserAccount creator = userAccountService.getEntityByUsername(username);
        Fee fee = new Fee();
        fee.setFeeName(feeName);
        fee.setFeeCategory(req.feeCategory());
        fee.setCalcMethod(req.calcMethod());
        fee.setDescription(normalizeOptionalText(req.description()));
        fee.setStartDate(req.startDate());
        fee.setEndDate(req.endDate());
        fee.setStatus("ACTIVE");
        fee.setCreatedBy(creator);
        return FeeResponse.from(feeRepo.save(fee));
    }

    @Transactional
    public FeeResponse update(int feeId, UpdateFeeRequest req) {
        Fee fee = getEntityById(feeId);
        if (req.feeName() != null) {
            String feeName = req.feeName().trim();
            if (feeName.isEmpty()) {
                throw new BusinessException("Tên khoản thu không được để trống");
            }
            if (!feeName.equalsIgnoreCase(fee.getFeeName())
                    && feeRepo.existsByFeeNameIgnoreCaseAndFeeIdNot(feeName, feeId)) {
                throw new BusinessException("Tên khoản thu đã tồn tại");
            }
            fee.setFeeName(feeName);
        }
        if (req.descriptionProvided()) {
            fee.setDescription(normalizeOptionalText(req.description()));
        }
        if (req.endDateProvided()) {
            validateEndDate(fee.getStartDate(), req.endDate());
            fee.setEndDate(req.endDate());
        }
        return FeeResponse.from(fee);
    }

    @Transactional
    public FeeResponse close(int feeId) {
        Fee fee = getEntityById(feeId);
        if ("CLOSED".equals(fee.getStatus())) {
            throw new BusinessException("Khoản thu đã đóng trước đó");
        }
        fee.setStatus("CLOSED");
        return FeeResponse.from(fee);
    }

    @Transactional
    public FeeResponse reopen(int feeId) {
        Fee fee = getEntityById(feeId);
        if ("ACTIVE".equals(fee.getStatus())) {
            throw new BusinessException("Khoản thu đang mở");
        }
        fee.setStatus("ACTIVE");
        return FeeResponse.from(fee);
    }

    @Transactional(readOnly = true)
    public FeeResponse getById(int feeId) {
        return FeeResponse.from(getEntityById(feeId));
    }

    @Transactional(readOnly = true)
    public List<FeeResponse> search(String name, String category, String status) {
        return feeRepo.search(normalizeFilter(name), normalizeFilter(category), normalizeFilter(status))
                .stream().map(FeeResponse::from).toList();
    }

    /** Cho Charge: trả entity để gắn vào charge, chạy trong transaction của caller. */
    public List<Fee> findActiveBetween(LocalDate start, LocalDate end) {
        return feeRepo.findActiveBetween(start, end);
    }

    Fee getEntityById(int feeId) {
        return feeRepo.findById(feeId).orElseThrow(() ->
                new NotFoundException("Không tìm thấy khoản thu"));
    }

    private void validateCategoryAndMethod(String category, String method) {
        if (category == null || method == null) {
            throw new BusinessException("Cặp loại khoản thu và cách tính không hợp lệ");
        }
        boolean valid = switch (category) {
            case "MANDATORY" -> method.equals("PER_M2") || method.equals("PER_VEHICLE")
                    || method.equals("FIXED");
            case "VOLUNTARY", "COLLECTION_ON_BEHALF" -> method.equals("MANUAL");
            default -> false;
        };
        if (!valid) {
            throw new BusinessException("Cặp loại khoản thu và cách tính không hợp lệ");
        }
    }

    private void validateEndDate(LocalDate startDate, LocalDate endDate) {
        if (endDate != null && endDate.isBefore(startDate)) {
            throw new BusinessException("Ngày kết thúc không được trước ngày bắt đầu");
        }
    }

    private String normalizeOptionalText(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private String normalizeFilter(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
