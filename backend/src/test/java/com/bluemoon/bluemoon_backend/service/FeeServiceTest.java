package com.bluemoon.bluemoon_backend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.bluemoon.bluemoon_backend.dto.fee.AddFeeRequest;
import com.bluemoon.bluemoon_backend.dto.fee.FeeResponse;
import com.bluemoon.bluemoon_backend.dto.fee.UpdateFeeRequest;
import com.bluemoon.bluemoon_backend.entity.Fee;
import com.bluemoon.bluemoon_backend.entity.UserAccount;
import com.bluemoon.bluemoon_backend.exception.BusinessException;
import com.bluemoon.bluemoon_backend.exception.NotFoundException;
import com.bluemoon.bluemoon_backend.repository.FeeRepository;

/** Unit test FeeService (không Spring, không DB). */
@ExtendWith(MockitoExtension.class)
class FeeServiceTest {

    @Mock FeeRepository feeRepo;
    @Mock UserAccountService userAccountService;
    @InjectMocks FeeService service;

    static final LocalDate START = LocalDate.of(2024, 1, 1);

    UserAccount admin() {
        UserAccount u = new UserAccount();
        u.setUserId(3);
        u.setUsername("admin");
        return u;
    }

    Fee fee(int id, String name, String category, String method, String status) {
        Fee f = new Fee();
        f.setFeeId(id);
        f.setFeeName(name);
        f.setFeeCategory(category);
        f.setCalcMethod(method);
        f.setStartDate(START);
        f.setStatus(status);
        f.setCreatedBy(admin());
        return f;
    }

    AddFeeRequest add(String name, String category, String method, LocalDate end) {
        return new AddFeeRequest(name, category, method, "mo ta", START, end);
    }

    @Nested
    class Add {
        @Test
        void mandatoryPerM2_createsActiveFeeWithCreatorFromUsername() {
            when(feeRepo.existsByFeeNameIgnoreCase("Phi dich vu")).thenReturn(false);
            when(userAccountService.getEntityByUsername("admin")).thenReturn(admin());
            when(feeRepo.save(any(Fee.class))).thenAnswer(i -> i.getArgument(0));

            FeeResponse res = service.add(add("  Phi dich vu ", "MANDATORY", "PER_M2", null), "admin");

            assertThat(res.status()).isEqualTo("ACTIVE");
            assertThat(res.feeName()).isEqualTo("Phi dich vu");
            assertThat(res.createdByUsername()).isEqualTo("admin");
            ArgumentCaptor<Fee> saved = ArgumentCaptor.forClass(Fee.class);
            verify(feeRepo).save(saved.capture());
            assertThat(saved.getValue().getCreatedBy().getUsername()).isEqualTo("admin");
        }

        @ParameterizedTest
        @CsvSource({
            "MANDATORY,PER_M2", "MANDATORY,PER_VEHICLE", "MANDATORY,FIXED",
            "VOLUNTARY,MANUAL", "COLLECTION_ON_BEHALF,MANUAL"
        })
        void validPairs_areAccepted(String category, String method) {
            when(feeRepo.existsByFeeNameIgnoreCase("X")).thenReturn(false);
            when(userAccountService.getEntityByUsername("admin")).thenReturn(admin());
            when(feeRepo.save(any(Fee.class))).thenAnswer(i -> i.getArgument(0));

            FeeResponse res = service.add(add("X", category, method, null), "admin");

            assertThat(res.feeCategory()).isEqualTo(category);
            assertThat(res.calcMethod()).isEqualTo(method);
        }

        @ParameterizedTest
        @CsvSource({
            "VOLUNTARY,PER_M2", "VOLUNTARY,FIXED", "VOLUNTARY,PER_VEHICLE",
            "COLLECTION_ON_BEHALF,PER_M2", "COLLECTION_ON_BEHALF,FIXED",
            "MANDATORY,MANUAL", "OTHER,PER_M2", "MANDATORY,OTHER"
        })
        void invalidPairs_throwBusiness(String category, String method) {
            when(feeRepo.existsByFeeNameIgnoreCase("X")).thenReturn(false);

            assertThatThrownBy(() -> service.add(add("X", category, method, null), "admin"))
                    .isInstanceOf(BusinessException.class);
            verify(feeRepo, never()).save(any());
        }

