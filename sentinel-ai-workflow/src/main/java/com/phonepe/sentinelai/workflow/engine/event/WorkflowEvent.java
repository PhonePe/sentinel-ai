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

package com.phonepe.sentinelai.workflow.engine.event;

import com.phonepe.sentinelai.workflow.models.WorkflowExecution;
import com.phonepe.sentinelai.workflow.models.graph.WorkflowGraph;

import lombok.AccessLevel;
import lombok.Data;
import lombok.RequiredArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Base type for every event emitted during workflow execution.
 * <p>
 * Mirrors the {@code AgentEvent} model in sentinel-ai-core: events carry a stable id + timestamp,
 * expose a {@link #accept(WorkflowEventVisitor)} for double-dispatch, and are published through the
 * {@link WorkflowEventBus}. Consumers (persistence, metrics, tracing, streaming) connect to the bus
 * instead of implementing a callback interface.
 */
@Data
@RequiredArgsConstructor(access = AccessLevel.PROTECTED)
public abstract class WorkflowEvent {

    private final WorkflowEventType type;
    private final String eventId = UUID.randomUUID().toString();
    private final LocalDateTime timestamp = LocalDateTime.now();
    private final WorkflowGraph graph;
    private final WorkflowExecution execution;

    public abstract <T> T accept(WorkflowEventVisitor<T> visitor);
}
