package com.woolu;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.woolu.account.Account;
import com.woolu.account.AccountRepository;
import com.woolu.ledger.JournalEntryRepository;
import com.woolu.member.MemberRepository;
import com.woolu.seed.DemoDataSeeder;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthAndTransferFlowTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Autowired AccountRepository accounts;
    @Autowired MemberRepository members;
    @Autowired JournalEntryRepository journal;

    @Test
    void existingMemberLogsInChecksBalancesAndSendsMoneyOnce() throws Exception {
        String token = login("770 1234", DemoDataSeeder.DEMO_PIN);

        mvc.perform(get("/api/v1/accounts").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalBalance").value(30400.00))
                .andExpect(jsonPath("$.totalOwed").value(8750.00));

        mvc.perform(get("/api/v1/recipients/lookup").param("phone", "9905566")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Lamin Sanneh"));

        UUID savingsId = savingsOf(DemoDataSeeder.AWA_PHONE);
        String body = """
                {"fromAccountId":"%s","toPhone":"+220 990 5566","amount":1000,"note":"School fees","pin":"%s"}
                """.formatted(savingsId, DemoDataSeeder.DEMO_PIN);

        JsonNode first = json(mvc.perform(post("/api/v1/transfers")
                        .header("Authorization", "Bearer " + token)
                        .header("Idempotency-Key", "flow-transfer-1")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andReturn());
        assertThat(first.get("newBalance").decimalValue()).isEqualByComparingTo("17200.00");

        // The phone retries with the same key: same receipt, no second debit.
        JsonNode retry = json(mvc.perform(post("/api/v1/transfers")
                        .header("Authorization", "Bearer " + token)
                        .header("Idempotency-Key", "flow-transfer-1")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andReturn());
        assertThat(retry.get("reference").asText()).isEqualTo(first.get("reference").asText());
        assertThat(accounts.findById(savingsId).orElseThrow().getBalance()).isEqualByComparingTo("17200.00");

        // Wrong PIN is refused.
        mvc.perform(post("/api/v1/transfers")
                        .header("Authorization", "Bearer " + token)
                        .header("Idempotency-Key", "flow-transfer-2")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body.replace("\"pin\":\"" + DemoDataSeeder.DEMO_PIN + "\"", "\"pin\":\"9999\"")))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("WRONG_PIN"));

        // More than the balance is refused (and the limit check is not what stops it: tier 2 allows 50,000).
        String tooMuch = body.replace("\"amount\":1000", "\"amount\":40000");
        mvc.perform(post("/api/v1/transfers")
                        .header("Authorization", "Bearer " + token)
                        .header("Idempotency-Key", "flow-transfer-3")
                        .contentType(MediaType.APPLICATION_JSON).content(tooMuch))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("INSUFFICIENT_FUNDS"));

        // The ledger agrees with the balance and is balanced overall.
        assertThat(journal.netCreditForAccount(savingsId)).isEqualByComparingTo("17200.00");
        assertThat(journal.totalImbalance()).isEqualByComparingTo(BigDecimal.ZERO);

        mvc.perform(get("/api/v1/transactions").param("direction", "OUT")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].type").value("TRANSFER_OUT"));
    }

    @Test
    void newMemberSignsUpWithOtpAndPin() throws Exception {
        String phone = "3001122";
        mvc.perform(post("/api/v1/auth/otp/request").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"phone\":\"" + phone + "\"}"))
                .andExpect(status().isOk());
        JsonNode verified = json(mvc.perform(post("/api/v1/auth/otp/verify").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"phone\":\"" + phone + "\",\"code\":\"123456\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hasPin").value(false))
                .andReturn());
        String setup = verified.get("setupToken").asText();

        // The setup token can't be used as a normal access token.
        mvc.perform(get("/api/v1/me").header("Authorization", "Bearer " + setup))
                .andExpect(status().isForbidden());

        mvc.perform(post("/api/v1/auth/pin").header("Authorization", "Bearer " + setup)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"pin\":\"1234\",\"fullName\":\"Isatou Ceesay\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("WEAK_PIN"));

        JsonNode tokens = json(mvc.perform(post("/api/v1/auth/pin").header("Authorization", "Bearer " + setup)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"pin\":\"4826\",\"fullName\":\"Isatou Ceesay\"}"))
                .andExpect(status().isOk())
                .andReturn());

        mvc.perform(get("/api/v1/me").header("Authorization", "Bearer " + tokens.get("accessToken").asText()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Isatou Ceesay"))
                .andExpect(jsonPath("$.phone").value("+2203001122"));
    }

    @Test
    void depositAndBillPaymentWorkInSandbox() throws Exception {
        String token = login("990 5566", DemoDataSeeder.DEMO_PIN);
        UUID savingsId = savingsOf(DemoDataSeeder.LAMIN_PHONE);
        BigDecimal before = accounts.findById(savingsId).orElseThrow().getBalance();

        mvc.perform(post("/api/v1/deposits/mobile-money")
                        .header("Authorization", "Bearer " + token)
                        .header("Idempotency-Key", "dep-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"accountId\":\"%s\",\"provider\":\"WAVE\",\"phone\":\"9905566\",\"amount\":500}".formatted(savingsId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"));

        mvc.perform(post("/api/v1/bills/payments")
                        .header("Authorization", "Bearer " + token)
                        .header("Idempotency-Key", "bill-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fromAccountId\":\"%s\",\"biller\":\"NAWEC_CASH_POWER\",\"customerReference\":\"04821\",\"amount\":200,\"pin\":\"%s\"}"
                                .formatted(savingsId, DemoDataSeeder.DEMO_PIN)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.sandbox").value(true));

        assertThat(accounts.findById(savingsId).orElseThrow().getBalance())
                .isEqualByComparingTo(before.add(new BigDecimal("300")));
        assertThat(journal.totalImbalance()).isEqualByComparingTo(BigDecimal.ZERO);
    }

    private String login(String phone, String pin) throws Exception {
        mvc.perform(post("/api/v1/auth/otp/request").contentType(MediaType.APPLICATION_JSON)
                .content("{\"phone\":\"" + phone + "\"}")).andExpect(status().isOk());
        JsonNode verified = json(mvc.perform(post("/api/v1/auth/otp/verify").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"phone\":\"" + phone + "\",\"code\":\"123456\"}"))
                .andExpect(status().isOk()).andReturn());
        JsonNode tokens = json(mvc.perform(post("/api/v1/auth/pin/login")
                        .header("Authorization", "Bearer " + verified.get("setupToken").asText())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"pin\":\"" + pin + "\"}"))
                .andExpect(status().isOk()).andReturn());
        return tokens.get("accessToken").asText();
    }

    private UUID savingsOf(String phone) {
        UUID memberId = members.findByPhone(phone).orElseThrow().getId();
        return accounts.findActiveByMemberAndType(memberId, Account.Type.SAVINGS).get(0).getId();
    }

    private JsonNode json(MvcResult result) throws Exception {
        return mapper.readTree(result.getResponse().getContentAsString());
    }
}
