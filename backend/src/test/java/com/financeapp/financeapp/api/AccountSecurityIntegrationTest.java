package com.financeapp.financeapp.api;

import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.SimpleMailMessage;

import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Login throttling, password change/reset, e-mail verification and persisted sessions. */
class AccountSecurityIntegrationTest extends ApiTestSupport {

    private static final Pattern TOKEN = Pattern.compile("token=([A-Za-z0-9_-]+)");
    private static final String NEW_PASSWORD = "brand-new-pass-1";

    @Autowired JdbcTemplate jdbc;

    private String email;

    @BeforeEach
    void user() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        email = "sec-" + suffix + "@example.com";
        register("sec-" + suffix, email).andExpect(status().isCreated());
    }

    // ---- login throttling -----------------------------------------------------------------

    @Test
    void repeatedFailuresBlockLoginEvenWithTheCorrectPassword() throws Exception {
        for (int i = 0; i < 5; i++) {
            login(email, "wrong-password").andExpect(status().isUnauthorized());
        }
        login(email, PASSWORD).andExpect(status().isTooManyRequests())
                .andExpect(header().exists("Retry-After"))
                .andExpect(jsonPath("$.error").exists());
    }

    @Test
    void aSuccessfulLoginClearsPreviousFailures() throws Exception {
        for (int i = 0; i < 4; i++) {
            login(email, "wrong-password").andExpect(status().isUnauthorized());
        }
        login(email, PASSWORD).andExpect(status().isOk());
        for (int i = 0; i < 4; i++) {
            login(email, "wrong-password").andExpect(status().isUnauthorized());
        }
        login(email, PASSWORD).andExpect(status().isOk());
    }

    // ---- sessions persisted in the database -----------------------------------------------

    @Test
    void sessionsAreStoredInTheDatabaseKeyedByUserId() throws Exception {
        Cookie session = sessionFor(email);
        String userId = json.readTree(mvc.perform(get("/auth/me").cookie(session)).andReturn()
                .getResponse().getContentAsString()).get("id").asText();
        Integer rows = jdbc.queryForObject(
                "select count(*) from spring_session where principal_name = ?", Integer.class, userId);
        assertThat(rows).isEqualTo(1);
    }

    // ---- password change ------------------------------------------------------------------

    @Test
    void changePasswordRequiresTheCurrentOneAndKeepsOnlyTheCallersSession() throws Exception {
        Cookie current = sessionFor(email);
        Cookie other = sessionFor(email);

        mvc.perform(post("/api/user/password").cookie(current).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("currentPassword", "nope", "newPassword", NEW_PASSWORD))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Senha atual incorreta."));
        mvc.perform(post("/api/user/password").cookie(current).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("currentPassword", PASSWORD, "newPassword", "short"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.newPassword").exists());

        mvc.perform(post("/api/user/password").cookie(current).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("currentPassword", PASSWORD, "newPassword", NEW_PASSWORD))))
                .andExpect(status().isNoContent());

        mvc.perform(get("/auth/me").cookie(current)).andExpect(status().isOk());
        mvc.perform(get("/auth/me").cookie(other)).andExpect(status().isUnauthorized());
        login(email, PASSWORD).andExpect(status().isUnauthorized());
        login(email, NEW_PASSWORD).andExpect(status().isOk());
    }

    // ---- password reset -------------------------------------------------------------------

    @Test
    void passwordResetFlowEndsAllSessionsAndTokenIsSingleUse() throws Exception {
        Cookie session = sessionFor(email);
        clearInvocations();

        forgot(email).andExpect(status().isAccepted());
        String token = tokenFromLastMail();

        reset(token, NEW_PASSWORD).andExpect(status().isNoContent());
        reset(token, "another-pass-12").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Link inválido ou expirado."));

        mvc.perform(get("/auth/me").cookie(session)).andExpect(status().isUnauthorized());
        login(email, PASSWORD).andExpect(status().isUnauthorized());
        login(email, NEW_PASSWORD).andExpect(status().isOk());
    }

    @Test
    void unknownAddressGetsTheSameAnswerAndNoMail() throws Exception {
        clearInvocations();
        forgot("nobody-" + email).andExpect(status().isAccepted());
        verify(mailSender, never()).send(any(SimpleMailMessage.class));
    }

    @Test
    void expiredAndForgedTokensAreRejected() throws Exception {
        clearInvocations();
        forgot(email).andExpect(status().isAccepted());
        String token = tokenFromLastMail();

        jdbc.update("update auth_tokens set expires_at = timestamp '2000-01-01 00:00:00'");
        reset(token, NEW_PASSWORD).andExpect(status().isBadRequest());
        reset("not-a-real-token", NEW_PASSWORD).andExpect(status().isBadRequest());
        reset(token, "short").andExpect(status().isBadRequest());
    }

    @Test
    void tokensAreStoredOnlyAsHashes() throws Exception {
        clearInvocations();
        forgot(email).andExpect(status().isAccepted());
        String token = tokenFromLastMail();
        Integer plain = jdbc.queryForObject("select count(*) from auth_tokens where token_hash = ?", Integer.class, token);
        assertThat(plain).isZero();
    }

    // ---- e-mail verification --------------------------------------------------------------

    @Test
    void newAccountsMustVerifyTheirEmailWhenMailIsConfigured() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String mail = "ver-" + suffix + "@example.com";
        clearInvocations();
        register("ver-" + suffix, mail).andExpect(status().isCreated())
                .andExpect(jsonPath("$.emailVerified").value(false));
        String token = tokenFromLastMail();

        Cookie session = sessionFor(mail);
        mvc.perform(get("/auth/me").cookie(session)).andExpect(jsonPath("$.emailVerified").value(false));

        mvc.perform(post("/auth/verify-email").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("token", token)))).andExpect(status().isNoContent());
        mvc.perform(get("/auth/me").cookie(session)).andExpect(jsonPath("$.emailVerified").value(true));
        mvc.perform(post("/auth/verify-email").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("token", token)))).andExpect(status().isBadRequest());
    }

    @Test
    void changingTheEmailRequiresVerificationAgain() throws Exception {
        Cookie session = sessionFor(email);
        String newMail = "changed-" + email;
        clearInvocations();
        mvc.perform(post("/api/user/edit").cookie(session).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("email", newMail))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.emailVerified").value(false));
        assertThat(lastMail().getTo()).containsExactly(newMail);
    }

    // ---- helpers --------------------------------------------------------------------------

    private org.springframework.test.web.servlet.ResultActions forgot(String address) throws Exception {
        return mvc.perform(post("/auth/forgot-password").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("email", address))));
    }

    private org.springframework.test.web.servlet.ResultActions reset(String token, String password) throws Exception {
        return mvc.perform(post("/auth/reset-password").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("token", token, "newPassword", password))));
    }

    private void clearInvocations() {
        org.mockito.Mockito.clearInvocations(mailSender);
    }

    private SimpleMailMessage lastMail() {
        ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender, org.mockito.Mockito.atLeastOnce()).send(captor.capture());
        return captor.getValue();
    }

    private String tokenFromLastMail() {
        Matcher m = TOKEN.matcher(lastMail().getText());
        assertThat(m.find()).as("mail contains a token link").isTrue();
        return m.group(1);
    }
}
