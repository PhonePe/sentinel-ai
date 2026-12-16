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

/**
 * Pluggable graph-traversal algorithm for the workflow engine.
 * <p>
 * Implementations decide the order in which nodes are visited and when the execution reaches a
 * terminal state. The engine supplies a {@link TraversalContext} exposing the execution primitives
 * (node execution, edge matching, lifecycle transitions) so a strategy stays focused purely on
 * traversal.
 * <p>
 * The default {@link BfsTraversalStrategy} implements a bounded breadth-first walk with per-edge loop
 * caps and pause/resume support. Consumers may supply an alternative (e.g. DFS, priority-first,
 * single-active-node) via {@code WorkflowEngine.builder().traversalStrategy(...)} without touching the
 * engine.
 */
public interface TraversalStrategy {

    /**
     * Walk the graph described by {@code context}, executing nodes and following edges until a terminal
     * state is reached. Implementations perform a <strong>pure walk</strong>: they must not mutate
     * execution lifecycle state or emit events. Instead they report why traversal stopped via the
     * returned {@link TraversalOutcome}; the engine interprets it and drives all state transitions and
     * event dispatch.
     *
     * @param context              execution-scoped read/execute primitives
     * @param skipInitialExecution when {@code true}, the initial frontier's nodes are not executed —
     *                             only their outgoing edges are evaluated (used on resume, where the
     *                             paused node must not re-run)
     * @return why traversal stopped
     */
    TraversalOutcome traverse(TraversalContext context, boolean skipInitialExecution);
}
