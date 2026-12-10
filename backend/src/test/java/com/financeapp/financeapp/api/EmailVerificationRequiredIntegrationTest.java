package com.financeapp.financeapp.api;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.MediaType;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.test.context.TestPropertySource;

import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@TestPropertySource(properties = "app.auth.require-email-verification=true")
class EmailVerificationRequiredIntegrationTest extends ApiTestSupport {

    @Test
    void loginIsRefusedUntilTheEmailIsConfirmed() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String email = "req-" + suffix + "@example.com";
        register("req-" + suffix, email).andExpect(status().isCreated());

        login(email, PASSWORD).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("Confirme seu e-mail para entrar. Verifique sua caixa de entrada."));

        ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender, org.mockito.Mockito.atLeastOnce()).send(captor.capture());
        Matcher m = Pattern.compile("token=([A-Za-z0-9_-]+)").matcher(captor.getValue().getText());
        assertThat(m.find()).isTrue();

        mvc.perform(post("/auth/verify-email").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("token", m.group(1))))).andExpect(status().isNoContent());
        login(email, PASSWORD).andExpect(status().isOk());
    }
}
