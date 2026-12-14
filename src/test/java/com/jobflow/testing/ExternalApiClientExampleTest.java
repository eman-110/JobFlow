package com.jobflow.testing;

import com.github.tomakehurst.wiremock.WireMockServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpTimeoutException;
import java.time.Duration;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.containing;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.equalToJson;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.options;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ExternalApiClientExampleTest {
    private static final String PATH = "/v1/events";

    private WireMockServer wireMock;
    private HttpClient httpClient;

    @BeforeEach
    void startWireMock() {
        wireMock = new WireMockServer(options().dynamicPort());
        wireMock.start();
        httpClient = HttpClient.newHttpClient();
    }

    @AfterEach
    void stopWireMock() {
        try {
            wireMock.stop();
        } finally {
            httpClient.close();
        }
    }

    @Test
    void successfulResponseVerifiesOutgoingHeadersAndBody() throws Exception {
        String requestBody = """
                {"event":"job.created","jobId":42}
                """;
        wireMock.stubFor(post(urlEqualTo(PATH))
                .withHeader("Authorization", equalTo("Bearer test-access-token"))
                .withHeader("Content-Type", containing("application/json"))
                .withRequestBody(equalToJson(requestBody))
                .willReturn(aResponse()
                        .withStatus(202)
                        .withHeader("Content-Type", "application/json")
                        .withBody("{\"accepted\":true}")));

        ExternalEventResponse response = client(Duration.ofSeconds(2)).submit(
                "test-access-token", new ExternalEventRequest("job.created", 42));

        assertTrue(response.accepted());
        wireMock.verify(postRequestedFor(urlEqualTo(PATH))
                .withHeader("Authorization", equalTo("Bearer test-access-token"))
                .withRequestBody(equalToJson(requestBody)));
    }

    @Test
    void serverErrorIsReportedWithItsStatusCode() {
        wireMock.stubFor(post(urlEqualTo(PATH))
                .willReturn(aResponse().withStatus(503)));

        ExternalApiException failure = assertThrows(ExternalApiException.class,
                () -> client(Duration.ofSeconds(2)).submit(
                        "test-access-token", new ExternalEventRequest("job.created", 42)));

        assertEquals(503, failure.getStatusCode());
    }

    @Test
    void requestTimeoutIsPropagated() {
        wireMock.stubFor(post(urlEqualTo(PATH))
                .willReturn(aResponse().withFixedDelay(1000)
                        .withStatus(200)
                        .withBody("{\"accepted\":true}")));

        assertThrows(HttpTimeoutException.class,
                () -> client(Duration.ofMillis(200)).submit(
                        "test-access-token", new ExternalEventRequest("job.created", 42)));
    }

    @Test
    void malformedSuccessResponseIsRejected() {
        wireMock.stubFor(post(urlEqualTo(PATH))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("{not-json")));

        MalformedExternalResponseException failure = assertThrows(
                MalformedExternalResponseException.class,
                () -> client(Duration.ofSeconds(2)).submit(
                        "test-access-token", new ExternalEventRequest("job.created", 42)));

        assertFalse(failure.getMessage().isBlank());
    }

    private ExternalApiClientExample client(Duration timeout) {
        return new ExternalApiClientExample(
                httpClient,
                JsonMapper.builder().build(),
                URI.create("http://localhost:" + wireMock.port()),
                timeout
        );
    }
}
