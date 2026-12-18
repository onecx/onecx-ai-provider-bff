package org.tkit.onecx.ai.bff.rs.controllers;

import static io.restassured.RestAssured.given;
import static jakarta.ws.rs.core.MediaType.APPLICATION_JSON;
import static org.mockserver.model.HttpRequest.request;
import static org.mockserver.model.HttpResponse.response;

import java.util.List;

import jakarta.ws.rs.HttpMethod;
import jakarta.ws.rs.core.Response;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.mockserver.client.MockServerClient;
import org.mockserver.model.JsonBody;
import org.mockserver.model.MediaType;
import org.tkit.onecx.ai.bff.rs.AbstractTest;
import org.tkit.quarkus.log.cdi.LogService;

// Client model classes (for MockServer responses)
import gen.org.tkit.onecx.ai.management.bff.client.model.*;
// BFF API DTOs (for RestAssured requests/responses)
import gen.org.tkit.onecx.ai.management.bff.rs.internal.model.*;
import io.quarkiverse.mockserver.test.InjectMockServerClient;
import io.quarkus.test.common.http.TestHTTPEndpoint;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.keycloak.client.KeycloakTestClient;

@QuarkusTest
@LogService
@TestHTTPEndpoint(ProviderRestController.class)
class ProviderRestControllerTest extends AbstractTest {

    @InjectMockServerClient
    MockServerClient mockServerClient;

    KeycloakTestClient keycloakTestClient = new KeycloakTestClient();
    static final String MOCK_ID = "MOCK";

    @AfterEach
    void resetMockserver() {
        try {
            mockServerClient.clear(MOCK_ID);
        } catch (Exception _) {
            // mockId not existing
        }
    }

    @Test
    void getProviderById_200Test() {
        ProviderInternal fakeData = new ProviderInternal().name("provider1")
                .type(ProviderTypeInternal.OLLAMA);

        String testId = "1";
        mockServerClient.when(
                request().withPath("/internal/providers/" + testId)
                        .withMethod(HttpMethod.GET))
                .withPriority(100)
                .withId(MOCK_ID)
                .respond(httpRequest -> response()
                        .withStatusCode(Response.Status.OK.getStatusCode())
                        .withContentType(MediaType.APPLICATION_JSON)
                        .withBody(JsonBody.json(fakeData)));

        var response = given()
                .when()
                .auth().oauth2(keycloakTestClient.getAccessToken(ADMIN))
                .header(APM_HEADER_PARAM, ADMIN)
                .contentType(APPLICATION_JSON)
                .get(testId)
                .then()
                .statusCode(Response.Status.OK.getStatusCode())
                .extract()
                .as(ProviderDTO.class);

        Assertions.assertNotNull(response);
        Assertions.assertEquals(fakeData.getName(), response.getName());
        Assertions.assertEquals(fakeData.getType().name(), response.getType().name());
    }

    @Test
    void searchProviderTest() {
        ProviderSearchCriteriaInternal requestDTO = new ProviderSearchCriteriaInternal();
        requestDTO.setName("Provider1");

        ProviderSearchCriteriaDTO criteria = new ProviderSearchCriteriaDTO();
        criteria.setName("Provider1");

        ProviderInternal provider1 = new ProviderInternal().name("Provider1").description("desc");

        ProviderPageResultInternal pageResult = new ProviderPageResultInternal();
        pageResult.setNumber(0);
        pageResult.setSize(10);
        pageResult.setTotalPages(1L);
        pageResult.setStream(List.of(provider1));
        pageResult.setTotalElements(1L);

        mockServerClient.when(
                request().withPath("/internal/providers/search")
                        .withMethod(HttpMethod.POST)
                        .withBody(JsonBody.json(criteria)))
                .withId(MOCK_ID)
                .respond(httpRequest -> response()
                        .withStatusCode(Response.Status.OK.getStatusCode())
                        .withContentType(MediaType.APPLICATION_JSON)
                        .withBody(JsonBody.json(pageResult)));

        var results = given()
                .when()
                .auth().oauth2(keycloakTestClient.getAccessToken(ADMIN))
                .header(APM_HEADER_PARAM, ADMIN)
                .contentType(APPLICATION_JSON)
                .body(requestDTO)
                .post("/search")
                .then()
                .statusCode(Response.Status.OK.getStatusCode())
                .extract()
                .as(ProviderPageResultDTO.class);

        Assertions.assertNotNull(results);
        Assertions.assertEquals(pageResult.getSize(), results.getSize());
        Assertions.assertEquals(provider1.getName(), results.getStream().get(0).getName());
    }