        @Test
        void duplicateNameIgnoringCase_throwsBusiness() {
            when(feeRepo.existsByFeeNameIgnoreCase("phi dich vu")).thenReturn(true);

            assertThatThrownBy(() -> service.add(add("phi dich vu", "MANDATORY", "PER_M2", null), "admin"))
                    .isInstanceOf(BusinessException.class);
            verify(feeRepo, never()).save(any());
        }

        @Test
        void endDateBeforeStartDate_throwsBusiness() {
            when(feeRepo.existsByFeeNameIgnoreCase("X")).thenReturn(false);

            assertThatThrownBy(() -> service.add(add("X", "MANDATORY", "PER_M2", START.minusDays(1)), "admin"))
                    .isInstanceOf(BusinessException.class);
        }

        @Test
        void endDateEqualToStartDate_isAllowed() {
            when(feeRepo.existsByFeeNameIgnoreCase("X")).thenReturn(false);
            when(userAccountService.getEntityByUsername("admin")).thenReturn(admin());
            when(feeRepo.save(any(Fee.class))).thenAnswer(i -> i.getArgument(0));

            assertThat(service.add(add("X", "VOLUNTARY", "MANUAL", START), "admin").endDate()).isEqualTo(START);
        }

        @Test
        void unknownUsername_throwsNotFoundAndSavesNothing() {
            when(feeRepo.existsByFeeNameIgnoreCase("X")).thenReturn(false);
            when(userAccountService.getEntityByUsername("ghost")).thenThrow(new NotFoundException("no user"));

            assertThatThrownBy(() -> service.add(add("X", "MANDATORY", "PER_M2", null), "ghost"))
                    .isInstanceOf(NotFoundException.class);
            verify(feeRepo, never()).save(any());
        }
    }

    @Nested
    class Update {
        @Test
        void renameToNameOfAnotherFee_throwsBusiness() {
            when(feeRepo.findById(1)).thenReturn(Optional.of(fee(1, "A", "MANDATORY", "PER_M2", "ACTIVE")));
            when(feeRepo.existsByFeeNameIgnoreCaseAndFeeIdNot("B", 1)).thenReturn(true);
            UpdateFeeRequest req = new UpdateFeeRequest();
            req.setFeeName("B");

            assertThatThrownBy(() -> service.update(1, req)).isInstanceOf(BusinessException.class);
        }

        @Test
        void changingOnlyCaseOfOwnName_doesNotCheckDuplicate() {
            Fee f = fee(1, "Phi quan ly", "MANDATORY", "PER_M2", "ACTIVE");
            when(feeRepo.findById(1)).thenReturn(Optional.of(f));
            UpdateFeeRequest req = new UpdateFeeRequest();
            req.setFeeName("PHI QUAN LY");

            service.update(1, req);

            assertThat(f.getFeeName()).isEqualTo("PHI QUAN LY");
            verify(feeRepo, never()).existsByFeeNameIgnoreCaseAndFeeIdNot(anyString(), anyInt());
        }

        @Test
        void blankName_throwsBusiness() {
            when(feeRepo.findById(1)).thenReturn(Optional.of(fee(1, "A", "MANDATORY", "PER_M2", "ACTIVE")));
            UpdateFeeRequest req = new UpdateFeeRequest();
            req.setFeeName("   ");

            assertThatThrownBy(() -> service.update(1, req)).isInstanceOf(BusinessException.class);
        }

        @Test
        void endDateBeforeStartDate_throwsBusiness() {
            when(feeRepo.findById(1)).thenReturn(Optional.of(fee(1, "A", "MANDATORY", "PER_M2", "ACTIVE")));
            UpdateFeeRequest req = new UpdateFeeRequest();
            req.setEndDate(START.minusDays(1));

            assertThatThrownBy(() -> service.update(1, req)).isInstanceOf(BusinessException.class);
        }

        @Test
        void setsEndDateAndDescription_andExplicitNullClearsThem() {
            Fee f = fee(1, "A", "MANDATORY", "PER_M2", "ACTIVE");
            f.setDescription("cu");
            when(feeRepo.findById(1)).thenReturn(Optional.of(f));

            UpdateFeeRequest set = new UpdateFeeRequest();
            set.setEndDate(LocalDate.of(2024, 12, 31));
            set.setDescription("moi");
            service.update(1, set);
            assertThat(f.getEndDate()).isEqualTo(LocalDate.of(2024, 12, 31));
            assertThat(f.getDescription()).isEqualTo("moi");

            UpdateFeeRequest clear = new UpdateFeeRequest();
            clear.setEndDate(null);
            clear.setDescription(null);
            service.update(1, clear);
            assertThat(f.getEndDate()).isNull();
            assertThat(f.getDescription()).isNull();
        }

