package com.financeapp.financeapp.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import jakarta.servlet.http.Cookie;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * End-to-end tests of the HTTP contract through the real security filter chain and an in-memory
 * database. Each test registers fresh, uniquely named users so tests stay independent.
 */
class ApiIntegrationTest extends ApiTestSupport {

    private String emailA;
    private String emailB;

    @BeforeEach
    void freshUsers() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        emailA = "a-" + suffix + "@example.com";
        emailB = "b-" + suffix + "@example.com";
        register("a-" + suffix, emailA).andExpect(status().isCreated());
        register("b-" + suffix, emailB).andExpect(status().isCreated());
    }

    // ---- authentication & session -------------------------------------------------------

    @Test
    void protectedEndpointsRejectAnonymousCallers() throws Exception {
        mvc.perform(get("/api/transactions")).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").exists());
        mvc.perform(get("/auth/me")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/categories")).andExpect(status().isUnauthorized());
    }

    @Test
    void forgedUserIdCookieDoesNotAuthenticate() throws Exception {
        mvc.perform(get("/api/transactions").cookie(new Cookie("userId", "1")))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/auth/me").cookie(new Cookie("userId", "1")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void loginSetsHttpOnlySessionCookieAndMeReturnsTheUser() throws Exception {
        MvcResult result = login(emailA, PASSWORD).andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(emailA))
                .andExpect(jsonPath("$.passwordHash").doesNotExist())
                .andExpect(jsonPath("$.password").doesNotExist())
                .andReturn();

        String setCookie = result.getResponse().getHeaders("Set-Cookie").toString();
        assertThat(setCookie).doesNotContain("userId").contains("JSESSIONID").contains("HttpOnly");
        Cookie session = result.getResponse().getCookie("JSESSIONID");
        assertThat(session).isNotNull();

        mvc.perform(get("/auth/me").cookie(session)).andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(emailA));
    }

    @Test
    void wrongPasswordAndUnknownEmailAreIndistinguishable() throws Exception {
        String wrongPassword = login(emailA, "not-the-password").andExpect(status().isUnauthorized())
                .andReturn().getResponse().getContentAsString();
        String unknownEmail = login("nobody-" + emailA, PASSWORD).andExpect(status().isUnauthorized())
                .andReturn().getResponse().getContentAsString();
        assertThat(wrongPassword).isEqualTo(unknownEmail);
    }

    @Test
    void emailIsCaseInsensitiveAtLogin() throws Exception {
        login(emailA.toUpperCase(), PASSWORD).andExpect(status().isOk());
    }

    @Test
    void logoutInvalidatesTheSession() throws Exception {
        Cookie session = sessionFor(emailA);
        mvc.perform(post("/auth/logout").cookie(session).with(csrf())).andExpect(status().isOk());
        mvc.perform(get("/auth/me").cookie(session)).andExpect(status().isUnauthorized());
    }

    @Test
    void stateChangingRequestsWithoutCsrfTokenAreRejected() throws Exception {
        Cookie session = sessionFor(emailA);
        mvc.perform(post("/api/transactions").cookie(session).contentType(MediaType.APPLICATION_JSON)
                .content(transactionJson(8, "Almoço", "12.50"))).andExpect(status().isForbidden());
    }

    @Test
    void registrationRejectsDuplicatesAndWeakInput() throws Exception {
        register("someone-else", emailA.toUpperCase()).andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("E-mail já cadastrado."));
        mvc.perform(post("/auth/register").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"x\",\"email\":\"not-an-email\",\"password\":\"short\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.email").exists())
                .andExpect(jsonPath("$.fieldErrors.password").exists());
    }

    @Test
    void profileUpdateRejectsAnotherUsersEmail() throws Exception {
        Cookie session = sessionFor(emailA);
        mvc.perform(post("/api/user/edit").cookie(session).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + emailB + "\"}"))
                .andExpect(status().isConflict());
    }

    // ---- transactions -------------------------------------------------------------------

    @Test
    void createListUpdateAndDeleteTransaction() throws Exception {
        Cookie session = sessionFor(emailA);

        long id = createTransaction(session, 8, "Almoço", "12.50");

        mvc.perform(get("/api/transactions").cookie(session)).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].title").value("Almoço"))
                .andExpect(jsonPath("$[0].type").value("expense"))
                .andExpect(jsonPath("$[0].categoryName").value("Alimentação"));

        mvc.perform(put("/api/transactions/" + id).cookie(session).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(transactionJson(1, "Salário", "3000.00")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.type").value("income"))
                .andExpect(jsonPath("$.amount").value(3000.00));

        mvc.perform(delete("/api/transactions/" + id).cookie(session).with(csrf()))
                .andExpect(status().isNoContent());
        mvc.perform(delete("/api/transactions/" + id).cookie(session).with(csrf()))
                .andExpect(status().isNotFound());
    }

    @Test
    void usersCannotSeeOrModifyEachOthersTransactions() throws Exception {
        Cookie a = sessionFor(emailA);
        Cookie b = sessionFor(emailB);
        long idOfA = createTransaction(a, 8, "Privado", "10.00");

        mvc.perform(get("/api/transactions").cookie(b)).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(put("/api/transactions/" + idOfA).cookie(b).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(transactionJson(8, "Hack", "1.00")))
                .andExpect(status().isNotFound());
        mvc.perform(delete("/api/transactions/" + idOfA).cookie(b).with(csrf()))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/transactions").cookie(a)).andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].title").value("Privado"));
    }

    @Test
    void ownerInThePayloadIsIgnored() throws Exception {
        Cookie a = sessionFor(emailA);
        Cookie b = sessionFor(emailB);
        long bId = json.readTree(mvc.perform(get("/auth/me").cookie(b)).andReturn().getResponse()
                .getContentAsString()).get("id").asLong();

        mvc.perform(post("/api/transactions").cookie(a).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"userId\":" + bId + ",\"categoryId\":8,\"title\":\"x\",\"amount\":5.00}"))
                .andExpect(status().isCreated());

        mvc.perform(get("/api/transactions").cookie(b)).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get("/api/transactions").cookie(a)).andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void invalidTransactionsAreRejectedWithFieldErrors() throws Exception {
        Cookie session = sessionFor(emailA);
        for (String amount : new String[] {"0", "-5.00", "1.234"}) {
            mvc.perform(post("/api/transactions").cookie(session).with(csrf())
                            .contentType(MediaType.APPLICATION_JSON).content(transactionJson(8, "x", amount)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.fieldErrors.amount").exists());
        }
        mvc.perform(post("/api/transactions").cookie(session).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"title\":\" \",\"amount\":1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.title").exists())
                .andExpect(jsonPath("$.fieldErrors.categoryId").exists());
        mvc.perform(post("/api/transactions").cookie(session).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(transactionJson(9999, "x", "1.00")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Categoria não encontrada."));
        mvc.perform(post("/api/transactions").cookie(session).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{not json"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void summaryAddsMoneyWithoutFloatingPointError() throws Exception {
        Cookie session = sessionFor(emailA);
        createTransaction(session, 1, "Salário", "1000.10");
        createTransaction(session, 8, "Café", "0.10");
        createTransaction(session, 8, "Pão", "0.20");

        mvc.perform(get("/api/transactions/summary").cookie(session)).andExpect(status().isOk())
                .andExpect(jsonPath("$.totalIncome").value(1000.10))
                .andExpect(jsonPath("$.totalExpense").value(0.30))
                .andExpect(jsonPath("$.balance").value(999.80))
                .andExpect(jsonPath("$.monthly.length()").value(6))
                .andExpect(jsonPath("$.expensesThisMonth[0].categoryName").value("Alimentação"));
    }

    @Test
    void categoriesExposeTheirDirection() throws Exception {
        Cookie session = sessionFor(emailA);
        mvc.perform(get("/api/categories").cookie(session)).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(17))
                .andExpect(jsonPath("$[0].type").value("income"))
                .andExpect(jsonPath("$[16].type").value("expense"));
    }

    @Test
    void unexpectedErrorsDoNotLeakInternals() throws Exception {
        Cookie session = sessionFor(emailA);
        String body = mvc.perform(get("/api/transactions/not-a-number").cookie(session))
                .andReturn().getResponse().getContentAsString();
        assertThat(body).doesNotContain("Exception").doesNotContain("at com.financeapp");
    }
}
