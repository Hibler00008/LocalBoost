package com.localboost;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.localboost.chat.Message;
import com.localboost.chat.MessageRepository;
import java.lang.reflect.Type;
import java.util.Map;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.messaging.converter.MappingJackson2MessageConverter;
import org.springframework.messaging.simp.stomp.*;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.messaging.WebSocketStompClient;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "app.jwt.secret=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=",
        "app.gemini.api-key=", "app.gemini.model="})
@AutoConfigureMockMvc
@Testcontainers
class WorkflowTest {
    @Container static final MySQLContainer<?> mysql = new MySQLContainer<>("mysql:8.4");
    @DynamicPropertySource static void database(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", mysql::getJdbcUrl);
        registry.add("spring.datasource.username", mysql::getUsername);
        registry.add("spring.datasource.password", mysql::getPassword);
    }
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired MessageRepository messages;
    @Autowired org.springframework.messaging.simp.user.SimpUserRegistry socketUsers;
    @LocalServerPort int port;

    @Test void campaignApplicationAndPersistedRealtimeChat() throws Exception {
        JsonNode business = register("business", "BUSINESS");
        JsonNode influencer = register("creator", "INFLUENCER");
        JsonNode outsider = register("outsider", "BUSINESS");
        String bt = business.path("token").asText(), it = influencer.path("token").asText();
        String ot = outsider.path("token").asText();
        String bid = business.path("user").path("id").asText();
        String iid = influencer.path("user").path("id").asText();
        mvc.perform(post("/api/auth/register").contentType("application/json").content(json.writeValueAsString(
                Map.of("name", "duplicate", "email", "business@example.invalid", "password", "Password123!", "role", "BUSINESS"))))
                .andExpect(status().isConflict());
        mvc.perform(post("/api/auth/login").contentType("application/json").content("{\"email\":\"business@example.invalid\",\"password\":\"wrong\"}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/auth/login").contentType("application/json").content("{\"email\":\"business@example.invalid\",\"password\":\"Password123!\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.token").isString());
        mvc.perform(get("/api/campaigns")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/campaigns").header("Authorization", "Bearer invalid")).andExpect(status().isUnauthorized());
        mvc.perform(put("/api/profiles/business").header("Authorization", "Bearer " + bt)
                .contentType("application/json").content("{\"businessName\":\"Cafe\",\"category\":\"Food\",\"location\":\"Pune\"}"))
                .andExpect(status().isOk());
        mvc.perform(put("/api/profiles/influencer").header("Authorization", "Bearer " + it)
                .contentType("application/json").content("{\"niche\":\"Food\",\"location\":\"Pune\",\"followers\":1000}"))
                .andExpect(status().isOk());
        var campaignBody = Map.of("title", "Cafe launch", "description", "Promote our cafe", "category", "Food", "location", "Pune", "budget", 2000);
        mvc.perform(post("/api/campaigns").header("Authorization", "Bearer " + it).contentType("application/json")
                .content(json.writeValueAsString(campaignBody))).andExpect(status().isForbidden());
        String cid = request("/api/campaigns", bt, campaignBody, 201).path("id").asText();
        mvc.perform(get("/api/campaigns").header("Authorization", "Bearer " + it).param("category", "food").param("location", "pun"))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].id").value(cid));
        mvc.perform(get("/api/campaigns").header("Authorization", "Bearer " + it).param("minimumBudget", "3000"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get("/api/campaigns").header("Authorization", "Bearer " + it).param("mine", "true"))
                .andExpect(status().isForbidden());
        var message = Map.of("campaignId", cid, "receiverId", iid, "content", "Hello creator");
        request("/api/messages", bt, message, 403);
        var application = Map.of("proposal", "I can help", "offeredPrice", 1500);
        String aid = request("/api/campaigns/" + cid + "/applications", it, application, 201).path("id").asText();
        request("/api/campaigns/" + cid + "/applications", it, application, 409);
        mvc.perform(put("/api/applications/" + aid + "/accept").header("Authorization", "Bearer " + ot)).andExpect(status().isNotFound());
        mvc.perform(put("/api/applications/" + aid + "/accept").header("Authorization", "Bearer " + bt))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("ACCEPTED"));
        mvc.perform(put("/api/applications/" + aid + "/reject").header("Authorization", "Bearer " + bt)).andExpect(status().isConflict());
        mvc.perform(get("/api/messages/campaign/" + cid).header("Authorization", "Bearer " + ot)).andExpect(status().isForbidden());

        var received = new ArrayBlockingQueue<Message>(4);
        var client = new WebSocketStompClient(new StandardWebSocketClient());
        var converter = new MappingJackson2MessageConverter();
        converter.setObjectMapper(json);
        client.setMessageConverter(converter);
        client.start();
        StompSession session = null;
        try {
            var headers = new StompHeaders();
            headers.add("Authorization", "Bearer " + it);
            session = client.connectAsync("ws://localhost:" + port + "/ws", new org.springframework.web.socket.WebSocketHttpHeaders(), headers, new StompSessionHandlerAdapter() {})
                    .get(10, TimeUnit.SECONDS);
            session.subscribe("/user/queue/messages", new StompFrameHandler() {
                public Type getPayloadType(StompHeaders headers) { return Message.class; }
                public void handleFrame(StompHeaders headers, Object payload) { received.add((Message) payload); }
            });
            org.awaitility.Awaitility.await().atMost(java.time.Duration.ofSeconds(10)).until(() -> {
                var connectedUser = socketUsers.getUser("creator@example.invalid");
                return connectedUser != null && connectedUser.getSessions().stream()
                        .anyMatch(connected -> !connected.getSubscriptions().isEmpty());
            });
            String mid = request("/api/messages", bt, message, 201).path("id").asText();
            Message delivery = received.poll(10, TimeUnit.SECONDS);
            assertThat(delivery).isNotNull();
            assertThat(delivery.getId()).isEqualTo(mid);
            assertThat(messages.findById(mid)).isPresent();
            session.send("/app/messages.send", Map.of("campaignId", cid, "receiverId", bid, "content", "Hello business"));
            Message reply = received.poll(10, TimeUnit.SECONDS);
            assertThat(reply).isNotNull();
            assertThat(reply.getContent()).isEqualTo("Hello business");
            assertThat(messages.findById(reply.getId())).isPresent();
        } finally {
            if (session != null && session.isConnected()) session.disconnect();
            client.stop();
        }
        mvc.perform(get("/api/messages/campaign/" + cid).header("Authorization", "Bearer " + it))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(2));
        mvc.perform(delete("/api/campaigns/" + cid).header("Authorization", "Bearer " + bt)).andExpect(status().isConflict());
        request("/api/assistant", null, Map.of("message", "hello"), 401);
        request("/api/assistant", it, Map.of("message", " "), 400);
        request("/api/assistant", it, Map.of("message", "hello"), 503);
    }

    private JsonNode register(String name, String role) throws Exception {
        return request("/api/auth/register", null, Map.of("name", name, "email", name + "@example.invalid", "password", "Password123!", "role", role), 201);
    }
    private JsonNode request(String path, String token, Object body, int expected) throws Exception {
        var request = post(path).contentType("application/json").content(json.writeValueAsString(body));
        if (token != null) request.header("Authorization", "Bearer " + token);
        String result = mvc.perform(request).andExpect(status().is(expected)).andReturn().getResponse().getContentAsString();
        return result.isBlank() ? json.nullNode() : json.readTree(result);
    }
}
