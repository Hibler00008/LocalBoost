package com.localboost.assistant;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

class GeminiServiceTest {
    private final RestClient.Builder builder = RestClient.builder().baseUrl("https://generativelanguage.googleapis.com/v1beta");
    private final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
    private final GeminiService service = new GeminiService(builder.build(), "test-key", "test-model");

    @Test void sendsQuestionAndReturnsOnlyAnswerText() {
        server.expect(requestTo("https://generativelanguage.googleapis.com/v1beta/models/test-model:generateContent"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("x-goog-api-key", "test-key"))
                .andExpect(jsonPath("$.contents[0].parts[0].text").value("Write a proposal"))
                .andRespond(withSuccess("""
                        {"candidates":[{"content":{"parts":[{"thought":true,"text":"internal"},{"text":"Hello "},{"text":"there"}]}}]}
                        """, MediaType.APPLICATION_JSON));
        assertThat(service.reply("Write a proposal")).isEqualTo("Hello there");
        server.verify();
    }

    @Test void handlesBlockedOrEmptyResponse() {
        server.expect(anything()).andRespond(withSuccess("{\"candidates\":[]}", MediaType.APPLICATION_JSON));
        assertStatus(HttpStatus.BAD_GATEWAY);
    }

    @Test void hidesProviderErrorDetails() {
        server.expect(anything()).andRespond(withStatus(HttpStatus.FORBIDDEN).body("secret provider details"));
        assertThatThrownBy(() -> service.reply("hello"))
                .isInstanceOfSatisfying(ResponseStatusException.class, ex -> {
                    assertThat(ex.getStatusCode()).isEqualTo(HttpStatus.BAD_GATEWAY);
                    assertThat(ex.getReason()).doesNotContain("secret");
                });
    }

    @Test void handlesQuotaLimit() {
        server.expect(anything()).andRespond(withStatus(HttpStatus.TOO_MANY_REQUESTS));
        assertStatus(HttpStatus.TOO_MANY_REQUESTS);
    }

    @Test void handlesConnectionFailure() {
        server.expect(anything()).andRespond(withException(new java.net.SocketTimeoutException()));
        assertStatus(HttpStatus.BAD_GATEWAY);
    }

    @Test void missingConfigurationDoesNotCallGoogle() {
        assertThatThrownBy(() -> new GeminiService(builder.build(), "", "").reply("hello"))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        ex -> assertThat(ex.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE));
    }

    private void assertStatus(HttpStatus status) {
        assertThatThrownBy(() -> service.reply("hello"))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        ex -> assertThat(ex.getStatusCode()).isEqualTo(status));
        server.verify();
    }
}
