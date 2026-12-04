package com.bluemoon.bluemoon_backend.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.bluemoon.bluemoon_backend.dto.charge.AddManualChargeRequest;
import com.bluemoon.bluemoon_backend.dto.charge.ChargeResponse;
import com.bluemoon.bluemoon_backend.dto.charge.GenerateChargesRequest;
import com.bluemoon.bluemoon_backend.dto.charge.GenerateChargesResult;
import com.bluemoon.bluemoon_backend.dto.charge.UpdateChargeRequest;
import com.bluemoon.bluemoon_backend.entity.Charge;
import com.bluemoon.bluemoon_backend.entity.Fee;
import com.bluemoon.bluemoon_backend.entity.Household;
import com.bluemoon.bluemoon_backend.entity.UserAccount;
import com.bluemoon.bluemoon_backend.exception.BusinessException;
import com.bluemoon.bluemoon_backend.exception.NotFoundException;
import com.bluemoon.bluemoon_backend.repository.ChargeRepository;
import com.bluemoon.bluemoon_backend.repository.HouseholdRepository;
import com.bluemoon.bluemoon_backend.repository.PaymentRepository;

/**
 * Hướng inject (không vòng):
 *   ChargeService -> FeeService, FeeRateService (-> FeeService), VehicleService, UserAccountService
 *   ChargeService -> ChargeRepository, HouseholdRepository, PaymentRepository (chỉ đọc)
 *   PaymentService (sau này) -> ChargeService; không ai trong danh sách trên inject ChargeService.
 */
@Service
public class ChargeService {
    private final ChargeRepository chargeRepo;
    private final FeeService feeService;
    private final FeeRateService feeRateService;
    private final VehicleService vehicleService;
    private final HouseholdRepository householdRepo;
    private final PaymentRepository paymentRepo;
    private final UserAccountService userAccountService;

    public ChargeService(ChargeRepository chargeRepo, FeeService feeService, FeeRateService feeRateService,
            VehicleService vehicleService, HouseholdRepository householdRepo, PaymentRepository paymentRepo,
            UserAccountService userAccountService){
        this.chargeRepo = chargeRepo;
        this.feeService = feeService;
        this.feeRateService = feeRateService;
        this.vehicleService = vehicleService;
        this.householdRepo = householdRepo;
        this.paymentRepo = paymentRepo;
        this.userAccountService = userAccountService;
    }

    /** Sinh charge cho cả chung cư theo kỳ. Chạy lại nhiều lần không tạo trùng. */
    @Transactional
    public GenerateChargesResult generate(GenerateChargesRequest req, String username){
        LocalDate period = req.period();
        requireFirstDay(period);
        checkDueDate(period, req.dueDate());
        // Người tạo lấy từ token. Tra một lần trước vòng lặp: không thấy -> 404 trước khi sinh gì.
        UserAccount creator = userAccountService.getEntityByUsername(username);

        LocalDate end = period.withDayOfMonth(period.lengthOfMonth());
        List<Household> households = householdRepo.findResidingBetween(period, end);
        List<Fee> fees = feeService.findActiveBetween(period, end).stream()
                .filter(f -> "MANDATORY".equals(f.getFeeCategory()))
                .filter(f -> !"MANUAL".equals(f.getCalcMethod()))
                .toList();

        Set<String> skippedFees = new LinkedHashSet<>();
        List<Charge> toSave = new ArrayList<>();
        int skippedExisting = 0;

        for(Fee fee : fees){
            int feeId = fee.getFeeId();
            String method = fee.getCalcMethod();
            // Lấy đơn giá một lần cho mỗi khoản; dùng biến thể Optional (không @Transactional, không ném)
            Optional<Long> rateAll = Optional.empty();
            Optional<Long> rateMoto = Optional.empty();
            Optional<Long> rateCar = Optional.empty();
            if("PER_VEHICLE".equals(method)){
                rateMoto = feeRateService.findEffectiveAmount(feeId, "MOTORBIKE", period);
                rateCar = feeRateService.findEffectiveAmount(feeId, "CAR", period);
            } else if("PER_M2".equals(method) || "FIXED".equals(method)){
                rateAll = feeRateService.findEffectiveAmount(feeId, "ALL", period);
                if(rateAll.isEmpty()){
                    skippedFees.add(fee.getFeeName());
                    continue;
                }
            } else {
                continue; // calc_method lạ: không sinh
            }

            for(Household h : households){
                if(chargeRepo.existsByHousehold_HouseholdIdAndFee_FeeIdAndPeriod(h.getHouseholdId(), feeId, period)){
                    skippedExisting++;
                    continue;
                }
                long amount;
                if("PER_VEHICLE".equals(method)){
                    long motos = vehicleService.countActive(h.getHouseholdId(), "MOTORBIKE");
                    long cars = vehicleService.countActive(h.getHouseholdId(), "CAR");
                    // Chỉ coi là thiếu đơn giá khi hộ thật sự có xe loại đó
                    if((motos > 0 && rateMoto.isEmpty()) || (cars > 0 && rateCar.isEmpty())){
                        skippedFees.add(fee.getFeeName());
                        continue;
                    }
                    amount = motos * rateMoto.orElse(0L) + cars * rateCar.orElse(0L);
                    if(amount == 0){
                        continue; // hộ không có xe -> không có charge gửi xe
                    }
                } else if("PER_M2".equals(method)){
                    BigDecimal area = h.getApartment().getApartmentArea();
                    amount = area.multiply(BigDecimal.valueOf(rateAll.get()))
                            .setScale(0, RoundingMode.HALF_UP)
                            .longValueExact();
                } else {
                    amount = rateAll.get();
                }

                Charge c = new Charge();
                c.setHousehold(h);
                c.setFee(fee);
                c.setPeriod(period);
                c.setAmountDue(amount);
                c.setDueDate(req.dueDate());
                c.setCreatedBy(creator);
                toSave.add(c);
            }
        }

        if(!toSave.isEmpty()){
            chargeRepo.saveAll(toSave);
        }
        return new GenerateChargesResult(period, toSave.size(), skippedExisting, new ArrayList<>(skippedFees));
    }

