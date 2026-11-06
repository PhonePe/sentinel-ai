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

package com.phonepe.sentinelai.workflow.agent.sentinelagent.utils;

import com.phonepe.sentinelai.workflow.agent.sentinelagent.utils.SentinelModelUtils;
import org.junit.jupiter.api.Test;

import com.phonepe.sentinelai.workflow.models.model.ModelConfig;
import com.phonepe.sentinelai.workflow.models.model.ModelSettings;
import com.phonepe.sentinelai.workflow.models.model.OpenAIModelSource;
import com.phonepe.sentinelai.workflow.models.node.OutputGenerationMode;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class SentinelModelUtilsTest {

    @Test
    void shouldMapModelConfiguration() {
        final var settings = ModelSettings.builder().maxTokens(512).temperature(0.2f).build();
        final var config = ModelConfig.builder()
                .source(OpenAIModelSource.builder().name("test-model").build())
                .settings(settings)
                .outputGenerationMode(OutputGenerationMode.STRUCTURED_OUTPUT)
                .build();

        final var sentinel = SentinelModelUtils.toSentinelModelConfiguration(config);

        assertEquals("test-model", sentinel.getName());
        assertEquals(SentinelModelUtils.toSentinelModelSettings(settings), sentinel.getSettings());
        assertEquals(com.phonepe.sentinelai.core.model.OutputGenerationMode.STRUCTURED_OUTPUT,
                     sentinel.getOutputGenerationMode());
    }

    @Test
    void shouldMapModelSettingsOneToOne() {
        final var workflowSettings = ModelSettings.builder()
                .maxTokens(4096)
                .temperature(0.7f)
                .topP(0.9f)
                .timeout(Duration.ofSeconds(30))
                .parallelToolCalls(true)
                .seed(42)
                .presencePenalty(0.1f)
                .frequencyPenalty(0.2f)
                .disableTools(true)
                .build();

        final var sentinel = SentinelModelUtils.toSentinelModelSettings(workflowSettings);

        assertEquals(4096, sentinel.getMaxTokens());
        assertEquals(0.7f, sentinel.getTemperature());
        assertEquals(0.9f, sentinel.getTopP());
        assertEquals(Duration.ofSeconds(30), sentinel.getTimeout());
        assertEquals(true, sentinel.getParallelToolCalls());
        assertEquals(42, sentinel.getSeed());
        assertEquals(true, sentinel.getDisableTools());
    }

    @Test
    void shouldMapStructuredOutputGenerationMode() {
        assertEquals(com.phonepe.sentinelai.core.model.OutputGenerationMode.STRUCTURED_OUTPUT,
                     SentinelModelUtils.toSentinelOutputGenerationMode(OutputGenerationMode.STRUCTURED_OUTPUT));
    }

    @Test
    void shouldMapToolBasedOutputGenerationMode() {
        assertEquals(com.phonepe.sentinelai.core.model.OutputGenerationMode.TOOL_BASED,
                     SentinelModelUtils.toSentinelOutputGenerationMode(OutputGenerationMode.TOOL_BASED));
    }

    @Test
    void shouldPreserveAbsentOptionalModelConfigurationFields() {
        final var config = ModelConfig.builder()
                .source(OpenAIModelSource.builder().name("test-model").build())
                .build();

        final var sentinel = SentinelModelUtils.toSentinelModelConfiguration(config);

        assertEquals("test-model", sentinel.getName());
        assertNull(sentinel.getSettings());
        assertNull(sentinel.getOutputGenerationMode());
    }
}
