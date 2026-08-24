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

package com.phonepe.sentinelai.workflow.engine.node.executors;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import com.phonepe.sentinelai.workflow.engine.node.models.NodeExecutionContext;
import com.phonepe.sentinelai.workflow.engine.node.plugins.HttpPluginExecutor;
import com.phonepe.sentinelai.workflow.errors.WorkflowErrorType;
import com.phonepe.sentinelai.workflow.errors.WorkflowException;
import com.phonepe.sentinelai.workflow.models.NodeExecutionData;
import com.phonepe.sentinelai.workflow.models.node.HttpNode;
import com.phonepe.sentinelai.workflow.models.node.NodeType;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.Objects;

/**
 * Executor for HTTP node type. Makes HTTP requests using data from node output references. Pure
 * node-reference model: URLs, headers, body all built from node references.
 */
@Slf4j
@RequiredArgsConstructor
public class HttpNodeExecutor implements NodeExecutor {

    private static final NodeType NODE_TYPE = NodeType.HTTP;
    private static final String STATUS_CODE_FIELD = "statusCode";
    private static final String BODY_FIELD = "body";
    private static final String SUCCESS_FIELD = "success";
    private static final String ERROR_FIELD = "error";

    private final HttpPluginExecutor httpPluginExecutor;
    private final ObjectMapper mapper;

    @Override
    public NodeExecutionData<JsonNode> execute(final NodeExecutionContext context) {
        if (!(context.getNode() instanceof HttpNode httpNode)) {
            throw WorkflowException.raise(WorkflowErrorType.INTERNAL_ERROR,
                                          "Expected HttpNode but got: " + context.getNode().getClass());
        }

        final var config = httpNode.getConfig();

        try {
            // Build HTTP request spec from config
            // URL/headers/body can contain node references that will be resolved
            final var response = httpPluginExecutor.execute(config, context);

            // Parse response body as JSON so downstream JMESPath expressions can
            // traverse nested fields directly (e.g. node.fetch-weather.json.temperature).
            // Falls back to a metadata wrapper when the body is not valid JSON.
            JsonNode outputData;
            try {
                outputData = mapper.readTree(response.body());
            }
            catch (final Exception ignored) {
                outputData = mapper.createObjectNode()
                        .put(STATUS_CODE_FIELD, response.statusCode())
                        .put(BODY_FIELD, response.body())
                        .put(SUCCESS_FIELD, response.successful());
            }

            return NodeExecutionData.<JsonNode>builder()
                    .data(outputData)
                    .build();

        }
        catch (final Exception e) {
            log.error("HTTP request execution failed", e);

            final var errorJson = mapper.createObjectNode()
                    .put(ERROR_FIELD, Objects.requireNonNullElse(e.getMessage(), "HTTP request failed"))
                    .put(SUCCESS_FIELD, false);

            return NodeExecutionData.<JsonNode>builder()
                    .data(errorJson)
                    .build();
        }
    }

    @Override
    public NodeType getNodeType() {
        return NODE_TYPE;
    }
}