    /** Nhập tay charge cho khoản MANUAL (điện, nước, internet; khoản tự nguyện khi hộ đóng). */
    @Transactional
    public ChargeResponse addManual(AddManualChargeRequest req, String username){
        LocalDate period = req.period();
        requireFirstDay(period);
        checkDueDate(period, req.dueDate());

        Fee fee = feeService.getEntityById(req.feeId());
        if(!"MANUAL".equals(fee.getCalcMethod())){
            throw new BusinessException("Only MANUAL fees can be entered by hand!");
        }
        if(!"ACTIVE".equals(fee.getStatus())){
            throw new BusinessException("This fee is not active!");
        }
        Household h = householdRepo.findById(req.householdId()).orElseThrow(() ->
            new NotFoundException("C-Cannot find the household with the given ID >_<")
        );
        LocalDate end = period.withDayOfMonth(period.lengthOfMonth());
        boolean residing = !h.getMoveInDate().isAfter(end)
                && (h.getMoveOutDate() == null || !h.getMoveOutDate().isBefore(period));
        if(!residing){
            throw new BusinessException("This household was not residing during this period!");
        }
        if(chargeRepo.existsByHousehold_HouseholdIdAndFee_FeeIdAndPeriod(h.getHouseholdId(), fee.getFeeId(), period)){
            throw new BusinessException("This household already has a charge for this fee and period!");
        }
        // Người tạo lấy từ token
        UserAccount creator = userAccountService.getEntityByUsername(username);

        Charge c = new Charge();
        c.setHousehold(h);
        c.setFee(fee);
        c.setPeriod(period);
        c.setAmountDue(req.amountDue());
        c.setDueDate(req.dueDate());
        c.setCreatedBy(creator);
        return ChargeResponse.from(chargeRepo.save(c), 0L);
    }

    /** Sửa số tiền / hạn nộp khi chưa có lần nộp nào. */
    @Transactional
    public ChargeResponse update(int chargeId, UpdateChargeRequest req){
        Charge c = getEntityById(chargeId);
        if(paymentRepo.sumPaidByCharge(chargeId) > 0){
            throw new BusinessException("Cannot edit a charge that already has payments!");
        }
        if(req.dueDate() != null){
            checkDueDate(c.getPeriod(), req.dueDate());
            c.setDueDate(req.dueDate());
        }
        if(req.amountDue() != null){
            if(req.amountDue() < 0){
                throw new BusinessException("Amount due cannot be negative!");
            }
            c.setAmountDue(req.amountDue());
        }
        return ChargeResponse.from(c, 0L);
    }

    @Transactional(readOnly = true)
    public List<ChargeResponse> getByHousehold(int householdId){
        if(!householdRepo.existsById(householdId)){
            throw new NotFoundException("C-Cannot find the household with the given ID >_<");
        }
        return toResponses(chargeRepo.findByHousehold_HouseholdIdOrderByPeriodDesc(householdId));
    }

    @Transactional(readOnly = true)
    public List<ChargeResponse> getByPeriod(LocalDate period){
        requireFirstDay(period);
        return toResponses(chargeRepo.findByPeriod(period));
    }

    @Transactional(readOnly = true)
    public List<ChargeResponse> getUnpaid(LocalDate period){
        requireFirstDay(period);
        return toResponses(chargeRepo.findUnpaidByPeriod(period));
    }

    @Transactional(readOnly = true)
    public List<ChargeResponse> getOverdue(LocalDate today){
        return toResponses(chargeRepo.findOverdueUnpaid(today));
    }

    /** Cho Payment. Không @Transactional: chạy trong transaction của caller. */
    public Charge getEntityById(int chargeId){
        return chargeRepo.findById(chargeId).orElseThrow(() ->
            new NotFoundException("C-Cannot find the charge with the given ID >_<")
        );
    }

    private List<ChargeResponse> toResponses(List<Charge> charges){
        return charges.stream()
                .map(c -> ChargeResponse.from(c, paymentRepo.sumPaidByCharge(c.getChargeId())))
                .toList();
    }

    /**
     * Quy tắc 1: period phải là ngày 1 -> 400. Với body thì DTO đã chặn (@AssertTrue);
     * với tham số query thì dùng ResponseStatusException (GlobalExceptionHandler.handleOther giữ mã 400).
     */
    private void requireFirstDay(LocalDate period){
        if(period == null || period.getDayOfMonth() != 1){
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "period must be the first day of a month");
        }
    }

    /** Quy tắc 5: dueDate, nếu có, không trước period -> 409. */
    private void checkDueDate(LocalDate period, LocalDate dueDate){
        if(dueDate != null && dueDate.isBefore(period)){
            throw new BusinessException("Due date cannot be before the period!");
        }
    }
}
