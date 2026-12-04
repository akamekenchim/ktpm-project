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
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.bluemoon.bluemoon_backend.config.SecurityConfig;
import com.bluemoon.bluemoon_backend.dto.charge.AddManualChargeRequest;
import com.bluemoon.bluemoon_backend.dto.charge.ChargeResponse;
import com.bluemoon.bluemoon_backend.dto.charge.GenerateChargesRequest;
import com.bluemoon.bluemoon_backend.dto.charge.GenerateChargesResult;
import com.bluemoon.bluemoon_backend.dto.charge.UpdateChargeRequest;
import com.bluemoon.bluemoon_backend.exception.BusinessException;
import com.bluemoon.bluemoon_backend.exception.NotFoundException;
import com.bluemoon.bluemoon_backend.security.HouseholdAccess;
import com.bluemoon.bluemoon_backend.service.ChargeService;

/**
 * Test tầng web của Charge: URL, mã HTTP, binding, @Valid, created_by từ token và @PreAuthorize
 * (bean householdAccess được mock đúng tên).
 */
@WebMvcTest(ChargeController.class)
@Import(SecurityConfig.class)
@WithMockUser(username = "admin", roles = "ADMIN")
class ChargeControllerTest {

    @Autowired MockMvc mvc;

    @MockitoBean ChargeService chargeService;
    @MockitoBean(name = "householdAccess") HouseholdAccess householdAccess;

    static final LocalDate JUNE = LocalDate.of(2024, 6, 1);

    static final ChargeResponse CHARGE = new ChargeResponse(
            5, 1, "H01", 10, "Phi dich vu", JUNE, 420_000L, LocalDate.of(2024, 6, 15),
            LocalDateTime.of(2024, 6, 1, 8, 0), 3, 200_000L, 220_000L);

    // ---------------- POST /api/charges/generate ----------------

    @Test
    void generate_valid_returns200WithResult_andUsernameFromToken() throws Exception {
        when(chargeService.generate(any(GenerateChargesRequest.class), eq("admin")))
                .thenReturn(new GenerateChargesResult(JUNE, 12, 3, List.of("Phi quan ly")));

        mvc.perform(post("/api/charges/generate").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"period":"2024-06-01","dueDate":"2024-06-15"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.created").value(12))
                .andExpect(jsonPath("$.skippedExisting").value(3))
                .andExpect(jsonPath("$.skippedFees[0]").value("Phi quan ly"));

        verify(chargeService).generate(new GenerateChargesRequest(JUNE, LocalDate.of(2024, 6, 15)), "admin");
    }

    @Test
    @WithMockUser(username = "kim", roles = "ADMIN")
    void generate_usesLoggedInUsername_ignoresCreatedByInBody() throws Exception {
        when(chargeService.generate(any(), anyString()))
                .thenReturn(new GenerateChargesResult(JUNE, 0, 0, List.of()));

        mvc.perform(post("/api/charges/generate").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"period":"2024-06-01","createdBy":999}
                                """))
                .andExpect(status().isOk());

        ArgumentCaptor<String> user = ArgumentCaptor.forClass(String.class);
        verify(chargeService).generate(any(), user.capture());
        assertThat(user.getValue()).isEqualTo("kim");
    }

    @Test
    void generate_periodNotFirstDay_returns400() throws Exception {
        mvc.perform(post("/api/charges/generate").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"period":"2024-06-15"}
                                """))
                .andExpect(status().isBadRequest());

