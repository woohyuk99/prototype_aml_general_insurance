package com.prototype.aml;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.prototype.aml.user.AppUser;
import com.prototype.aml.user.AppUserRepository;
import com.prototype.aml.user.Role;
import com.jayway.jsonpath.JsonPath;
import java.time.LocalDate;
import java.time.ZoneId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** 고객 등록부터 FIU 보고 완료까지 HTTP로 한 바퀴 돈다. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ApiFlowTest {
    private static final String PW = "test-only-password";
    private static final LocalDate TODAY = LocalDate.now(ZoneId.of("Asia/Seoul"));

    @Autowired
    MockMvc mvc;
    @Autowired
    AppUserRepository users;
    @Autowired
    PasswordEncoder encoder;

    @BeforeEach
    void users() {
        if (users.findByUsername("staff").isPresent()) return;
        users.save(new AppUser("staff", encoder.encode(PW), "담당자", Role.STAFF));
        users.save(new AppUser("head", encoder.encode(PW), "보고책임자", Role.HEAD));
    }

    @Test
    void 등록부터_보고까지() throws Exception {
        int customer = id(call(post("/api/customers"), "staff", """
                {"name":"김가상","type":"INDIVIDUAL","typeScore":20,"countryScore":20,"channelScore":25}""", 201), "$.id");
        String contract = """
                {"policyNo":"T-1","customerId":%d,"product":"LONG_TERM_SAVINGS","startOn":"%s","maturityRefund":true,
                 "surrenderRefund":true,"form":"SELF","beneficiary":"김가상","routeScore":0}""".formatted(customer, TODAY.minusDays(40));
        call(post("/api/contracts"), "staff", contract, 422);
        call(post("/api/customers/" + customer + "/cdd"), "staff", """
                {"checkedItems":["실명확인증표와 이름 대조","주소와 연락처 확인"]}""", 200);
        call(post("/api/contracts"), "staff", contract, 201);

        call(post("/api/transactions"), "staff", txn("PREMIUM", 30, 100_000_000, "김가상", "SELF"), 201);
        String result = call(post("/api/transactions"), "staff", txn("SURRENDER", 1, 95_000_000, "가상상사", "UNVERIFIED"), 201);
        int caseId = id(result, "$.newCaseIds[0]");
        String path = "/api/cases/" + caseId;

        mvc.perform(get(path).with(httpBasic("head", PW))).andExpect(status().isOk())
                .andExpect(jsonPath("$.summary.rule").value("R01")).andExpect(jsonPath("$.transactions.length()").value(2));
        String body = call(post(path + "/start"), "staff", version(0), 200);
        call(post(path + "/start"), "staff", version(0), 409);
        call(post(path + "/submit"), "staff", """
                {"version":%d,"proposal":"REPORT"}""".formatted(versionOf(body)), 422);
        body = call(put(path + "/opinion"), "staff", """
                {"version":%d,"checks":[0,1,2],"opinion":"자금 출처를 확인하지 못했습니다."}""".formatted(versionOf(body)), 200);
        body = call(post(path + "/submit"), "staff", """
                {"version":%d,"proposal":"REPORT"}""".formatted(versionOf(body)), 200);
        call(post(path + "/approve"), "staff", version(versionOf(body)), 403);
        body = call(post(path + "/approve"), "head", version(versionOf(body)), 200);
        body = call(post(path + "/reported"), "staff", """
                {"version":%d,"fiuReceiptNo":"TEST-1"}""".formatted(versionOf(body)), 200);
        assertEquals("REPORTED", JsonPath.read(body, "$.summary.status"));
    }

    @Test
    void 관리자는_의심거래를_볼_수_없고_담당자는_설정을_바꿀_수_없다() throws Exception {
        mvc.perform(get("/api/cases")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/cases").with(httpBasic("admin", "test-only-admin-pw"))).andExpect(status().isForbidden());
        mvc.perform(get("/api/me").with(httpBasic("head", PW))).andExpect(status().isOk()).andExpect(jsonPath("$.role").value("HEAD"));
        call(put("/api/settings/rules/R01"), "staff", """
                {"threshold":30,"enabled":true}""", 403);
        mvc.perform(post("/api/settings/rescan").with(httpBasic("admin", "test-only-admin-pw"))).andExpect(status().isOk());
    }

    private String call(MockHttpServletRequestBuilder request, String user, String json, int expected) throws Exception {
        return mvc.perform(request.with(httpBasic(user, PW)).contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().is(expected)).andReturn().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
    }

    private static String txn(String type, int daysAgo, long amount, String who, String relation) {
        return """
                {"policyNo":"T-1","type":"%s","tradeOn":"%s","amount":%d,"counterparty":"%s","relation":"%s","cash":false,
                 "beneficiaryVerified":false}""".formatted(type, TODAY.minusDays(daysAgo), amount, who, relation);
    }

    private static String version(long v) { return "{\"version\":" + v + "}"; }

    private static long versionOf(String body) { return ((Number) JsonPath.read(body, "$.summary.version")).longValue(); }

    private static int id(String body, String path) { return ((Number) JsonPath.read(body, path)).intValue(); }
}
