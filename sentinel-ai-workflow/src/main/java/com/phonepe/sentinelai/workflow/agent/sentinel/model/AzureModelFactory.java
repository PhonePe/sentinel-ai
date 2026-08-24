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

import io.github.sashirestela.cleverclient.client.OkHttpClientAdapter;
import io.github.sashirestela.openai.SimpleOpenAIAzure;

import com.phonepe.sentinelai.core.model.Model;
import com.phonepe.sentinelai.models.SimpleOpenAIModel;
import com.phonepe.sentinelai.models.SimpleOpenAIModelOptions;
import com.phonepe.sentinelai.workflow.models.model.AzureModelSource;
import com.phonepe.sentinelai.workflow.models.model.ModelConfig;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import okhttp3.OkHttpClient;

/**
 * Factory for creating Azure OpenAI models
 */
@Slf4j
@RequiredArgsConstructor
public class AzureModelFactory implements WorkflowModelFactory {

    private final OkHttpClient httpClient;
    private final ObjectMapper mapper;

    @Override
    public Model createModel(final ModelConfig modelConfig) {

        final var source = (AzureModelSource) modelConfig.source();

        final var azureClient = SimpleOpenAIAzure.builder()
                .baseUrl(source.getBaseUrl())
                .apiKey(source.getApiKey())
                .apiVersion(source.getApiVersion())
                .objectMapper(mapper)
                .clientAdapter(new OkHttpClientAdapter(httpClient))
                .build();

        return new SimpleOpenAIModel<>(
                                       source.getName(), // deployment name
                                       azureClient,
                                       mapper,
                                       SimpleOpenAIModelOptions.builder()
                                               .toolChoice(SimpleOpenAIModelOptions.ToolChoice.AUTO)
                                               .build()
        );
    }

    @Override
    public boolean supports(final ModelConfig modelConfig) {
        return modelConfig.source() instanceof AzureModelSource;
    }
}
