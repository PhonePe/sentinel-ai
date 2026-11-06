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

package com.phonepe.sentinelai.workflow.agent.sentinel;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import com.phonepe.sentinelai.configuredagents.AgentConfiguration;
import com.phonepe.sentinelai.configuredagents.ConfiguredAgent;
import com.phonepe.sentinelai.configuredagents.ModelConfiguration;
import com.phonepe.sentinelai.core.agent.AgentSetup;
import com.phonepe.sentinelai.core.tools.ComposingToolBox;
import com.phonepe.sentinelai.core.tools.ToolBox;
import com.phonepe.sentinelai.workflow.agent.sentinel.model.ModelFactoryRegistry;
import com.phonepe.sentinelai.workflow.agent.sentinel.tools.factory.ToolBoxBuilder;
import com.phonepe.sentinelai.workflow.agent.sentinel.utils.SentinelModelUtils;
import com.phonepe.sentinelai.workflow.engine.agent.AgentFactory;
import com.phonepe.sentinelai.workflow.engine.agent.WorkflowAgent;
import com.phonepe.sentinelai.workflow.models.model.ModelConfig;
import com.phonepe.sentinelai.workflow.models.plugin.AgentPluginConfig;
import com.phonepe.sentinelai.workflow.models.tools.AgentCapabilityConfig;

