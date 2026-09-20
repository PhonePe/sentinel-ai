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

package com.phonepe.sentinelai.workflow.agent.sentinel.tools.factory;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import com.phonepe.sentinelai.core.tools.ExecutableTool;
import com.phonepe.sentinelai.workflow.errors.WorkflowErrorType;
import com.phonepe.sentinelai.workflow.errors.WorkflowException;
import com.phonepe.sentinelai.workflow.models.tools.AgentCapabilityConfig;
import com.phonepe.sentinelai.workflow.models.tools.BaseToolDefinition;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

/**
 * Base class for tool factories. Implements {@link ToolFactory} and owns the tool cache.
 * Subclasses only need to implement:
 * <ul>
 * <li>{@link #getCapabilityType()} — which capability type they handle</li>
 * <li>{@link #getTools(AgentCapabilityConfig)} — how to extract typed definitions from config</li>
 * <li>{@link #toolBoxName(AgentCapabilityConfig)} — name for the resulting toolbox</li>
 * <li>{@link #buildTool(BaseToolDefinition)} — how to construct one {@link ExecutableTool}</li>
 * </ul>
 *
 * @param <T> tool-definition type
 */
abstract class BaseToolFactory<T extends BaseToolDefinition> implements ToolFactory {

    private final Map<String, ExecutableTool> toolCache = new ConcurrentHashMap<>();

    @Override
    public void clearCache() {
        toolCache.clear();
    }

    /**
     * Entry-point called by {@link ToolBoxBuilder}.
     * Extracts typed definitions from the config and builds/caches each tool.
     */
    @Override
    public List<ExecutableTool> createTools(final AgentCapabilityConfig config) {
        return getTools(config).stream()
                .map(toolDef -> getOrCreate(toolDef.getId(), () -> buildTool(toolDef)))
                .toList();
    }

    /** Build a single {@link ExecutableTool} from the given definition. */
    protected abstract ExecutableTool buildTool(BaseToolDefinition toolDef);

    /** Extract the typed tool definitions from the capability config. */
    protected abstract List<T> getTools(AgentCapabilityConfig config);

    protected JsonNode parseInput(final ObjectMapper mapper, final String arguments) {
        try {
            return mapper.readTree(arguments);
        }
        catch (JsonProcessingException e) {
            throw WorkflowException.propagate(WorkflowErrorType.INVALID_INPUT,
                                              e,
                                              "Invalid JSON tool arguments");
        }
    }

    private ExecutableTool getOrCreate(final String toolId, final Supplier<ExecutableTool> creator) {
        return toolCache.computeIfAbsent(toolId, ignored -> creator.get());
    }
}
