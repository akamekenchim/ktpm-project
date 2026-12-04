package com.bluemoon.bluemoon_backend.controller;

import com.bluemoon.bluemoon_backend.config.SecurityConfig;
import com.bluemoon.bluemoon_backend.dto.household.AddHouseholdRequest;
import com.bluemoon.bluemoon_backend.dto.household.HouseholdResponse;
import com.bluemoon.bluemoon_backend.dto.household.MoveOutRequest;
import com.bluemoon.bluemoon_backend.dto.household.UndoMoveOutRequest;
import com.bluemoon.bluemoon_backend.dto.household.UpdateHouseholdRequest;
import com.bluemoon.bluemoon_backend.dto.resident.ResidentResponse;
import com.bluemoon.bluemoon_backend.exception.BusinessException;
import com.bluemoon.bluemoon_backend.exception.NotFoundException;
import com.bluemoon.bluemoon_backend.service.ApartmentService;
import com.bluemoon.bluemoon_backend.service.HouseholdService;
import com.bluemoon.bluemoon_backend.service.ResidentService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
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
 * Test tầng web: URL, mã HTTP, binding JSON, @Valid và GlobalExceptionHandler.
 * Service là mock, nên test này không cần DB và không kiểm tra logic nghiệp vụ.
 */
@WebMvcTest({HouseholdController.class, ApartmentController.class})
@Import(SecurityConfig.class)
@WithMockUser(roles = "ADMIN")
class HouseholdControllerTest {

    @Autowired MockMvc mvc;

    @MockitoBean HouseholdService householdService;
    @MockitoBean ApartmentService apartmentService; // ApartmentController cần bean này
    @MockitoBean ResidentService residentService;   // endpoint /{id}/residents của HouseholdController

    static final HouseholdResponse ACTIVE_H01 = new HouseholdResponse(
            1, 10, "H01", LocalDate.of(2024, 1, 1), null, "ACTIVE");

    static final HouseholdResponse MOVED_H01 = new HouseholdResponse(
            1, 10, "H01", LocalDate.of(2024, 1, 1), LocalDate.of(2024, 6, 30), "MOVED_OUT");

    // ---------------- POST /api/households ----------------

