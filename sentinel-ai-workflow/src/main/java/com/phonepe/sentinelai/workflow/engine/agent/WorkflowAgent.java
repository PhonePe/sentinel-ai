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

package com.phonepe.sentinelai.workflow.engine.agent;

import com.phonepe.sentinelai.workflow.engine.agent.model.WorkflowAgentInput;
import com.phonepe.sentinelai.workflow.engine.agent.model.WorkflowAgentOutput;

import java.util.concurrent.CompletableFuture;

/**
 * Generic agent interface for workflows. This abstraction allows switching between different agent
 * libraries (e.g., Sentinel AI, LangChain, custom implementations) without changing business logic.
 *
 * <p>Each agent is identified by its immutable string ID — the primary key used by {@link AgentRegistry}
 * so that agents can be looked up, cached, and invalidated by ID.</p>
 *
 * @param <I> Input type
 * @param <O> Output type
 */
public interface WorkflowAgent<I, O> {

    /**
     * Execute the agent asynchronously with the given input.
     *
     * @param input Agent input containing request data and configuration
     * @return CompletableFuture with agent output containing result or error
     */
    CompletableFuture<WorkflowAgentOutput<O>> executeAsync(WorkflowAgentInput<I> input);

    /**
     * Get the agent description.
     *
     * @return Agent description
     */
    String getDescription();

    /**
     * Immutable unique identifier for this agent instance.
     *
     * @return agent id
     */
    String getId();
}