        @Test
        void fieldsNotProvided_areLeftUntouched() {
            Fee f = fee(1, "A", "MANDATORY", "PER_M2", "ACTIVE");
            f.setDescription("cu");
            f.setEndDate(LocalDate.of(2024, 12, 31));
            when(feeRepo.findById(1)).thenReturn(Optional.of(f));

            service.update(1, new UpdateFeeRequest());

            assertThat(f.getFeeName()).isEqualTo("A");
            assertThat(f.getDescription()).isEqualTo("cu");
            assertThat(f.getEndDate()).isEqualTo(LocalDate.of(2024, 12, 31));
        }

        @Test
        void missingFee_throwsNotFound() {
            when(feeRepo.findById(1)).thenReturn(Optional.empty());
            assertThatThrownBy(() -> service.update(1, new UpdateFeeRequest())).isInstanceOf(NotFoundException.class);
        }
    }

    @Nested
    class Close {
        @Test
        void activeFee_becomesClosed() {
            Fee f = fee(1, "A", "VOLUNTARY", "MANUAL", "ACTIVE");
            when(feeRepo.findById(1)).thenReturn(Optional.of(f));

            assertThat(service.close(1).status()).isEqualTo("CLOSED");
            assertThat(f.getStatus()).isEqualTo("CLOSED");
        }

        @Test
        void closingTwice_throwsBusiness() {
            when(feeRepo.findById(1)).thenReturn(Optional.of(fee(1, "A", "VOLUNTARY", "MANUAL", "CLOSED")));
            assertThatThrownBy(() -> service.close(1)).isInstanceOf(BusinessException.class);
        }

        @Test
        void missingFee_throwsNotFound() {
            when(feeRepo.findById(1)).thenReturn(Optional.empty());
            assertThatThrownBy(() -> service.close(1)).isInstanceOf(NotFoundException.class);
        }
    }

    @Nested
    class Reopen {
        @Test
        void closedFee_becomesActive_andEndDateKept() {
            Fee f = fee(1, "A", "VOLUNTARY", "MANUAL", "CLOSED");
            LocalDate end = f.getEndDate();
            when(feeRepo.findById(1)).thenReturn(Optional.of(f));

            assertThat(service.reopen(1).status()).isEqualTo("ACTIVE");
            assertThat(f.getStatus()).isEqualTo("ACTIVE");
            assertThat(f.getEndDate()).isEqualTo(end);
        }

        @Test
        void reopeningActive_throwsBusiness() {
            when(feeRepo.findById(1)).thenReturn(Optional.of(fee(1, "A", "VOLUNTARY", "MANUAL", "ACTIVE")));
            assertThatThrownBy(() -> service.reopen(1)).isInstanceOf(BusinessException.class);
        }

        @Test
        void missingFee_throwsNotFound() {
            when(feeRepo.findById(1)).thenReturn(Optional.empty());
            assertThatThrownBy(() -> service.reopen(1)).isInstanceOf(NotFoundException.class);
        }
    }

    @Nested
    class Queries {
        @Test
        void getById_foundAndMissing() {
            when(feeRepo.findById(1)).thenReturn(Optional.of(fee(1, "A", "MANDATORY", "PER_M2", "ACTIVE")));
            when(feeRepo.findById(2)).thenReturn(Optional.empty());

            assertThat(service.getById(1).feeName()).isEqualTo("A");
            assertThatThrownBy(() -> service.getById(2)).isInstanceOf(NotFoundException.class);
        }

        @Test
        void search_blankFiltersBecomeNull_andValuesAreTrimmed() {
            when(feeRepo.search(null, "MANDATORY", null))
                    .thenReturn(List.of(fee(1, "A", "MANDATORY", "PER_M2", "ACTIVE")));

            assertThat(service.search("  ", " MANDATORY ", "")).hasSize(1);
            verify(feeRepo).search(null, "MANDATORY", null);
        }

        @Test
        void findActiveBetween_delegatesToRepository() {
            LocalDate end = LocalDate.of(2024, 6, 30);
            Fee f = fee(1, "A", "MANDATORY", "PER_M2", "ACTIVE");
            when(feeRepo.findActiveBetween(LocalDate.of(2024, 6, 1), end)).thenReturn(List.of(f));

            assertThat(service.findActiveBetween(LocalDate.of(2024, 6, 1), end)).containsExactly(f);
        }
    }
}
