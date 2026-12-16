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

import com.phonepe.sentinelai.workflow.errors.WorkflowErrorType;
import com.phonepe.sentinelai.workflow.errors.WorkflowException;
import com.phonepe.sentinelai.workflow.graph.traversal.TraversalContext;
import com.phonepe.sentinelai.workflow.graph.traversal.TraversalStrategy;
import com.phonepe.sentinelai.workflow.models.WorkflowExecution;
import com.phonepe.sentinelai.workflow.models.edge.WorkflowEdge;
import com.phonepe.sentinelai.workflow.models.graph.WorkflowGraph;
import com.phonepe.sentinelai.workflow.models.node.NodeRunRecord;
import com.phonepe.sentinelai.workflow.models.node.WorkflowNode;

import lombok.RequiredArgsConstructor;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Engine-backed {@link TraversalContext}. Bridges a {@link TraversalStrategy} to the owning
 * {@link WorkflowGraphEngine}'s node execution and edge evaluation. One instance is created per
 * execution/resume.
 * <p>
 * It exposes only read/execute primitives — no lifecycle or event methods. The strategy reports a
 * terminal outcome; the engine (not this context) performs state transitions and event dispatch.
 * Package-private: collaborates with {@link WorkflowGraphEngine} via a small set of package-private
 * engine primitives ({@code runNode}, {@code edgeMatches}).
 */
@RequiredArgsConstructor
final class EngineTraversalContext implements TraversalContext {

    private static final String NODE_NOT_FOUND_PREFIX = "Node not found: ";

    private final WorkflowGraphEngine engine;
    private final WorkflowExecution execution;
    private final WorkflowGraph template;
    private final Map<String, WorkflowNode> nodeMap;
    private final Map<String, List<WorkflowEdge>> edgesBySource;

    @Override
    public int edgeTraversalCount(final WorkflowEdge edge) {
        return execution.getContext().getEdgeIterationCounts().getOrDefault(edge.getId(), 0);
    }

    @Override
    public NodeRunRecord executeNode(final WorkflowNode node) {
        final var runRecord = engine.runNode(node, template, execution);
        execution.getPath().add(runRecord);
        return runRecord;
    }

    @Override
    public WorkflowExecution execution() {
        return execution;
    }

    @Override
    public void incrementEdgeTraversal(final WorkflowEdge edge) {
        execution.getContext().getEdgeIterationCounts()
                .merge(edge.getId(), 1, Integer::sum);
    }

    @Override
    public List<WorkflowEdge> matchedOutgoingEdges(final String nodeId) {
        return edgesBySource.getOrDefault(nodeId, List.of()).stream()
                .filter(edge -> engine.edgeMatches(edge, execution.getContext()))
                .sorted(Comparator.comparing(WorkflowEdge::getPriority))
                .toList();
    }

    @Override
    public WorkflowNode node(final String nodeId) {
        return Optional.ofNullable(nodeMap.get(nodeId))
                .orElseThrow(() -> WorkflowException.raise(WorkflowErrorType.INVALID_INPUT,
                                                           NODE_NOT_FOUND_PREFIX + nodeId));
    }

    @Override
    public WorkflowGraph template() {
        return template;
    }
}
