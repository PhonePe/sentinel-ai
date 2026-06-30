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

import com.fasterxml.jackson.databind.JsonNode;

import com.phonepe.sentinelai.workflow.models.plugin.AgentPluginConfig;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Pure in-memory registry that maps agent UUIDs to their live {@link WorkflowAgent} instances.
 *
 * <p>Agents are registered programmatically via {@link #register(AgentPluginConfig)}. The registry
 * creates a live {@link WorkflowAgent} from the config using the bound {@link AgentFactory} and keeps the
 * instance in-process. There is no database involvement; agent state is not persisted across restarts.</p>
 *
 * <p>Thread-safe: all state is held in a {@link ConcurrentHashMap}.</p>
 */
@Slf4j
@RequiredArgsConstructor
public class AgentRegistry {

    private static final String REGISTER_LOG = "Registered agent id={}";
    private static final String MISS_LOG = "No agent registered for id={}";
    private static final String UNREGISTER_LOG = "Unregistered agent id={}";
    private static final String CLEAR_LOG = "Cleared all {} registered agents";

    private final AgentFactory agentFactory;

    private final Map<String, WorkflowAgent<JsonNode, JsonNode>> agentMap = new ConcurrentHashMap<>();

    /**
     * Evict all registered agents.
     */
    public void clear() {

        final var size = agentMap.size();
        agentMap.clear();
        log.info(CLEAR_LOG, size);
    }

    /**
     * Return the live agent for the given UUID.
     *
     * @param id agent UUID
     * @return {@link Optional} containing the agent, or empty when not registered
     */
    public Optional<WorkflowAgent<JsonNode, JsonNode>> getAgent(final String id) {

        final var agent = agentMap.get(id);
        if (agent == null) {
            log.warn(MISS_LOG, id);
            return Optional.empty();
        }
        return Optional.of(agent);
    }

    /**
     * Register an agent. Creates a live {@link WorkflowAgent} from the config via {@link AgentFactory} and
     * stores it under {@link AgentPluginConfig#id()}. Calling this with an ID that already exists replaces
     * the previous entry.
     *
     * @param config agent configuration; {@code config.id()} must not be {@code null}
     */
    public void register(final AgentPluginConfig config) {

        final WorkflowAgent<JsonNode, JsonNode> agent = agentFactory.createAgent(config);
        agentMap.put(config.id(), agent);
        log.info(REGISTER_LOG, config.id());
    }

    /**
     * Evict a single agent from the registry.
     *
     * @param id agent UUID to remove
     */
    public void unregister(final String id) {

        agentMap.remove(id);
        log.info(UNREGISTER_LOG, id);
    }
}
