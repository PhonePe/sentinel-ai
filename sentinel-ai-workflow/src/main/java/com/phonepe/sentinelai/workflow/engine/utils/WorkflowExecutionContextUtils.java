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

package com.phonepe.sentinelai.workflow.engine.utils;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import com.phonepe.sentinelai.workflow.engine.node.models.NodeExecutionContext;
import com.phonepe.sentinelai.workflow.models.NodeExecutionData;
import com.phonepe.sentinelai.workflow.models.WorkflowExecutionContext;

import lombok.experimental.UtilityClass;

import java.util.Collections;
import java.util.Map;
import java.util.Objects;

@UtilityClass
public class WorkflowExecutionContextUtils {

    private static final String NODE_FIELD = "node";
    private static final String JSON_FIELD = "json";
    private static final String EXECUTION_FIELD = "execution";
    private static final String CUSTOM_DATA_FIELD = "customData";

    public JsonNode buildEvaluationContext(final NodeExecutionContext context, final ObjectMapper mapper) {
        final var executionContext = Objects.isNull(context) ? null : context.getExecutionContext();
        return buildEvaluationContext(executionContext, mapper);
    }

    /**
     * Builds the evaluation context used by Handlebars/JMESPath expressions.
     * <p>
     * Produces the following structure:
     * <pre>{@code
     * {
     *   "node": {
     * "__input__": { "json": <input data> },
     * "nodeId": { "json": <node output data> }
     * },
     * "execution": {
     * "customData": { ... }
     * }
     * }
     * }</pre>
     * Expressions reference node outputs as {@code node.<nodeId>.json.<field>}.
     */
    public JsonNode buildEvaluationContext(
                                           final WorkflowExecutionContext executionContext,
                                           final ObjectMapper mapper) {
        final var root = mapper.createObjectNode();
        final Map<String, NodeExecutionData<?>> nodeOutputs = Objects.requireNonNullElseGet(
                                                                                            Objects.isNull(executionContext)
                                                                                                    ? null
                                                                                                    : executionContext
                                                                                                            .getNodeOutputs(),
                                                                                            Collections::emptyMap);
        final Map<String, JsonNode> workflowData = Objects.requireNonNullElseGet(
                                                                                 Objects.isNull(executionContext) ? null
                                                                                         : executionContext
                                                                                                 .getWorkflowData(),
                                                                                 Collections::emptyMap);

        final var nodesNode = mapper.createObjectNode();
        nodeOutputs.forEach((nodeId, executionData) -> {
            final var wrapper = mapper.createObjectNode();
            wrapper.set(JSON_FIELD, mapper.valueToTree(executionData.data()));
            nodesNode.set(nodeId, wrapper);
        });
        root.set(NODE_FIELD, nodesNode);

        final var execution = mapper.createObjectNode();
        execution.set(CUSTOM_DATA_FIELD, mapper.valueToTree(workflowData));
        root.set(EXECUTION_FIELD, execution);
        return root;
    }
}
