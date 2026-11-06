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

import com.phonepe.sentinelai.models.ConfiguredModel;
import com.phonepe.sentinelai.workflow.errors.WorkflowErrorType;
import com.phonepe.sentinelai.workflow.errors.WorkflowException;
import com.phonepe.sentinelai.workflow.models.model.AzureOpenAIModelSource;
import com.phonepe.sentinelai.workflow.models.model.ModelConfig;
import com.phonepe.sentinelai.workflow.models.model.ModelProtocol;
import com.phonepe.sentinelai.workflow.models.model.ModelSettings;
import com.phonepe.sentinelai.workflow.models.model.OpenAIModelSource;

import okhttp3.OkHttpClient;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ModelFactorySupportsTest {

    private static final OkHttpClient CLIENT = new OkHttpClient();

    private final AzureOpenAIModelFactory azureOpenAIFactory = new AzureOpenAIModelFactory(CLIENT);
    private final OpenAIModelFactory openAiFactory = new OpenAIModelFactory(CLIENT);

    private static ModelConfig azureOpenAIConfig() {
        return ModelConfig.builder()
                .protocol(ModelProtocol.CHAT_COMPLETIONS)
                .source(AzureOpenAIModelSource.builder()
                        .name("dep")
                        .apiKey("k")
                        .baseUrl("https://x.openai.azure.com")
                        .apiVersion("2024-12-01-preview")
                        .build())
                .build();
    }

    private static ModelConfig openAiConfig() {
        return ModelConfig.builder()
                .protocol(ModelProtocol.CHAT_COMPLETIONS)
                .source(OpenAIModelSource.builder()
                        .name("gpt-4o")
                        .apiKey("k")
                        .baseUrl("https://api.openai.com")
                        .build())
                .build();
    }

    @Test
    void azureOpenAIFactoryShouldSupportAzureOpenAISourceOnly() {
        assertTrue(azureOpenAIFactory.supports(azureOpenAIConfig()));
        assertFalse(azureOpenAIFactory.supports(openAiConfig()));
    }

    @Test
    void factoriesShouldCreateNativeModelsAndRejectUnsupportedAzureProtocol() {
        assertInstanceOf(ConfiguredModel.class, openAiFactory.createModel(openAiConfig()));
        assertInstanceOf(ConfiguredModel.class, azureOpenAIFactory.createModel(azureOpenAIConfig()));

        final var azureResponsesConfig = ModelConfig.builder()
                .source(azureOpenAIConfig().source())
                .protocol(ModelProtocol.RESPONSES)
                .settings(ModelSettings.builder().build())
                .build();
        final var exception = assertThrows(
                                           WorkflowException.class,
                                           () -> azureOpenAIFactory.createModel(azureResponsesConfig));
        assertEquals(WorkflowErrorType.INVALID_INPUT, exception.getErrorType());
    }

    @Test
    void openAiFactoryShouldSupportOpenAiSourceOnly() {
        assertTrue(openAiFactory.supports(openAiConfig()));
        assertFalse(openAiFactory.supports(azureOpenAIConfig()));
    }
}
