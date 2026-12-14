package com.jobflow.testing;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

final class ExternalApiClientExample {
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;
    private final URI endpoint;
    private final Duration timeout;

    ExternalApiClientExample(
            HttpClient httpClient,
            ObjectMapper objectMapper,
            URI endpoint,
            Duration timeout
    ) {
        this.httpClient = httpClient;
        this.objectMapper = objectMapper;
        this.endpoint = endpoint;
        this.timeout = timeout;
    }

    ExternalEventResponse submit(String accessToken, ExternalEventRequest event)
            throws IOException, InterruptedException {
        String requestBody = objectMapper.writeValueAsString(event);
        HttpRequest request = HttpRequest.newBuilder(endpoint.resolve("/v1/events"))
                .timeout(timeout)
                .header("Authorization", "Bearer " + accessToken)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                .build();
        HttpResponse<String> response = httpClient.send(
                request, HttpResponse.BodyHandlers.ofString());

        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new ExternalApiException(response.statusCode());
        }

        try {
            return objectMapper.readValue(response.body(), ExternalEventResponse.class);
        } catch (JacksonException exception) {
            throw new MalformedExternalResponseException(exception);
        }
    }
}

record ExternalEventRequest(String event, int jobId) {
}

record ExternalEventResponse(boolean accepted) {
}

final class ExternalApiException extends RuntimeException {
    private final int statusCode;

    ExternalApiException(int statusCode) {
        super("External API returned HTTP " + statusCode + ".");
        this.statusCode = statusCode;
    }

    int getStatusCode() {
        return statusCode;
    }
}

final class MalformedExternalResponseException extends RuntimeException {
    MalformedExternalResponseException(JacksonException cause) {
        super("External API returned a malformed response.", cause);
    }
}
