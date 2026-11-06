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

import com.phonepe.sentinelai.models.ModelOptions;

import com.phonepe.sentinelai.workflow.models.node.OutputGenerationMode;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;

/**
 * Model configuration for agents.
 * Supports both pre-initialized models (via modelId in source) and runtime model creation.
 *
 * @param source               model source configuration (OpenAI, Azure OpenAI, etc.).
 *                             Contains provider-specific configuration like API keys, base URLs, etc.
 * @param protocol             wire protocol for runtime-created models; registered models already
 *                             carry their own protocol.
 * @param settings             model settings (temperature, maxTokens, etc.)
 * @param modelOptions         v2 protocol options such as response chaining, reasoning replay, and extras
 * @param retryPolicy          HTTP retry policy
 * @param outputGenerationMode output generation mode
 */
@Builder
public record ModelConfig(
        @Valid @NotNull ModelSource source,
        ModelProtocol protocol,
        @Valid @NotNull ModelSettings settings,
        ModelOptions modelOptions,
        @Valid ModelRetryPolicy retryPolicy,
        OutputGenerationMode outputGenerationMode
) {

}
