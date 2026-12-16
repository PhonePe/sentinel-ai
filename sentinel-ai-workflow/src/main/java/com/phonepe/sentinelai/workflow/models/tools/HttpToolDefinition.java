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

package com.phonepe.sentinelai.workflow.models.tools;

import com.phonepe.sentinelai.workflow.models.plugin.HttpPluginConfig;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

/**
 * HTTP tool definition for agent tools.
 * Extends {@link BaseToolDefinition} with HTTP-specific configuration.
 * <p>
 * Uses composition: Contains an HttpPluginConfig for HTTP-related settings.
 * <p>
 * Structure (inherited from BaseToolDefinition):
 * - name, description: Tool metadata for agents
 * - parameters: Parameter definitions for JSON schema generation
 * <p>
 * HTTP-specific:
 * - httpConfig: HTTP request configuration (method, headers, body, etc.)
 * <p>
 * Benefits of composition:
 * - Reuses HttpPluginConfig model (single source of truth)
 * - Clear separation: tool metadata vs HTTP configuration
 * - HttpPluginConfig can be used independently or embedded in tools
 */
@Data
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class HttpToolDefinition extends BaseToolDefinition {

    /**
     * HTTP configuration (method, headers, body, url/path, contentType)
     * <p>
     * The url field in httpConfig.requestSpec should contain the path template (e.g., "/todos/{id}")
     * which will be combined with baseUrl at runtime.
     */
    @Valid
    @NotNull
    private HttpPluginConfig httpConfig;
}