    @Test
    void createProviderTest() {
        CreateProviderRequestInternal createRequest = new CreateProviderRequestInternal();
        createRequest.setName("New Provider");
        createRequest.setDescription("desc");
        createRequest.setLlmUrl("url");
        createRequest.setApiKey("key");
        createRequest.setType(ProviderTypeInternal.OLLAMA);
        createRequest.setAuthMode(AuthModeInternal.API_KEY);

        ProviderInternal responseProvider = new ProviderInternal();
        responseProvider.setId("new-id");
        responseProvider.setName("New Provider");

        mockServerClient.when(
                request().withPath("/internal/providers")
                        .withMethod(HttpMethod.POST)
                        .withBody(JsonBody.json(createRequest)))
                .withId(MOCK_ID)
                .respond(httpRequest -> response()
                        .withStatusCode(Response.Status.CREATED.getStatusCode())
                        .withContentType(MediaType.APPLICATION_JSON)
                        .withBody(JsonBody.json(responseProvider)));

        CreateProviderRequestDTO createDTO = new CreateProviderRequestDTO();
        createDTO.setName("New Provider");
        createDTO.setDescription("desc");
        createDTO.setLlmUrl("url");
        createDTO.setApiKey("key");
        createDTO.setType(ProviderTypeDTO.OLLAMA);
        createDTO.setAuthMode(AuthModeDTO.API_KEY);

        var response = given()
                .when()
                .auth().oauth2(keycloakTestClient.getAccessToken(ADMIN))
                .header(APM_HEADER_PARAM, ADMIN)
                .contentType(APPLICATION_JSON)
                .body(createDTO)
                .post()
                .then()
                .statusCode(Response.Status.CREATED.getStatusCode())
                .extract()
                .as(ProviderDTO.class);

        Assertions.assertNotNull(response);
        Assertions.assertEquals(responseProvider.getName(), response.getName());
    }

    @Test
    void updateProviderTest() {

        UpdateProviderRequestInternal updateRequest = new UpdateProviderRequestInternal();
        updateRequest.setName("Updated Provider");
        updateRequest.setDescription("desc");
        updateRequest.setLlmUrl("url");
        updateRequest.setApiKey("key");
        updateRequest.setModificationCount(0);
        updateRequest.setType(ProviderTypeInternal.OLLAMA);
        updateRequest.setAuthMode(AuthModeInternal.API_KEY);

        ProviderInternal responseProvider = new ProviderInternal();
        responseProvider.setId("1");
        responseProvider.setName("Updated Provider");

        String testId = "1";
        mockServerClient.when(
                request().withPath("/internal/providers/" + testId)
                        .withMethod(HttpMethod.PUT)
                        .withBody(JsonBody.json(updateRequest)))
                .withId(MOCK_ID)
                .respond(httpRequest -> response()
                        .withStatusCode(Response.Status.OK.getStatusCode())
                        .withContentType(MediaType.APPLICATION_JSON)
                        .withBody(JsonBody.json(responseProvider)));

        UpdateProviderRequestDTO updateDTO = new UpdateProviderRequestDTO();
        updateDTO.setName("Updated Provider");
        updateDTO.setDescription("desc");
        updateDTO.setLlmUrl("url");
        updateDTO.setApiKey("key");
        updateDTO.setModificationCount(0);
        updateDTO.setType(ProviderTypeDTO.OLLAMA);
        updateDTO.setAuthMode(AuthModeDTO.API_KEY);

        var response = given()
                .when()
                .auth().oauth2(keycloakTestClient.getAccessToken(ADMIN))
                .header(APM_HEADER_PARAM, ADMIN)
                .contentType(APPLICATION_JSON)
                .body(updateDTO)
                .put(testId)
                .then()
                .statusCode(Response.Status.OK.getStatusCode())
                .extract()
                .as(ProviderDTO.class);

        Assertions.assertNotNull(response);
        Assertions.assertEquals(responseProvider.getName(), response.getName());
    }

    @Test
    void updateProviderTest_400_ConstraintException() {

        UpdateProviderRequestDTO updateDTO = new UpdateProviderRequestDTO();
        updateDTO.setName("Updated Provider");
        updateDTO.setDescription("desc");
        updateDTO.setLlmUrl("url");
        updateDTO.setApiKey("key");

        given()
                .when()
                .auth().oauth2(keycloakTestClient.getAccessToken(ADMIN))
                .header(APM_HEADER_PARAM, ADMIN)
                .contentType(APPLICATION_JSON)
                .body(updateDTO)
                .put("1")
                .then()
                .statusCode(Response.Status.BAD_REQUEST.getStatusCode());
    }

