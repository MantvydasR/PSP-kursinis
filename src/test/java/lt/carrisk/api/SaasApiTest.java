package lt.carrisk.api;

import com.fasterxml.jackson.databind.JsonNode;
import lt.carrisk.tenant.TenantSettings;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockHttpServletResponse;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SaasApiTest extends ApiTestSupport {

    @Test
    void login_withWrongPassword_returns401() throws Exception {
        assertEquals(401, postLogin(KAUNAS_ADMIN, "neteisingas").getStatus());
    }

    @Test
    void request_withoutToken_returns401() throws Exception {
        MockHttpServletResponse response = mvc.perform(
                        org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/evaluations"))
                .andReturn().getResponse();
        assertEquals(401, response.getStatus());
    }

    @Test
    void request_withMadeUpToken_returns401() throws Exception {
        assertEquals(401, getAs("sugalvotas-tokenas", "/api/evaluations").getStatus());
    }

    @Test
    void userSeesOnlyEvaluationsOfOwnOrganization() throws Exception {
        for (JsonNode evaluation : read(getAs(login(KAUNAS_ADMIN), "/api/evaluations"))) {
            assertEquals("kauno-auto", evaluation.get("organizationId").asText());
        }
        for (JsonNode evaluation : read(getAs(login(VILNIUS_EVALUATOR), "/api/evaluations"))) {
            assertEquals("vilniaus-centras", evaluation.get("organizationId").asText());
        }
    }

    @Test
    void userOfA_cannotReadOrDeleteRecordOfB_evenWhenChangingIdInRequest() throws Exception {
        String vilniusToken = login(VILNIUS_ADMIN);
        long idOfB = read(postAs(vilniusToken, "/api/evaluations", demoCar())).get("id").asLong();

        String kaunasToken = login(KAUNAS_ADMIN);
        MockHttpServletResponse read = getAs(kaunasToken, "/api/evaluations/" + idOfB);
        MockHttpServletResponse delete = deleteAs(kaunasToken, "/api/evaluations/" + idOfB);

        assertEquals(404, read.getStatus());
        assertEquals("Vertinimas #" + idOfB + " nerastas", read(read).get("error").asText());
        assertEquals(404, delete.getStatus());
        assertEquals(200, getAs(vilniusToken, "/api/evaluations/" + idOfB).getStatus());
    }

    @Test
    void tenantIdSentInRequestBody_isIgnored() throws Exception {
        Map<String, Object> car = new HashMap<>(demoCar());
        car.put("tenantId", "vilniaus-centras");
        car.put("organizationId", "vilniaus-centras");

        JsonNode created = read(postAs(login(KAUNAS_EVALUATOR), "/api/evaluations", car));

        assertEquals("kauno-auto", created.get("organizationId").asText());
    }

    @Test
    void deleteEvaluation_allowedForAdmin_forbiddenForEvaluator() throws Exception {
        String evaluatorToken = login(KAUNAS_EVALUATOR);
        long id = read(postAs(evaluatorToken, "/api/evaluations", demoCar())).get("id").asLong();

        assertEquals(403, deleteAs(evaluatorToken, "/api/evaluations/" + id).getStatus());
        assertEquals(200, getAs(evaluatorToken, "/api/evaluations/" + id).getStatus());

        assertEquals(204, deleteAs(login(KAUNAS_ADMIN), "/api/evaluations/" + id).getStatus());
        assertEquals(404, getAs(evaluatorToken, "/api/evaluations/" + id).getStatus());
    }

    @Test
    void changeSettings_allowedForAdmin_forbiddenForEvaluator() throws Exception {
        assertEquals(403, putSettings(login(VILNIUS_EVALUATOR), TenantSettings.DEFAULT).getStatus());
        assertEquals(200, putSettings(login(VILNIUS_ADMIN), TenantSettings.DEFAULT).getStatus());
    }

    @Test
    void changingSettingOfA_changesResultOnlyForA() throws Exception {
        String kaunasAdmin = login(KAUNAS_ADMIN);
        String vilniusAdmin = login(VILNIUS_ADMIN);
        TenantSettings stricter = new TenantSettings(150_000, 250_000, 12, 5, 10, 15_000, 50_000);
        try {
            assertEquals(200, putSettings(kaunasAdmin, stricter).getStatus());

            JsonNode kaunasResult = read(postAs(kaunasAdmin, "/api/evaluations", demoCar()));
            JsonNode vilniusResult = read(postAs(vilniusAdmin, "/api/evaluations", demoCar()));

            assertEquals(6, kaunasResult.get("score").asInt());
            assertEquals("MEDIUM", kaunasResult.get("riskLevel").asText());
            assertEquals(3, vilniusResult.get("score").asInt());
            assertEquals("LOW", vilniusResult.get("riskLevel").asText());

            JsonNode vilniusSettings = read(getAs(vilniusAdmin, "/api/settings")).get("settings");
            assertEquals(200_000, vilniusSettings.get("highMileageKm").asInt());
        } finally {
            putSettings(kaunasAdmin, TenantSettings.DEFAULT);
        }
    }

    @Test
    void invalidSettings_areRejectedWith400() throws Exception {
        TenantSettings wrongOrder = new TenantSettings(300_000, 200_000, 15, 7, 13, 15_000, 50_000);

        MockHttpServletResponse response = putSettings(login(KAUNAS_ADMIN), wrongOrder);

        assertEquals(400, response.getStatus());
        assertEquals("Labai didelės ridos riba turi būti didesnė už didelės ridos ribą",
                read(response).get("details").get(0).asText());
    }

    @Test
    void invalidCar_returns400WithValidatorMessage() throws Exception {
        Map<String, Object> car = new HashMap<>(demoCar());
        car.put("mileageKm", -10);

        MockHttpServletResponse response = postAs(login(KAUNAS_ADMIN), "/api/evaluations", car);

        assertEquals(400, response.getStatus());
        assertEquals("Rida yra privaloma ir negali būti neigiama", read(response).get("details").get(0).asText());
    }

    @Test
    void serverKeepsNoSession_tokenIsCheckedInDatabaseOnEveryRequest() throws Exception {
        MockHttpServletResponse login = postLogin(KAUNAS_ADMIN, "admin123");
        String token = read(login).get("token").asText();

        assertNull(login.getHeader(HttpHeaders.SET_COOKIE));
        assertEquals("kaunas.admin", read(getAs(token, "/api/me")).get("user").get("username").asText());

        assertEquals(204, mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .post("/api/auth/logout").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andReturn().getResponse().getStatus());
        assertEquals(401, getAs(token, "/api/me").getStatus());
    }

    @Test
    void healthEndpoint_isPublic() throws Exception {
        MockHttpServletResponse response = mvc.perform(
                        org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/health"))
                .andReturn().getResponse();
        assertEquals(200, response.getStatus());
        assertTrue(read(response).has("servedBy"));
    }

    @Test
    void report_isDownloadedAsTxt_withClientDataRecommendationsAndLoggedInInspector() throws Exception {
        String token = login(KAUNAS_EVALUATOR);
        Map<String, Object> car = new HashMap<>(demoCar());
        car.put("inspectorName", "Kažkas kitas");
        long id = read(postAs(token, "/api/evaluations", car)).get("id").asLong();

        MockHttpServletResponse response = getAs(token, "/api/evaluations/" + id + "/report");
        String report = response.getContentAsString(StandardCharsets.UTF_8);

        assertEquals(200, response.getStatus());
        assertEquals("attachment; filename=\"ataskaita-" + id + ".txt\"",
                response.getHeader(HttpHeaders.CONTENT_DISPOSITION));
        assertTrue(report.contains("Jonas Jonaitis"));
        assertTrue(report.contains("Rekomendacijos:"));
        assertTrue(report.contains("Kauno vertintojas"));
        assertFalse(report.contains("Kažkas kitas"));
    }

    @Test
    void userOfA_cannotDownloadReportOfB() throws Exception {
        long idOfB = read(postAs(login(VILNIUS_ADMIN), "/api/evaluations", demoCar())).get("id").asLong();

        assertEquals(404, getAs(login(KAUNAS_ADMIN), "/api/evaluations/" + idOfB + "/report").getStatus());
    }
}
