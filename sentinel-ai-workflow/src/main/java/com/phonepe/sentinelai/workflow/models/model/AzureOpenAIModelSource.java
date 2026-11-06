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

import com.fasterxml.jackson.annotation.JsonTypeName;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

/**
 * Azure OpenAI deployment configuration.
 */
@Data
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@JsonTypeName("AZURE_OPENAI")
public class AzureOpenAIModelSource extends ModelSource {
    /**
     * Base URL for the Azure OpenAI resource
     * Format: "https://{resource}.openai.azure.com"
     */
    @NotBlank
    private String baseUrl;

    /**
     * API version for Azure OpenAI
     * Example: "2024-12-01-preview"
     */
    @NotBlank
    private String apiVersion;

    @Override
    public ModelProvider getProvider() {
        return ModelProvider.AZURE_OPENAI;
    }
}
