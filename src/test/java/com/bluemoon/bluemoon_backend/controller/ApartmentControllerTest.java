package com.bluemoon.bluemoon_backend.controller;

import com.bluemoon.bluemoon_backend.config.SecurityConfig;
import com.bluemoon.bluemoon_backend.dto.apartment.ApartmentResponse;
import com.bluemoon.bluemoon_backend.entity.Apartment;
import com.bluemoon.bluemoon_backend.exception.BusinessException;
import com.bluemoon.bluemoon_backend.exception.NotFoundException;
import com.bluemoon.bluemoon_backend.service.ApartmentService;
import com.bluemoon.bluemoon_backend.service.HouseholdService;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ApartmentController.class)
@Import(SecurityConfig.class)
@WithMockUser(roles = "ADMIN")
class ApartmentControllerTest {

    @Autowired MockMvc mockMvc;
    @MockitoBean ApartmentService service;
    @MockitoBean HouseholdService householdService;

    // Tạo response qua ApartmentResponse.from() để không phụ thuộc thứ tự constructor
    ApartmentResponse response(int id, String code, String type, String status) {
        Apartment a = new Apartment();
        a.setApartmentId(id);
        a.setApartmentCode(code);
        a.setApartmentFloor(10);
        a.setApartmentArea(new BigDecimal("60.00"));
        a.setApartmentType(type);
        a.setApartmentStatus(status);
        return ApartmentResponse.from(a);
    }

    static final String VALID_ADD = """
            {"apartmentCode":"A1001","apartmentFloor":10,"apartmentArea":60.00,
             "apartmentType":"RESIDENTIAL","note":"ghi chu"}
            """;

    // ---------- POST ----------

    @Test
    void add_valid_returns201() throws Exception {
        when(service.add(any())).thenReturn(response(1, "A1001", "RESIDENTIAL", "VACANT"));

        mockMvc.perform(post("/api/apartments")
                        .contentType(MediaType.APPLICATION_JSON).content(VALID_ADD))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.apartmentCode").value("A1001"))
                .andExpect(jsonPath("$.apartmentStatus").value("VACANT"));
    }

    @Test
    void add_floor31_returns400WithFieldErrors() throws Exception {
        String body = """
                {"apartmentCode":"A1001","apartmentFloor":31,"apartmentArea":60.00,
                 "apartmentType":"RESIDENTIAL"}
                """;

        mockMvc.perform(post("/api/apartments")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.apartmentFloor").exists());
    }

    @Test
    void add_invalidType_returns400() throws Exception {
        String body = """
                {"apartmentCode":"A1001","apartmentFloor":10,"apartmentArea":60.00,
                 "apartmentType":"VILLA"}
                """;

        mockMvc.perform(post("/api/apartments")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.apartmentType").exists());
    }

    @Test
    void add_negativeArea_returns400() throws Exception {
        String body = """
                {"apartmentCode":"A1001","apartmentFloor":10,"apartmentArea":-5,
                 "apartmentType":"RESIDENTIAL"}
                """;

        mockMvc.perform(post("/api/apartments")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.apartmentArea").exists());
    }

    @Test
    void add_duplicateCode_returns409() throws Exception {
        when(service.add(any())).thenThrow(new BusinessException("trung ma"));

        mockMvc.perform(post("/api/apartments")
                        .contentType(MediaType.APPLICATION_JSON).content(VALID_ADD))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("trung ma"));
    }

    // ---------- GET by id / code ----------

    @Test
    void getById_found_returns200() throws Exception {
        when(service.getById(1)).thenReturn(response(1, "A1001", "RESIDENTIAL", "VACANT"));

        mockMvc.perform(get("/api/apartments/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.apartmentId").value(1));
    }

    @Test
    void getById_notFound_returns404() throws Exception {
        when(service.getById(999999)).thenThrow(new NotFoundException("khong thay"));

        mockMvc.perform(get("/api/apartments/999999"))
                .andExpect(status().isNotFound());
    }

    @Test
    void getByCode_found_returns200() throws Exception {
        when(service.getByCode("A1001")).thenReturn(response(1, "A1001", "RESIDENTIAL", "VACANT"));

        mockMvc.perform(get("/api/apartments/code/A1001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.apartmentCode").value("A1001"));
    }

    @Test
    void getByCode_notFound_returns404() throws Exception {
        when(service.getByCode("ZZZ")).thenThrow(new NotFoundException("khong thay"));

        mockMvc.perform(get("/api/apartments/code/ZZZ"))
                .andExpect(status().isNotFound());
    }

    // ---------- GET all ----------

    @Test
    void getAll_noStatus_returnsArray() throws Exception {
        when(service.getAll(null)).thenReturn(List.of(
                response(1, "A1", "RESIDENTIAL", "VACANT"),
                response(2, "A2", "RESIDENTIAL", "OCCUPIED")));

        mockMvc.perform(get("/api/apartments"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void getAll_withStatus_passesParamToService() throws Exception {
        when(service.getAll(eq("VACANT"))).thenReturn(List.of(response(1, "A1", "RESIDENTIAL", "VACANT")));

        mockMvc.perform(get("/api/apartments").param("status", "VACANT"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].apartmentStatus").value("VACANT"));
    }

    @Test
    void getAll_invalidStatus_returns409() throws Exception {
        when(service.getAll("ABC")).thenThrow(new BusinessException("status sai"));

        mockMvc.perform(get("/api/apartments").param("status", "ABC"))
                .andExpect(status().isConflict());
    }

    // ---------- PATCH ----------

    @Test
    void updateApartment_onlyNote_returns200() throws Exception {
        when(service.updateApartment(eq(1), any()))
                .thenReturn(response(1, "A1001", "RESIDENTIAL", "VACANT"));

        mockMvc.perform(patch("/api/apartments/1")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"note\":\"moi\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void updateApartment_invalidType_returns400() throws Exception {
        mockMvc.perform(patch("/api/apartments/1")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"apartmentType\":\"VILLA\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.apartmentType").exists());
    }

    @Test
    void updateApartment_noteTooLong_returns400() throws Exception {
        String longNote = "x".repeat(51);

        mockMvc.perform(patch("/api/apartments/1")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"note\":\"" + longNote + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.note").exists());
    }

    @Test
    void updateApartment_notFound_returns404() throws Exception {
        when(service.updateApartment(eq(999999), any())).thenThrow(new NotFoundException("khong thay"));

        mockMvc.perform(patch("/api/apartments/999999")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"note\":\"x\"}"))
                .andExpect(status().isNotFound());
    }

    // ---------- count ----------

    @Test
    void countByStatus_returnsNumber() throws Exception {
        when(service.countByStatus("VACANT")).thenReturn(5L);

        mockMvc.perform(get("/api/apartments/count").param("status", "VACANT"))
                .andExpect(status().isOk())
                .andExpect(content().string("5"));
    }

    @Test
    void countByStatus_invalidStatus_returns409() throws Exception {
        when(service.countByStatus("ABC")).thenThrow(new BusinessException("status sai"));

        mockMvc.perform(get("/api/apartments/count").param("status", "ABC"))
                .andExpect(status().isConflict());
    }
}