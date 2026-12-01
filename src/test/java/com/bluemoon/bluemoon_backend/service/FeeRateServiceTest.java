package com.bluemoon.bluemoon_backend.service;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.bluemoon.bluemoon_backend.dto.fee.AddFeeRateRequest;
import com.bluemoon.bluemoon_backend.entity.Fee;
import com.bluemoon.bluemoon_backend.entity.FeeRate;
import com.bluemoon.bluemoon_backend.repository.FeeRateRepository;
import com.bluemoon.bluemoon_backend.repository.FeeRepository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FeeRateServiceTest {
    @Mock FeeRateRepository feeRateRepo;
    @Mock FeeRepository feeRepo;
    @InjectMocks FeeRateService service;

    @Test
    void addingNewVehicleRateClosesOldRateAndKeepsBothEffectiveBoundaries() {
        Fee fee = new Fee();
        fee.setFeeId(7);
        fee.setCalcMethod("PER_VEHICLE");

        FeeRate oldRate = new FeeRate();
        oldRate.setFee(fee);
        oldRate.setAppliesTo("MOTORBIKE");
        oldRate.setAmount(70_000L);
        oldRate.setEffectiveFrom(LocalDate.of(2024, 1, 1));

        when(feeRepo.findById(7)).thenReturn(Optional.of(fee));
        when(feeRateRepo.findByFee_FeeIdAndAppliesToAndEffectiveToIsNullOrderByEffectiveFromDesc(
                7, "MOTORBIKE")).thenReturn(List.of(oldRate));
        when(feeRateRepo.save(any(FeeRate.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.addRate(7, new AddFeeRateRequest("MOTORBIKE", 80_000L,
                LocalDate.of(2025, 1, 1)));

        assertThat(oldRate.getEffectiveTo()).isEqualTo(LocalDate.of(2024, 12, 31));
        ArgumentCaptor<FeeRate> savedRates = ArgumentCaptor.forClass(FeeRate.class);
        verify(feeRateRepo, times(2)).save(savedRates.capture());
        FeeRate newRate = savedRates.getAllValues().get(1);

        when(feeRateRepo.findEffectiveRates(7, "MOTORBIKE", LocalDate.of(2024, 12, 31)))
                .thenReturn(List.of(oldRate));
        when(feeRateRepo.findEffectiveRates(7, "MOTORBIKE", LocalDate.of(2025, 1, 1)))
                .thenReturn(List.of(newRate));

        assertThat(service.getEffectiveAmount(7, "MOTORBIKE", LocalDate.of(2024, 12, 31)))
                .isEqualTo(70_000L);
        assertThat(service.getEffectiveAmount(7, "MOTORBIKE", LocalDate.of(2025, 1, 1)))
                .isEqualTo(80_000L);
    }

    @Test
    void findEffectiveAmountReturnsEmptyWithoutThrowingWhenNoRateExists() {
        when(feeRateRepo.findEffectiveRates(7, "CAR", LocalDate.of(2025, 1, 1)))
                .thenReturn(List.of());

        assertThat(service.findEffectiveAmount(7, "CAR", LocalDate.of(2025, 1, 1)))
                .isEqualTo(Optional.empty());
    }
}
