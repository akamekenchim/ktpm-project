package com.bluemoon.bluemoon_backend.controller;

import com.bluemoon.bluemoon_backend.config.SecurityConfig;
import com.bluemoon.bluemoon_backend.dto.resident.AddResidentRequest;
import com.bluemoon.bluemoon_backend.dto.resident.ResidentResponse;
import com.bluemoon.bluemoon_backend.dto.resident.UpdateResidentRequest;
import com.bluemoon.bluemoon_backend.dto.residentchangelog.ChangeLogResponse;
import com.bluemoon.bluemoon_backend.exception.BusinessException;
import com.bluemoon.bluemoon_backend.exception.NotFoundException;
import com.bluemoon.bluemoon_backend.service.ResidentChangeLogService;
import com.bluemoon.bluemoon_backend.service.ResidentService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Test tầng web của Resident: URL, mã HTTP, binding JSON, @Valid và GlobalExceptionHandler.
 * Service là mock nên test này không cần DB. Dữ liệu HTTP dùng ASCII để không phụ thuộc
 * charset của MockHttpServletResponse.
 */
@WebMvcTest(ResidentController.class)
@Import(SecurityConfig.class)
@WithMockUser(roles = "ADMIN")
class ResidentControllerTest {

    @Autowired MockMvc mvc;

    @MockitoBean ResidentService residentService;
    @MockitoBean ResidentChangeLogService changeLogService;

    static final LocalDate DOB = LocalDate.of(1990, 5, 20);

    static final ResidentResponse PERMANENT_A = new ResidentResponse(
            1, 10, "H01", "Nguyen Van A", DOB, "MALE",
            "012345678901", "0901234567", "Chu ho", "PERMANENT");

    static final ChangeLogResponse TAM_VANG_LOG = new ChangeLogResponse(
            9, 1, "Nguyen Van A", "TAM_VANG",
            LocalDate.of(2024, 6, 1), LocalDate.of(2024, 6, 30), "Di cong tac");

    // ---------------- POST /api/residents ----------------

