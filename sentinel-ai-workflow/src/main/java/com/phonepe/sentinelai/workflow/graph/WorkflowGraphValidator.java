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

package com.phonepe.sentinelai.workflow.graph;

import io.appform.hope.core.exceptions.errorstrategy.InjectValueErrorHandlingStrategy;
import io.appform.hope.lang.HopeLangEngine;

import org.apache.commons.lang3.StringUtils;

import com.phonepe.sentinelai.workflow.errors.WorkflowErrorType;
import com.phonepe.sentinelai.workflow.errors.WorkflowException;
import com.phonepe.sentinelai.workflow.models.edge.ConditionExpression;
import com.phonepe.sentinelai.workflow.models.edge.WorkflowEdge;
import com.phonepe.sentinelai.workflow.models.expression.ExpressionLanguage;
import com.phonepe.sentinelai.workflow.models.graph.WorkflowGraph;
import com.phonepe.sentinelai.workflow.models.node.WorkflowNode;

import lombok.extern.slf4j.Slf4j;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Validates workflow graph structure before execution.
 */
@Slf4j
public class WorkflowGraphValidator {
    private static final HopeLangEngine HOPE_LANG_ENGINE = HopeLangEngine.builder()
            .errorHandlingStrategy(new InjectValueErrorHandlingStrategy())
            .build();
    private static final Pattern NODE_ID_PATTERN = Pattern.compile("^[a-z0-9_-]+$");
    private static final String WORKFLOW_TEMPLATE_NULL_MESSAGE = "Workflow template cannot be null";
    private static final String WORKFLOW_NODE_REQUIRED_MESSAGE = "Workflow must have at least one node";
    private static final String DUPLICATE_NODE_IDS_MESSAGE = "Duplicate node IDs found";
    private static final String NODE_ID_NULL_OR_BLANK_MESSAGE = "Node ID cannot be null or blank";
    private static final String INVALID_NODE_ID_PREFIX = "Node ID must be lowercase alphanumeric with hyphens or underscores: ";
    private static final String NODE_TYPE_NULL_OR_BLANK_PREFIX = "Node type cannot be null or blank: ";
    private static final String EDGE_SOURCE_MISSING_PREFIX = "Edge references non-existent source node: ";
    private static final String EDGE_TARGET_MISSING_PREFIX = "Edge references non-existent target node: ";
    private static final String SKIP_CONDITION_VALIDATION_LOG = "Skipping condition validation for language: {}";
    private static final String INVALID_HOPE_EXPRESSION_LOG = "Invalid hope expression: {}";
    private static final String INVALID_CONDITION_EXPRESSION_PREFIX = "Invalid condition expression: ";
    private static final String ENTRY_NODE_ID_NULL_OR_BLANK_MESSAGE = "Entry node ID cannot be null or blank";
    private static final String ENTRY_NODE_NOT_FOUND_PREFIX = "Entry node not found: ";

    /**
     * Validate workflow graph structure.
     *
     * @param template The workflow template to validate
     * @throws WorkflowException if validation fails
     */
    public void validate(final WorkflowGraph template) {
        validateNotNull(template);
        validateNodes(template);
        validateEdges(template);
        validateEntryNode(template);
        validateBackEdges(template);
    }

    private void dfsBackEdges(final String nodeId,
                              final Map<String, List<WorkflowEdge>> adjacency,
                              final Set<String> visited,
                              final Set<String> ancestors) {
        visited.add(nodeId);
        ancestors.add(nodeId);

        for (final var edge : adjacency.getOrDefault(nodeId, List.of())) {
            final var target = edge.getToNodeId();
            if (ancestors.contains(target)) {
                // Back-edge: must declare a positive maxIterations cap...
                if (Objects.isNull(edge.getMaxIterations()) || edge.getMaxIterations() <= 0) {
                    throw WorkflowException.raise(WorkflowErrorType.VALIDATION_FAILURE,
                                                  "Back-edge from " + edge.getFromNodeId() + " to " + target
                                                          + " must declare maxIterations > 0");
                }
                // ...and a stable id, used as the loop iteration-count key.
                if (StringUtils.isBlank(edge.getId())) {
                    throw WorkflowException.raise(WorkflowErrorType.VALIDATION_FAILURE,
                                                  "Back-edge from " + edge.getFromNodeId() + " to " + target
                                                          + " must declare a non-blank id for loop tracking");
                }
            }
            else if (!visited.contains(target)) {
                dfsBackEdges(target, adjacency, visited, ancestors);
            }
        }

        ancestors.remove(nodeId);
    }

