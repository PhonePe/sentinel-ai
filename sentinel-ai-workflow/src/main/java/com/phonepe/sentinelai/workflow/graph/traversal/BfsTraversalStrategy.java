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

import com.phonepe.sentinelai.workflow.models.edge.WorkflowEdge;
import com.phonepe.sentinelai.workflow.models.node.NodeRunStatus;

import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Default bounded breadth-first traversal.
 * <p>
 * Processes the current frontier level by level. For each node it executes the node (unless skipped on
 * the first resume frontier), then follows every outgoing edge whose condition matched — enforcing
 * per-edge {@code maxIterations} caps for loop/back-edges. Reports a {@link TraversalOutcome}:
 * <ul>
 * <li>{@code FAILED} — a node failed</li>
 * <li>{@code PAUSED} — a node requested external input (whole-workflow pause)</li>
 * <li>{@code MAX_ITERATIONS_REACHED} — the frontier died only because loop edges hit their caps</li>
 * <li>{@code COMPLETED} — the frontier emptied naturally</li>
 * </ul>
 * This strategy performs no lifecycle mutation or event dispatch; the engine acts on the outcome.
 */
@Slf4j
public class BfsTraversalStrategy implements TraversalStrategy {

    @Override
    public TraversalOutcome traverse(final TraversalContext context, final boolean skipInitialExecution) {

        final var execution = context.execution();
        var firstIteration = true;
        var anyBackEdgeCapped = false;

        while (!execution.getCurrentNodeIds().isEmpty()) {

            final var currentNodeIds = new ArrayList<>(execution.getCurrentNodeIds());
            final var nextNodeIds = new ArrayList<String>();
            final var skipExecution = firstIteration && skipInitialExecution;

            for (final var nodeId : currentNodeIds) {
                final var node = context.node(nodeId);

                if (!skipExecution) {
                    final var runRecord = context.executeNode(node);

                    if (NodeRunStatus.FAILED.equals(runRecord.status())) {
                        return TraversalOutcome.failed(nodeId, runRecord);
                    }
                    if (NodeRunStatus.PAUSED.equals(runRecord.status())) {
                        // Whole-workflow pause: preserve the paused node so resume() picks up here.
                        execution.setCurrentNodeIds(List.of(nodeId));
                        return TraversalOutcome.paused(nodeId);
                    }
                }

                for (final var edge : context.matchedOutgoingEdges(nodeId)) {
                    if (isLoopCapped(context, edge)) {
                        anyBackEdgeCapped = true;
                        continue;
                    }
                    if (Objects.nonNull(edge.getMaxIterations())) {
                        context.incrementEdgeTraversal(edge);
                    }
                    if (!nextNodeIds.contains(edge.getToNodeId())) {
                        nextNodeIds.add(edge.getToNodeId());
                    }
                }
            }

            firstIteration = false;
            execution.setCurrentNodeIds(nextNodeIds);
        }

        return anyBackEdgeCapped
                ? TraversalOutcome.maxIterationsReached()
                : TraversalOutcome.completed();
    }

    private boolean isLoopCapped(final TraversalContext context, final WorkflowEdge edge) {
        if (Objects.isNull(edge.getMaxIterations())) {
            return false;
        }
        final var count = context.edgeTraversalCount(edge);
        if (count >= edge.getMaxIterations()) {
            log.warn("Loop cap reached on edge {} ({}/{}), skipping",
                     edge.getId(),
                     count,
                     edge.getMaxIterations());
            return true;
        }
        return false;
    }
}
