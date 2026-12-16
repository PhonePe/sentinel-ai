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

package com.phonepe.sentinelai.workflow.models;

import com.fasterxml.jackson.databind.JsonNode;

import com.phonepe.sentinelai.workflow.models.options.NodeExecutionOptions;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.HashMap;
import java.util.Map;

/**
 * Execution context for a workflow that provides proper node isolation.
 * Pure node-reference model: each node produces a single output object.
 *
 * This replaces the shared JsonNode data field in WorkflowExecution,
 * providing isolated storage for each node's output.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WorkflowExecutionContext {

    /**
     * Node outputs indexed by nodeId.
     * Each node produces a single NodeExecutionData object.
     * Pure node-reference model: nodes execute once and produce one output.
     */
    @NotNull
    @Builder.Default
    private Map<String, NodeExecutionData<?>> nodeOutputs = new HashMap<>();

    /**
     * Workflow-level shared data (equivalent to $execution.customData in n8n).
     * This is for data that needs to be shared across the entire workflow,
     * separate from node-specific data.
     */
    @NotNull
    @Builder.Default
    private Map<String, JsonNode> workflowData = new HashMap<>();

    /**
     * Execution ID (for reference)
     */
    @NotBlank
    private String executionId;

    /**
     * Current execution status
     */
    @NotNull
    private ExecutionStatus status;

    /**
     * Runtime options indexed by node ID.
     */
    @NotNull
    @Builder.Default
    private Map<String, NodeExecutionOptions> nodeOptions = new HashMap<>();

    /**
     * Workflow template ID used when deriving node-scoped agent session IDs.
     */
    private String templateId;

    /**
     * Tracks how many times each edge has been followed during this execution.
     * Key: edge ID -> count of traversals so far.
     * Used by the engine to enforce maxIterations caps on back-edges.
     */
    @NotNull
    @Builder.Default
    private Map<String, Integer> edgeIterationCounts = new HashMap<>();
}
