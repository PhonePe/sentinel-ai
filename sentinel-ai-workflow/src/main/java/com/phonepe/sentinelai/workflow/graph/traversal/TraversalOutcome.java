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

import com.phonepe.sentinelai.workflow.models.node.NodeRunRecord;

/**
 * Immutable result of a {@link TraversalStrategy#traverse} call.
 * <p>
 * A strategy is a <strong>pure walk</strong>: it executes nodes and picks the next frontier, then
 * reports <em>why</em> it stopped via this outcome. It does <strong>not</strong> mutate execution
 * lifecycle state or emit events — the engine interprets the outcome and owns all state transitions
 * and event dispatch. This removes the strategy → engine call-back flow.
 *
 * @param reason       why traversal stopped
 * @param nodeId       the node that paused or failed ({@code null} for COMPLETED / MAX_ITERATIONS_REACHED)
 * @param failedRecord the failing node's run record ({@code null} unless {@code reason == FAILED})
 */
public record TraversalOutcome(
        TerminalReason reason,
        String nodeId,
        NodeRunRecord failedRecord
) {

    public static TraversalOutcome completed() {
        return new TraversalOutcome(TerminalReason.COMPLETED, null, null);
    }

    public static TraversalOutcome maxIterationsReached() {
        return new TraversalOutcome(TerminalReason.MAX_ITERATIONS_REACHED, null, null);
    }

    public static TraversalOutcome paused(final String nodeId) {
        return new TraversalOutcome(TerminalReason.PAUSED, nodeId, null);
    }

    public static TraversalOutcome failed(final String nodeId, final NodeRunRecord failedRecord) {
        return new TraversalOutcome(TerminalReason.FAILED, nodeId, failedRecord);
    }
}
