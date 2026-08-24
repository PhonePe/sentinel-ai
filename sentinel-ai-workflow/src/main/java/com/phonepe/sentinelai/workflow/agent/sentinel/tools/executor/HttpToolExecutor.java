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

package com.phonepe.sentinelai.workflow.agent.sentinel.tools.executor;

import com.fasterxml.jackson.databind.ObjectMapper;

import com.phonepe.sentinelai.core.errors.ErrorType;
import com.phonepe.sentinelai.core.tools.ExternalTool;
import com.phonepe.sentinelai.workflow.engine.node.plugins.HttpPluginExecutor;
import com.phonepe.sentinelai.workflow.models.tools.HttpToolDefinition;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RequiredArgsConstructor
public class HttpToolExecutor implements ToolExecutor<HttpToolContext> {

    private final HttpPluginExecutor httpPluginExecutor;
    private final ObjectMapper mapper;

    @Override
    public ExternalTool.ExternalToolResponse execute(final HttpToolContext context, final String arguments) {

        final var toolDef = (HttpToolDefinition) context.toolDefinition();
        final var httpConfig = toolDef.getHttpConfig();
        final var requestSpec = httpConfig.requestSpec();
        final var method = requestSpec.method();
        final var url = requestSpec.url();
        try {
            final var argsNode = mapper.readTree(arguments);
            final var response = httpPluginExecutor.execute(httpConfig, argsNode);

            if (response.successful()) {
                log.debug("HTTP call successful: {} {}", method, url);
                return new ExternalTool.ExternalToolResponse(
                                                             response.body(),
                                                             ErrorType.SUCCESS
                );
            }

            log.error("HTTP call failed: {} {}, status: {}",
                      method,
                      url,
                      response.statusCode());
            return new ExternalTool.ExternalToolResponse(
                                                         "HTTP call failed with status " + response.statusCode() + ": "
                                                                 + response.body(),
                                                         ErrorType.TOOL_CALL_TEMPORARY_FAILURE
            );

        }
        catch (final Exception e) {
            log.error("Error executing HTTP call", e);
            return new ExternalTool.ExternalToolResponse(
                                                         "HTTP call error: " + e.getMessage(),
                                                         ErrorType.TOOL_CALL_TEMPORARY_FAILURE
            );
        }
    }
}
