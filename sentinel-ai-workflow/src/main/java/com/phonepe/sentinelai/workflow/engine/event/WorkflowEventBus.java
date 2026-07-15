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

import io.appform.signals.signals.ConsumingSyncSignal;

import lombok.extern.slf4j.Slf4j;

import java.util.function.Consumer;

/**
 * Synchronous event bus for workflow execution events, built on {@link ConsumingSyncSignal} — the same
 * signalling primitive used by {@code sentinel-ai-core}'s {@code EventBus}.
 * <p>
 * Dispatch is <strong>synchronous and ordered</strong>: {@link #notify(WorkflowEvent)} returns only
 * after every connected consumer has handled the event. This matters for the workflow engine, whose
 * execution is single-threaded and whose consumers (e.g. persistence) must observe lifecycle
 * transitions in order. Consumer failures are isolated so one bad listener cannot break execution or
 * starve the others.
 */
@Slf4j
public class WorkflowEventBus {

    private final ConsumingSyncSignal<WorkflowEvent> signal = ConsumingSyncSignal.<WorkflowEvent>builder()
            .build();

    /**
     * Register a consumer. Consumers are invoked synchronously, in connection order, on
     * {@link #notify(WorkflowEvent)}.
     */
    public WorkflowEventBus connect(final Consumer<WorkflowEvent> consumer) {
        signal.connect(event -> {
            try {
                consumer.accept(event);
            }
            catch (final Exception e) {
                log.warn("Workflow event consumer {} failed handling {}: {}",
                         consumer.getClass().getSimpleName(),
                         event.getType(),
                         e.getMessage(),
                         e);
            }
        });
        return this;
    }

    /**
     * Publish an event to all connected consumers synchronously.
     */
    public void notify(final WorkflowEvent event) {
        signal.dispatch(event);
    }

    /**
     * @return the underlying signal, for advanced wiring.
     */
    public ConsumingSyncSignal<WorkflowEvent> onEvent() {
        return signal;
    }
}
