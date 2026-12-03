package vn.rikkei.helpdesk;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.SpyBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import vn.rikkei.helpdesk.ai.AiTriageService;

@SpringBootTest
@AutoConfigureMockMvc
class AiTriageApiTest {

    @Autowired
    private MockMvc mvc;

    @SpyBean
    private AiTriageService aiTriageService;

    @ParameterizedTest
    @MethodSource("invalidSubjects")
    void subjectKhongHopLeTra400VaKhongGoiService(String subjectJson) throws Exception {
        String request = "{\"subject\":" + subjectJson + ",\"body\":\"Nội dung hợp lệ\"}";

        mvc.perform(post("/api/ai/triage").contentType(MediaType.APPLICATION_JSON).content(request))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.details[0].field").value("subject"));

        verifyNoInteractions(aiTriageService);
    }

    @ParameterizedTest
    @MethodSource("invalidBodies")
    void bodyKhongHopLeTra400VaKhongGoiService(String bodyJson) throws Exception {
        String request = "{\"subject\":\"Không đăng nhập được\",\"body\":" + bodyJson + "}";

        mvc.perform(post("/api/ai/triage").contentType(MediaType.APPLICATION_JSON).content(request))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.details[0].field").value("body"));

        verifyNoInteractions(aiTriageService);
    }

    private static Stream<String> invalidSubjects() {
        return Stream.of("null", "\"\"", "\"   \"", "\"" + "s".repeat(201) + "\"");
    }

    private static Stream<String> invalidBodies() {
        return Stream.of("null", "\"\"", "\"   \"", "\"" + "b".repeat(4001) + "\"");
    }
}
