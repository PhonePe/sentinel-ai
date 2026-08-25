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

package com.phonepe.sentinelai.workflow.agent.sentinel.model;

import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Test;

import com.phonepe.sentinelai.core.utils.JsonUtils;
import com.phonepe.sentinelai.workflow.models.model.AzureModelSource;
import com.phonepe.sentinelai.workflow.models.model.ModelConfig;
import com.phonepe.sentinelai.workflow.models.model.OpenAIModelSource;

import okhttp3.OkHttpClient;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ModelFactorySupportsTest {

    private static final ObjectMapper MAPPER = JsonUtils.createMapper();
    private static final OkHttpClient CLIENT = new OkHttpClient();

    private final AzureModelFactory azureFactory = new AzureModelFactory(CLIENT, MAPPER);
    private final OpenAIModelFactory openAiFactory = new OpenAIModelFactory(CLIENT, MAPPER);

    private static ModelConfig azureConfig() {
        return ModelConfig.builder()
                .source(AzureModelSource.builder()
                        .name("dep")
                        .apiKey("k")
                        .baseUrl("https://x.openai.azure.com")
                        .apiVersion("2024-12-01-preview")
                        .build())
                .build();
    }

    private static ModelConfig openAiConfig() {
        return ModelConfig.builder()
                .source(OpenAIModelSource.builder()
                        .name("gpt-4o")
                        .apiKey("k")
                        .baseUrl("https://api.openai.com")
                        .build())
                .build();
    }

    @Test
    void azureFactoryShouldSupportAzureSourceOnly() {
        assertTrue(azureFactory.supports(azureConfig()));
        assertFalse(azureFactory.supports(openAiConfig()));
    }

    @Test
    void openAiFactoryShouldSupportOpenAiSourceOnly() {
        assertTrue(openAiFactory.supports(openAiConfig()));
        assertFalse(openAiFactory.supports(azureConfig()));
    }
}
