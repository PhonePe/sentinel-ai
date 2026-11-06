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

import com.phonepe.sentinelai.models.openai.ChatCompletionsProtocol;
import com.phonepe.sentinelai.models.wire.WireContext;

import okhttp3.HttpUrl;

/**
 * Azure OpenAI deployment endpoint handling for the Chat Completions protocol.
 */
public class AzureOpenAIChatCompletionsProtocol extends ChatCompletionsProtocol {

    private static final String OPENAI_PATH_SEGMENT = "openai";
    private static final String DEPLOYMENTS_PATH_SEGMENT = "deployments";
    private static final String CHAT_PATH_SEGMENT = "chat";
    private static final String COMPLETIONS_PATH_SEGMENT = "completions";
    private static final String API_VERSION_QUERY_PARAMETER = "api-version";

    private final String apiVersion;

    public AzureOpenAIChatCompletionsProtocol(final String apiVersion) {
        this.apiVersion = apiVersion;
    }

    @Override
    public String endpoint(final WireContext context) {
        return HttpUrl.get(context.getBaseUrl())
                .newBuilder()
                .addPathSegment(OPENAI_PATH_SEGMENT)
                .addPathSegment(DEPLOYMENTS_PATH_SEGMENT)
                .addPathSegment(context.getModelName())
                .addPathSegment(CHAT_PATH_SEGMENT)
                .addPathSegment(COMPLETIONS_PATH_SEGMENT)
                .addQueryParameter(API_VERSION_QUERY_PARAMETER, apiVersion)
                .build()
                .toString();
    }
}
