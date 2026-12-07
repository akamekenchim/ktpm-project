package com.bluemoon.bluemoon_backend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.bluemoon.bluemoon_backend.dto.payment.AddPaymentRequest;
import com.bluemoon.bluemoon_backend.dto.payment.PaymentResponse;
import com.bluemoon.bluemoon_backend.entity.Charge;
import com.bluemoon.bluemoon_backend.entity.Fee;
import com.bluemoon.bluemoon_backend.entity.Household;
import com.bluemoon.bluemoon_backend.entity.Payment;
import com.bluemoon.bluemoon_backend.entity.UserAccount;
import com.bluemoon.bluemoon_backend.exception.BusinessException;
import com.bluemoon.bluemoon_backend.exception.NotFoundException;
import com.bluemoon.bluemoon_backend.repository.PaymentRepository;

/** Unit test PaymentService: repository và service phụ thuộc đều là mock. */
@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    @Mock PaymentRepository paymentRepo;
    @Mock ChargeService chargeService;
    @Mock UserAccountService userAccountService;
    @InjectMocks PaymentService service;

    static final LocalDate JUNE = LocalDate.of(2024, 6, 1);

    Charge charge;
    UserAccount collector;

    @BeforeEach
    void setUp() {
        Household h = new Household();
        h.setHouseholdId(1);
        h.setHouseholdCode("H01");
        Fee f = new Fee();
        f.setFeeId(10);
        f.setFeeName("Phi dich vu");
        charge = new Charge();
        charge.setChargeId(5);
        charge.setHousehold(h);
        charge.setFee(f);
        charge.setPeriod(JUNE);
        charge.setAmountDue(420_000L);
        collector = new UserAccount();
        collector.setUserId(3);
        collector.setUsername("admin");
    }

    AddPaymentRequest req(long amount, LocalDateTime paidAt) {
        return new AddPaymentRequest(5, amount, "CASH", paidAt, "ghi chu");
    }

    Payment payment(int id, long amount, LocalDateTime paidAt) {
        Payment p = new Payment();
        p.setPaymentId(id);
        p.setCharge(charge);
        p.setAmount(amount);
        p.setMethod("CASH");
        p.setPaidAt(paidAt);
        p.setReceiptNo(String.format("PT%08d", id));
        p.setCollectedBy(collector);
        return p;
    }

    void stubSaveWithIds(AtomicInteger seq) {
        when(paymentRepo.save(any(Payment.class))).thenAnswer(i -> {
            Payment p = i.getArgument(0);
            p.setPaymentId(seq.incrementAndGet());
            return p;
        });
    }

    @Nested
    class Add {

        @Test
        void validPayment_savesAndReturnsReceiptRemainingAndCollector() {
            when(chargeService.getEntityById(5)).thenReturn(charge);
            when(userAccountService.getEntityByUsername("admin")).thenReturn(collector);
            when(paymentRepo.sumPaidByCharge(5)).thenReturn(0L);
            stubSaveWithIds(new AtomicInteger(11));

            PaymentResponse res = service.add(req(200_000L, null), "admin");

            assertThat(res.paymentId()).isEqualTo(12);
            assertThat(res.receiptNo()).isEqualTo("PT00000012");
            assertThat(res.amount()).isEqualTo(200_000L);
            assertThat(res.remainingAfter()).isEqualTo(220_000L);
            assertThat(res.collectedByUsername()).isEqualTo("admin");
            assertThat(res.householdCode()).isEqualTo("H01");
            assertThat(res.feeName()).isEqualTo("Phi dich vu");
            assertThat(res.period()).isEqualTo(JUNE);
            assertThat(res.method()).isEqualTo("CASH");
        }

        @Test
        void twoPartialPayments_bothAccepted_chargeFullyPaid() {
            when(chargeService.getEntityById(5)).thenReturn(charge);
            when(userAccountService.getEntityByUsername("admin")).thenReturn(collector);
            when(paymentRepo.sumPaidByCharge(5)).thenReturn(0L, 200_000L);
            stubSaveWithIds(new AtomicInteger());

            PaymentResponse first = service.add(req(200_000L, null), "admin");
            PaymentResponse second = service.add(req(220_000L, null), "admin");

            assertThat(first.remainingAfter()).isEqualTo(220_000L);
            assertThat(second.remainingAfter()).isZero();
        }

        @Test
        void oneDongOverTheRemaining_throwsBusinessAndSavesNothing() {
            when(chargeService.getEntityById(5)).thenReturn(charge);
            when(userAccountService.getEntityByUsername("admin")).thenReturn(collector);
            when(paymentRepo.sumPaidByCharge(5)).thenReturn(420_000L - 100L);

            assertThatThrownBy(() -> service.add(req(101L, null), "admin")).isInstanceOf(BusinessException.class);
            verify(paymentRepo, never()).save(any());
        }

        @Test
        void exactlyTheRemaining_isAccepted() {
            when(chargeService.getEntityById(5)).thenReturn(charge);
            when(userAccountService.getEntityByUsername("admin")).thenReturn(collector);
            when(paymentRepo.sumPaidByCharge(5)).thenReturn(420_000L - 100L);
            stubSaveWithIds(new AtomicInteger());

            assertThat(service.add(req(100L, null), "admin").remainingAfter()).isZero();
        }

        @Test
        void paymentOnFullyPaidCharge_throwsBusiness() {
            when(chargeService.getEntityById(5)).thenReturn(charge);
            when(userAccountService.getEntityByUsername("admin")).thenReturn(collector);
            when(paymentRepo.sumPaidByCharge(5)).thenReturn(420_000L);

            assertThatThrownBy(() -> service.add(req(1L, null), "admin")).isInstanceOf(BusinessException.class);
        }

        @Test
        void unknownCharge_throwsNotFound() {
            when(chargeService.getEntityById(5)).thenThrow(new NotFoundException("no charge"));

            assertThatThrownBy(() -> service.add(req(1L, null), "admin")).isInstanceOf(NotFoundException.class);
            verify(paymentRepo, never()).save(any());
        }

        @Test
        void unknownCollector_throwsNotFound() {
            when(chargeService.getEntityById(5)).thenReturn(charge);
            when(userAccountService.getEntityByUsername("ghost")).thenThrow(new NotFoundException("no user"));

            assertThatThrownBy(() -> service.add(req(1L, null), "ghost")).isInstanceOf(NotFoundException.class);
            verify(paymentRepo, never()).save(any());
        }

        @Test
        void collectedByComesFromUsername() {
            UserAccount kim = new UserAccount();
            kim.setUsername("kim");
            when(chargeService.getEntityById(5)).thenReturn(charge);
            when(userAccountService.getEntityByUsername("kim")).thenReturn(kim);
            when(paymentRepo.sumPaidByCharge(5)).thenReturn(0L);
            stubSaveWithIds(new AtomicInteger());

            service.add(req(1L, null), "kim");

            ArgumentCaptor<Payment> saved = ArgumentCaptor.forClass(Payment.class);
            verify(paymentRepo).save(saved.capture());
            assertThat(saved.getValue().getCollectedBy()).isSameAs(kim);
        }

        @Test
        void missingPaidAt_defaultsToNow() {
            when(chargeService.getEntityById(5)).thenReturn(charge);
            when(userAccountService.getEntityByUsername("admin")).thenReturn(collector);
            when(paymentRepo.sumPaidByCharge(5)).thenReturn(0L);
            stubSaveWithIds(new AtomicInteger());
            LocalDateTime before = LocalDateTime.now();

            PaymentResponse res = service.add(req(1L, null), "admin");

            assertThat(res.paidAt()).isBetween(before, LocalDateTime.now());
        }

        @Test
        void givenPaidAt_isKept() {
            LocalDateTime givenTime = LocalDateTime.of(2024, 6, 30, 23, 59, 59);
            when(chargeService.getEntityById(5)).thenReturn(charge);
            when(userAccountService.getEntityByUsername("admin")).thenReturn(collector);
            when(paymentRepo.sumPaidByCharge(5)).thenReturn(0L);
            stubSaveWithIds(new AtomicInteger());

            assertThat(service.add(req(1L, givenTime), "admin").paidAt()).isEqualTo(givenTime);
        }

        @Test
        void twoConsecutivePayments_haveDifferentReceiptsMatchingPattern() {
            when(chargeService.getEntityById(5)).thenReturn(charge);
            when(userAccountService.getEntityByUsername("admin")).thenReturn(collector);
            when(paymentRepo.sumPaidByCharge(5)).thenReturn(0L);
            stubSaveWithIds(new AtomicInteger());

            String r1 = service.add(req(1L, null), "admin").receiptNo();
            String r2 = service.add(req(1L, null), "admin").receiptNo();

            assertThat(r1).matches("PT\\d{8}");
            assertThat(r2).matches("PT\\d{8}");
            assertThat(r1).isNotEqualTo(r2);
            assertThat(r1).isEqualTo("PT00000001");
            assertThat(r2).isEqualTo("PT00000002");
        }

        @Test
        void nullAmountDueOnCharge_isTreatedAsZero_soAnyPaymentIsRejected() {
            charge.setAmountDue(null);
            when(chargeService.getEntityById(5)).thenReturn(charge);
            when(userAccountService.getEntityByUsername("admin")).thenReturn(collector);
            when(paymentRepo.sumPaidByCharge(5)).thenReturn(0L);

            assertThatThrownBy(() -> service.add(req(1L, null), "admin")).isInstanceOf(BusinessException.class);
        }
    }

    @Nested
    class Queries {

        @Test
        void getByCharge_computesRemainingAfterByWriteOrder() {
            Payment p1 = payment(1, 200_000L, LocalDateTime.of(2024, 6, 5, 9, 0));
            Payment p2 = payment(2, 220_000L, LocalDateTime.of(2024, 6, 20, 9, 0));
            when(chargeService.getEntityById(5)).thenReturn(charge);
            when(paymentRepo.findByCharge_ChargeIdOrderByPaidAtDesc(5)).thenReturn(List.of(p2, p1));

            List<PaymentResponse> list = service.getByCharge(5);

            assertThat(list).extracting(PaymentResponse::paymentId).containsExactly(2, 1);
            assertThat(list).extracting(PaymentResponse::remainingAfter).containsExactly(0L, 220_000L);
        }

        @Test
        void getByCharge_unknownCharge_throwsNotFound() {
            when(chargeService.getEntityById(5)).thenThrow(new NotFoundException("no charge"));
            assertThatThrownBy(() -> service.getByCharge(5)).isInstanceOf(NotFoundException.class);
        }

        @Test
        void getByHousehold_delegatesToRepository() {
            Payment p1 = payment(1, 200_000L, LocalDateTime.of(2024, 6, 5, 9, 0));
            when(paymentRepo.findByCharge_Household_HouseholdIdOrderByPaidAtDesc(1)).thenReturn(List.of(p1));
            when(paymentRepo.findByCharge_ChargeIdOrderByPaidAtDesc(5)).thenReturn(List.of(p1));

            List<PaymentResponse> list = service.getByHousehold(1);

            assertThat(list).hasSize(1);
            assertThat(list.get(0).householdCode()).isEqualTo("H01");
            assertThat(list.get(0).remainingAfter()).isEqualTo(220_000L);
        }

        @Test
        void getByReceipt_foundAndMissing() {
            Payment p1 = payment(1, 200_000L, LocalDateTime.of(2024, 6, 5, 9, 0));
            when(paymentRepo.findByReceiptNo("PT00000001")).thenReturn(Optional.of(p1));
            when(paymentRepo.findByReceiptNo("PT99999999")).thenReturn(Optional.empty());
            when(paymentRepo.findByCharge_ChargeIdOrderByPaidAtDesc(5)).thenReturn(List.of(p1));

            assertThat(service.getByReceipt("PT00000001").receiptNo()).isEqualTo("PT00000001");
            assertThatThrownBy(() -> service.getByReceipt("PT99999999")).isInstanceOf(NotFoundException.class);
        }

        @Test
        void getBetween_isHalfOpen_juneAndJulyBoundaries() {
            // 23:59:59 ngày 30/6 thuộc tháng 6 ([1/6, 1/7)); 00:00 ngày 1/7 thuộc tháng 7 ([1/7, 1/8))
            LocalDateTime jun1 = LocalDateTime.of(2024, 6, 1, 0, 0);
            LocalDateTime jul1 = LocalDateTime.of(2024, 7, 1, 0, 0);
            LocalDateTime aug1 = LocalDateTime.of(2024, 8, 1, 0, 0);
            Payment lastSecondOfJune = payment(1, 100L, LocalDateTime.of(2024, 6, 30, 23, 59, 59));
            Payment firstSecondOfJuly = payment(2, 100L, jul1);
            when(paymentRepo.findByPaidAtGreaterThanEqualAndPaidAtLessThanOrderByPaidAtAsc(jun1, jul1))
                    .thenReturn(List.of(lastSecondOfJune));
            when(paymentRepo.findByPaidAtGreaterThanEqualAndPaidAtLessThanOrderByPaidAtAsc(jul1, aug1))
                    .thenReturn(List.of(firstSecondOfJuly));
            when(paymentRepo.findByCharge_ChargeIdOrderByPaidAtDesc(5))
                    .thenReturn(List.of(firstSecondOfJuly, lastSecondOfJune));

            assertThat(service.getBetween(jun1, jul1)).extracting(PaymentResponse::paymentId).containsExactly(1);
            assertThat(service.getBetween(jul1, aug1)).extracting(PaymentResponse::paymentId).containsExactly(2);
        }

        @Test
        void getBetween_fromNotBeforeTo_returns400() {
            LocalDateTime t = LocalDateTime.of(2024, 6, 1, 0, 0);

            assertThatThrownBy(() -> service.getBetween(t, t)).isInstanceOfSatisfying(ResponseStatusException.class,
                    e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST));
            assertThatThrownBy(() -> service.getBetween(t.plusDays(1), t)).isInstanceOf(ResponseStatusException.class);
            assertThatThrownBy(() -> service.getBetween(null, t)).isInstanceOf(ResponseStatusException.class);
        }
    }
}
