package vn.rikkei.helpdesk;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.http.MediaType;

@SpringBootTest
@AutoConfigureMockMvc
class AiTriageLlmTest {

    private static final String MODEL_REPLY = """
            {"category":"BILLING","priority":"URGENT","articleIds":[3],"replyDraft":"Chào anh/chị, chúng tôi sẽ kiểm tra giao dịch."}
            """;
    private static final AtomicReference<String> capturedBody = new AtomicReference<>();
    private static final AtomicReference<String> capturedAuthorization = new AtomicReference<>();
    private static HttpServer fakeLlm;

    @Autowired
    private MockMvc mvc;

    @DynamicPropertySource
    static void configureLlm(DynamicPropertyRegistry registry) throws IOException {
        fakeLlm = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        fakeLlm.createContext("/chat/completions", exchange -> {
            capturedBody.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            capturedAuthorization.set(exchange.getRequestHeaders().getFirst("Authorization"));
            byte[] response = ("{\"choices\":[{\"message\":{\"role\":\"assistant\",\"content\":"
                    + new ObjectMapper().writeValueAsString(MODEL_REPLY) + "}}]}")
                    .getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json; charset=utf-8");
            exchange.sendResponseHeaders(200, response.length);
            exchange.getResponseBody().write(response);
            exchange.close();
        });
        fakeLlm.start();

        registry.add("llm.base-url", () -> "http://127.0.0.1:" + fakeLlm.getAddress().getPort());
        registry.add("llm.api-key", () -> "test-key");
        registry.add("llm.model", () -> "fake-triage-model");
        registry.add("llm.timeout-seconds", () -> "3");
    }

    @AfterAll
    static void stopFakeLlm() {
        if (fakeLlm != null) {
            fakeLlm.stop(0);
        }
    }

    @Test
    void guiDungModelHeaderSystemUserVaBaiVietTuDatabase() throws Exception {
        MvcResult result = mvc.perform(post("/api/ai/triage")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"subject":"USER_ONLY_SUBJECT_8472","body":"USER_ONLY_BODY_3921"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.category").value("BILLING"))
                .andExpect(jsonPath("$.priority").value("URGENT"))
                .andExpect(jsonPath("$.articles[0].id").value(3))
                .andExpect(jsonPath("$.articles[0].title").value("Hoàn tiền khi bị trừ tiền hai lần"))
                .andExpect(jsonPath("$.replyDraft").value("Chào anh/chị, chúng tôi sẽ kiểm tra giao dịch."))
                .andExpect(jsonPath("$.needsReview").value(false))
                .andExpect(jsonPath("$.model").value("fake-triage-model"))
                .andReturn();

        assertEquals("Bearer test-key", capturedAuthorization.get());
        JsonNode request = new ObjectMapper().readTree(capturedBody.get());
        assertEquals("fake-triage-model", request.path("model").asText());
        JsonNode messages = request.path("messages");
        assertEquals(2, messages.size());
        assertEquals("system", messages.get(0).path("role").asText());
        assertEquals("user", messages.get(1).path("role").asText());

        String systemContent = messages.get(0).path("content").asText();
        String userContent = messages.get(1).path("content").asText();
        assertTrue(systemContent.contains("id=3 | title=Hoàn tiền khi bị trừ tiền hai lần | category=BILLING"));
        assertTrue(systemContent.contains("\"articleIds\":[1]"));
        assertFalse(systemContent.contains("USER_ONLY_SUBJECT_8472"));
        assertFalse(systemContent.contains("USER_ONLY_BODY_3921"));
        assertTrue(userContent.contains("USER_ONLY_SUBJECT_8472"));
        assertTrue(userContent.contains("USER_ONLY_BODY_3921"));

        JsonNode apiResponse = new ObjectMapper().readTree(result.getResponse().getContentAsString());
        assertEquals("fake-triage-model", apiResponse.path("model").asText());
    }
}
