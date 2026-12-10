package com.financeapp.financeapp.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.Cookie;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.mail.javamail.JavaMailSender;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Shared set-up for HTTP-level tests: a full application context on in-memory H2 with the real
 * security filter chain, a mocked mail sender, and helpers to register, log in and create data.
 * Sessions are carried as the {@code JSESSIONID} cookie because they are persisted by Spring Session.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
abstract class ApiTestSupport {

    protected static final String PASSWORD = "s3cret-pass";

    @Autowired protected MockMvc mvc;
    @Autowired protected ObjectMapper json;
    @MockitoBean protected JavaMailSender mailSender;

    protected org.springframework.test.web.servlet.ResultActions register(String username, String email) throws Exception {
        return mvc.perform(post("/auth/register").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(java.util.Map.of(
                        "username", username, "email", email, "password", PASSWORD))));
    }

    protected org.springframework.test.web.servlet.ResultActions login(String email, String password) throws Exception {
        return mvc.perform(post("/auth/login").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(java.util.Map.of("email", email, "password", password))));
    }

    protected Cookie sessionFor(String email) throws Exception {
        MvcResult result = login(email, PASSWORD).andExpect(status().isOk()).andReturn();
        return result.getResponse().getCookie("JSESSIONID");
    }

    protected long createTransaction(Cookie session, int categoryId, String title, String amount)
            throws Exception {
        MockHttpServletRequestBuilder request = post("/api/transactions").cookie(session).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(transactionJson(categoryId, title, amount));
        JsonNode created = json.readTree(mvc.perform(request).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString());
        return created.get("id").asLong();
    }

    protected static String transactionJson(int categoryId, String title, String amount) {
        return "{\"categoryId\":" + categoryId + ",\"title\":\"" + title + "\",\"amount\":" + amount + "}";
    }
}
