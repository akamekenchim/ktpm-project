package com.bluemoon.bluemoon_backend;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;

import org.hibernate.Hibernate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.transaction.annotation.Transactional;

import com.bluemoon.bluemoon_backend.dto.useraccount.RegisterRequest;
import com.bluemoon.bluemoon_backend.entity.Charge;
import com.bluemoon.bluemoon_backend.entity.Payment;
import com.bluemoon.bluemoon_backend.repository.ChargeRepository;
import com.bluemoon.bluemoon_backend.repository.PaymentRepository;
import com.bluemoon.bluemoon_backend.repository.UserAccountRepository;
import com.bluemoon.bluemoon_backend.repository.VehicleRepository;
import com.bluemoon.bluemoon_backend.service.UserAccountService;
import com.jayway.jsonpath.JsonPath;

import jakarta.persistence.EntityManager;

/**
 * Đi hết luồng nghiệp vụ của đề bài với filter chain thật, token thật và MySQL thật.
 * Cả test nằm trong một transaction và được ROLLBACK: không để lại dữ liệu trong DB.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class FullFlowIntegrationTest {

    private static final String PERIOD = "2025-06-01";
    private static final String PASSWORD = "matkhau-test";

    @Autowired MockMvc mvc;
    @Autowired UserAccountService users;
    @Autowired ChargeRepository chargeRepo;
    @Autowired PaymentRepository paymentRepo;
    @Autowired UserAccountRepository userRepo;
    @Autowired VehicleRepository vehicleRepo;
    @Autowired EntityManager em;

    private final String s = Long.toString(System.nanoTime(), 36).substring(4);
    private String admin;

    @BeforeEach
    void loginAsAdmin() throws Exception {
        users.register(new RegisterRequest("it_adm" + s, PASSWORD, null, null, null, "ADMIN", null));
        admin = login("it_adm" + s);
    }

    @Test
    void wholeFlow() throws Exception {
        int h1 = household("A", "75.50");
        int h2 = household("B", "60.00");

        // Xe của hộ 1: 2 xe máy + 1 ô tô
        for (String[] v : new String[][] {{"M1", "MOTORBIKE"}, {"M2", "MOTORBIKE"}, {"C1", "CAR"}}) {
            call(201, "POST", "/api/vehicles", admin, """
                {"householdId":%d,"plateNumber":"%s%s","vehicleType":"%s"}""".formatted(h1, v[0], s, v[1]));
        }

        // Khoản thu + đơn giá
        int service = fee("DV", "MANDATORY", "PER_M2");
        rate(service, "ALL", 7000);
        int parking = fee("XE", "MANDATORY", "PER_VEHICLE");
        rate(parking, "MOTORBIKE", 70000);
        rate(parking, "CAR", 1200000);
        int noRate = fee("THIEU", "MANDATORY", "FIXED");
        int charity = fee("QUY", "VOLUNTARY", "MANUAL");
        assertThat((Object) read(call(200, "GET", "/api/fees/" + service, admin, null), "$.createdByUsername"))
                .isEqualTo("it_adm" + s);

        // Sinh charge, sinh lại không trùng
        String gen = "{\"period\":\"" + PERIOD + "\",\"dueDate\":\"2025-06-20\"}";
        assertThat(call(200, "POST", "/api/charges/generate", admin, gen)).contains("THIEU" + s);
        assertThat((Integer) read(call(200, "POST", "/api/charges/generate", admin, gen), "$.created")).isZero();
        String c1 = call(200, "GET", "/api/households/" + h1 + "/charges", admin, null);
        assertThat(amount(c1, service)).isEqualTo(528500);
        assertThat(amount(c1, parking)).isEqualTo(1340000);
        String c2 = call(200, "GET", "/api/households/" + h2 + "/charges", admin, null);
        assertThat(amount(c2, service)).isEqualTo(420000);
        assertThat(c2).doesNotContain("XE" + s);
        assertThat(noRate).isPositive();

        // Khoản tự nguyện nhập tay, rồi thu phí
        int charge = read(call(201, "POST", "/api/charges", admin, """
            {"householdId":%d,"feeId":%d,"period":"%s","amountDue":300000}""".formatted(h2, charity, PERIOD)), "$.chargeId");
        String p1 = call(201, "POST", "/api/payments", admin, pay(charge, 200000));
        assertThat((String) read(p1, "$.receiptNo")).matches("PT\\d{8}");
        assertThat((String) read(p1, "$.collectedByUsername")).isEqualTo("it_adm" + s);
        call(201, "POST", "/api/payments", admin, pay(charge, 100000));
        call(409, "POST", "/api/payments", admin, pay(charge, 1));
        call(409, "PATCH", "/api/charges/" + charge, admin, "{\"amountDue\":1}");

        // Thống kê
        call(200, "GET", "/api/stats/overview", admin, null);
        call(200, "GET", "/api/stats/period?period=" + PERIOD, admin, null);
        call(400, "GET", "/api/stats/period?period=2025-06-15", admin, null);
        assertThat((Integer) read(call(200, "GET", "/api/stats/fees/" + charity, admin, null), "$.totalPaid")).isEqualTo(300000);
        assertThat(call(200, "GET", "/api/stats/contributions?period=" + PERIOD, admin, null)).contains("QUY" + s);
        call(200, "GET", "/api/stats/collected?from=2025-01-01T00:00:00&to=2030-01-01T00:00:00", admin, null);

        // Hộ chuyển đi -> xe bị hủy
        call(200, "POST", "/api/households/" + h1 + "/move-out", admin, "{\"moveOutDate\":\"2025-12-31\"}");
        assertThat(call(200, "GET", "/api/households/" + h1 + "/vehicles?status=ACTIVE", admin, null)).isEqualTo("[]");
    }

    @Test
    void residentOnlySeesOwnHousehold_andSecurityRules() throws Exception {
        int h1 = household("A", "75.50");
        int h2 = household("B", "60.00");
        int r1 = read(call(201, "POST", "/api/residents", admin, """
            {"householdId":%d,"fullName":"Cư dân thử","relationToOwner":"Chủ hộ"}""".formatted(h1)), "$.residentId");
        String account = call(201, "POST", "/api/users", admin, """
            {"username":"it_res%s","password":"%s","role":"RESIDENT","residentId":%d}""".formatted(s, PASSWORD, r1));
        assertThat(account).doesNotContain("assword");
        String resident = login("it_res" + s);

        call(401, "GET", "/api/apartments", null, null);
        call(401, "GET", "/api/apartments", admin + "x", null);
        call(200, "GET", "/api/auth/me", resident, null);
        call(200, "GET", "/api/households/" + h1 + "/charges", resident, null);
        call(200, "GET", "/api/households/" + h1 + "/payments", resident, null);
        call(403, "GET", "/api/households/" + h2 + "/charges", resident, null);
        call(403, "GET", "/api/apartments", resident, null);
        call(403, "POST", "/api/users", resident, "{}");
        call(403, "POST", "/api/payments", resident, pay(1, 1));

        // Đổi mật khẩu: mật khẩu cũ không dùng được nữa
        call(204, "PUT", "/api/users/me/password", resident,
                "{\"oldPassword\":\"" + PASSWORD + "\",\"newPassword\":\"matkhau-moi\"}");
        call(401, "POST", "/api/auth/login", null, loginBody("it_res" + s, PASSWORD));

        // Khóa tài khoản: token đang dùng mất hiệu lực ngay, không đăng nhập lại được
        call(200, "POST", "/api/users/" + read(account, "$.userId") + "/disable", admin, null);
        call(401, "GET", "/api/auth/me", resident, null);
        call(401, "POST", "/api/auth/login", null, loginBody("it_res" + s, "matkhau-moi"));
    }

    /** Các truy vấn danh sách chạy SQL thật: đủ dòng, đúng bộ lọc, hộ/căn hộ được nạp sẵn (không N+1). */
    @Test
    void accountAndVehicleLists() throws Exception {
        int h = household("A", "60.00");
        int r = read(call(201, "POST", "/api/residents", admin, """
            {"householdId":%d,"fullName":"Cư dân thử","relationToOwner":"Chủ hộ"}""".formatted(h)), "$.residentId");
        for (String who : new String[] {"1", "2"}) {   // hai tài khoản email trắng không đụng UNIQUE
            call(201, "POST", "/api/users", admin, """
                {"username":"it_%s%s","password":"%s","role":"%s","email":"","residentId":%s}"""
                .formatted(who, s, PASSWORD, who.equals("1") ? "RESIDENT" : "ADMIN", who.equals("1") ? r : null));
        }
        call(201, "POST", "/api/vehicles", admin, """
            {"householdId":%d,"plateNumber":"Xe_%s","vehicleType":"CAR"}""".formatted(h, s));
        em.flush();
        em.clear();

        var accounts = userRepo.findAllByOrderByUserIdAsc();
        assertThat(accounts).hasSize((int) userRepo.count());   // tài khoản không gắn nhân khẩu vẫn có mặt
        assertThat(accounts).filteredOn(u -> u.getResident() != null).isNotEmpty().allMatch(u ->
                Hibernate.isInitialized(u.getResident()) && Hibernate.isInitialized(u.getResident().getHousehold())
                        && Hibernate.isInitialized(u.getResident().getHousehold().getApartment()));
        assertThat(call(200, "GET", "/api/users", admin, null)).contains("it_1" + s, "it_2" + s, "\"apartmentCode\":\"A" + s);
        assertThat((Integer) read(call(200, "GET", "/api/auth/me", login("it_1" + s), null), "$.householdId")).isEqualTo(h);

        em.clear();
        assertThat(vehicleRepo.search(null, null, null)).hasSize((int) vehicleRepo.count())
                .allMatch(v -> Hibernate.isInitialized(v.getHousehold()));
        assertThat(call(200, "GET", "/api/vehicles?status=ACTIVE&type=CAR&plate=xE_" + s.toUpperCase(), admin, null))
                .contains("Xe_" + s);
        assertThat(call(200, "GET", "/api/vehicles?type=MOTORBIKE&plate=" + s, admin, null)).isEqualTo("[]");
        assertThat(call(200, "GET", "/api/vehicles?plate=X__" + s, admin, null)).isEqualTo("[]");   // _ không phải ký tự đại diện

        // Còn ADMIN khác đang hoạt động -> khóa được
        int second = userRepo.findByUsername("it_2" + s).orElseThrow().getUserId();
        call(200, "POST", "/api/users/" + second + "/disable", admin, null);
    }

    /** Trigger là lớp chặn cuối khi hai người thu cùng lúc (bỏ qua kiểm tra ở service). */
    @Test
    void triggerBlocksOverpay() throws Exception {
        int h = household("A", "60.00");
        int f = fee("QUY", "VOLUNTARY", "MANUAL");
        int id = read(call(201, "POST", "/api/charges", admin, """
            {"householdId":%d,"feeId":%d,"period":"%s","amountDue":1000}""".formatted(h, f, PERIOD)), "$.chargeId");
        Charge c = chargeRepo.findById(id).orElseThrow();
        Payment p = new Payment();
        p.setCharge(c);
        p.setAmount(1001L);
        p.setMethod("CASH");
        assertThatThrownBy(() -> paymentRepo.saveAndFlush(p)).isInstanceOf(DataAccessException.class);
    }

    @Test
    void movedOutResidentCanBeAddedAgainToAnotherHousehold() throws Exception {
        int h1 = household("A", "60.00");
        int h2 = household("B", "60.00");
        String cccd = "9" + s + "00001";
        int id = read(call(201, "POST", "/api/residents", admin, """
            {"householdId":%d,"fullName":"Nguyen Van Quay Lai","idNumber":"%s","phoneNumber":"0900000001",
             "relationToOwner":"Chu ho"}""".formatted(h1, cccd)), "$.residentId");

        // CCCD của người đang ở vẫn bị chặn
        call(409, "POST", "/api/residents", admin, """
            {"householdId":%d,"fullName":"Nguoi Khac","idNumber":"%s","relationToOwner":"Con"}""".formatted(h2, cccd));

        // Hộ 1 chuyển đi: nhân khẩu thành MOVED_OUT
        call(200, "POST", "/api/households/" + h1 + "/move-out", admin,
                "{\"moveOutDate\":\"" + java.time.LocalDate.now() + "\"}");
        assertThat(call(200, "GET", "/api/residents/" + id, admin, null)).contains("\"residentStatus\":\"MOVED_OUT\"");

        // Thêm lại vào hộ 2: cùng residentId, không gửi SĐT thì giữ số cũ
        String again = call(201, "POST", "/api/residents", admin, """
            {"householdId":%d,"fullName":"Nguyen Van Quay Lai","idNumber":"%s","relationToOwner":"Chu ho"}"""
            .formatted(h2, cccd));
        assertThat((Integer) read(again, "$.residentId")).isEqualTo(id);
        assertThat((Integer) read(again, "$.householdId")).isEqualTo(h2);
        assertThat((String) read(again, "$.residentStatus")).isEqualTo("PERMANENT");
        assertThat((String) read(again, "$.phoneNumber")).isEqualTo("0900000001");
    }

    @Test
    void undoMoveOut() throws Exception {
        int h = household("A", "60.00");
        int[] people = new int[3];
        for (int i = 0; i < people.length; i++) {
            people[i] = read(call(201, "POST", "/api/residents", admin, """
                {"householdId":%d,"fullName":"Cư dân %d","relationToOwner":"Con"}""".formatted(h, i)), "$.residentId");
        }
        call(201, "POST", "/api/resident-changes", admin, """
            {"residentId":%d,"changeType":"TAM_VANG","fromDate":"2024-05-01"}""".formatted(people[1]));
        int car = read(call(201, "POST", "/api/vehicles", admin, """
            {"householdId":%d,"plateNumber":"U%s","vehicleType":"CAR"}""".formatted(h, s)), "$.vehicleId");
        call(200, "POST", "/api/households/" + h + "/move-out", admin, "{\"moveOutDate\":\"2025-12-31\"}");
        em.flush();
        em.clear();

        String url = "/api/households/" + h + "/undo-move-out";
        call(409, "POST", url, admin, "{\"residentIds\":[%d,-1],\"vehicleIds\":[]}".formatted(people[0]));
        call(200, "POST", url, admin, "{\"residentIds\":[%d,%d],\"vehicleIds\":[%d]}"
                .formatted(people[0], people[1], car));
        em.flush();
        em.clear();

        String household = call(200, "GET", "/api/households/" + h, admin, null);
        assertThat((String) read(household, "$.householdStatus")).isEqualTo("ACTIVE");
        assertThat((Object) read(household, "$.moveOutDate")).isNull();
        assertThat(call(200, "GET", "/api/apartments/" + read(household, "$.apartmentId"), admin, null))
                .contains("OCCUPIED");
        String[] expected = {"PERMANENT", "ABSENT", "MOVED_OUT"};
        for (int i = 0; i < people.length; i++) {
            assertThat((String) read(call(200, "GET", "/api/residents/" + people[i], admin, null), "$.residentStatus"))
                    .isEqualTo(expected[i]);
        }
        assertThat(call(200, "GET", "/api/vehicles/" + car, admin, null)).contains("\"vehicleStatus\":\"ACTIVE\"");
        call(409, "POST", url, admin, "{\"residentIds\":[],\"vehicleIds\":[]}");
    }

    @Test
    void updateFeeRate() throws Exception {
        int h = household("A", "60.00");
        int f = fee("SUA", "MANDATORY", "FIXED");
        rate(f, "ALL", 1000);
        int open = read(call(201, "POST", "/api/fees/" + f + "/rates", admin, """
            {"appliesTo":"ALL","amount":2000,"effectiveFrom":"2025-07-01"}"""), "$.feeRateId");
        String url = "/api/fees/" + f + "/rates/" + open;
        em.flush();
        em.clear();

        call(409, "PATCH", url, admin, "{\"effectiveFrom\":\"2024-01-01\"}");   // trùng ngày mức liền trước
        call(200, "PATCH", url, admin, "{\"amount\":3000,\"effectiveFrom\":\"2025-06-01\"}");
        em.flush();
        em.clear();
        String rates = call(200, "GET", "/api/fees/" + f + "/rates", admin, null);
        assertThat((Integer) read(rates, "$[0].amount")).isEqualTo(3000);
        assertThat((String) read(rates, "$[0].effectiveFrom")).isEqualTo("2025-06-01");
        assertThat((String) read(rates, "$[1].effectiveTo")).isEqualTo("2025-05-31");

        // Sinh công nợ đúng ngày đầu hiệu lực: mức mới bị khóa, mức cũ chưa dùng vẫn sửa được
        call(200, "POST", "/api/charges/generate", admin, "{\"period\":\"" + PERIOD + "\"}");
        assertThat(amount(call(200, "GET", "/api/households/" + h + "/charges", admin, null), f)).isEqualTo(3000);
        call(409, "PATCH", url, admin, "{\"amount\":4000}");
        call(200, "PATCH", "/api/fees/" + f + "/rates/" + read(rates, "$[1].feeRateId"), admin, "{\"amount\":1500}");
    }

    // ---- hàm phụ ----
    private int household(String prefix, String area) throws Exception {
        int apt = read(call(201, "POST", "/api/apartments", admin, """
            {"apartmentCode":"%s%s","apartmentFloor":6,"apartmentArea":%s,"apartmentType":"RESIDENTIAL"}"""
            .formatted(prefix, s, area)), "$.apartmentId");
        return read(call(201, "POST", "/api/households", admin, """
            {"apartmentId":%d,"householdCode":"H%s%s","moveInDate":"2024-01-01"}""".formatted(apt, prefix, s)), "$.householdId");
    }

    private int fee(String name, String category, String method) throws Exception {
        return read(call(201, "POST", "/api/fees", admin, """
            {"feeName":"%s%s","feeCategory":"%s","calcMethod":"%s","startDate":"2024-01-01"}"""
            .formatted(name, s, category, method)), "$.feeId");
    }

    private void rate(int feeId, String appliesTo, long amount) throws Exception {
        call(201, "POST", "/api/fees/" + feeId + "/rates", admin, """
            {"appliesTo":"%s","amount":%d,"effectiveFrom":"2024-01-01"}""".formatted(appliesTo, amount));
    }

    private static String pay(int chargeId, long amount) {
        return "{\"chargeId\":%d,\"amount\":%d,\"method\":\"CASH\"}".formatted(chargeId, amount);
    }

    private static int amount(String charges, int feeId) {
        java.util.List<Integer> found = JsonPath.read(charges, "$[?(@.feeId==" + feeId + ")].amountDue");
        assertThat(found).hasSize(1);
        return found.get(0);
    }

    private String login(String username) throws Exception {
        return read(call(200, "POST", "/api/auth/login", null, loginBody(username, PASSWORD)), "$.token");
    }

    private static String loginBody(String username, String password) {
        return "{\"username\":\"%s\",\"password\":\"%s\"}".formatted(username, password);
    }

    private static <T> T read(String json, String path) {
        return JsonPath.read(json, path);
    }

    private String call(int expected, String method, String url, String token, String body) throws Exception {
        MockHttpServletRequestBuilder req = MockMvcRequestBuilders.request(HttpMethod.valueOf(method), url);
        if (token != null) req.header("Authorization", "Bearer " + token);
        if (body != null) req.contentType(MediaType.APPLICATION_JSON).content(body);
        MockHttpServletResponse res = mvc.perform(req).andReturn().getResponse();
        String text = res.getContentAsString(StandardCharsets.UTF_8);
        assertThat(res.getStatus()).as("%s %s -> %s", method, url, text).isEqualTo(expected);
        return text;
    }
}
