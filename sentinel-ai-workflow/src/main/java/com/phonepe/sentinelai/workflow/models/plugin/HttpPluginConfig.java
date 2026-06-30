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

package com.phonepe.sentinelai.workflow.models.plugin;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import com.phonepe.sentinelai.workflow.models.client.HttpConfiguration;
import com.phonepe.sentinelai.workflow.models.node.HttpRequestSpec;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;

/**
 * HTTP plugin configuration used by both workflow HTTP nodes and agent HTTP tools.
 * <p>
 * Structure:
 * - requestSpec: Contains HTTP request properties (method, headers, body, url/path, contentType)
 * - clientId: Optional client ID for endpoint discovery
 * - httpConfiguration: Optional HTTP configuration for direct endpoint resolution
 * <p>
 * Endpoint resolution:
 * 1) clientId -> discover using KargoClientDiscoveryClient
 * 2) httpConfiguration -> discover directly using ServiceEndpointProviderFactory
 *
 * @param clientId          existing onboarded client id for endpoint discovery
 * @param requestSpec       HTTP request specification containing all HTTP request properties
 * @param httpConfiguration direct HTTP configuration for endpoint discovery when clientId is not provided
 */
@Builder
@JsonIgnoreProperties(ignoreUnknown = true)
public record HttpPluginConfig(
        String clientId,
        @Valid @NotNull HttpRequestSpec requestSpec,
        HttpConfiguration httpConfiguration
) implements WorkflowPluginConfig {

    @Override
    @JsonIgnore
    public PluginType getType() {

        return PluginType.HTTP;
    }
}
