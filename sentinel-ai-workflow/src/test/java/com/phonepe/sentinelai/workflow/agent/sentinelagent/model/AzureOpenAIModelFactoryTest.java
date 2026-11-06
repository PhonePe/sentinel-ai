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

import com.phonepe.sentinelai.workflow.agent.sentinelagent.model.AzureOpenAIChatCompletionsProtocol;
import org.junit.jupiter.api.Test;

import com.phonepe.sentinelai.core.model.OutputGenerationMode;
import com.phonepe.sentinelai.core.utils.JsonUtils;
import com.phonepe.sentinelai.models.wire.WireContext;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AzureOpenAIModelFactoryTest {

    @Test
    void shouldBuildAzureOpenAIDeploymentEndpointWithApiVersion() {
        final var protocol = new AzureOpenAIChatCompletionsProtocol("2024-12-01 preview");
        final var context = WireContext.builder()
                .modelName("deployment/?")
                .baseUrl("https://resource.openai.azure.com")
                .tools(Map.of())
                .outputDefinitions(List.of())
                .outputGenerationMode(OutputGenerationMode.TOOL_BASED)
                .mapper(JsonUtils.createMapper())
                .build();

        assertEquals("https://resource.openai.azure.com/openai/deployments/deployment%2F%3F/chat/completions"
                + "?api-version=2024-12-01%20preview",
                     protocol.endpoint(context));
    }
}