import lombok.extern.slf4j.Slf4j;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Sentinel AI implementation of {@link AgentFactory}.
 * Creates agents using the Sentinel AI library and wraps them in {@link SentinelAgent}.
 *
 * <p>{@link AgentPluginConfig} is the single source of truth for both registered
 * (id-identified) and inline agents. When {@link AgentPluginConfig#id()} is
 * {@code null} (inline agents embedded in tool definitions) a random UUID string is generated
 * so that the returned {@link WorkflowAgent#getId()} contract is always satisfied.</p>
 *
 * <p>Internal Sentinel agents are cached by id and client-managed version to avoid redundant
 * construction while allowing updated plugin configuration to take effect. Configurations without a
 * version are not cached.</p>
 */
@Slf4j
public class SentinelAgentFactory implements AgentFactory {

    private static final String CREATE_LOG = "Creating Sentinel AI agent: id={} capabilities={}";
    private static final String AGENT_WRAPPED_LOG = "Successfully wrapped Sentinel agent id={}";
    private static final String CLEAR_CACHE_LOG = "Cleared Sentinel agent caches";
    private static final String TOOLBOXES_LOG = "Building toolboxes for agent id={} from {} capabilities";

    private final ModelFactoryRegistry modelFactoryRegistry;
    private final ToolBoxBuilder toolBoxBuilder;
    private final ObjectMapper mapper;

    private final List<SentinelAgentExtensionSupplier> extensionSuppliers;

    /**
     * Cache keyed by agent id; the cached version determines whether its ConfiguredAgent is reusable.
     */
    private final Map<String, CachedAgent> sentinelAgentCache = new ConcurrentHashMap<>();

    public SentinelAgentFactory(final ModelFactoryRegistry modelFactoryRegistry,
                                final ToolBoxBuilder toolBoxBuilder,
                                final ObjectMapper mapper) {
        this(modelFactoryRegistry, toolBoxBuilder, mapper, List.of());
    }

    public SentinelAgentFactory(final ModelFactoryRegistry modelFactoryRegistry,
                                final ToolBoxBuilder toolBoxBuilder,
                                final ObjectMapper mapper,
                                final List<SentinelAgentExtensionSupplier> extensionSuppliers) {
        this.modelFactoryRegistry = modelFactoryRegistry;
        this.toolBoxBuilder = toolBoxBuilder;
        this.mapper = mapper;
        this.extensionSuppliers = List.copyOf(Objects.requireNonNullElseGet(extensionSuppliers, List::of));
    }

    // ─────────────────────────────────────────────────────────
    // AgentFactory implementation
    // ─────────────────────────────────────────────────────────

    @Override
    public void clearCaches() {
        sentinelAgentCache.clear();
        log.info(CLEAR_CACHE_LOG);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <I, O> WorkflowAgent<I, O> createAgent(final AgentPluginConfig config) {

        final var id = config.id();

        log.info(CREATE_LOG, id, Objects.isNull(config.capabilities()) ? 0 : config.capabilities().size());

        final var sentinelAgent = buildSentinelAgent(id,
                                                     config.description(),
                                                     config.prompt(),
                                                     config.inputSchema(),
                                                     config.outputSchema(),
                                                     config.capabilities(),
                                                     config.modelConfiguration(),
                                                     config
        );

        final var workflowAgent = new SentinelAgent(
                                                    id,
                                                    config.description(),
                                                    sentinelAgent,
                                                    mapper
        );

        log.info(AGENT_WRAPPED_LOG, id);
        return (WorkflowAgent<I, O>) workflowAgent;
    }

    // ─────────────────────────────────────────────────────────
    // Internal builders
    // ─────────────────────────────────────────────────────────

    private synchronized ConfiguredAgent buildSentinelAgent(
                                               final String id,
                                               final String description,
                                               final String prompt,
                                               final JsonNode inputSchema,
                                               final JsonNode outputSchema,
                                               final List<AgentCapabilityConfig> capabilities,
                                               final ModelConfig modelConfig,
                                               final AgentPluginConfig pluginConfig) {

        final var version = pluginConfig.version();
        final var cached = version == null ? null : sentinelAgentCache.get(id);
        if (cached != null && cached.version().equals(version)) {
            return cached.agent();
        }

        final var model = modelFactoryRegistry.resolveModel(modelConfig, null);

        final var modelSettings = !Objects.isNull(modelConfig) && !Objects.isNull(modelConfig.settings())
                ? SentinelModelUtils.toSentinelModelSettings(modelConfig.settings())
                : com.phonepe.sentinelai.core.model.ModelSettings.builder().build();

        final var outputGenerationMode = !Objects.isNull(modelConfig) && !Objects.isNull(modelConfig
                .outputGenerationMode())
                        ? SentinelModelUtils.toSentinelOutputGenerationMode(modelConfig.outputGenerationMode())
                        : com.phonepe.sentinelai.core.model.OutputGenerationMode.TOOL_BASED;

        final var agentSetup = AgentSetup.builder()
                .mapper(mapper)
                .model(model)
                .modelSettings(modelSettings)
                .outputGenerationMode(outputGenerationMode)
                .build();

        log.info(TOOLBOXES_LOG, id, Objects.isNull(capabilities) ? 0 : capabilities.size());
        final var toolBoxes = buildToolBoxes(capabilities);
        final var composingToolBox = Objects.isNull(toolBoxes) || toolBoxes.isEmpty()
                ? new ComposingToolBox(List.of(), Set.of())
                : new ComposingToolBox(toolBoxes, Set.of());
        final var extensions = extensionSuppliers.stream()
                .map(supplier -> Objects.requireNonNull(supplier.create(pluginConfig),
                                                        "Agent extension supplier returned null"))
                .toList();

        final var agentConfiguration = AgentConfiguration.builder()
                .agentName(id)
                .description(description)
                .prompt(prompt)
                .inputSchema(inputSchema)
                .outputSchema(outputSchema)
                .modelConfiguration(convertModelConfiguration(modelConfig))
                .build();

        final var sentinelAgent = new ConfiguredAgent(agentConfiguration,
                                                      extensions,
                                                      composingToolBox,
                                                      agentSetup);

        if (version == null) {
            sentinelAgentCache.remove(id);
        }
        else {
            sentinelAgentCache.put(id, new CachedAgent(version, sentinelAgent));
        }
        return sentinelAgent;
    }

    private List<ToolBox> buildToolBoxes(final List<AgentCapabilityConfig> capabilities) {

        if (Objects.isNull(capabilities) || capabilities.isEmpty()) {
            return List.of();
        }
        return toolBoxBuilder.buildToolBoxes(capabilities);
    }

    private ModelConfiguration convertModelConfiguration(final ModelConfig modelConfig) {
        if (Objects.isNull(modelConfig)) {
            return ModelConfiguration.builder().build();
        }
        final var builder = ModelConfiguration.builder()
                .name(Objects.isNull(modelConfig.source()) ? null : modelConfig.source().getName());

        if (!Objects.isNull(modelConfig.settings())) {
            builder.settings(SentinelModelUtils.toSentinelModelSettings(modelConfig.settings()));
        }
        if (!Objects.isNull(modelConfig.outputGenerationMode())) {
            builder.outputGenerationMode(SentinelModelUtils.toSentinelOutputGenerationMode(modelConfig
                    .outputGenerationMode()));
        }
        return builder.build();
    }

    private record CachedAgent(String version, ConfiguredAgent agent) {
    }
}
