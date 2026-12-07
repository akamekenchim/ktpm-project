package com.bluemoon.bluemoon_backend.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.bluemoon.bluemoon_backend.dto.payment.AddPaymentRequest;
import com.bluemoon.bluemoon_backend.dto.payment.PaymentResponse;
import com.bluemoon.bluemoon_backend.entity.Charge;
import com.bluemoon.bluemoon_backend.entity.Payment;
import com.bluemoon.bluemoon_backend.entity.UserAccount;
import com.bluemoon.bluemoon_backend.exception.BusinessException;
import com.bluemoon.bluemoon_backend.exception.NotFoundException;
import com.bluemoon.bluemoon_backend.repository.PaymentRepository;

/** PaymentService -> PaymentRepository, ChargeService, UserAccountService (một chiều). */
@Service
public class PaymentService {
    private final PaymentRepository paymentRepo;
    private final ChargeService chargeService;
    private final UserAccountService userAccountService;

    public PaymentService(PaymentRepository paymentRepo, ChargeService chargeService,
            UserAccountService userAccountService){
        this.paymentRepo = paymentRepo;
        this.chargeService = chargeService;
        this.userAccountService = userAccountService;
    }

    @Transactional
    /** username: người đang đăng nhập (từ token) -> collected_by. */
    public PaymentResponse add(AddPaymentRequest req, String username){
        Charge charge = chargeService.getEntityById(req.chargeId());
        UserAccount collector = userAccountService.getEntityByUsername(username);

        long due = charge.getAmountDue() == null ? 0L : charge.getAmountDue();
        long remaining = due - paymentRepo.sumPaidByCharge(charge.getChargeId());
        if(req.amount() > remaining){
            throw new BusinessException("Số tiền nộp vượt quá số còn phải nộp của công nợ");
        }

        Payment p = new Payment();
        p.setCharge(charge);
        p.setAmount(req.amount());
        p.setMethod(req.method());
        p.setPaidAt(req.paidAt() == null ? LocalDateTime.now() : req.paidAt());
        p.setNote(req.note());
        p.setCollectedBy(collector);
        p = paymentRepo.save(p);
        // Số biên lai sinh sau khi có id; entity đang được quản lý nên dirty checking sẽ ghi lại.
        p.setReceiptNo(String.format("PT%08d", p.getPaymentId()));
        return PaymentResponse.from(p, remaining - req.amount());
    }

    @Transactional(readOnly = true)
    public List<PaymentResponse> getByCharge(int chargeId){
        chargeService.getEntityById(chargeId);
        List<Payment> payments = paymentRepo.findByCharge_ChargeIdOrderByPaidAtDesc(chargeId);
        Map<Integer, List<Payment>> byCharge = new HashMap<>();
        byCharge.put(chargeId, payments);
        return toResponses(payments, byCharge);
    }

    @Transactional(readOnly = true)
    public List<PaymentResponse> getByHousehold(int householdId){
        return toResponses(paymentRepo.findByCharge_Household_HouseholdIdOrderByPaidAtDesc(householdId));
    }

    @Transactional(readOnly = true)
    public PaymentResponse getByReceipt(String receiptNo){
        Payment p = paymentRepo.findByReceiptNo(receiptNo).orElseThrow(() ->
            new NotFoundException("Không tìm thấy phiếu thu với số biên lai đã cho")
        );
        return toResponses(List.of(p)).get(0);
    }

    /** Nửa mở [from, to). */
    @Transactional(readOnly = true)
    public List<PaymentResponse> getBetween(LocalDateTime from, LocalDateTime to){
        if(from == null || to == null || !from.isBefore(to)){
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Thời điểm bắt đầu phải trước thời điểm kết thúc");
        }
        return toResponses(paymentRepo.findByPaidAtGreaterThanEqualAndPaidAtLessThanOrderByPaidAtAsc(from, to));
    }

    /**
     * remainingAfter = amountDue - tổng amount của các payment cùng charge có paymentId <= payment này
     * (thứ tự ghi, không dùng paidAt vì paidAt có thể nhập lùi). Mỗi charge chỉ truy vấn một lần.
     */
    private List<PaymentResponse> toResponses(List<Payment> payments){
        return toResponses(payments, new HashMap<>());
    }

    private List<PaymentResponse> toResponses(List<Payment> payments, Map<Integer, List<Payment>> byCharge){
        List<PaymentResponse> result = new ArrayList<>();
        for(Payment p : payments){
            Charge c = p.getCharge();
            List<Payment> all = byCharge.computeIfAbsent(c.getChargeId(),
                    id -> paymentRepo.findByCharge_ChargeIdOrderByPaidAtDesc(id));
            long due = c.getAmountDue() == null ? 0L : c.getAmountDue();
            long paidUpToThis = all.stream()
                    .filter(q -> q.getPaymentId() <= p.getPaymentId())
                    .mapToLong(Payment::getAmount).sum();
            result.add(PaymentResponse.from(p, due - paidUpToThis));
        }
        return result;
    }
}
