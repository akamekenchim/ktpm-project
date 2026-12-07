package com.bluemoon.bluemoon_backend.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import javax.crypto.spec.SecretKeySpec;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import com.bluemoon.bluemoon_backend.config.AuthConfig;
import com.bluemoon.bluemoon_backend.config.SecurityBeans;
import com.bluemoon.bluemoon_backend.config.SecurityConfig;
import com.bluemoon.bluemoon_backend.controller.ApartmentController;
import com.bluemoon.bluemoon_backend.controller.AuthController;
import com.bluemoon.bluemoon_backend.controller.ChargeController;
import com.bluemoon.bluemoon_backend.controller.FeeController;
import com.bluemoon.bluemoon_backend.controller.PaymentController;
import com.bluemoon.bluemoon_backend.controller.UserAccountController;
import com.bluemoon.bluemoon_backend.entity.Charge;
import com.bluemoon.bluemoon_backend.entity.Household;
import com.bluemoon.bluemoon_backend.entity.Payment;
import com.bluemoon.bluemoon_backend.entity.Resident;
import com.bluemoon.bluemoon_backend.entity.UserAccount;
import com.bluemoon.bluemoon_backend.repository.ChargeRepository;
import com.bluemoon.bluemoon_backend.repository.PaymentRepository;
import com.bluemoon.bluemoon_backend.repository.ResidentRepository;
import com.bluemoon.bluemoon_backend.repository.UserAccountRepository;
import com.bluemoon.bluemoon_backend.service.ApartmentService;
import com.bluemoon.bluemoon_backend.service.AuthService;
import com.bluemoon.bluemoon_backend.service.ChargeService;
import com.bluemoon.bluemoon_backend.service.FeeRateService;
import com.bluemoon.bluemoon_backend.service.FeeService;
import com.bluemoon.bluemoon_backend.service.HouseholdService;
import com.bluemoon.bluemoon_backend.service.JwtTokenService;
import com.bluemoon.bluemoon_backend.service.PaymentService;
import com.bluemoon.bluemoon_backend.service.UserAccountService;
import com.nimbusds.jose.jwk.source.ImmutableSecret;

/**
 * Đăng nhập + phân quyền chạy qua filter chain thật, với token thật do JwtTokenService phát.
 * Chỉ repository (và service nghiệp vụ không liên quan) là giả, nên không cần MySQL.
 */
@WebMvcTest({AuthController.class, UserAccountController.class, ApartmentController.class,
        ChargeController.class, PaymentController.class, FeeController.class})
@Import({SecurityConfig.class, AuthConfig.class, SecurityBeans.class, AuthService.class,
        JwtTokenService.class, UserAccountService.class, HouseholdAccess.class})
class AuthSecurityTest {

    static final String PASSWORD = "secret123";
    static final String ORIGIN = "http://localhost:5173";

    @Autowired MockMvc mockMvc;
    @Autowired PasswordEncoder encoder;
    @Autowired JwtTokenService tokens;
    @Autowired JwtEncoder jwtEncoder;

    @MockitoBean UserAccountRepository userRepo;
    @MockitoBean ResidentRepository residentRepo;
    @MockitoBean ChargeRepository chargeRepo;
    @MockitoBean PaymentRepository paymentRepo;
    @MockitoBean ApartmentService apartmentService;
    @MockitoBean HouseholdService householdService;
    @MockitoBean ChargeService chargeService;
    @MockitoBean PaymentService paymentService;
    @MockitoBean FeeService feeService;
    @MockitoBean FeeRateService feeRateService;

    final Map<String, UserAccount> users = new HashMap<>();
    UserAccount admin;
    UserAccount resident;   // thuộc hộ 1

    @BeforeEach
    void setUp() {
        admin = user(1, "admin", "ADMIN");
        resident = user(2, "cudan", "RESIDENT");
        Resident r = new Resident();
        r.setResidentId(20);
        r.setHousehold(household(1));
        resident.setResident(r);

        when(userRepo.findByUsername(any())).thenAnswer(i -> Optional.ofNullable(users.get(i.getArgument(0))));
        when(userRepo.findByUsernameAndEnabledTrue(any())).thenAnswer(i ->
                Optional.ofNullable(users.get(i.getArgument(0))).filter(UserAccount::getEnabled));
        when(userRepo.findById(anyInt())).thenAnswer(i ->
                users.values().stream().filter(u -> u.getUserId().equals(i.getArgument(0))).findFirst());
    }

