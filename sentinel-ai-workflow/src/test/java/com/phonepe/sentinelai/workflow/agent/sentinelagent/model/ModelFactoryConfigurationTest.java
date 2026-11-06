/*
 * Copyright (c) 2025 Original Author(s), PhonePe India Pvt. Ltd.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.phonepe.sentinelai.workflow.agent.sentinelagent.model;

import com.phonepe.sentinelai.workflow.agent.sentinelagent.model.AzureOpenAIModelFactory;
import com.phonepe.sentinelai.workflow.agent.sentinelagent.model.OpenAIModelFactory;
import org.junit.jupiter.api.Test;

import com.phonepe.sentinelai.core.utils.JsonUtils;
import com.phonepe.sentinelai.models.ConfiguredModel;
import com.phonepe.sentinelai.models.ModelOptions;
import com.phonepe.sentinelai.models.RequestRetryPolicy;
import com.phonepe.sentinelai.models.openai.ChatCompletionsProtocol;
import com.phonepe.sentinelai.models.openai.ResponsesProtocol;
import com.phonepe.sentinelai.workflow.errors.WorkflowErrorType;
import com.phonepe.sentinelai.workflow.errors.WorkflowException;
import com.phonepe.sentinelai.workflow.models.model.AzureOpenAIModelSource;
import com.phonepe.sentinelai.workflow.models.model.ModelConfig;
import com.phonepe.sentinelai.workflow.models.model.ModelProtocol;
import com.phonepe.sentinelai.workflow.models.model.ModelRetryPolicy;
import com.phonepe.sentinelai.workflow.models.model.OpenAIModelSource;

import okhttp3.OkHttpClient;
import okhttp3.Request;

import java.time.Duration;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ModelFactoryConfigurationTest {

    private final OkHttpClient client = new OkHttpClient.Builder()
            .readTimeout(Duration.ofSeconds(15))
            .addInterceptor(chain -> chain.proceed(chain.request()))
            .build();

    @Test
    void shouldClassifyMissingOpenAIProtocolAsInvalidInput() {
        final var config = ModelConfig.builder()
                .source(OpenAIModelSource.builder().name("test").apiKey("key").baseUrl("https://example.test").build())
                .build();

        final var error = assertThrows(WorkflowException.class,
                                       () -> new OpenAIModelFactory(client).createModel(config));

        assertEquals(WorkflowErrorType.INVALID_INPUT, error.getErrorType());
    }

    @Test
    void shouldPreserveAzureAuthOptionsAndEveryRetrySetting() {
        final var options = ModelOptions.builder()
                .extras(JsonUtils.createMapper().createObjectNode().put("service_tier", "default")).build();
        final var retry = ModelRetryPolicy.builder().maxAttempts(3).retryOnStatus(Set.of(429, 503))
                .initialDelay(Duration.ofMillis(10)).maxDelay(Duration.ofSeconds(1)).delayFactor(2.0)
                .honorRetryAfter(false).build();
        final var model = assertInstanceOf(ConfiguredModel.class,
                                           new AzureOpenAIModelFactory(client).createModel(
                                                                                           ModelConfig.builder()
                                                                                                   .protocol(ModelProtocol.CHAT_COMPLETIONS)
                                                                                                   .source(AzureOpenAIModelSource
                                                                                                           .builder()
                                                                                                           .name("deployment")
                                                                                                           .baseUrl("https://example.test")
                                                                                                           .apiKey("azure-key")
                                                                                                           .apiVersion("2024-12-01-preview")
                                                                                                           .build())
                                                                                                   .modelOptions(options)
                                                                                                   .retryPolicy(retry)
                                                                                                   .build()));

        assertEquals(client.interceptors(), model.getHttpClient().interceptors());
        assertEquals(client.readTimeoutMillis(), model.getHttpClient().readTimeoutMillis());
        assertSame(options, model.getModelOptions());
        assertEquals(retry.toRequestRetryPolicy(), model.getRequestRetryPolicy());
        assertEquals("", model.getProvider().getEndpointPrefix());
        final var request = new Request.Builder().url("https://example.test");
        model.getProvider().getAuth().apply(request);
        assertEquals("azure-key", request.build().header("api-key"));
        assertNull(request.build().header("Authorization"));
    }

    @Test
    void shouldPreserveOpenAIProtocolAuthClientAndDefaults() {
        for (final var protocol : ModelProtocol.values()) {
            final var source = OpenAIModelSource.builder().name("test-model").baseUrl("https://example.test")
                    .endpointPrefix("/custom/v1").apiKey("test-key").build();

            final var model = assertInstanceOf(ConfiguredModel.class,
                                               new OpenAIModelFactory(client).createModel(
                                                                                          ModelConfig.builder().source(
                                                                                                                       source)
                                                                                                  .protocol(protocol)
                                                                                                  .build()));

            assertEquals("test-model", model.getModelName());
            assertEquals(client.interceptors(), model.getHttpClient().interceptors());
            assertEquals(client.readTimeoutMillis(), model.getHttpClient().readTimeoutMillis());
            assertSame(ModelOptions.DEFAULT, model.getModelOptions());
            assertEquals(RequestRetryPolicy.DEFAULT, model.getRequestRetryPolicy());
            assertEquals("/custom/v1", model.getProvider().getEndpointPrefix());
            assertEquals(protocol == ModelProtocol.CHAT_COMPLETIONS
                    ? ChatCompletionsProtocol.class : ResponsesProtocol.class,
                         model.getProvider().getProtocol().getClass());
            final var request = new Request.Builder().url(source.getBaseUrl());
            model.getProvider().getAuth().apply(request);
            assertEquals("Bearer test-key", request.build().header("Authorization"));
        }
    }

    @Test
    void shouldRetainRetryDefaultsWhenFieldsAreOmitted() {
        assertEquals(RequestRetryPolicy.DEFAULT, ModelRetryPolicy.builder().build().toRequestRetryPolicy());
    }
}