        verify(chargeService, never()).generate(any(), anyString());
    }

    @Test
    void generate_missingPeriod_returns400() throws Exception {
        mvc.perform(post("/api/charges/generate").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.period").exists());
    }

    @Test
    void generate_dueDateBeforePeriod_returns409() throws Exception {
        when(chargeService.generate(any(), anyString())).thenThrow(new BusinessException("due before period"));

        mvc.perform(post("/api/charges/generate").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"period":"2024-06-01","dueDate":"2024-05-01"}
                                """))
                .andExpect(status().isConflict());
    }

    // ---------------- POST /api/charges (nhập tay) ----------------

    @Test
    void addManual_valid_returns201() throws Exception {
        when(chargeService.addManual(any(AddManualChargeRequest.class), eq("admin"))).thenReturn(CHARGE);

        mvc.perform(post("/api/charges").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"householdId":1,"feeId":10,"period":"2024-06-01","amountDue":420000,
                                 "dueDate":"2024-06-15"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.chargeId").value(5))
                .andExpect(jsonPath("$.remaining").value(220000));

        verify(chargeService).addManual(
                new AddManualChargeRequest(1, 10, JUNE, 420_000L, LocalDate.of(2024, 6, 15)), "admin");
    }

    @Test
    void addManual_missingFields_returns400() throws Exception {
        mvc.perform(post("/api/charges").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.householdId").exists())
                .andExpect(jsonPath("$.fieldErrors.feeId").exists())
                .andExpect(jsonPath("$.fieldErrors.period").exists())
                .andExpect(jsonPath("$.fieldErrors.amountDue").exists());
    }

    @Test
    void addManual_negativeAmount_returns400() throws Exception {
        mvc.perform(post("/api/charges").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"householdId":1,"feeId":10,"period":"2024-06-01","amountDue":-1}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.amountDue").exists());
    }

    @Test
    void addManual_periodNotFirstDay_returns400() throws Exception {
        mvc.perform(post("/api/charges").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"householdId":1,"feeId":10,"period":"2024-06-15","amountDue":1}
                                """))
                .andExpect(status().isBadRequest());

        verify(chargeService, never()).addManual(any(), anyString());
    }

    @Test
    void addManual_duplicate_returns409() throws Exception {
        when(chargeService.addManual(any(), anyString())).thenThrow(new BusinessException("duplicate"));

        mvc.perform(post("/api/charges").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"householdId":1,"feeId":10,"period":"2024-06-01","amountDue":1}
                                """))
                .andExpect(status().isConflict());
    }

    @Test
    void addManual_unknownHousehold_returns404() throws Exception {
        when(chargeService.addManual(any(), anyString())).thenThrow(new NotFoundException("no household"));

        mvc.perform(post("/api/charges").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"householdId":99,"feeId":10,"period":"2024-06-01","amountDue":1}
                                """))
                .andExpect(status().isNotFound());
    }

    // ---------------- PATCH /api/charges/{id} ----------------

    @Test
    void update_valid_returns200() throws Exception {
        when(chargeService.update(eq(5), any(UpdateChargeRequest.class))).thenReturn(CHARGE);

        mvc.perform(patch("/api/charges/5").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"amountDue":500000,"dueDate":"2024-06-25"}
                                """))
                .andExpect(status().isOk());

        verify(chargeService).update(5, new UpdateChargeRequest(500_000L, LocalDate.of(2024, 6, 25)));
    }

    @Test
    void update_negativeAmount_returns400() throws Exception {
        mvc.perform(patch("/api/charges/5").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"amountDue":-5}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.amountDue").exists());

        verify(chargeService, never()).update(anyInt(), any());
    }

    @Test
    void update_chargeWithPayments_returns409() throws Exception {
        when(chargeService.update(eq(5), any())).thenThrow(new BusinessException("has payments"));

        mvc.perform(patch("/api/charges/5").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"amountDue":1}
                                """))
                .andExpect(status().isConflict());
    }

    @Test
    void update_notFound_returns404() throws Exception {
        when(chargeService.update(eq(99), any())).thenThrow(new NotFoundException("no charge"));

        mvc.perform(patch("/api/charges/99").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isNotFound());
    }

    // ---------------- GET danh sách ----------------

    @Test
    void getByPeriod_returnsList() throws Exception {
        when(chargeService.getByPeriod(JUNE)).thenReturn(List.of(CHARGE));

        mvc.perform(get("/api/charges").param("period", "2024-06-01"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].householdCode").value("H01"))
                .andExpect(jsonPath("$[0].paidAmount").value(200000));
    }

    @Test
    void getByPeriod_missingParam_returns400() throws Exception {
        mvc.perform(get("/api/charges")).andExpect(status().isBadRequest());
    }

    @Test
    void getByPeriod_malformedDate_returns400() throws Exception {
        mvc.perform(get("/api/charges").param("period", "06/2024")).andExpect(status().isBadRequest());
    }

    @Test
    void getByPeriod_notFirstDay_returns400() throws Exception {
        when(chargeService.getByPeriod(LocalDate.of(2024, 6, 15)))
                .thenThrow(new ResponseStatusException(HttpStatus.BAD_REQUEST, "period must be first day"));

        mvc.perform(get("/api/charges").param("period", "2024-06-15")).andExpect(status().isBadRequest());
    }

    @Test
    void getUnpaid_returnsList() throws Exception {
        when(chargeService.getUnpaid(JUNE)).thenReturn(List.of(CHARGE));

        mvc.perform(get("/api/charges/unpaid").param("period", "2024-06-01"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].remaining").value(220000));
    }

    @Test
    void getUnpaid_notFirstDay_returns400() throws Exception {
        when(chargeService.getUnpaid(LocalDate.of(2024, 6, 15)))
                .thenThrow(new ResponseStatusException(HttpStatus.BAD_REQUEST, "period must be first day"));

        mvc.perform(get("/api/charges/unpaid").param("period", "2024-06-15")).andExpect(status().isBadRequest());
    }

    @Test
    void getOverdue_usesTodayAsReferenceDate() throws Exception {
        when(chargeService.getOverdue(any(LocalDate.class))).thenReturn(List.of(CHARGE));

        mvc.perform(get("/api/charges/overdue"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        verify(chargeService).getOverdue(LocalDate.now());
    }

    // ---------------- GET /api/households/{id}/charges + phân quyền ----------------

    @Test
    void getByHousehold_admin_returns200_withoutAskingHouseholdAccess() throws Exception {
        when(chargeService.getByHousehold(1)).thenReturn(List.of(CHARGE));

        mvc.perform(get("/api/households/1/charges"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].chargeId").value(5));
    }

    @Test
    void getByHousehold_unknownHousehold_returns404() throws Exception {
        when(chargeService.getByHousehold(99)).thenThrow(new NotFoundException("no household"));

        mvc.perform(get("/api/households/99/charges")).andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(username = "cudan", roles = "RESIDENT")
    void getByHousehold_residentOfThatHousehold_returns200() throws Exception {
        when(householdAccess.canViewHousehold(eq(1), any())).thenReturn(true);
        when(chargeService.getByHousehold(1)).thenReturn(List.of(CHARGE));

        mvc.perform(get("/api/households/1/charges")).andExpect(status().isOk());
    }

    @Test
    @WithMockUser(username = "cudan", roles = "RESIDENT")
    void getByHousehold_residentOfAnotherHousehold_returns403() throws Exception {
        when(householdAccess.canViewHousehold(eq(2), any())).thenReturn(false);

        mvc.perform(get("/api/households/2/charges")).andExpect(status().isForbidden());

        verify(chargeService, never()).getByHousehold(anyInt());
    }

    @Test
    @WithMockUser(roles = "RESIDENT")
    void resident_cannotGenerateAddUpdateOrListAllCharges_returns403() throws Exception {
        mvc.perform(post("/api/charges/generate").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"period\":\"2024-06-01\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/charges").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"householdId\":1,\"feeId\":10,\"period\":\"2024-06-01\",\"amountDue\":1}"))
                .andExpect(status().isForbidden());
        mvc.perform(patch("/api/charges/5").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/charges").param("period", "2024-06-01")).andExpect(status().isForbidden());
        mvc.perform(get("/api/charges/overdue")).andExpect(status().isForbidden());
    }

    // ---------------- Không có API xóa ----------------

    @Test
    void noDeleteEndpoint() throws Exception {
        mvc.perform(delete("/api/charges/5")).andExpect(status().isMethodNotAllowed());
    }
}
