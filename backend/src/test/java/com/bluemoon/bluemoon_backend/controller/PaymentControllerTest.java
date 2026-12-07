package com.bluemoon.bluemoon_backend.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

import com.bluemoon.bluemoon_backend.config.SecurityConfig;
import com.bluemoon.bluemoon_backend.dto.payment.AddPaymentRequest;
import com.bluemoon.bluemoon_backend.dto.payment.PaymentResponse;
import com.bluemoon.bluemoon_backend.exception.BusinessException;
import com.bluemoon.bluemoon_backend.exception.NotFoundException;
import com.bluemoon.bluemoon_backend.security.HouseholdAccess;
import com.bluemoon.bluemoon_backend.service.PaymentService;

/** Test tầng web của Payment, gồm @PreAuthorize với bean householdAccess (mock đúng tên). */
@WebMvcTest(PaymentController.class)
@Import(SecurityConfig.class)
@WithMockUser(username = "admin", roles = "ADMIN")
class PaymentControllerTest {

    @Autowired MockMvc mvc;

    @MockitoBean PaymentService paymentService;
    @MockitoBean(name = "householdAccess") HouseholdAccess householdAccess;

    static final PaymentResponse PAYMENT = new PaymentResponse(
            12, "PT00000012", 5, 1, "H01", "Phi dich vu", LocalDate.of(2024, 6, 1),
            200_000L, "CASH", LocalDateTime.of(2024, 6, 5, 9, 0), "ghi chu", 220_000L, "admin");

    static final String ADD_BODY = """
            {"chargeId":5,"amount":200000,"method":"CASH","note":"ghi chu"}
            """;

    // ---------------- POST /api/payments ----------------

    @Test
    void add_valid_returns201WithReceiptNo() throws Exception {
        when(paymentService.add(any(AddPaymentRequest.class), eq("admin"))).thenReturn(PAYMENT);

        mvc.perform(post("/api/payments").contentType(MediaType.APPLICATION_JSON).content(ADD_BODY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.receiptNo").value("PT00000012"))
                .andExpect(jsonPath("$.remainingAfter").value(220000))
                .andExpect(jsonPath("$.collectedByUsername").value("admin"));

        verify(paymentService).add(new AddPaymentRequest(5, 200_000L, "CASH", null, "ghi chu"), "admin");
    }

    @Test
    @WithMockUser(username = "kim", roles = "ADMIN")
    void add_collectedByIsLoggedInUser_notFromBody() throws Exception {
        when(paymentService.add(any(), anyString())).thenReturn(PAYMENT);

        mvc.perform(post("/api/payments").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"chargeId":5,"amount":1,"method":"CASH","collectedBy":999,"receiptNo":"PT99999999"}
                                """))
                .andExpect(status().isCreated());

        ArgumentCaptor<String> user = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<AddPaymentRequest> body = ArgumentCaptor.forClass(AddPaymentRequest.class);
        verify(paymentService).add(body.capture(), user.capture());
        assertThat(user.getValue()).isEqualTo("kim");
        assertThat(body.getValue()).isEqualTo(new AddPaymentRequest(5, 1L, "CASH", null, null));
    }

    @Test
    void add_zeroAmount_returns400() throws Exception {
        mvc.perform(post("/api/payments").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"chargeId":5,"amount":0,"method":"CASH"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.amount").exists());

        verify(paymentService, never()).add(any(), anyString());
    }

    @Test
    void add_methodQr_returns400() throws Exception {
        mvc.perform(post("/api/payments").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"chargeId":5,"amount":1,"method":"QR"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.method").exists());
    }

    @Test
    void add_bankTransfer_isAccepted() throws Exception {
        when(paymentService.add(any(), anyString())).thenReturn(PAYMENT);

        mvc.perform(post("/api/payments").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"chargeId":5,"amount":1,"method":"BANK_TRANSFER"}
                                """))
                .andExpect(status().isCreated());
    }