    @Test
    void add_valid_returns201() throws Exception {
        when(householdService.add(any(AddHouseholdRequest.class))).thenReturn(ACTIVE_H01);

        mvc.perform(post("/api/households").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"apartmentId":10,"householdCode":"H01","moveInDate":"2024-01-01"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.householdId").value(1))
                .andExpect(jsonPath("$.householdStatus").value("ACTIVE"));
    }

    @Test
    void add_bodyIsActuallyRead() throws Exception {
        // Nếu thiếu @RequestBody, service sẽ không bao giờ được gọi với đúng dữ liệu
        when(householdService.add(any(AddHouseholdRequest.class))).thenReturn(ACTIVE_H01);

        mvc.perform(post("/api/households").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"apartmentId":10,"householdCode":"H01","moveInDate":"2024-01-01"}
                                """))
                .andExpect(status().isCreated());

        verify(householdService).add(new AddHouseholdRequest(10, "H01", LocalDate.of(2024, 1, 1)));
    }

    @Test
    void add_missingMoveInDate_returns400_withFieldError() throws Exception {
        mvc.perform(post("/api/households").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"apartmentId":10,"householdCode":"H01"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.moveInDate").exists());

        verify(householdService, never()).add(any());
    }

    @Test
    void add_apartmentNotFound_returns404() throws Exception {
        when(householdService.add(any())).thenThrow(new NotFoundException("no apartment"));

        mvc.perform(post("/api/households").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"apartmentId":999,"householdCode":"H01","moveInDate":"2024-01-01"}
                                """))
                .andExpect(status().isNotFound());
    }

    @Test
    void add_businessRuleViolated_returns409() throws Exception {
        when(householdService.add(any())).thenThrow(new BusinessException("occupied"));

        mvc.perform(post("/api/households").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"apartmentId":10,"householdCode":"H02","moveInDate":"2024-01-01"}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("occupied"));
    }

    // ---------------- GET ----------------

    @Test
    void getById_returns200() throws Exception {
        when(householdService.getById(1)).thenReturn(ACTIVE_H01);

        mvc.perform(get("/api/households/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.householdCode").value("H01"));
    }

    @Test
    void getByCode_returns200() throws Exception {
        when(householdService.getByCode("H01")).thenReturn(ACTIVE_H01);

        mvc.perform(get("/api/households/code/H01"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.householdId").value(1));
    }

    @Test
    void getAll_passesStatusQueryParam() throws Exception {
        when(householdService.getAll("ACTIVE")).thenReturn(List.of(ACTIVE_H01));

        mvc.perform(get("/api/households").param("status", "ACTIVE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        verify(householdService).getAll("ACTIVE");
    }

    @Test
    void getAll_withoutStatus_passesNull() throws Exception {
        when(householdService.getAll(null)).thenReturn(List.of());

        mvc.perform(get("/api/households")).andExpect(status().isOk());

        verify(householdService).getAll(null);
    }

    @Test
    void count_returnsNumber() throws Exception {
        when(householdService.countByStatus("ACTIVE")).thenReturn(5L);

        mvc.perform(get("/api/households/count").param("status", "ACTIVE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").value(5));
    }

    // ---------------- PATCH /api/households/{id} ----------------

    @Test
    void update_valid_returns200() throws Exception {
        when(householdService.update(eq(1), any(UpdateHouseholdRequest.class))).thenReturn(ACTIVE_H01);

        mvc.perform(patch("/api/households/1").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"householdCode":"H01"}
                                """))
                .andExpect(status().isOk());

        verify(householdService).update(1, new UpdateHouseholdRequest("H01", null));
    }

    @Test
    void update_blankCode_returns400() throws Exception {
        mvc.perform(patch("/api/households/1").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"householdCode":"   "}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.householdCode").exists());

        verify(householdService, never()).update(any(int.class), any());
    }

    // ---------------- POST /api/households/{id}/move-out ----------------

    @Test
    void moveOut_valid_returns200() throws Exception {
        when(householdService.moveOut(eq(1), any(MoveOutRequest.class))).thenReturn(MOVED_H01);

        mvc.perform(post("/api/households/1/move-out").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"moveOutDate":"2024-06-30"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.householdStatus").value("MOVED_OUT"));

        verify(householdService).moveOut(1, new MoveOutRequest(LocalDate.of(2024, 6, 30)));
    }

    @Test
    void moveOut_emptyBody_returns400() throws Exception {
        mvc.perform(post("/api/households/1/move-out").contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.moveOutDate").exists());
    }

    @Test
    void moveOut_alreadyMovedOut_returns409() throws Exception {
        when(householdService.moveOut(eq(1), any())).thenThrow(new BusinessException("already moved out"));

        mvc.perform(post("/api/households/1/move-out").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"moveOutDate":"2024-06-30"}
                                """))
                .andExpect(status().isConflict());
    }

    // ---------------- endpoint theo căn hộ ----------------

    @Test
    void residentsOfHousehold_returnsList() throws Exception {
        ResidentResponse resident = new ResidentResponse(
                1, 1, "H01", "Nguyen Van A", LocalDate.of(1990, 5, 20), "MALE",
                null, null, "Chu ho", "PERMANENT");
        when(residentService.getByHousehold(1)).thenReturn(List.of(resident));

        mvc.perform(get("/api/households/1/residents"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].fullName").value("Nguyen Van A"))
                .andExpect(jsonPath("$[0].householdCode").value("H01"));

        verify(residentService).getByHousehold(1);
    }

    @Test
    void apartmentHistory_returnsList() throws Exception {
        when(householdService.getHistoryByApartment(10)).thenReturn(List.of(ACTIVE_H01, MOVED_H01));

        mvc.perform(get("/api/apartments/10/households"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void apartmentCurrent_found_returns200() throws Exception {
        when(householdService.getCurrentByApartment(10)).thenReturn(ACTIVE_H01);

        mvc.perform(get("/api/apartments/10/households/current"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.householdCode").value("H01"));
    }

    @Test
    void apartmentCurrent_empty_returns404() throws Exception {
        when(householdService.getCurrentByApartment(10)).thenThrow(new NotFoundException("empty"));

        mvc.perform(get("/api/apartments/10/households/current"))
                .andExpect(status().isNotFound());
    }

    // ---------------- POST /api/households/{id}/undo-move-out ----------------

    private ResultActions undo(int id, String body) throws Exception {
        return mvc.perform(post("/api/households/" + id + "/undo-move-out")
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    @Test
    void undoMoveOut_valid_returns200() throws Exception {
        when(householdService.undoMoveOut(1, new UndoMoveOutRequest(List.of(1, 2), List.of()))).thenReturn(ACTIVE_H01);

        undo(1, "{\"residentIds\":[1,2],\"vehicleIds\":[]}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.householdStatus").value("ACTIVE"));
    }

    @Test
    void undoMoveOut_missingListOrNullElement_returns400() throws Exception {
        undo(1, "{\"residentIds\":[1]}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.vehicleIds").exists());
        undo(1, "{\"residentIds\":[null],\"vehicleIds\":[]}").andExpect(status().isBadRequest());

        verify(householdService, never()).undoMoveOut(any(int.class), any());
    }

    @Test
    void undoMoveOut_serviceErrors_return404And409() throws Exception {
        String body = "{\"residentIds\":[],\"vehicleIds\":[]}";
        when(householdService.undoMoveOut(eq(9), any())).thenThrow(new NotFoundException("x"));
        when(householdService.undoMoveOut(eq(1), any())).thenThrow(new BusinessException("x"));

        undo(9, body).andExpect(status().isNotFound());
        undo(1, body).andExpect(status().isConflict());
    }

    @Test
    @WithMockUser(roles = "RESIDENT")
    void undoMoveOut_resident_returns403() throws Exception {
        undo(1, "{\"residentIds\":[],\"vehicleIds\":[]}").andExpect(status().isForbidden());
    }
}
