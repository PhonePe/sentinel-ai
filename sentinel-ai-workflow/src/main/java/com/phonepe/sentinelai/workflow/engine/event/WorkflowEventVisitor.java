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

/**
 * Double-dispatch visitor over the {@link WorkflowEvent} hierarchy. Consumers that need
 * type-specific handling implement this instead of {@code instanceof} chains.
 */
public interface WorkflowEventVisitor<T> {

    T visit(NodeFailedEvent event);

    T visit(NodeStartedEvent event);

    T visit(NodeSucceededEvent event);

    T visit(WorkflowCompletedEvent event);

    T visit(WorkflowFailedEvent event);

    T visit(WorkflowMaxIterationsReachedEvent event);

    T visit(WorkflowPausedEvent event);

    T visit(WorkflowResumedEvent event);

    T visit(WorkflowStartedEvent event);
}
