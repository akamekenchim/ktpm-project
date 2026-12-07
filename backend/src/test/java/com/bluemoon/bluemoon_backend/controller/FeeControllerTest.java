package com.bluemoon.bluemoon_backend.controller;

import static org.mockito.ArgumentMatchers.any;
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
import org.springframework.test.web.servlet.ResultActions;

import com.bluemoon.bluemoon_backend.config.SecurityConfig;
import com.bluemoon.bluemoon_backend.dto.fee.AddFeeRateRequest;
import com.bluemoon.bluemoon_backend.dto.fee.AddFeeRequest;
import com.bluemoon.bluemoon_backend.dto.fee.FeeRateResponse;
import com.bluemoon.bluemoon_backend.dto.fee.FeeResponse;
import com.bluemoon.bluemoon_backend.dto.fee.UpdateFeeRateRequest;
import com.bluemoon.bluemoon_backend.dto.fee.UpdateFeeRequest;
import com.bluemoon.bluemoon_backend.exception.BusinessException;
import com.bluemoon.bluemoon_backend.exception.NotFoundException;
import com.bluemoon.bluemoon_backend.service.FeeRateService;
import com.bluemoon.bluemoon_backend.service.FeeService;

/** Test tầng web của Fee + FeeRate: URL, mã HTTP, binding JSON, @Valid, created_by lấy từ token. */
@WebMvcTest(FeeController.class)
@Import(SecurityConfig.class)
@WithMockUser(username = "admin", roles = "ADMIN")
class FeeControllerTest {

    @Autowired MockMvc mvc;

    @MockitoBean FeeService feeService;
    @MockitoBean FeeRateService feeRateService;

    static final FeeResponse SERVICE_FEE = new FeeResponse(
            1, "Phi dich vu", "MANDATORY", "PER_M2", "mo ta",
            LocalDate.of(2024, 1, 1), null, "ACTIVE", 3, "admin");

    static final FeeRateResponse RATE = new FeeRateResponse(
            7, 1, "ALL", 7_000L, LocalDate.of(2024, 1, 1), null);

    static final String ADD_BODY = """
            {"feeName":"Phi dich vu","feeCategory":"MANDATORY","calcMethod":"PER_M2",
             "description":"mo ta","startDate":"2024-01-01"}
            """;

    // ---------------- POST /api/fees ----------------

    @Test
    void add_valid_returns201_andCreatedByComesFromToken() throws Exception {
        when(feeService.add(any(AddFeeRequest.class), eq("admin"))).thenReturn(SERVICE_FEE);

        mvc.perform(post("/api/fees").contentType(MediaType.APPLICATION_JSON).content(ADD_BODY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.feeId").value(1))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.createdByUsername").value("admin"));

        verify(feeService).add(new AddFeeRequest("Phi dich vu", "MANDATORY", "PER_M2", "mo ta",
                LocalDate.of(2024, 1, 1), null), "admin");
    }

