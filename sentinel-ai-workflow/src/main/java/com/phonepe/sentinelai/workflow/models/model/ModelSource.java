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

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

/**
 * Abstract base class for model source configuration.
 * Different model providers (OpenAI, Azure OpenAI) extend this with provider-specific configuration.
 */
@Data
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@JsonTypeInfo(
        use = JsonTypeInfo.Id.NAME, include = JsonTypeInfo.As.PROPERTY, property = "provider"
)
@JsonSubTypes({
        @JsonSubTypes.Type(value = OpenAIModelSource.class, name = "OPENAI"),
        @JsonSubTypes.Type(value = AzureOpenAIModelSource.class, name = "AZURE_OPENAI")
})
public abstract class ModelSource {
    /**
     * Model ID reference for pre-initialized models.
     * If specified, this takes precedence over inline configuration.
     * Example: "gpt-4-production", "claude-default"
     */
    private String modelId;

    /**
     * Model name or deployment name
     * For OpenAI: model name (e.g., "gpt-4o")
     * For Azure OpenAI: deployment name
     */
    @NotBlank
    private String name;

    /**
     * API key for authentication
     */
    @NotBlank
    private String apiKey;

    /**
     * Get the provider type for this model source
     */
    public abstract ModelProvider getProvider();
}