    UserAccount user(int id, String username, String role) {
        UserAccount u = new UserAccount();
        u.setUserId(id);
        u.setUsername(username);
        u.setRole(role);
        u.setPasswordHash(encoder.encode(PASSWORD));
        users.put(username, u);
        return u;
    }

    static Household household(int id) {
        Household h = new Household();
        h.setHouseholdId(id);
        return h;
    }

    static Charge charge(int householdId) {
        Charge c = new Charge();
        c.setHousehold(household(householdId));
        return c;
    }

    ResultActions login(String username, String password) throws Exception {
        return mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"%s\",\"password\":\"%s\"}".formatted(username, password)));
    }

    /** Gửi request kèm token thật của tài khoản. */
    ResultActions as(UserAccount u, MockHttpServletRequestBuilder req) throws Exception {
        return withToken(tokens.issue(u.getUsername(), u.getRole()).token(), req);
    }

    ResultActions withToken(String token, MockHttpServletRequestBuilder req) throws Exception {
        return mockMvc.perform(req.header(HttpHeaders.AUTHORIZATION, "Bearer " + token));
    }

    static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder req, String body) {
        return req.contentType(MediaType.APPLICATION_JSON).content(body);
    }

    @Nested
    class Login {

        @Test
        void correct_returnsWorkingToken() throws Exception {
            String body = login("admin", PASSWORD)
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.token").isNotEmpty())
                    .andExpect(jsonPath("$.expiresAt").isNotEmpty())
                    .andExpect(jsonPath("$.user.username").value("admin"))
                    .andExpect(jsonPath("$.user.passwordHash").doesNotExist())
                    .andReturn().getResponse().getContentAsString();

            withToken(body.replaceAll(".*\"token\":\"([^\"]+)\".*", "$1"), get("/api/auth/me"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.username").value("admin"));
        }

        @Test
        void wrongPassword_locked_unknown_allReturn401WithSameMessage() throws Exception {
            resident.setEnabled(false);

            for (String[] c : new String[][] {{"admin", "saimatkhau"}, {"cudan", PASSWORD}, {"khongco", PASSWORD}}) {
                login(c[0], c[1])
                        .andExpect(status().isUnauthorized())
                        .andExpect(jsonPath("$.status").value(401))
                        .andExpect(jsonPath("$.message").value(AuthService.LOGIN_FAILED));
            }
        }

        @Test
        void databaseDown_returns500_notWrongPassword() throws Exception {
            when(userRepo.findByUsernameAndEnabledTrue(any()))
                    .thenThrow(new DataAccessResourceFailureException("jdbc:mysql bí mật"));

            String body = login("admin", PASSWORD).andExpect(status().isInternalServerError())
                    .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
            assertThat(body).doesNotContain("bí mật").doesNotContain(AuthService.LOGIN_FAILED);
        }

        @Test
        void passwordOver72Bytes_returns401_not500() throws Exception {
            login("admin", "ế".repeat(72)).andExpect(status().isUnauthorized());
            login("khongco", "ế".repeat(72)).andExpect(status().isUnauthorized());
        }

        @Test
        void staleTokenInHeader_doesNotBlockLogin() throws Exception {
            withToken("token.cu.hong", json(post("/api/auth/login"),
                    "{\"username\":\"admin\",\"password\":\"secret123\"}"))
                    .andExpect(status().isOk());
        }
    }

    @Nested
    class Token {

        @Test
        void missing_returns401AsErrorResponse() throws Exception {
            mockMvc.perform(get("/api/apartments"))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.status").value(401))
                    .andExpect(jsonPath("$.message").value(SecurityConfig.MSG_UNAUTHORIZED))
                    .andExpect(jsonPath("$.timestamp").isNotEmpty());
        }

        @Test
        void valid_returns200() throws Exception {
            as(admin, get("/api/apartments")).andExpect(status().isOk());
        }

        @Test
        void signedWithOtherKey_returns401() throws Exception {
            JwtEncoder other = new NimbusJwtEncoder(
                    new ImmutableSecret<>(new SecretKeySpec(new byte[32], "HmacSHA256")));
            String forged = new JwtTokenService(other, Duration.ofHours(8)).issue("admin", "ADMIN").token();

            withToken(forged, get("/api/apartments")).andExpect(status().isUnauthorized());
        }

        @Test
        void expired_returns401() throws Exception {
            // Đúng khóa, hết hạn 2 phút trước (quá 60 giây lệch đồng hồ cho phép)
            var now = Instant.now();
            var claims = JwtClaimsSet.builder().subject("admin")
                    .issuedAt(now.minusSeconds(3600)).expiresAt(now.minusSeconds(120))
                    .claim(SecurityConfig.ROLE_CLAIM, "ADMIN").build();
            var header = JwsHeader
                    .with(MacAlgorithm.HS256).build();
            String token = jwtEncoder.encode(
                    JwtEncoderParameters.from(header, claims)).getTokenValue();

            withToken(token, get("/api/apartments")).andExpect(status().isUnauthorized());
        }

        @Test
        void lockedAccount_returns401_andCannotUnlockItself() throws Exception {
            admin.setEnabled(false);

            as(admin, get("/api/auth/me")).andExpect(status().isUnauthorized());
            as(admin, post("/api/users/1/enable")).andExpect(status().isUnauthorized());
            assertThat(admin.getEnabled()).isFalse();
        }

        @Test
        void deletedAccount_returns401() throws Exception {
            users.remove("admin");
            as(admin, get("/api/apartments")).andExpect(status().isUnauthorized());
        }

        @Test
        void roleChangedInDb_returns401() throws Exception {
            String oldToken = tokens.issue("admin", "ADMIN").token();
            admin.setRole("RESIDENT");
            withToken(oldToken, get("/api/apartments")).andExpect(status().isUnauthorized());
        }

        @Test
        void databaseDown_isNotReportedAs401() {
            when(userRepo.findByUsernameAndEnabledTrue(any()))
                    .thenThrow(new DataAccessResourceFailureException("down"));
            // Lỗi đi ra khỏi filter chain -> servlet container trả 500
            assertThatThrownBy(() -> as(admin, get("/api/apartments")))
                    .isInstanceOf(DataAccessResourceFailureException.class);
        }
    }

    @Nested
    class Accounts {

        static final String NEW_USER = """
                {"username":"moi","password":"%s","role":"ADMIN"}""";

        @Test
        void residentCannotRegister_adminCan() throws Exception {
            as(resident, json(post("/api/users"), NEW_USER.formatted(PASSWORD)))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.status").value(403))
                    .andExpect(jsonPath("$.message").value(SecurityConfig.MSG_FORBIDDEN));
            verify(userRepo, never()).save(any());

            when(userRepo.save(any())).thenAnswer(i -> i.getArgument(0));
            as(admin, json(post("/api/users"), NEW_USER.formatted(PASSWORD))).andExpect(status().isCreated());
        }

        @Test
        void passwordOver72Bytes_returns400() throws Exception {
            String tooLong = "ế".repeat(30);   // 30 ký tự nhưng 90 byte
            as(admin, json(post("/api/users"), NEW_USER.formatted(tooLong)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.fieldErrors.password").exists());
            as(admin, json(put("/api/users/me/password"), passwords(PASSWORD, tooLong)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.fieldErrors.newPassword").exists());
        }

        @Test
        void passwordExactly72Bytes_isAccepted() throws Exception {
            as(admin, json(put("/api/users/me/password"), passwords(PASSWORD, "ế".repeat(24))))
                    .andExpect(status().isNoContent());
            login("admin", "ế".repeat(24)).andExpect(status().isOk());
        }

        @Test
        void changePassword_oldPasswordNoLongerWorks() throws Exception {
            as(resident, json(put("/api/users/me/password"), passwords(PASSWORD, "matkhaumoi")))
                    .andExpect(status().isNoContent());

            login("cudan", PASSWORD).andExpect(status().isUnauthorized());
            login("cudan", "matkhaumoi").andExpect(status().isOk());
            login("admin", PASSWORD).andExpect(status().isOk());   // tài khoản khác không bị đổi
        }

        @Test
        void changePassword_wrongOld_returns409() throws Exception {
            as(admin, json(put("/api/users/me/password"), passwords("saimatkhau", "matkhaumoi")))
                    .andExpect(status().isConflict());
            as(admin, json(put("/api/users/me/password"), passwords("ế".repeat(72), "matkhaumoi")))
                    .andExpect(status().isConflict());
        }

        @Test
        void updateMe_changesOnlyTokenOwner() throws Exception {
            as(resident, json(patch("/api/users/me"), "{\"fullName\":\"Tên mới\"}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.username").value("cudan"));
            assertThat(resident.getFullName()).isEqualTo("Tên mới");
            assertThat(admin.getFullName()).isNull();
        }

        @Test
        void oldEndpointsById_areGone() throws Exception {
            as(admin, json(put("/api/users/2/password"), passwords(PASSWORD, "matkhaumoi")))
                    .andExpect(status().isNotFound());
            as(admin, json(patch("/api/users/2"), "{\"fullName\":\"x\"}"))
                    .andExpect(status().isMethodNotAllowed());
        }

        @Test
        void disableThenEnable() throws Exception {
            as(resident, post("/api/users/1/disable")).andExpect(status().isForbidden());

            as(admin, post("/api/users/2/disable")).andExpect(status().isOk())
                    .andExpect(jsonPath("$.enabled").value(false));
            login("cudan", PASSWORD).andExpect(status().isUnauthorized());

            as(admin, post("/api/users/2/enable")).andExpect(status().isOk());
            login("cudan", PASSWORD).andExpect(status().isOk());

            as(admin, post("/api/users/99/disable")).andExpect(status().isNotFound());
        }

        @Test
        void disableLastAdmin_returns409() throws Exception {
            when(userRepo.findByRoleAndEnabledTrueOrderByUserIdAsc("ADMIN")).thenReturn(List.of(admin));

            as(admin, post("/api/users/1/disable")).andExpect(status().isConflict())
                    .andExpect(jsonPath("$.message").isNotEmpty());
            as(admin, get("/api/auth/me")).andExpect(status().isOk());
        }

        @Test
        void listAccounts_adminOnly() throws Exception {
            when(userRepo.findAllByOrderByUserIdAsc()).thenReturn(List.of(admin, resident));

            as(resident, get("/api/users")).andExpect(status().isForbidden());
            as(admin, get("/api/users")).andExpect(status().isOk())
                    .andExpect(jsonPath("$[0].householdId").isEmpty())
                    .andExpect(jsonPath("$[1].householdId").value(1))
                    .andExpect(jsonPath("$[1].passwordHash").doesNotExist());
        }

        @Test
        void blankEmail_isAccepted_notRejectedByValidation() throws Exception {
            admin.setEmail("a@b.com");
            as(admin, json(patch("/api/users/me"), "{\"email\":\"  \"}")).andExpect(status().isOk())
                    .andExpect(jsonPath("$.email").isEmpty());

            when(userRepo.save(any())).thenAnswer(i -> i.getArgument(0));
            as(admin, json(post("/api/users"), """
                    {"username":"moi","password":"secret123","role":"ADMIN","email":"  "}"""))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.email").isEmpty());
        }

        @Test
        void feeCreator_comesFromToken() throws Exception {
            as(admin, json(post("/api/fees"), """
                    {"feeName":"Phí quản lý","feeCategory":"MANDATORY","calcMethod":"PER_M2","startDate":"2024-01-01"}"""))
                    .andExpect(status().isCreated());
            verify(feeService).add(any(), eq("admin"));
        }

        String passwords(String oldPassword, String newPassword) {
            return "{\"oldPassword\":\"%s\",\"newPassword\":\"%s\"}".formatted(oldPassword, newPassword);
        }
    }

    /** RESIDENT chỉ xem được charge/payment của hộ mình (hộ 1). */
    @Nested
    class OwnHousehold {

        @Test
        void household() throws Exception {
            as(resident, get("/api/households/1/charges")).andExpect(status().isOk());
            as(resident, get("/api/households/1/payments")).andExpect(status().isOk());
            as(resident, get("/api/households/2/charges")).andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.message").value(SecurityConfig.MSG_FORBIDDEN));
            as(resident, get("/api/households/2/payments")).andExpect(status().isForbidden());
            as(admin, get("/api/households/2/charges")).andExpect(status().isOk());
        }

        @Test
        void charge_ownOtherAndMissing() throws Exception {
            when(chargeRepo.findById(10)).thenReturn(Optional.of(charge(1)));
            when(chargeRepo.findById(11)).thenReturn(Optional.of(charge(2)));

            as(resident, get("/api/charges/10/payments")).andExpect(status().isOk());
            as(resident, get("/api/charges/11/payments")).andExpect(status().isForbidden());
            as(resident, get("/api/charges/99/payments")).andExpect(status().isForbidden());
        }

        @Test
        void receipt_ownOtherAndMissing() throws Exception {
            Payment own = new Payment();
            own.setCharge(charge(1));
            Payment other = new Payment();
            other.setCharge(charge(2));
            when(paymentRepo.findByReceiptNo(anyString())).thenReturn(Optional.empty());
            when(paymentRepo.findByReceiptNo("PT1")).thenReturn(Optional.of(own));
            when(paymentRepo.findByReceiptNo("PT2")).thenReturn(Optional.of(other));

            as(resident, get("/api/payments/receipt/PT1")).andExpect(status().isOk());
            as(resident, get("/api/payments/receipt/PT2")).andExpect(status().isForbidden());
            as(resident, get("/api/payments/receipt/PT9")).andExpect(status().isForbidden());
        }

        @Test
        void accountWithoutResident_seesNothing() throws Exception {
            resident.setResident(null);
            as(resident, get("/api/households/1/charges")).andExpect(status().isForbidden());
        }

        @Test
        void everythingElse_isForbidden() throws Exception {
            for (String path : List.of("/api/apartments", "/api/charges/unpaid?period=2024-01-01",
                    "/api/users/1", "/api/fees")) {
                as(resident, get(path)).andExpect(status().isForbidden());
            }
            as(resident, json(post("/api/payments"), "{}")).andExpect(status().isForbidden());
        }
    }

    @Nested
    class CorsAndErrors {

        @Test
        void preflight_withoutToken_isAllowed() throws Exception {
            for (String method : List.of("GET", "PUT", "PATCH")) {
                mockMvc.perform(options("/api/users/me").header(HttpHeaders.ORIGIN, ORIGIN)
                                .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, method)
                                .header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, "authorization,content-type"))
                        .andExpect(status().isOk())
                        .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, ORIGIN))
                        .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_HEADERS,
                                containsString("authorization")));
            }
        }

        @Test
        void preflight_unknownOrigin_isRejected() throws Exception {
            mockMvc.perform(options("/api/apartments").header(HttpHeaders.ORIGIN, "http://evil.example")
                            .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET"))
                    .andExpect(status().isForbidden())
                    .andExpect(header().doesNotExist(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN));
        }

        /** Thiếu header này thì trình duyệt che mất mã 401/403, frontend không biết để quay về trang đăng nhập. */
        @Test
        void errorFromFilterChain_hasCorsHeader() throws Exception {
            mockMvc.perform(get("/api/apartments").header(HttpHeaders.ORIGIN, ORIGIN))
                    .andExpect(status().isUnauthorized())
                    .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, ORIGIN));
            as(resident, get("/api/apartments").header(HttpHeaders.ORIGIN, ORIGIN))
                    .andExpect(status().isForbidden())
                    .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, ORIGIN));
        }

        @Test
        void unknownPathAndWrongMethod_keep404And405() throws Exception {
            as(admin, get("/api/khong-co")).andExpect(status().isNotFound());
            as(admin, put("/api/apartments")).andExpect(status().isMethodNotAllowed());
        }
    }
}