    @Test
    void add_futurePaidAt_returns400() throws Exception {
        mvc.perform(post("/api/payments").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"chargeId":5,"amount":1,"method":"CASH","paidAt":"2999-01-01T00:00:00"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.paidAt").exists());
    }

    @Test
    void add_missingFields_returns400() throws Exception {
        mvc.perform(post("/api/payments").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.chargeId").exists())
                .andExpect(jsonPath("$.fieldErrors.amount").exists())
                .andExpect(jsonPath("$.fieldErrors.method").exists());
    }

    @Test
    void add_overpay_returns409() throws Exception {
        when(paymentService.add(any(), anyString())).thenThrow(new BusinessException("exceeds remaining"));

        mvc.perform(post("/api/payments").contentType(MediaType.APPLICATION_JSON).content(ADD_BODY))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("exceeds remaining"));
    }

    @Test
    void add_unknownCharge_returns404() throws Exception {
        when(paymentService.add(any(), anyString())).thenThrow(new NotFoundException("no charge"));

        mvc.perform(post("/api/payments").contentType(MediaType.APPLICATION_JSON).content(ADD_BODY))
                .andExpect(status().isNotFound());
    }

    // ---------------- GET /api/payments?from=&to= ----------------

    @Test
    void getBetween_parsesIsoDateTimes() throws Exception {
        LocalDateTime from = LocalDateTime.of(2024, 6, 1, 0, 0);
        LocalDateTime to = LocalDateTime.of(2024, 7, 1, 0, 0);
        when(paymentService.getBetween(from, to)).thenReturn(List.of(PAYMENT));

        mvc.perform(get("/api/payments").param("from", "2024-06-01T00:00:00").param("to", "2024-07-01T00:00:00"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        verify(paymentService).getBetween(from, to);
    }

    @Test
    void getBetween_fromNotBeforeTo_returns400() throws Exception {
        LocalDateTime t = LocalDateTime.of(2024, 6, 1, 0, 0);
        when(paymentService.getBetween(t, t))
                .thenThrow(new ResponseStatusException(HttpStatus.BAD_REQUEST, "from must be before to"));

        mvc.perform(get("/api/payments").param("from", "2024-06-01T00:00:00").param("to", "2024-06-01T00:00:00"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getBetween_missingParam_returns400() throws Exception {
        mvc.perform(get("/api/payments").param("from", "2024-06-01T00:00:00")).andExpect(status().isBadRequest());
    }

    @Test
    void getBetween_malformedDate_returns400() throws Exception {
        mvc.perform(get("/api/payments").param("from", "hom-qua").param("to", "2024-07-01T00:00:00"))
                .andExpect(status().isBadRequest());
    }

    // ---------------- GET receipt ----------------

    @Test
    void getByReceipt_admin_returns200() throws Exception {
        when(paymentService.getByReceipt("PT00000012")).thenReturn(PAYMENT);

        mvc.perform(get("/api/payments/receipt/PT00000012"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paymentId").value(12));
    }

    @Test
    void getByReceipt_notFound_returns404() throws Exception {
        when(paymentService.getByReceipt("PT99999999")).thenThrow(new NotFoundException("no receipt"));

        mvc.perform(get("/api/payments/receipt/PT99999999")).andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(username = "cudan", roles = "RESIDENT")
    void getByReceipt_residentWithOwnReceipt_returns200() throws Exception {
        when(householdAccess.canViewReceipt(eq("PT00000012"), any())).thenReturn(true);
        when(paymentService.getByReceipt("PT00000012")).thenReturn(PAYMENT);

        mvc.perform(get("/api/payments/receipt/PT00000012")).andExpect(status().isOk());
    }

    @Test
    @WithMockUser(username = "cudan", roles = "RESIDENT")
    void getByReceipt_residentWithAnotherHouseholdsReceipt_returns403() throws Exception {
        when(householdAccess.canViewReceipt(eq("PT00000099"), any())).thenReturn(false);

        mvc.perform(get("/api/payments/receipt/PT00000099")).andExpect(status().isForbidden());

        verify(paymentService, never()).getByReceipt(anyString());
    }

    // ---------------- GET /api/charges/{id}/payments ----------------

    @Test
    void getByCharge_admin_returns200() throws Exception {
        when(paymentService.getByCharge(5)).thenReturn(List.of(PAYMENT));

        mvc.perform(get("/api/charges/5/payments"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].receiptNo").value("PT00000012"));
    }

    @Test
    void getByCharge_unknownCharge_returns404() throws Exception {
        when(paymentService.getByCharge(99)).thenThrow(new NotFoundException("no charge"));

        mvc.perform(get("/api/charges/99/payments")).andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(username = "cudan", roles = "RESIDENT")
    void getByCharge_residentOwnCharge_returns200() throws Exception {
        when(householdAccess.canViewCharge(eq(5), any())).thenReturn(true);
        when(paymentService.getByCharge(5)).thenReturn(List.of(PAYMENT));

        mvc.perform(get("/api/charges/5/payments")).andExpect(status().isOk());
    }

    @Test
    @WithMockUser(username = "cudan", roles = "RESIDENT")
    void getByCharge_residentOtherCharge_returns403() throws Exception {
        when(householdAccess.canViewCharge(eq(6), any())).thenReturn(false);

        mvc.perform(get("/api/charges/6/payments")).andExpect(status().isForbidden());

        verify(paymentService, never()).getByCharge(anyInt());
    }

    // ---------------- GET /api/households/{id}/payments ----------------

    @Test
    void getByHousehold_admin_returns200() throws Exception {
        when(paymentService.getByHousehold(1)).thenReturn(List.of(PAYMENT));

        mvc.perform(get("/api/households/1/payments"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].householdCode").value("H01"));
    }

    @Test
    @WithMockUser(username = "cudan", roles = "RESIDENT")
    void getByHousehold_residentOwnHousehold_returns200() throws Exception {
        when(householdAccess.canViewHousehold(eq(1), any())).thenReturn(true);
        when(paymentService.getByHousehold(1)).thenReturn(List.of(PAYMENT));

        mvc.perform(get("/api/households/1/payments")).andExpect(status().isOk());
    }

    @Test
    @WithMockUser(username = "cudan", roles = "RESIDENT")
    void getByHousehold_residentOtherHousehold_returns403() throws Exception {
        when(householdAccess.canViewHousehold(eq(2), any())).thenReturn(false);

        mvc.perform(get("/api/households/2/payments")).andExpect(status().isForbidden());

        verify(paymentService, never()).getByHousehold(anyInt());
    }

    // ---------------- RESIDENT không được ghi nhận / liệt kê toàn bộ ----------------

    @Test
    @WithMockUser(roles = "RESIDENT")
    void resident_cannotAddPaymentOrListAll_returns403() throws Exception {
        mvc.perform(post("/api/payments").contentType(MediaType.APPLICATION_JSON).content(ADD_BODY))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/payments").param("from", "2024-06-01T00:00:00").param("to", "2024-07-01T00:00:00"))
                .andExpect(status().isForbidden());
        verify(paymentService, never()).add(any(), anyString());
    }

    // ---------------- Không sửa, không xóa payment ----------------

    @Test
    void noUpdateOrDeleteEndpoints() throws Exception {
        mvc.perform(delete("/api/payments/12")).andExpect(status().isNotFound());
        mvc.perform(patch("/api/payments/12").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isNotFound());
        mvc.perform(put("/api/payments/12").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isNotFound());
    }
}