    /**
     * Detect back-edges via DFS from the entry node and enforce that each declares
     * {@code maxIterations > 0}. A back-edge is any edge whose target is an ancestor of its source in
     * the DFS tree (i.e., it closes a cycle). Strict mode: back-edges without a positive
     * {@code maxIterations} are rejected — no implicit infinite loops.
     */
    private void validateBackEdges(final WorkflowGraph template) {
        if (Objects.isNull(template.edges()) || template.edges().isEmpty()) {
            return;
        }

        final Map<String, List<WorkflowEdge>> adjacency = template.edges().stream()
                .collect(Collectors.groupingBy(WorkflowEdge::getFromNodeId));

        final Set<String> visited = new HashSet<>();
        final Set<String> ancestors = new HashSet<>();

        dfsBackEdges(template.entryNodeId(), adjacency, visited, ancestors);
    }

    /**
     * Validate condition expression structure. The actual evaluation will be handled by the condition
     * evaluator at runtime.
     */
    private void validateCondition(final ConditionExpression condition) {
        if (Objects.isNull(condition) || StringUtils.isBlank(condition.expression())) {
            return;
        }
        try {
            if (Objects.isNull(condition.expressionLanguage())
                    || ExpressionLanguage.HOPE_LANG.equals(condition.expressionLanguage())) {
                HOPE_LANG_ENGINE.parse(condition.expression());
                return;
            }
            log.warn(SKIP_CONDITION_VALIDATION_LOG, condition.expressionLanguage());
        }
        catch (final Exception e) {
            log.warn(INVALID_HOPE_EXPRESSION_LOG, condition.expression(), e);
            throw WorkflowException.raise(WorkflowErrorType.VALIDATION_FAILURE,
                                          INVALID_CONDITION_EXPRESSION_PREFIX + condition.expression());
        }
    }

    private void validateEdges(final WorkflowGraph template) {
        if (Objects.isNull(template.edges())) {
            return; // Empty edges is valid (single node workflow)
        }

        final var nodeIds = template.nodes().stream()
                .map(WorkflowNode::getId)
                .collect(Collectors.toSet());

        template.edges().forEach(edge -> {
            if (!nodeIds.contains(edge.getFromNodeId())) {
                throw WorkflowException.raise(WorkflowErrorType.VALIDATION_FAILURE,
                                              EDGE_SOURCE_MISSING_PREFIX + edge.getFromNodeId());
            }
            if (!nodeIds.contains(edge.getToNodeId())) {
                throw WorkflowException.raise(WorkflowErrorType.VALIDATION_FAILURE,
                                              EDGE_TARGET_MISSING_PREFIX + edge.getToNodeId());
            }

            // Validate edge condition expression if present
            final var condition = edge.getCondition();
            if (!Objects.isNull(condition) && !StringUtils.isBlank(condition.expression())) {
                validateCondition(condition);
            }
        });
    }

    private void validateEntryNode(final WorkflowGraph template) {
        if (StringUtils.isBlank(template.entryNodeId())) {
            throw WorkflowException.raise(WorkflowErrorType.VALIDATION_FAILURE, ENTRY_NODE_ID_NULL_OR_BLANK_MESSAGE);
        }

        final var entryNodeExists = template.nodes().stream()
                .anyMatch(node -> node.getId().equals(template.entryNodeId()));

        if (!entryNodeExists) {
            throw WorkflowException.raise(WorkflowErrorType.VALIDATION_FAILURE,
                                          ENTRY_NODE_NOT_FOUND_PREFIX + template.entryNodeId());
        }
    }

    private void validateNodes(final WorkflowGraph template) {
        if (Objects.isNull(template.nodes()) || template.nodes().isEmpty()) {
            throw WorkflowException.raise(WorkflowErrorType.VALIDATION_FAILURE, WORKFLOW_NODE_REQUIRED_MESSAGE);
        }

        // Check for duplicate node IDs
        final var nodeIds = template.nodes().stream()
                .map(WorkflowNode::getId)
                .toList();

        final var uniqueIds = new HashSet<>(nodeIds);
        if (uniqueIds.size() != nodeIds.size()) {
            throw WorkflowException.raise(WorkflowErrorType.VALIDATION_FAILURE, DUPLICATE_NODE_IDS_MESSAGE);
        }

        // Validate each node has required fields and valid slug ID
        template.nodes().forEach(node -> {
            if (StringUtils.isBlank(node.getId())) {
                throw WorkflowException.raise(WorkflowErrorType.VALIDATION_FAILURE, NODE_ID_NULL_OR_BLANK_MESSAGE);
            }
            if (!NODE_ID_PATTERN.matcher(node.getId()).matches()) {
                throw WorkflowException.raise(WorkflowErrorType.INVALID_INPUT, INVALID_NODE_ID_PREFIX + node.getId());
            }
            if (Objects.isNull(node.getType())) {
                throw WorkflowException.raise(WorkflowErrorType.VALIDATION_FAILURE,
                                              NODE_TYPE_NULL_OR_BLANK_PREFIX + node.getId());
            }
        });
    }

    private void validateNotNull(final WorkflowGraph template) {
        if (Objects.isNull(template)) {
            throw WorkflowException.raise(WorkflowErrorType.VALIDATION_FAILURE, WORKFLOW_TEMPLATE_NULL_MESSAGE);
        }
    }
}
