package com.bluemoon.bluemoon_backend.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

import com.bluemoon.bluemoon_backend.config.SecurityConfig;
import com.bluemoon.bluemoon_backend.dto.stats.CollectedResponse;
import com.bluemoon.bluemoon_backend.dto.stats.ContributionTableResponse;
import com.bluemoon.bluemoon_backend.dto.stats.FeeStatsResponse;
import com.bluemoon.bluemoon_backend.dto.stats.OverviewResponse;
import com.bluemoon.bluemoon_backend.dto.stats.PeriodStatsResponse;
import com.bluemoon.bluemoon_backend.exception.NotFoundException;
import com.bluemoon.bluemoon_backend.service.StatsService;

/** Test tầng web của Thống kê. */
@WebMvcTest(StatsController.class)
@Import(SecurityConfig.class)
@WithMockUser(roles = "ADMIN")
class StatsControllerTest {

    @Autowired MockMvc mvc;

    @MockitoBean StatsService statsService;

    static final LocalDate JUNE = LocalDate.of(2024, 6, 1);

    @Test
    void overview_returnsAllCounts() throws Exception {
        when(statsService.overview()).thenReturn(new OverviewResponse(5, 20, 18, 4, 60, 3, 2, 7));

        mvc.perform(get("/api/stats/overview"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.vacantApartments").value(5))
                .andExpect(jsonPath("$.occupiedApartments").value(20))
                .andExpect(jsonPath("$.activeHouseholds").value(18))
                .andExpect(jsonPath("$.movedOutHouseholds").value(4))
                .andExpect(jsonPath("$.permanentResidents").value(60))
                .andExpect(jsonPath("$.temporaryResidents").value(3))
                .andExpect(jsonPath("$.absentResidents").value(2))
                .andExpect(jsonPath("$.movedOutResidents").value(7));
    }

    @Test
    void period_returnsDueCollectedRateAndUnpaidCount() throws Exception {
        when(statsService.period(JUNE))
                .thenReturn(new PeriodStatsResponse(JUNE, 720_000L, 520_000L, new BigDecimal("0.7222"), 1));

        mvc.perform(get("/api/stats/period").param("period", "2024-06-01"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalDue").value(720000))
                .andExpect(jsonPath("$.totalPaid").value(520000))
                .andExpect(jsonPath("$.collectionRate").value(0.7222))
                .andExpect(jsonPath("$.unpaidCount").value(1));
    }

    @Test
    void period_notFirstDay_returns400() throws Exception {
        when(statsService.period(LocalDate.of(2024, 6, 15)))
                .thenThrow(new ResponseStatusException(HttpStatus.BAD_REQUEST, "period must be first day"));

        mvc.perform(get("/api/stats/period").param("period", "2024-06-15")).andExpect(status().isBadRequest());
    }

    @Test
    void period_missingParam_returns400() throws Exception {
        mvc.perform(get("/api/stats/period")).andExpect(status().isBadRequest());
        verify(statsService, never()).period(any());
    }

    @Test
    void period_malformedDate_returns400() throws Exception {
        mvc.perform(get("/api/stats/period").param("period", "junio")).andExpect(status().isBadRequest());
    }

    @Test
    void fee_withoutPeriod_passesNull() throws Exception {
        when(statsService.fee(10, null)).thenReturn(new FeeStatsResponse(10, "Phi dich vu", null, 900_000L));

        mvc.perform(get("/api/stats/fees/10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.feeName").value("Phi dich vu"))
                .andExpect(jsonPath("$.totalPaid").value(900000));

        verify(statsService).fee(10, null);
    }

    @Test
    void fee_withPeriod_passesPeriod() throws Exception {
        when(statsService.fee(10, JUNE)).thenReturn(new FeeStatsResponse(10, "Phi dich vu", JUNE, 420_000L));

        mvc.perform(get("/api/stats/fees/10").param("period", "2024-06-01"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.period").value("2024-06-01"))
                .andExpect(jsonPath("$.totalPaid").value(420000));
    }

    @Test
    void fee_unknownFee_returns404() throws Exception {
        when(statsService.fee(99, null)).thenThrow(new NotFoundException("no fee"));

        mvc.perform(get("/api/stats/fees/99")).andExpect(status().isNotFound());
    }

    @Test
    void contributions_returnsHouseholdByFeeTable() throws Exception {
        when(statsService.contributions(JUNE)).thenReturn(new ContributionTableResponse(
                JUNE,
                List.of(new ContributionTableResponse.FeeColumn(10, "Phi dich vu"),
                        new ContributionTableResponse.FeeColumn(11, "Phi gui xe")),
                List.of(new ContributionTableResponse.Row(1, "H01", List.of(420_000L, 0L), 420_000L),
                        new ContributionTableResponse.Row(2, "H02", Arrays.asList(100_000L, null), 100_000L)),
                List.of(520_000L, 0L), 520_000L));

        mvc.perform(get("/api/stats/contributions").param("period", "2024-06-01"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fees.length()").value(2))
                .andExpect(jsonPath("$.fees[1].feeName").value("Phi gui xe"))
                .andExpect(jsonPath("$.rows[0].householdCode").value("H01"))
                .andExpect(jsonPath("$.rows[0].paid[0]").value(420000))
                .andExpect(jsonPath("$.rows[1].paid[1]").doesNotExist())
                .andExpect(jsonPath("$.columnTotals[0]").value(520000))
                .andExpect(jsonPath("$.grandTotal").value(520000));
    }

    @Test
    void contributions_notFirstDay_returns400() throws Exception {
        when(statsService.contributions(LocalDate.of(2024, 6, 15)))
                .thenThrow(new ResponseStatusException(HttpStatus.BAD_REQUEST, "period must be first day"));

        mvc.perform(get("/api/stats/contributions").param("period", "2024-06-15"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void collected_returnsTotal() throws Exception {
        LocalDateTime from = LocalDateTime.of(2024, 6, 1, 0, 0);
        LocalDateTime to = LocalDateTime.of(2024, 7, 1, 0, 0);
        when(statsService.collected(from, to)).thenReturn(new CollectedResponse(from, to, 1_234_000L));

        mvc.perform(get("/api/stats/collected").param("from", "2024-06-01T00:00:00").param("to", "2024-07-01T00:00:00"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1234000));
    }

    @Test
    void collected_fromNotBeforeTo_returns400() throws Exception {
        LocalDateTime t = LocalDateTime.of(2024, 6, 1, 0, 0);
        when(statsService.collected(t, t))
                .thenThrow(new ResponseStatusException(HttpStatus.BAD_REQUEST, "from must be before to"));

        mvc.perform(get("/api/stats/collected").param("from", "2024-06-01T00:00:00").param("to", "2024-06-01T00:00:00"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void collected_missingTo_returns400() throws Exception {
        mvc.perform(get("/api/stats/collected").param("from", "2024-06-01T00:00:00"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(roles = "RESIDENT")
    void resident_cannotSeeStats_returns403() throws Exception {
        mvc.perform(get("/api/stats/overview")).andExpect(status().isForbidden());
        mvc.perform(get("/api/stats/period").param("period", "2024-06-01")).andExpect(status().isForbidden());
        mvc.perform(get("/api/stats/contributions").param("period", "2024-06-01")).andExpect(status().isForbidden());
    }

    @Test
    @org.springframework.security.test.context.support.WithAnonymousUser
    void anonymous_returns401() throws Exception {
        mvc.perform(get("/api/stats/overview")).andExpect(status().isUnauthorized());
    }
}
