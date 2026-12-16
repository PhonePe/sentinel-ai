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

package com.phonepe.sentinelai.workflow.models.model;

import org.junit.jupiter.api.Test;

import com.phonepe.sentinelai.core.utils.JsonUtils;
import com.phonepe.sentinelai.models.ModelOptions;

import java.time.Duration;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ModelConfigJsonTest {

    @Test
    void shouldRoundTripProtocolOptionsAndRetryPolicy() throws Exception {
        final var mapper = JsonUtils.createMapper();
        final var config = ModelConfig.builder()
                .source(OpenAIModelSource.builder()
                        .name("gpt-4o")
                        .apiKey("test-key")
                        .baseUrl("https://api.openai.com")
                        .build())
                .protocol(ModelProtocol.RESPONSES)
                .settings(ModelSettings.builder().disableTools(true).build())
                .modelOptions(ModelOptions.builder()
                        .responseChaining(ModelOptions.ResponseChaining.IN_RUN)
                        .reasoningReplay(ModelOptions.ReasoningReplay.ON)
                        .extras(mapper.createObjectNode().put("service_tier", "flex"))
                        .build())
                .retryPolicy(ModelRetryPolicy.builder()
                        .maxAttempts(3)
                        .retryOnStatus(Set.of(429, 503))
                        .initialDelay(Duration.ofMillis(200))
                        .maxDelay(Duration.ofSeconds(2))
                        .delayFactor(2.0)
                        .honorRetryAfter(true)
                        .build())
                .build();

        final var result = mapper.readValue(mapper.writeValueAsBytes(config), ModelConfig.class);

        assertEquals(ModelProtocol.RESPONSES, result.protocol());
        assertEquals(true, result.settings().disableTools());
        assertEquals(ModelOptions.ResponseChaining.IN_RUN, result.modelOptions().getResponseChaining());
        assertEquals(ModelOptions.ReasoningReplay.ON, result.modelOptions().getReasoningReplay());
        assertEquals("flex", result.modelOptions().getExtras().get("service_tier").asText());
        assertEquals(3, result.retryPolicy().maxAttempts());
        assertEquals(Set.of(429, 503), result.retryPolicy().retryOnStatus());
        assertEquals(Duration.ofMillis(200), result.retryPolicy().initialDelay());
    }
}
