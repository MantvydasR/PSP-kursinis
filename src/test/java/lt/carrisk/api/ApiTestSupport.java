package lt.carrisk.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lt.carrisk.tenant.TenantSettings;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("h2")
@Import(TestClockConfig.class)
abstract class ApiTestSupport {

    static final String KAUNAS_ADMIN = "kaunas.admin";
    static final String KAUNAS_EVALUATOR = "kaunas.vertintojas";
    static final String VILNIUS_ADMIN = "vilnius.admin";
    static final String VILNIUS_EVALUATOR = "vilnius.vertintojas";

    @Autowired
    protected MockMvc mvc;

    @Autowired
    protected ObjectMapper json;

    protected String login(String username) throws Exception {
        String password = username.endsWith(".admin") ? "admin123" : "vert123";
        MockHttpServletResponse response = postLogin(username, password);
        if (response.getStatus() != 200) {
            throw new IllegalStateException("Nepavyko prisijungti: " + username);
        }
        return read(response).get("token").asText();
    }

    protected MockHttpServletResponse postLogin(String username, String password) throws Exception {
        return mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("username", username, "password", password))))
                .andReturn().getResponse();
    }

    protected MockHttpServletResponse getAs(String token, String url) throws Exception {
        return mvc.perform(get(url).header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andReturn().getResponse();
    }

    protected MockHttpServletResponse deleteAs(String token, String url) throws Exception {
        return mvc.perform(delete(url).header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andReturn().getResponse();
    }

    protected MockHttpServletResponse postAs(String token, String url, Object body) throws Exception {
        return mvc.perform(post(url).header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(body)))
                .andReturn().getResponse();
    }

    protected MockHttpServletResponse putSettings(String token, TenantSettings settings) throws Exception {
        return mvc.perform(put("/api/settings").header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(settings)))
                .andReturn().getResponse();
    }

    protected JsonNode read(MockHttpServletResponse response) throws Exception {
        return json.readTree(response.getContentAsString(StandardCharsets.UTF_8));
    }

    protected static Map<String, Object> demoCar() {
        return Map.of(
                "clientName", "Jonas Jonaitis",
                "vehicleId", "ABC123",
                "make", "Audi",
                "model", "A6",
                "year", 2016,
                "mileageKm", 180_000,
                "priceEur", 9_500,
                "serviceHistory", "PARTIAL",
                "defects", List.of(Map.of("category", "BODY", "severity", "MINOR")));
    }
}
