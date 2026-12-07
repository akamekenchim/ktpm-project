package com.bluemoon.bluemoon_backend.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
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
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.bluemoon.bluemoon_backend.config.SecurityConfig;
import com.bluemoon.bluemoon_backend.dto.vehicle.AddVehicleRequest;
import com.bluemoon.bluemoon_backend.dto.vehicle.UpdateVehicleRequest;
import com.bluemoon.bluemoon_backend.dto.vehicle.VehicleResponse;
import com.bluemoon.bluemoon_backend.exception.BusinessException;
import com.bluemoon.bluemoon_backend.exception.NotFoundException;
import com.bluemoon.bluemoon_backend.service.VehicleService;

/** Test tầng web của Vehicle: URL, mã HTTP, binding JSON, @Valid và GlobalExceptionHandler. */
@WebMvcTest(VehicleController.class)
@Import(SecurityConfig.class)
@WithMockUser(roles = "ADMIN")
class VehicleControllerTest {

    @Autowired MockMvc mvc;

    @MockitoBean VehicleService vehicleService;

    static final VehicleResponse MOTORBIKE = new VehicleResponse(
            1, 10, "H01", "59A-12345", "MOTORBIKE", "Honda", LocalDate.of(2024, 1, 1), "ACTIVE");

    static final String VALID_BODY = """
            {"householdId":10,"plateNumber":"59A-12345","vehicleType":"MOTORBIKE","brand":"Honda",
             "registeredDate":"2024-01-01"}
            """;

    // ---------------- POST /api/vehicles ----------------

