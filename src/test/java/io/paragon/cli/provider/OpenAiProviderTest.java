/*
 * Copyright 2026 Isha Agrawal
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package io.paragon.cli.provider;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import okhttp3.OkHttpClient;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("OpenAI Provider Tests")
class OpenAiProviderTest {
    private MockWebServer server;

    @BeforeEach
    void setUp() throws Exception {
        server = new MockWebServer();
        server.start();
    }

    @AfterEach
    void tearDown() throws Exception {
        server.shutdown();
    }

    @Test
    @DisplayName("Should throw exception when API key is missing")
    void testMissingApiKey() {
        OpenAiProvider provider = new OpenAiProvider(null);

        Exception exception = assertThrows(Exception.class, () -> {
            provider.call("test prompt");
        });

        assertTrue(exception.getMessage().contains("API key"));
    }

    @Test
    @DisplayName("Should throw exception when API key is empty")
    void testEmptyApiKey() {
        OpenAiProvider provider = new OpenAiProvider("");

        Exception exception = assertThrows(Exception.class, () -> {
            provider.call("test prompt");
        });

        assertTrue(exception.getMessage().contains("API key"));
    }

    @Test
    @DisplayName("Should support model configuration")
    void testModelConfiguration() {
        OpenAiProvider provider = new OpenAiProvider("test-key")
            .withModel("gpt-4");

        assertNotNull(provider);
    }

    @Test
    @DisplayName("Should send the expected HTTP request and parse a successful response")
    void testSuccessfulHttpCall() throws Exception {
        server.enqueue(new MockResponse()
            .setResponseCode(200)
            .setHeader("Content-Type", "application/json")
            .setBody("{\"choices\":[{\"message\":{\"content\":\"Hello from OpenAI\"}}]}"));

        OpenAiProvider provider = new OpenAiProvider(
            "test-key",
            new OkHttpClient(),
            server.url("/v1/chat/completions").toString()
        ).withModel("gpt-test");

        assertEquals("Hello from OpenAI", provider.call("Hello \"world\""));

        RecordedRequest request = server.takeRequest();
        assertEquals("POST", request.getMethod());
        assertEquals("/v1/chat/completions", request.getPath());
        assertEquals("Bearer test-key", request.getHeader("Authorization"));
        assertEquals("application/json", request.getHeader("Content-Type").split(";")[0].trim());

        JsonNode body = new ObjectMapper().readTree(request.getBody().readUtf8());
        assertEquals("gpt-test", body.get("model").asText());
        assertEquals("Hello \"world\"", body.get("messages").get(0).get("content").asText());
        assertEquals("user", body.get("messages").get(0).get("role").asText());
        assertEquals(0.7, body.get("temperature").asDouble());
    }

    @Test
    @DisplayName("Should preserve the current HTTP error behavior")
    void testHttpErrorResponse() {
        server.enqueue(new MockResponse()
            .setResponseCode(429)
            .setBody("rate limited"));

        OpenAiProvider provider = new OpenAiProvider(
            "test-key",
            new OkHttpClient(),
            server.url("/v1/chat/completions").toString()
        );

        RuntimeException exception = assertThrows(
            RuntimeException.class,
            () -> provider.call("test prompt")
        );

        assertEquals("OpenAI API error (429): rate limited", exception.getMessage());
    }

    @Test
    @DisplayName("Should propagate invalid JSON response parsing failure")
    void testInvalidJsonResponse() {
        server.enqueue(new MockResponse()
            .setResponseCode(200)
            .setBody("not-json"));

        OpenAiProvider provider = new OpenAiProvider(
            "test-key",
            new OkHttpClient(),
            server.url("/v1/chat/completions").toString()
        );

        assertThrows(Exception.class, () -> provider.call("test prompt"));
    }
}
