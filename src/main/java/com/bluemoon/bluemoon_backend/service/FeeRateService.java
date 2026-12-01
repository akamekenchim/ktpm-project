package com.bluemoon.bluemoon_backend.service;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.bluemoon.bluemoon_backend.dto.fee.AddFeeRateRequest;
import com.bluemoon.bluemoon_backend.dto.fee.FeeRateResponse;
import com.bluemoon.bluemoon_backend.entity.Fee;
import com.bluemoon.bluemoon_backend.entity.FeeRate;
import com.bluemoon.bluemoon_backend.exception.BusinessException;
import com.bluemoon.bluemoon_backend.exception.NotFoundException;
import com.bluemoon.bluemoon_backend.repository.FeeRateRepository;
import com.bluemoon.bluemoon_backend.repository.FeeRepository;

@Service
public class FeeRateService {
    private final FeeRateRepository feeRateRepo;
    private final FeeRepository feeRepo;

    public FeeRateService(FeeRateRepository feeRateRepo, FeeRepository feeRepo) {
        this.feeRateRepo = feeRateRepo;
        this.feeRepo = feeRepo;
    }

    @Transactional
    public FeeRateResponse addRate(int feeId, AddFeeRateRequest req) {
        Fee fee = findFeeById(feeId);
        if ("CLOSED".equals(fee.getStatus())) {
            throw new BusinessException("Khoản thu đã đóng, không thể thêm đơn giá");
        }
        validateRateTarget(fee, req.appliesTo());

        List<FeeRate> openRates = feeRateRepo
                .findByFee_FeeIdAndAppliesToAndEffectiveToIsNullOrderByEffectiveFromDesc(
                        feeId, req.appliesTo());
        for (FeeRate openRate : openRates) {
            if (!req.effectiveFrom().isAfter(openRate.getEffectiveFrom())) {
                throw new BusinessException("Ngày hiệu lực mới phải sau ngày hiệu lực của mức giá đang mở");
            }
        }

        LocalDate previousDay = req.effectiveFrom().minusDays(1);
        for (FeeRate openRate : openRates) {
            openRate.setEffectiveTo(previousDay);
            feeRateRepo.save(openRate);
        }

        FeeRate rate = new FeeRate();
        rate.setFee(fee);
        rate.setAppliesTo(req.appliesTo());
        rate.setAmount(req.amount());
        rate.setEffectiveFrom(req.effectiveFrom());
        return FeeRateResponse.from(feeRateRepo.save(rate));
    }

    @Transactional(readOnly = true)
    public List<FeeRateResponse> getRates(int feeId) {
        findFeeById(feeId);
        return feeRateRepo.findByFee_FeeIdOrderByEffectiveFromDesc(feeId)
                .stream().map(FeeRateResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public Long getEffectiveAmount(int feeId, String appliesTo, LocalDate date) {
        return findEffectiveAmount(feeId, appliesTo, date).orElseThrow(() ->
                new BusinessException("Không tìm thấy đơn giá đang hiệu lực cho khoản thu này"));
    }

    /** Không ném BusinessException khi chưa có rate; dùng trong transaction sinh Charge. */
    @Transactional(readOnly = true)
    public Optional<Long> findEffectiveAmount(int feeId, String appliesTo, LocalDate date) {
        return feeRateRepo.findEffectiveRates(feeId, appliesTo, date).stream()
                .findFirst().map(FeeRate::getAmount);
    }

    private Fee findFeeById(int feeId) {
        return feeRepo.findById(feeId).orElseThrow(() ->
                new NotFoundException("Không tìm thấy khoản thu"));
    }

    private void validateRateTarget(Fee fee, String appliesTo) {
        String method = fee.getCalcMethod();
        if ("MANUAL".equals(method)) {
            throw new BusinessException("Không thể thêm đơn giá cho khoản thu nhập tay (MANUAL)");
        }
        boolean validTarget = switch (method) {
            case "PER_M2", "FIXED" -> "ALL".equals(appliesTo);
            case "PER_VEHICLE" -> "MOTORBIKE".equals(appliesTo) || "CAR".equals(appliesTo);
            default -> false;
        };
        if (!validTarget) {
            throw new BusinessException("Đối tượng áp dụng không hợp lệ với cách tính của khoản thu");
        }
    }
}