    @Test
    void add_valid_returns201WithActiveStatus() throws Exception {
        when(vehicleService.add(any(AddVehicleRequest.class))).thenReturn(MOTORBIKE);

        mvc.perform(post("/api/vehicles").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.vehicleId").value(1))
                .andExpect(jsonPath("$.householdCode").value("H01"))
                .andExpect(jsonPath("$.vehicleStatus").value("ACTIVE"));
    }

    @Test
    void add_bodyIsActuallyRead() throws Exception {
        when(vehicleService.add(any(AddVehicleRequest.class))).thenReturn(MOTORBIKE);

        mvc.perform(post("/api/vehicles").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isCreated());

        verify(vehicleService).add(new AddVehicleRequest(10, "59A-12345", "MOTORBIKE", "Honda",
                LocalDate.of(2024, 1, 1)));
    }

    @Test
    void add_bicycleType_returns400() throws Exception {
        mvc.perform(post("/api/vehicles").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"householdId":10,"plateNumber":"59A-1","vehicleType":"BICYCLE"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.vehicleType").exists());

        verify(vehicleService, never()).add(any());
    }

    @Test
    void add_missingHouseholdAndPlate_returns400() throws Exception {
        mvc.perform(post("/api/vehicles").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"vehicleType":"CAR"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.householdId").exists())
                .andExpect(jsonPath("$.fieldErrors.plateNumber").exists());
    }

    @Test
    void add_futureRegisteredDate_returns400() throws Exception {
        mvc.perform(post("/api/vehicles").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"householdId":10,"plateNumber":"59A-1","vehicleType":"CAR",
                                 "registeredDate":"2999-01-01"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.registeredDate").exists());
    }

    @Test
    void add_malformedJson_returns400() throws Exception {
        mvc.perform(post("/api/vehicles").contentType(MediaType.APPLICATION_JSON).content("{not json"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void add_clientCannotChooseStatus_statusFieldIsIgnored() throws Exception {
        when(vehicleService.add(any(AddVehicleRequest.class))).thenReturn(MOTORBIKE);

        mvc.perform(post("/api/vehicles").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"householdId":10,"plateNumber":"59A-12345","vehicleType":"MOTORBIKE",
                                 "vehicleStatus":"CANCELLED"}
                                """))
                .andExpect(status().isCreated());

        verify(vehicleService).add(new AddVehicleRequest(10, "59A-12345", "MOTORBIKE", null, null));
    }

    @Test
    void add_movedOutHousehold_returns409() throws Exception {
        when(vehicleService.add(any())).thenThrow(new BusinessException("household not active"));

        mvc.perform(post("/api/vehicles").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("household not active"));
    }

    @Test
    void add_duplicatePlate_returns409() throws Exception {
        when(vehicleService.add(any())).thenThrow(new BusinessException("plate exists"));

        mvc.perform(post("/api/vehicles").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isConflict());
    }

    @Test
    void add_unknownHousehold_returns404() throws Exception {
        when(vehicleService.add(any())).thenThrow(new NotFoundException("no household"));

        mvc.perform(post("/api/vehicles").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isNotFound());
    }

    // ---------------- GET ----------------

    @Test
    void getById_returns200() throws Exception {
        when(vehicleService.getById(1)).thenReturn(MOTORBIKE);

        mvc.perform(get("/api/vehicles/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.plateNumber").value("59A-12345"));
    }

    @Test
    void getById_notFound_returns404() throws Exception {
        when(vehicleService.getById(99)).thenThrow(new NotFoundException("no vehicle"));

        mvc.perform(get("/api/vehicles/99")).andExpect(status().isNotFound());
    }

    @Test
    void getById_nonNumericId_returns400() throws Exception {
        mvc.perform(get("/api/vehicles/abc")).andExpect(status().isBadRequest());
    }

    @Test
    void getByPlate_returns200() throws Exception {
        when(vehicleService.getByPlate("59A-12345")).thenReturn(MOTORBIKE);

        mvc.perform(get("/api/vehicles/plate/59A-12345"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.vehicleId").value(1));
    }

    @Test
    void getByPlate_notFound_returns404() throws Exception {
        when(vehicleService.getByPlate("NOPE")).thenThrow(new NotFoundException("no vehicle"));

        mvc.perform(get("/api/vehicles/plate/NOPE")).andExpect(status().isNotFound());
    }

    @Test
    void getByHousehold_passesStatusParam() throws Exception {
        when(vehicleService.getByHousehold(10, "ACTIVE")).thenReturn(List.of(MOTORBIKE));

        mvc.perform(get("/api/households/10/vehicles").param("status", "ACTIVE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].vehicleType").value("MOTORBIKE"));

        verify(vehicleService).getByHousehold(10, "ACTIVE");
    }

    @Test
    void getByHousehold_withoutStatus_passesNull() throws Exception {
        when(vehicleService.getByHousehold(10, null)).thenReturn(List.of());

        mvc.perform(get("/api/households/10/vehicles")).andExpect(status().isOk());

        verify(vehicleService).getByHousehold(10, null);
    }

    @Test
    void getByHousehold_unknownHousehold_returns404() throws Exception {
        when(vehicleService.getByHousehold(99, null)).thenThrow(new NotFoundException("no household"));

        mvc.perform(get("/api/households/99/vehicles")).andExpect(status().isNotFound());
    }

    // ---------------- PATCH / cancel ----------------

    @Test
    void update_valid_returns200() throws Exception {
        when(vehicleService.update(eq(1), any(UpdateVehicleRequest.class))).thenReturn(MOTORBIKE);

        mvc.perform(patch("/api/vehicles/1").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"brand":"Yamaha"}
                                """))
                .andExpect(status().isOk());

        verify(vehicleService).update(1, new UpdateVehicleRequest("Yamaha"));
    }

    @Test
    void update_brandTooLong_returns400() throws Exception {
        mvc.perform(patch("/api/vehicles/1").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"brand\":\"" + "b".repeat(31) + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.brand").exists());

        verify(vehicleService, never()).update(anyInt(), any());
    }

    @Test
    void update_notFound_returns404() throws Exception {
        when(vehicleService.update(eq(99), any())).thenThrow(new NotFoundException("no vehicle"));

        mvc.perform(patch("/api/vehicles/99").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void cancel_returns200WithCancelledStatus() throws Exception {
        when(vehicleService.cancel(1)).thenReturn(new VehicleResponse(
                1, 10, "H01", "59A-12345", "MOTORBIKE", "Honda", LocalDate.of(2024, 1, 1), "CANCELLED"));

        mvc.perform(post("/api/vehicles/1/cancel"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.vehicleStatus").value("CANCELLED"));
    }

    @Test
    void cancel_secondTime_returns409() throws Exception {
        when(vehicleService.cancel(1)).thenThrow(new BusinessException("already cancelled"));

        mvc.perform(post("/api/vehicles/1/cancel")).andExpect(status().isConflict());
    }

    @Test
    void cancel_notFound_returns404() throws Exception {
        when(vehicleService.cancel(99)).thenThrow(new NotFoundException("no vehicle"));

        mvc.perform(post("/api/vehicles/99/cancel")).andExpect(status().isNotFound());
    }

    // ---------------- Không có API xóa ----------------

    @Test
    void noDeleteEndpoint() throws Exception {
        mvc.perform(delete("/api/vehicles/1")).andExpect(status().isMethodNotAllowed());
    }

    // ---------------- Phân quyền ----------------

    @Test
    @WithMockUser(roles = "RESIDENT")
    void resident_cannotUseVehicleApi_returns403() throws Exception {
        mvc.perform(get("/api/vehicles/1")).andExpect(status().isForbidden());
        mvc.perform(post("/api/vehicles").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isForbidden());
    }

    @Test
    @org.springframework.security.test.context.support.WithAnonymousUser
    void anonymous_returns401() throws Exception {
        mvc.perform(get("/api/vehicles/1")).andExpect(status().isUnauthorized());
    }

    // ---------------- GET /api/vehicles ----------------

    @Test
    void search_passesOptionalParams() throws Exception {
        when(vehicleService.search("ACTIVE", null, "59a")).thenReturn(List.of(MOTORBIKE));

        mvc.perform(get("/api/vehicles").param("status", "ACTIVE").param("plate", "59a"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].plateNumber").value("59A-12345"));
        mvc.perform(get("/api/vehicles")).andExpect(status().isOk());
        verify(vehicleService).search(null, null, null);
    }

    @Test
    @WithMockUser(roles = "RESIDENT")
    void search_resident_returns403() throws Exception {
        mvc.perform(get("/api/vehicles")).andExpect(status().isForbidden());
    }
}
