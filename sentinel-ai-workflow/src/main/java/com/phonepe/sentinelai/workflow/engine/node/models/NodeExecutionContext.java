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

package com.phonepe.sentinelai.workflow.engine.node.models;

import com.fasterxml.jackson.databind.JsonNode;

import com.phonepe.sentinelai.workflow.models.NodeExecutionData;
import com.phonepe.sentinelai.workflow.models.WorkflowExecutionContext;
import com.phonepe.sentinelai.workflow.models.node.WorkflowNode;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Objects;

/**
 * Context passed to node executors containing all necessary information for execution. Pure
 * node-reference model: ALL data access via explicit node output references.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NodeExecutionContext {
    /**
     * The node to execute.
     */
    @Valid
    @NotNull
    private WorkflowNode node;

    /**
     * Reference to the full workflow execution context. Allows nodes to access ANY node's outputs via node
     * references. All data access is explicit via $node("NodeId") expressions.
     */
    @Valid
    @NotNull
    private WorkflowExecutionContext executionContext;

    /**
     * Get output from a specific node by ID. This is the PRIMARY way to access data in the pure
     * node-reference model. Similar to n8n's $node("NodeName") access pattern.
     *
     * @param nodeId The node ID to get output from
     * @return The output object from that node, or null if not found
     */
    public NodeExecutionData getNodeOutput(final String nodeId) {
        if (Objects.isNull(executionContext) || Objects.isNull(executionContext.getNodeOutputs())) {
            return null;
        }
        return executionContext.getNodeOutputs().get(nodeId);
    }

    /**
     * Get workflow-level shared data by key. Similar to n8n's $execution.customData.get()
     *
     * @param key The data key
     * @return JsonNode value, or null if not found
     */
    public JsonNode getWorkflowData(final String key) {
        if (Objects.isNull(executionContext) || Objects.isNull(executionContext.getWorkflowData())) {
            return null;
        }
        return executionContext.getWorkflowData().get(key);
    }

    /**
     * Set workflow-level shared data. Similar to n8n's $execution.customData.set()
     *
     * @param key   The data key
     * @param value The JsonNode value to store
     */
    public void setWorkflowData(final String key, final JsonNode value) {
        if (!Objects.isNull(executionContext) && !Objects.isNull(executionContext.getWorkflowData())) {
            executionContext.getWorkflowData().put(key, value);
        }
    }
}
