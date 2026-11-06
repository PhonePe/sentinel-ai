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

package com.phonepe.sentinelai.workflow.agent.sentinelagent;

import com.phonepe.sentinelai.workflow.engine.agent.AgentFactory;
import com.phonepe.sentinelai.workflow.engine.agent.NullAgentFactory;
import com.phonepe.sentinelai.workflow.engine.agent.WorkflowAgent;
import com.phonepe.sentinelai.workflow.models.plugin.AgentPluginConfig;

import java.util.concurrent.atomic.AtomicReference;

/**
 * Breaks the construction-time circular dependency between
 * {@link SentinelAgentFactory} and the tool layer:
 * <pre>
 * SentinelAgentFactory &rarr; ToolBoxBuilder &rarr; AgentToolExecutor
 * &rarr; AgentPluginExecutor &rarr; AgentFactory (SentinelAgentFactory)
 * </pre>
 * The holder is built first (initially a no-op), the tool layer wires against it,
 * {@code SentinelAgentFactory} is constructed, then {@link #setDelegate} closes the cycle.
 */
public class AgentFactoryHolder implements AgentFactory {

    private final AtomicReference<AgentFactory> delegate = new AtomicReference<>(new NullAgentFactory());

    @Override
    public void clearCaches() {
        delegate.get().clearCaches();
    }

    @Override
    public <I, O> WorkflowAgent<I, O> createAgent(final AgentPluginConfig config) {
        return delegate.get().createAgent(config);
    }

    /**
     * Wires in the real factory. Must be called before any agent tool execution.
     */
    public void setDelegate(final AgentFactory factory) {
        delegate.set(factory);
    }
}