    @Test
    void add_valid_returns201() throws Exception {
        when(residentService.add(any(AddResidentRequest.class))).thenReturn(PERMANENT_A);

        mvc.perform(post("/api/residents").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"householdId":10,"fullName":"Nguyen Van A","dateOfBirth":"1990-05-20",
                                 "gender":"MALE","idNumber":"012345678901","phoneNumber":"0901234567",
                                 "relationToOwner":"Chu ho"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.residentId").value(1))
                .andExpect(jsonPath("$.householdCode").value("H01"))
                .andExpect(jsonPath("$.residentStatus").value("PERMANENT"));
    }

    @Test
    void add_bodyIsActuallyRead() throws Exception {
        when(residentService.add(any(AddResidentRequest.class))).thenReturn(PERMANENT_A);

        mvc.perform(post("/api/residents").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"householdId":10,"fullName":"Nguyen Van A","dateOfBirth":"1990-05-20",
                                 "gender":"MALE","idNumber":"012345678901","phoneNumber":"0901234567",
                                 "relationToOwner":"Chu ho"}
                                """))
                .andExpect(status().isCreated());

        verify(residentService).add(new AddResidentRequest(10, "Nguyen Van A", DOB, "MALE",
                "012345678901", "0901234567", "Chu ho", null));
    }

    @Test
    void add_missingHouseholdId_returns400() throws Exception {
        mvc.perform(post("/api/residents").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName":"Nguyen Van A","relationToOwner":"Chu ho"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.householdId").exists());

        verify(residentService, never()).add(any());
    }

    @Test
    void add_absentStatus_returns400() throws Exception {
        mvc.perform(post("/api/residents").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"householdId":10,"fullName":"Nguyen Van A","relationToOwner":"Chu ho",
                                 "residentStatus":"ABSENT"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.residentStatus").exists());

        verify(residentService, never()).add(any());
    }

    @Test
    void add_futureDateOfBirth_returns400() throws Exception {
        mvc.perform(post("/api/residents").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"householdId":10,"fullName":"Nguyen Van A","relationToOwner":"Chu ho",
                                 "dateOfBirth":"2999-01-01"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.dateOfBirth").exists());
    }

    @Test
    void add_movedOutHousehold_returns409() throws Exception {
        when(residentService.add(any())).thenThrow(new BusinessException("household moved out"));

        mvc.perform(post("/api/residents").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"householdId":10,"fullName":"Nguyen Van A","relationToOwner":"Chu ho"}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("household moved out"));
    }

    @Test
    void add_duplicateIdNumber_returns409() throws Exception {
        when(residentService.add(any())).thenThrow(new BusinessException("duplicate id number"));

        mvc.perform(post("/api/residents").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"householdId":10,"fullName":"Nguyen Van A","relationToOwner":"Chu ho",
                                 "idNumber":"012345678901"}
                                """))
                .andExpect(status().isConflict());
    }

    // ---------------- GET ----------------

    @Test
    void getById_returns200() throws Exception {
        when(residentService.getById(1)).thenReturn(PERMANENT_A);

        mvc.perform(get("/api/residents/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Nguyen Van A"));
    }

    @Test
    void getById_notFound_returns404() throws Exception {
        when(residentService.getById(99)).thenThrow(new NotFoundException("not found"));

        mvc.perform(get("/api/residents/99")).andExpect(status().isNotFound());
    }

    @Test
    void getByIdNumber_returns200() throws Exception {
        when(residentService.getByIdNumber("012345678901")).thenReturn(PERMANENT_A);

        mvc.perform(get("/api/residents/id-number/012345678901"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.residentId").value(1));
    }

    @Test
    void search_passesBothQueryParams() throws Exception {
        when(residentService.search("Nguyen", "PERMANENT")).thenReturn(List.of(PERMANENT_A));

        mvc.perform(get("/api/residents")
                        .param("name", "Nguyen")
                        .param("status", "PERMANENT"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        verify(residentService).search("Nguyen", "PERMANENT");
    }

    @Test
    void search_withoutParams_passesNull() throws Exception {
        when(residentService.search(null, null)).thenReturn(List.of());

        mvc.perform(get("/api/residents")).andExpect(status().isOk());

        verify(residentService).search(null, null);
    }

    @Test
    void search_invalidStatus_returns409() throws Exception {
        when(residentService.search(null, "ABC")).thenThrow(new BusinessException("bad status"));

        mvc.perform(get("/api/residents").param("status", "ABC"))
                .andExpect(status().isConflict());
    }

    // ---------------- PATCH /api/residents/{id} ----------------

    @Test
    void update_valid_returns200() throws Exception {
        when(residentService.update(eq(1), any(UpdateResidentRequest.class))).thenReturn(PERMANENT_A);

        mvc.perform(patch("/api/residents/1").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName":"Nguyen Van A","relationToOwner":"Chu ho"}
                                """))
                .andExpect(status().isOk());

        verify(residentService).update(1,
                new UpdateResidentRequest("Nguyen Van A", null, null, null, null, "Chu ho"));
    }

    @Test
    void update_blankFullName_returns400() throws Exception {
        mvc.perform(patch("/api/residents/1").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName":"   "}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.fullName").exists());

        verify(residentService, never()).update(anyInt(), any());
    }

    @Test
    void update_invalidGender_returns400() throws Exception {
        mvc.perform(patch("/api/residents/1").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"gender":"UNKNOWN"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.gender").exists());
    }

    // ---------------- GET /api/residents/{id}/changes ----------------

    @Test
    void changes_withoutType_returnsHistory() throws Exception {
        when(changeLogService.getHistory(1, null)).thenReturn(List.of(TAM_VANG_LOG));

        mvc.perform(get("/api/residents/1/changes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].changeType").value("TAM_VANG"))
                .andExpect(jsonPath("$[0].residentName").value("Nguyen Van A"));

        verify(changeLogService).getHistory(1, null);
    }

    @Test
    void changes_withType_passesFilter() throws Exception {
        when(changeLogService.getHistory(1, "TAM_VANG")).thenReturn(List.of(TAM_VANG_LOG));

        mvc.perform(get("/api/residents/1/changes").param("type", "TAM_VANG"))
                .andExpect(status().isOk());

        verify(changeLogService).getHistory(1, "TAM_VANG");
    }

    @Test
    void changes_invalidType_returns409() throws Exception {
        when(changeLogService.getHistory(1, "TAM_BAY")).thenThrow(new BusinessException("bad type"));

        mvc.perform(get("/api/residents/1/changes").param("type", "TAM_BAY"))
                .andExpect(status().isConflict());
    }
}