    @Test
    void createProviderTest_400_MissingTypeOrAuthMode() {

        CreateProviderRequestDTO createDTO = new CreateProviderRequestDTO();
        createDTO.setName("New Provider");
        createDTO.setAuthMode(AuthModeDTO.API_KEY);

        // missing type
        given()
                .when()
                .auth().oauth2(keycloakTestClient.getAccessToken(ADMIN))
                .header(APM_HEADER_PARAM, ADMIN)
                .contentType(APPLICATION_JSON)
                .body(createDTO)
                .post()
                .then()
                .statusCode(Response.Status.BAD_REQUEST.getStatusCode());

        createDTO.setType(ProviderTypeDTO.OLLAMA);
        createDTO.setAuthMode(null);

        // missing authMode
        given()
                .when()
                .auth().oauth2(keycloakTestClient.getAccessToken(ADMIN))
                .header(APM_HEADER_PARAM, ADMIN)
                .contentType(APPLICATION_JSON)
                .body(createDTO)
                .post()
                .then()
                .statusCode(Response.Status.BAD_REQUEST.getStatusCode());
    }

    @Test
    void updateProviderTest_400_MissingTypeOrAuthMode() {

        UpdateProviderRequestDTO updateDTO = new UpdateProviderRequestDTO();
        updateDTO.setName("Updated Provider");
        updateDTO.setModificationCount(0);
        updateDTO.setAuthMode(AuthModeDTO.API_KEY);

        // missing type
        given()
                .when()
                .auth().oauth2(keycloakTestClient.getAccessToken(ADMIN))
                .header(APM_HEADER_PARAM, ADMIN)
                .contentType(APPLICATION_JSON)
                .body(updateDTO)
                .put("1")
                .then()
                .statusCode(Response.Status.BAD_REQUEST.getStatusCode());

        updateDTO.setType(ProviderTypeDTO.OLLAMA);
        updateDTO.setAuthMode(null);

        // missing authMode
        given()
                .when()
                .auth().oauth2(keycloakTestClient.getAccessToken(ADMIN))
                .header(APM_HEADER_PARAM, ADMIN)
                .contentType(APPLICATION_JSON)
                .body(updateDTO)
                .put("1")
                .then()
                .statusCode(Response.Status.BAD_REQUEST.getStatusCode());
    }

    @Test
    void deleteProviderTest() {
        String testId = "1";
        mockServerClient.when(
                request().withPath("/internal/providers/" + testId)
                        .withMethod(HttpMethod.DELETE))
                .withId(MOCK_ID)
                .respond(httpRequest -> response()
                        .withStatusCode(Response.Status.NO_CONTENT.getStatusCode()));

        given()
                .when()
                .auth().oauth2(keycloakTestClient.getAccessToken(ADMIN))
                .header(APM_HEADER_PARAM, ADMIN)
                .contentType(APPLICATION_JSON)
                .delete(testId)
                .then()
                .statusCode(Response.Status.NO_CONTENT.getStatusCode());
    }

    @Test
    void deleteProvider_ClientException_Test() {
        String testId = "1";
        mockServerClient.when(
                request().withPath("/internal/providers/" + testId)
                        .withMethod(HttpMethod.DELETE))
                .withId(MOCK_ID)
                .respond(httpRequest -> response()
                        .withStatusCode(Response.Status.BAD_REQUEST.getStatusCode()));

        given()
                .when()
                .auth().oauth2(keycloakTestClient.getAccessToken(ADMIN))
                .header(APM_HEADER_PARAM, ADMIN)
                .contentType(APPLICATION_JSON)
                .delete(testId)
                .then()
                .statusCode(Response.Status.BAD_REQUEST.getStatusCode());
    }

    @Test
    void getProviderHealthStatusesByIds_200Test() {
        ProviderHealthStatusInternal status = new ProviderHealthStatusInternal()
                .status(ProviderHealthStatusInternal.StatusEnum.HEALTHY);

        String testId = "1";
        mockServerClient.when(
                request().withPath("/internal/providers/" + testId + "/health")
                        .withMethod(HttpMethod.GET))
                .withPriority(100)
                .withId(MOCK_ID)
                .respond(httpRequest -> response()
                        .withStatusCode(Response.Status.OK.getStatusCode())
                        .withContentType(MediaType.APPLICATION_JSON)
                        .withBody(JsonBody.json(status)));

        ProviderHealthStatusRequestDTO requestDTO = new ProviderHealthStatusRequestDTO();
        requestDTO.setProviderIds(List.of(testId));

        var response = given()
                .when()
                .auth().oauth2(keycloakTestClient.getAccessToken(ADMIN))
                .header(APM_HEADER_PARAM, ADMIN)
                .contentType(APPLICATION_JSON)
                .body(requestDTO)
                .post("/health")
                .then()
                .statusCode(Response.Status.OK.getStatusCode())
                .extract()
                .as(ProviderHealthStatusResponseDTO.class);

        Assertions.assertNotNull(response);
        Assertions.assertEquals(1, response.getProviderHealthStatuses().size());
        Assertions.assertEquals(testId, response.getProviderHealthStatuses().get(0).getProviderId());
        Assertions.assertEquals(status.getStatus().toString(),
                response.getProviderHealthStatuses().get(0).getStatus().toString());
    }
}
