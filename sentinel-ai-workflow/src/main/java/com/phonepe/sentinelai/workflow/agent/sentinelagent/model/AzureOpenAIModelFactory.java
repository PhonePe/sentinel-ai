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

import com.phonepe.sentinelai.core.model.Model;
import com.phonepe.sentinelai.models.ConfiguredModel;
import com.phonepe.sentinelai.models.ModelOptions;
import com.phonepe.sentinelai.models.RequestRetryPolicy;
import com.phonepe.sentinelai.models.provider.HeaderAuth;
import com.phonepe.sentinelai.models.provider.Provider;
import com.phonepe.sentinelai.workflow.errors.WorkflowErrorType;
import com.phonepe.sentinelai.workflow.errors.WorkflowException;
import com.phonepe.sentinelai.workflow.models.model.AzureOpenAIModelSource;
import com.phonepe.sentinelai.workflow.models.model.ModelConfig;
import com.phonepe.sentinelai.workflow.models.model.ModelProtocol;

import okhttp3.OkHttpClient;

/**
 * Factory for creating Azure OpenAI deployment models using Chat Completions.
 */
public record AzureOpenAIModelFactory(OkHttpClient httpClient) implements WorkflowModelFactory {

    private static final String API_KEY_HEADER = "api-key";
    private static final String UNSUPPORTED_PROTOCOL_MESSAGE = "Azure OpenAI currently supports CHAT_COMPLETIONS only";

    @Override
    public Model createModel(final ModelConfig modelConfig) {
        final var source = (AzureOpenAIModelSource) modelConfig.source();

        if (!ModelProtocol.CHAT_COMPLETIONS.equals(modelConfig.protocol())) {
            throw WorkflowException.raise(WorkflowErrorType.INVALID_INPUT, UNSUPPORTED_PROTOCOL_MESSAGE);
        }
        final var azureProtocol = new AzureOpenAIChatCompletionsProtocol(source.getApiVersion());

        return ConfiguredModel.builder()
                .modelName(source.getName())
                .provider(Provider.builder()
                        .baseUrl(source.getBaseUrl())
                        .endpointPrefix(Provider.NO_ENDPOINT_PREFIX)
                        .protocol(azureProtocol)
                        .auth(HeaderAuth.of(API_KEY_HEADER, source.getApiKey()))
                        .build())
                .protocol(azureProtocol)
                .httpClient(httpClient)
                .modelOptions(modelConfig.modelOptions() == null ? ModelOptions.DEFAULT : modelConfig.modelOptions())
                .requestRetryPolicy(modelConfig.retryPolicy() == null
                        ? RequestRetryPolicy.DEFAULT
                        : modelConfig.retryPolicy().toRequestRetryPolicy())
                .build();
    }

    @Override
    public boolean supports(final ModelConfig modelConfig) {
        return modelConfig.source() instanceof AzureOpenAIModelSource;
    }
}
