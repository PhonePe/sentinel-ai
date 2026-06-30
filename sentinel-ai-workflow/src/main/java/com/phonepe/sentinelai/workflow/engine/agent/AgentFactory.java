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

import com.phonepe.sentinelai.workflow.models.plugin.AgentPluginConfig;

/**
 * Generic factory interface for creating workflow agents. This abstraction allows different
 * implementations (Sentinel AI, LangChain, etc.) without changing the business logic that uses agents.
 *
 * <p>{@link AgentPluginConfig} is the single model for both registered (UUID-identified) and inline
 * agents. For registered agents {@link AgentPluginConfig#id()} is set; for inline agents it may be
 * {@code null} and implementations should assign a random UUID.</p>
 */
public interface AgentFactory {

    /**
     * Clear all internal caches.
     */
    void clearCaches();

    /**
     * Create an agent from its configuration.
     *
     * @param config agent configuration; {@code config.id()} may be {@code null} for inline agents
     * @param <I>    input type
     * @param <O>    output type
     * @return configured agent instance
     */
    <I, O> WorkflowAgent<I, O> createAgent(AgentPluginConfig config);
}
