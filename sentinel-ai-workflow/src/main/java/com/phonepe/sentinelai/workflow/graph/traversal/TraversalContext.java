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

package com.phonepe.sentinelai.workflow.graph.traversal;

import com.phonepe.sentinelai.workflow.models.WorkflowExecution;
import com.phonepe.sentinelai.workflow.models.edge.WorkflowEdge;
import com.phonepe.sentinelai.workflow.models.graph.WorkflowGraph;
import com.phonepe.sentinelai.workflow.models.node.NodeRunRecord;
import com.phonepe.sentinelai.workflow.models.node.WorkflowNode;

import java.util.List;

/**
 * Read/execute primitives a {@link TraversalStrategy} uses to walk a workflow graph.
 * <p>
 * A strategy decides <strong>how</strong> to traverse (BFS, DFS, priority-driven, single-active-node,
 * …). The primitives that decide <strong>what happens at a node/edge</strong> — running a node,
 * evaluating conditions, tracking loop counts — live here and are supplied by the engine.
 * <p>
 * A strategy does <strong>not</strong> drive lifecycle transitions or emit events. It reports why it
 * stopped via a {@link TraversalOutcome}; the engine interprets that and owns all state changes and
 * event dispatch. This keeps the flow one-directional (engine → strategy → outcome → engine) with no
 * strategy call-backs into engine internals.
 * <p>
 * A fresh instance is created per execution/resume, so a strategy may keep local traversal state.
 */
public interface TraversalContext {

    /**
     * Look up how many times an edge has already been traversed in this execution.
     */
    int edgeTraversalCount(WorkflowEdge edge);

    /**
     * Execute a single node, appending the resulting {@link NodeRunRecord} to the execution path and
     * emitting node-level events. Does not mutate execution status.
     *
     * @return the run record (may be SUCCESS / FAILED / PAUSED)
     */
    NodeRunRecord executeNode(WorkflowNode node);

    /**
     * @return the live execution record; strategies read {@code currentNodeIds} and set the next
     *         frontier via {@code setCurrentNodeIds}
     */
    WorkflowExecution execution();

    /**
     * Increment and persist an edge's traversal count.
     */
    void incrementEdgeTraversal(WorkflowEdge edge);

    /**
     * Outgoing edges of a node, already filtered by condition and sorted by priority.
     */
    List<WorkflowEdge> matchedOutgoingEdges(String nodeId);

    /**
     * Resolve a node by id.
     *
     * @throws com.phonepe.sentinelai.workflow.errors.WorkflowException if the id is unknown
     */
    WorkflowNode node(String nodeId);

    /**
     * @return the graph being traversed
     */
    WorkflowGraph template();
}
