package com.bluemoon.bluemoon_backend.service;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.bluemoon.bluemoon_backend.dto.fee.AddFeeRateRequest;
import com.bluemoon.bluemoon_backend.dto.fee.FeeRateResponse;
import com.bluemoon.bluemoon_backend.dto.fee.UpdateFeeRateRequest;
import com.bluemoon.bluemoon_backend.entity.Fee;
import com.bluemoon.bluemoon_backend.entity.FeeRate;
import com.bluemoon.bluemoon_backend.exception.BusinessException;
import com.bluemoon.bluemoon_backend.exception.NotFoundException;
import com.bluemoon.bluemoon_backend.repository.ChargeRepository;
import com.bluemoon.bluemoon_backend.repository.FeeRateRepository;
import com.bluemoon.bluemoon_backend.repository.FeeRepository;

/**
 * Chỉ ĐỌC ChargeRepository (không inject ChargeService) vì ChargeService đã inject
 * FeeRateService; inject hai chiều sẽ gây vòng phụ thuộc.
 */
@Service
public class FeeRateService {
    private final FeeRateRepository feeRateRepo;
    private final FeeRepository feeRepo;
    private final ChargeRepository chargeRepo;

    public FeeRateService(FeeRateRepository feeRateRepo, FeeRepository feeRepo, ChargeRepository chargeRepo) {
        this.feeRateRepo = feeRateRepo;
        this.feeRepo = feeRepo;
        this.chargeRepo = chargeRepo;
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

    /** Sửa đơn giá nhập sai, chỉ khi giá chưa được dùng để tính công nợ. */
    @Transactional
    public FeeRateResponse updateRate(int feeId, int rateId, UpdateFeeRateRequest req) {
        Fee fee = findFeeById(feeId);
        FeeRate rate = feeRateRepo.findById(rateId)
                .filter(r -> r.getFee().getFeeId().equals(feeId))
                .orElseThrow(() -> new NotFoundException("Không tìm thấy đơn giá của khoản thu này"));
        if ("CLOSED".equals(fee.getStatus())) {
            throw new BusinessException("Khoản thu đã đóng, không thể sửa đơn giá");
        }

        LocalDate oldFrom = rate.getEffectiveFrom();
        LocalDate newFrom = req.effectiveFrom() == null ? oldFrom : req.effectiveFrom();
        LocalDate usedFrom = newFrom.isBefore(oldFrom) ? newFrom : oldFrom;
        LocalDate usedTo = rate.getEffectiveTo() == null ? LocalDate.of(9999, 12, 31) : rate.getEffectiveTo();
        if (chargeRepo.existsByFee_FeeIdAndPeriodBetween(feeId, usedFrom, usedTo)) {
            throw new BusinessException("Đơn giá đã được dùng để tính công nợ, không thể sửa");
        }

        if (!newFrom.equals(oldFrom)) {
            changeEffectiveFrom(rate, newFrom);
        }
        if (req.amount() != null) {
            rate.setAmount(req.amount());
        }
        return FeeRateResponse.from(rate);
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

    /** Dời ngày hiệu lực của mức giá đang mở và nối lại ngày kết thúc của mức liền trước. */
    private void changeEffectiveFrom(FeeRate rate, LocalDate newFrom) {
        if (rate.getEffectiveTo() != null) {
            throw new BusinessException("Chỉ sửa được ngày hiệu lực của mức giá đang mở");
        }
        // Danh sách mới nhất trước: phần tử đầu tiên cũ hơn là mức liền trước
        Optional<FeeRate> previous = feeRateRepo
                .findByFee_FeeIdOrderByEffectiveFromDesc(rate.getFee().getFeeId()).stream()
                .filter(r -> r.getAppliesTo().equals(rate.getAppliesTo())
                        && r.getEffectiveFrom().isBefore(rate.getEffectiveFrom()))
                .findFirst();
        if (previous.isPresent()) {
            if (!newFrom.isAfter(previous.get().getEffectiveFrom())) {
                throw new BusinessException("Ngày hiệu lực mới phải sau ngày hiệu lực của mức giá liền trước");
            }
            previous.get().setEffectiveTo(newFrom.minusDays(1));
        }
        rate.setEffectiveFrom(newFrom);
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
