package com.bluemoon.bluemoon_backend.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.bluemoon.bluemoon_backend.dto.stats.CollectedResponse;
import com.bluemoon.bluemoon_backend.dto.stats.ContributionTableResponse;
import com.bluemoon.bluemoon_backend.dto.stats.ContributionTableResponse.FeeColumn;
import com.bluemoon.bluemoon_backend.dto.stats.ContributionTableResponse.Row;
import com.bluemoon.bluemoon_backend.dto.stats.FeeStatsResponse;
import com.bluemoon.bluemoon_backend.dto.stats.OverviewResponse;
import com.bluemoon.bluemoon_backend.dto.stats.PeriodStatsResponse;
import com.bluemoon.bluemoon_backend.entity.Charge;
import com.bluemoon.bluemoon_backend.entity.Fee;
import com.bluemoon.bluemoon_backend.entity.Household;
import com.bluemoon.bluemoon_backend.repository.ChargeRepository;
import com.bluemoon.bluemoon_backend.repository.PaymentRepository;

/**
 * Thống kê: chỉ đọc. Inject các service/repository khác để đọc; không service nào inject StatsService.
 */
@Service
@Transactional(readOnly = true)
public class StatsService {
    private static final int RATE_SCALE = 4;

    private final ApartmentService apartmentService;
    private final HouseholdService householdService;
    private final ResidentService residentService;
    private final FeeService feeService;
    private final ChargeRepository chargeRepo;
    private final PaymentRepository paymentRepo;

    public StatsService(ApartmentService apartmentService, HouseholdService householdService,
            ResidentService residentService, FeeService feeService,
            ChargeRepository chargeRepo, PaymentRepository paymentRepo){
        this.apartmentService = apartmentService;
        this.householdService = householdService;
        this.residentService = residentService;
        this.feeService = feeService;
        this.chargeRepo = chargeRepo;
        this.paymentRepo = paymentRepo;
    }

    /** Chức năng 1: tổng quan. */
    @Transactional(readOnly = true)
    public OverviewResponse overview(){
        return new OverviewResponse(
            apartmentService.countByStatus("VACANT"),
            apartmentService.countByStatus("OCCUPIED"),
            householdService.countByStatus("ACTIVE"),
            householdService.countByStatus("MOVED_OUT"),
            residentService.countByStatus("PERMANENT"),
            residentService.countByStatus("TEMPORARY"),
            residentService.countByStatus("ABSENT"),
            residentService.countByStatus("MOVED_OUT")
        );
    }

    /** Chức năng 2: theo kỳ. */
    @Transactional(readOnly = true)
    public PeriodStatsResponse period(LocalDate period){
        requireFirstDay(period);
        long due = chargeRepo.sumAmountDueByPeriod(period);
        long paid = paymentRepo.sumPaidByPeriod(period);
        long unpaid = chargeRepo.findUnpaidByPeriod(period).size();
        return new PeriodStatsResponse(period, due, paid, rate(paid, due), unpaid);
    }

    /** Chức năng 3: theo khoản thu, mọi kỳ hoặc một kỳ. */
    @Transactional(readOnly = true)
    public FeeStatsResponse fee(int feeId, LocalDate period){
        Fee f = feeService.getEntityById(feeId);
        long paid;
        if(period == null){
            paid = paymentRepo.sumPaidByFee(feeId);
        } else {
            requireFirstDay(period);
            paid = paymentRepo.sumPaidByFeeAndPeriod(feeId, period);
        }
        return new FeeStatsResponse(f.getFeeId(), f.getFeeName(), period, paid);
    }

    /**
     * Chức năng 4: bảng đóng góp. Dựng trong service từ findByPeriod + sumPaidByCharge
     * (mỗi cặp hộ-khoản-kỳ có tối đa 1 charge nhờ UNIQUE).
     */
    @Transactional(readOnly = true)
    public ContributionTableResponse contributions(LocalDate period){
        requireFirstDay(period);
        List<Charge> charges = chargeRepo.findByPeriod(period);

        Map<Integer, Fee> feeById = new HashMap<>();
        Map<Integer, Household> hhById = new HashMap<>();
        // householdId -> (feeId -> đã nộp)
        Map<Integer, Map<Integer, Long>> cells = new HashMap<>();
        for(Charge c : charges){
            Fee f = c.getFee();
            Household h = c.getHousehold();
            feeById.putIfAbsent(f.getFeeId(), f);
            hhById.putIfAbsent(h.getHouseholdId(), h);
            long paid = paymentRepo.sumPaidByCharge(c.getChargeId());
            cells.computeIfAbsent(h.getHouseholdId(), k -> new HashMap<>())
                 .merge(f.getFeeId(), paid, Long::sum);
        }

        List<Fee> fees = feeById.values().stream()
                .sorted(Comparator.comparing(Fee::getFeeName, Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(Fee::getFeeId))
                .toList();
        List<Household> households = hhById.values().stream()
                .sorted(Comparator.comparing(Household::getHouseholdCode, Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(Household::getHouseholdId))
                .toList();

        List<FeeColumn> columns = fees.stream().map(f -> new FeeColumn(f.getFeeId(), f.getFeeName())).toList();
        long[] colTotals = new long[fees.size()];
        long grand = 0;
        List<Row> rows = new ArrayList<>();
        for(Household h : households){
            Map<Integer, Long> byFee = cells.getOrDefault(h.getHouseholdId(), Map.of());
            List<Long> paid = new ArrayList<>(fees.size());
            long total = 0;
            for(int i = 0; i < fees.size(); i++){
                Long v = byFee.get(fees.get(i).getFeeId()); // null: hộ không có charge của khoản này
                paid.add(v);
                if(v != null){
                    total += v;
                    colTotals[i] += v;
                }
            }
            grand += total;
            rows.add(new Row(h.getHouseholdId(), h.getHouseholdCode(), paid, total));
        }
        List<Long> columnTotals = new ArrayList<>(fees.size());
        for(long t : colTotals) columnTotals.add(t);
        return new ContributionTableResponse(period, columns, rows, columnTotals, grand);
    }

    /** Chức năng 5: tổng thực thu trong [from, to). */
    @Transactional(readOnly = true)
    public CollectedResponse collected(LocalDateTime from, LocalDateTime to){
        if(from == null || to == null || !from.isBefore(to)){
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Thời điểm bắt đầu phải trước thời điểm kết thúc");
        }
        return new CollectedResponse(from, to, paymentRepo.sumPaidBetween(from, to));
    }

    /* utilities */
    static BigDecimal rate(long paid, long due){
        if(due == 0){
            return BigDecimal.ZERO.setScale(RATE_SCALE);
        }
        return BigDecimal.valueOf(paid).divide(BigDecimal.valueOf(due), RATE_SCALE, RoundingMode.HALF_UP);
    }

    /** period là tham số query: không phải ngày 1 -> 400 (handleOther giữ mã của ResponseStatusException). */
    private void requireFirstDay(LocalDate period){
        if(period == null || period.getDayOfMonth() != 1){
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Kỳ thu phải là ngày đầu tiên của tháng");
        }
    }
}