    @Test
    @WithMockUser(username = "kim", roles = "ADMIN")
    void add_usesUsernameOfWhoeverIsLoggedIn_notRequestBody() throws Exception {
        when(feeService.add(any(AddFeeRequest.class), anyString())).thenReturn(SERVICE_FEE);

        mvc.perform(post("/api/fees").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"feeName":"Phi dich vu","feeCategory":"MANDATORY","calcMethod":"PER_M2",
                                 "startDate":"2024-01-01","createdBy":999,"createdByUsername":"hacker"}
                                """))
                .andExpect(status().isCreated());

        ArgumentCaptor<String> user = ArgumentCaptor.forClass(String.class);
        verify(feeService).add(any(AddFeeRequest.class), user.capture());
        org.assertj.core.api.Assertions.assertThat(user.getValue()).isEqualTo("kim");
    }

    @Test
    void add_missingFields_returns400() throws Exception {
        mvc.perform(post("/api/fees").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.feeName").exists())
                .andExpect(jsonPath("$.fieldErrors.feeCategory").exists())
                .andExpect(jsonPath("$.fieldErrors.calcMethod").exists())
                .andExpect(jsonPath("$.fieldErrors.startDate").exists());

        verify(feeService, never()).add(any(), anyString());
    }

    @Test
    void add_invalidCategoryMethodPair_returns409() throws Exception {
        when(feeService.add(any(AddFeeRequest.class), anyString())).thenThrow(new BusinessException("bad pair"));

        mvc.perform(post("/api/fees").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"feeName":"Quy","feeCategory":"VOLUNTARY","calcMethod":"PER_M2",
                                 "startDate":"2024-01-01"}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("bad pair"));
    }

    @Test
    void add_duplicateName_returns409() throws Exception {
        when(feeService.add(any(AddFeeRequest.class), anyString())).thenThrow(new BusinessException("dup"));

        mvc.perform(post("/api/fees").contentType(MediaType.APPLICATION_JSON).content(ADD_BODY))
                .andExpect(status().isConflict());
    }

    // ---------------- GET ----------------

    @Test
    void getById_returns200() throws Exception {
        when(feeService.getById(1)).thenReturn(SERVICE_FEE);

        mvc.perform(get("/api/fees/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.feeName").value("Phi dich vu"));
    }

    @Test
    void getById_notFound_returns404() throws Exception {
        when(feeService.getById(99)).thenThrow(new NotFoundException("no fee"));

        mvc.perform(get("/api/fees/99")).andExpect(status().isNotFound());
    }

    @Test
    void search_passesAllQueryParams() throws Exception {
        when(feeService.search("Phi", "MANDATORY", "ACTIVE")).thenReturn(List.of(SERVICE_FEE));

        mvc.perform(get("/api/fees").param("name", "Phi").param("category", "MANDATORY").param("status", "ACTIVE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        verify(feeService).search("Phi", "MANDATORY", "ACTIVE");
    }

    @Test
    void search_withoutParams_passesNulls() throws Exception {
        when(feeService.search(null, null, null)).thenReturn(List.of());

        mvc.perform(get("/api/fees")).andExpect(status().isOk());

        verify(feeService).search(null, null, null);
    }

    // ---------------- PATCH / close ----------------

    @Test
    void update_valid_returns200_andPassesProvidedFlags() throws Exception {
        when(feeService.update(eq(1), any(UpdateFeeRequest.class))).thenReturn(SERVICE_FEE);

        mvc.perform(patch("/api/fees/1").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"feeName":"Phi moi","endDate":null}
                                """))
                .andExpect(status().isOk());

        ArgumentCaptor<UpdateFeeRequest> captor = ArgumentCaptor.forClass(UpdateFeeRequest.class);
        verify(feeService).update(eq(1), captor.capture());
        UpdateFeeRequest sent = captor.getValue();
        org.assertj.core.api.Assertions.assertThat(sent.feeName()).isEqualTo("Phi moi");
        org.assertj.core.api.Assertions.assertThat(sent.endDateProvided()).isTrue();
        org.assertj.core.api.Assertions.assertThat(sent.descriptionProvided()).isFalse();
    }

    @Test
    void update_tooLongName_returns400() throws Exception {
        mvc.perform(patch("/api/fees/1").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"feeName\":\"" + "n".repeat(51) + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.feeName").exists());
    }

    @Test
    void update_endDateBeforeStart_returns409() throws Exception {
        when(feeService.update(eq(1), any())).thenThrow(new BusinessException("end before start"));

        mvc.perform(patch("/api/fees/1").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"endDate":"2023-01-01"}
                                """))
                .andExpect(status().isConflict());
    }

    @Test
    void close_returns200_andSecondTimeReturns409() throws Exception {
        when(feeService.close(1)).thenReturn(new FeeResponse(
                1, "Phi dich vu", "MANDATORY", "PER_M2", null, LocalDate.of(2024, 1, 1), null, "CLOSED", 3, "admin"))
                .thenThrow(new BusinessException("already closed"));

        mvc.perform(post("/api/fees/1/close"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CLOSED"));
        mvc.perform(post("/api/fees/1/close")).andExpect(status().isConflict());
    }

    @Test
    void close_notFound_returns404() throws Exception {
        when(feeService.close(99)).thenThrow(new NotFoundException("no fee"));

        mvc.perform(post("/api/fees/99/close")).andExpect(status().isNotFound());
    }

    @Test
    void reopen_returns200_andWhenAlreadyActiveReturns409() throws Exception {
        when(feeService.reopen(1)).thenReturn(new FeeResponse(
                1, "Phi dich vu", "MANDATORY", "PER_M2", null, LocalDate.of(2024, 1, 1), null, "ACTIVE", 3, "admin"))
                .thenThrow(new BusinessException("already active"));

        mvc.perform(post("/api/fees/1/reopen"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"));
        mvc.perform(post("/api/fees/1/reopen")).andExpect(status().isConflict());
    }

    @Test
    void reopen_notFound_returns404() throws Exception {
        when(feeService.reopen(99)).thenThrow(new NotFoundException("no fee"));

        mvc.perform(post("/api/fees/99/reopen")).andExpect(status().isNotFound());
    }

    // ---------------- Rates ----------------

    @Test
    void addRate_valid_returns201() throws Exception {
        when(feeRateService.addRate(eq(1), any(AddFeeRateRequest.class))).thenReturn(RATE);

        mvc.perform(post("/api/fees/1/rates").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"appliesTo":"ALL","amount":7000,"effectiveFrom":"2024-01-01"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.amount").value(7000))
                .andExpect(jsonPath("$.appliesTo").value("ALL"));

        verify(feeRateService).addRate(1, new AddFeeRateRequest("ALL", 7_000L, LocalDate.of(2024, 1, 1)));
    }

    @Test
    void addRate_negativeAmount_returns400() throws Exception {
        mvc.perform(post("/api/fees/1/rates").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"appliesTo":"ALL","amount":-1,"effectiveFrom":"2024-01-01"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.amount").exists());

        verify(feeRateService, never()).addRate(org.mockito.ArgumentMatchers.anyInt(), any());
    }

    @Test
    void addRate_missingFields_returns400() throws Exception {
        mvc.perform(post("/api/fees/1/rates").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.appliesTo").exists())
                .andExpect(jsonPath("$.fieldErrors.amount").exists())
                .andExpect(jsonPath("$.fieldErrors.effectiveFrom").exists());
    }

    @Test
    void addRate_forManualFee_returns409() throws Exception {
        when(feeRateService.addRate(eq(1), any())).thenThrow(new BusinessException("manual fee has no rate"));

        mvc.perform(post("/api/fees/1/rates").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"appliesTo":"ALL","amount":1,"effectiveFrom":"2024-01-01"}
                                """))
                .andExpect(status().isConflict());
    }

    @Test
    void addRate_carRateForPerM2Fee_returns409() throws Exception {
        when(feeRateService.addRate(eq(1), any())).thenThrow(new BusinessException("target mismatch"));

        mvc.perform(post("/api/fees/1/rates").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"appliesTo":"CAR","amount":1,"effectiveFrom":"2024-01-01"}
                                """))
                .andExpect(status().isConflict());
    }

    @Test
    void addRate_unknownFee_returns404() throws Exception {
        when(feeRateService.addRate(eq(99), any())).thenThrow(new NotFoundException("no fee"));

        mvc.perform(post("/api/fees/99/rates").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"appliesTo":"ALL","amount":1,"effectiveFrom":"2024-01-01"}
                                """))
                .andExpect(status().isNotFound());
    }

    @Test
    void getRates_returnsHistory() throws Exception {
        when(feeRateService.getRates(1)).thenReturn(List.of(
                new FeeRateResponse(8, 1, "MOTORBIKE", 80_000L, LocalDate.of(2025, 1, 1), null),
                new FeeRateResponse(7, 1, "MOTORBIKE", 70_000L, LocalDate.of(2024, 1, 1), LocalDate.of(2024, 12, 31))));

        mvc.perform(get("/api/fees/1/rates"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[1].effectiveTo").value("2024-12-31"));
    }

    @Test
    void getRates_unknownFee_returns404() throws Exception {
        when(feeRateService.getRates(99)).thenThrow(new NotFoundException("no fee"));

        mvc.perform(get("/api/fees/99/rates")).andExpect(status().isNotFound());
    }

    // ---------------- Không có API xóa ----------------

    @Test
    void noDeleteEndpoints() throws Exception {
        mvc.perform(delete("/api/fees/1")).andExpect(status().isMethodNotAllowed());
        mvc.perform(delete("/api/fees/1/rates")).andExpect(status().isMethodNotAllowed());
    }

    // ---------------- Phân quyền ----------------

    @Test
    @WithMockUser(roles = "RESIDENT")
    void resident_cannotUseFeeApi_returns403() throws Exception {
        mvc.perform(get("/api/fees")).andExpect(status().isForbidden());
        mvc.perform(post("/api/fees").contentType(MediaType.APPLICATION_JSON).content(ADD_BODY))
                .andExpect(status().isForbidden());
    }

    // ---------------- PATCH /api/fees/{feeId}/rates/{rateId} ----------------

    private ResultActions patchRate(String path, String body) throws Exception {
        return mvc.perform(patch("/api/fees/" + path).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    @Test
    void updateRate_valid_returns200() throws Exception {
        when(feeRateService.updateRate(1, 7, new UpdateFeeRateRequest(7_000L, null))).thenReturn(RATE);

        patchRate("1/rates/7", "{\"amount\":7000}")
                .andExpect(status().isOk()).andExpect(jsonPath("$.amount").value(7000));
    }

    @Test
    void updateRate_negativeAmount_returns400() throws Exception {
        patchRate("1/rates/7", "{\"amount\":-1}")
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fieldErrors.amount").exists());
        verify(feeRateService, never()).updateRate(any(int.class), any(int.class), any());
    }

    @Test
    void updateRate_serviceErrors_return404And409() throws Exception {
        when(feeRateService.updateRate(eq(1), eq(99), any())).thenThrow(new NotFoundException("x"));
        when(feeRateService.updateRate(eq(1), eq(7), any())).thenThrow(new BusinessException("x"));

        patchRate("1/rates/99", "{}").andExpect(status().isNotFound());
        patchRate("1/rates/7", "{}").andExpect(status().isConflict());
    }

    @Test
    @WithMockUser(roles = "RESIDENT")
    void updateRate_resident_returns403() throws Exception {
        patchRate("1/rates/7", "{}").andExpect(status().isForbidden());
    }
}
