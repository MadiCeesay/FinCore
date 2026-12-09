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

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Savings goals, osusu, insights, bank links and scan to pay, as Fatou (an osusu member with no savings). */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class NewFeaturesTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Autowired AccountRepository accounts;
    @Autowired MemberRepository members;
    @Autowired JournalEntryRepository journal;

    @Test
    void goalsOsusuInsightsBanksAndShops() throws Exception {
        String token = login("+220 990 5566");
        UUID memberId = members.findByPhone(DemoDataSeeder.LAMIN_PHONE).orElseThrow().getId();
        UUID savingsId = accounts.findActiveByMemberAndType(memberId, Account.Type.SAVINGS).get(0).getId();

        // Create a goal and move money into it, then partly back.
        JsonNode goal = json(mvc.perform(post("/api/v1/goals").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fundingAccountId\":\"%s\",\"name\":\"New phone\",\"targetAmount\":3000}".formatted(savingsId)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());
        String goalId = goal.get("id").asText();
        mvc.perform(post("/api/v1/goals/" + goalId + "/deposits").header("Authorization", "Bearer " + token)
                        .header("Idempotency-Key", "goal-in-1").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"accountId\":\"%s\",\"amount\":600,\"pin\":\"2580\"}".formatted(savingsId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.goalBalance").value(600.00));
        mvc.perform(post("/api/v1/goals/" + goalId + "/withdrawals").header("Authorization", "Bearer " + token)
                        .header("Idempotency-Key", "goal-out-1").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"accountId\":\"%s\",\"amount\":100,\"pin\":\"2580\"}".formatted(savingsId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.goalBalance").value(500.00));
        mvc.perform(get("/api/v1/goals").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.goals[0].percent").value(16));

        // Pay the demo shop.
        mvc.perform(get("/api/v1/merchants/" + DemoDataSeeder.DEMO_SHOP_CODE).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Bakoteh Mini Market"));
        mvc.perform(post("/api/v1/merchants/" + DemoDataSeeder.DEMO_SHOP_CODE + "/payments")
                        .header("Authorization", "Bearer " + token).header("Idempotency-Key", "shop-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fromAccountId\":\"%s\",\"amount\":85,\"pin\":\"2580\"}".formatted(savingsId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.recipientName").value("Bakoteh Mini Market"));

        // Insights count the shop payment but not the goal moves.
        mvc.perform(get("/api/v1/insights").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.spending[?(@.key == 'SHOPS')].amount").value(85.00));

        // Banks: none connected yet.
        mvc.perform(get("/api/v1/banks/partners").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));

        assertThat(journal.totalImbalance()).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    void osusuGroupShowsPayoutOrder() throws Exception {
        String token = login("+220 700 5511");
        mvc.perform(get("/api/v1/osusu").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Market Women Osusu"))
                .andExpect(jsonPath("$[0].memberCount").value(3))
                .andExpect(jsonPath("$[0].payoutOrder[0].status").value("PAID_OUT"))
                .andExpect(jsonPath("$[0].payoutOrder[1].status").value("NEXT"))
                .andExpect(jsonPath("$[0].payoutOrder[1].you").value(true));
    }

    private String login(String phone) throws Exception {
        mvc.perform(post("/api/v1/auth/otp/request").contentType(MediaType.APPLICATION_JSON)
                .content("{\"phone\":\"" + phone + "\"}")).andExpect(status().isOk());
        JsonNode verified = json(mvc.perform(post("/api/v1/auth/otp/verify").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"phone\":\"" + phone + "\",\"code\":\"123456\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        JsonNode tokens = json(mvc.perform(post("/api/v1/auth/pin/login")
                        .header("Authorization", "Bearer " + verified.get("setupToken").asText())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"pin\":\"" + DemoDataSeeder.DEMO_PIN + "\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        return tokens.get("accessToken").asText();
    }

    private JsonNode json(String body) throws Exception {
        return mapper.readTree(body);
    }
}
