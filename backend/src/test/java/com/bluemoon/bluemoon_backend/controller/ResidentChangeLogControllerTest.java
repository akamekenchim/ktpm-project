package com.bluemoon.bluemoon_backend.controller;

import com.bluemoon.bluemoon_backend.config.SecurityConfig;
import com.bluemoon.bluemoon_backend.dto.residentchangelog.AddChangeLogRequest;
import com.bluemoon.bluemoon_backend.dto.residentchangelog.ChangeLogResponse;
import com.bluemoon.bluemoon_backend.dto.residentchangelog.EndChangeLogRequest;
import com.bluemoon.bluemoon_backend.exception.BusinessException;
import com.bluemoon.bluemoon_backend.exception.NotFoundException;
import com.bluemoon.bluemoon_backend.service.ResidentChangeLogService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Test tầng web của ResidentChangeLog. Dữ liệu HTTP dùng ASCII để không phụ thuộc charset
 * của MockHttpServletResponse.
 */
@WebMvcTest(ResidentChangeLogController.class)
@Import(SecurityConfig.class)
@WithMockUser(roles = "ADMIN")
class ResidentChangeLogControllerTest {

    @Autowired MockMvc mvc;

    @MockitoBean ResidentChangeLogService service;

    static final LocalDate FROM = LocalDate.of(2024, 6, 1);
    static final LocalDate TO = LocalDate.of(2024, 6, 30);

    static final ChangeLogResponse TAM_VANG_LOG = new ChangeLogResponse(
            9, 5, "Nguyen Van A", "TAM_VANG", FROM, null, "Di cong tac");

    // ---------------- POST /api/resident-changes ----------------

    @Test
    void add_valid_returns201() throws Exception {
        when(service.add(any(AddChangeLogRequest.class))).thenReturn(TAM_VANG_LOG);

        mvc.perform(post("/api/resident-changes").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"residentId":5,"changeType":"TAM_VANG","fromDate":"2024-06-01",
                                 "toDate":"2024-06-30","note":"Di cong tac"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.residentLogId").value(9))
                .andExpect(jsonPath("$.changeType").value("TAM_VANG"))
                .andExpect(jsonPath("$.residentName").value("Nguyen Van A"));
    }

    @Test
    void add_bodyIsActuallyRead() throws Exception {
        when(service.add(any(AddChangeLogRequest.class))).thenReturn(TAM_VANG_LOG);

        mvc.perform(post("/api/resident-changes").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"residentId":5,"changeType":"TAM_VANG","fromDate":"2024-06-01",
                                 "toDate":"2024-06-30","note":"Di cong tac"}
                                """))
                .andExpect(status().isCreated());

        verify(service).add(new AddChangeLogRequest(5, "TAM_VANG", FROM, TO, "Di cong tac"));
    }

    @Test
    void add_missingResidentId_returns400() throws Exception {
        mvc.perform(post("/api/resident-changes").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"changeType":"TAM_VANG","fromDate":"2024-06-01"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.residentId").exists());

        verify(service, never()).add(any());
    }

    @Test
    void add_missingFromDate_returns400() throws Exception {
        mvc.perform(post("/api/resident-changes").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"residentId":5,"changeType":"TAM_VANG"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.fromDate").exists());
    }

    @Test
    void add_unknownChangeType_returns400() throws Exception {
        mvc.perform(post("/api/resident-changes").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"residentId":5,"changeType":"TAM_BAY","fromDate":"2024-06-01"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.changeType").exists());

        verify(service, never()).add(any());
    }

    @Test
    void add_noteTooLong_returns400() throws Exception {
        mvc.perform(post("/api/resident-changes").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"residentId":5,"changeType":"TAM_TRU","fromDate":"2024-06-01",
                                 "note":"%s"}
                                """.formatted("N".repeat(31))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.note").exists());
    }

    @Test
    void add_movedOutResident_returns409() throws Exception {
        when(service.add(any())).thenThrow(new BusinessException("resident moved out"));

        mvc.perform(post("/api/resident-changes").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"residentId":5,"changeType":"TAM_VANG","fromDate":"2024-06-01"}
                                """))
                .andExpect(status().isConflict());
    }

    @Test
    void add_toDateBeforeFromDate_returns409() throws Exception {
        when(service.add(any())).thenThrow(new BusinessException("toDate before fromDate"));

        mvc.perform(post("/api/resident-changes").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"residentId":5,"changeType":"TAM_VANG","fromDate":"2024-06-30",
                                 "toDate":"2024-06-01"}
                                """))
                .andExpect(status().isConflict());
    }

    @Test
    void add_residentNotFound_returns404() throws Exception {
        when(service.add(any())).thenThrow(new NotFoundException("not found"));

        mvc.perform(post("/api/resident-changes").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"residentId":999,"changeType":"TAM_VANG","fromDate":"2024-06-01"}
                                """))
                .andExpect(status().isNotFound());
    }

    // ---------------- POST /api/resident-changes/{id}/end ----------------

    @Test
    void end_valid_returns200() throws Exception {
        when(service.end(eq(9), any(EndChangeLogRequest.class)))
                .thenReturn(new ChangeLogResponse(9, 5, "Nguyen Van A", "TAM_VANG", FROM, TO, null));

        mvc.perform(post("/api/resident-changes/9/end").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"toDate":"2024-06-30"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.toDate").value("2024-06-30"));

        verify(service).end(9, new EndChangeLogRequest(TO));
    }

    @Test
    void end_missingToDate_returns400() throws Exception {
        mvc.perform(post("/api/resident-changes/9/end").contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.toDate").exists());

        verify(service, never()).end(anyInt(), any());
    }

    @Test
    void end_alreadyEnded_returns409() throws Exception {
        when(service.end(eq(9), any())).thenThrow(new BusinessException("already ended"));

        mvc.perform(post("/api/resident-changes/9/end").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"toDate":"2024-06-30"}
                                """))
                .andExpect(status().isConflict());
    }

    @Test
    void end_notFound_returns404() throws Exception {
        when(service.end(eq(999), any())).thenThrow(new NotFoundException("not found"));

        mvc.perform(post("/api/resident-changes/999/end").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"toDate":"2024-06-30"}
                                """))
                .andExpect(status().isNotFound());
    }
}
