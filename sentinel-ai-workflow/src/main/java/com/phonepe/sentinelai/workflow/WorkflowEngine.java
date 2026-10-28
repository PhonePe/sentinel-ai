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

package com.phonepe.sentinelai.workflow;

import com.fasterxml.jackson.databind.ObjectMapper;

import com.phonepe.sentinelai.core.model.Model;
import com.phonepe.sentinelai.core.utils.JsonUtils;
import com.phonepe.sentinelai.workflow.agent.sentinel.AgentFactoryHolder;
import com.phonepe.sentinelai.workflow.agent.sentinel.SentinelAgentFactory;
import com.phonepe.sentinelai.workflow.agent.sentinel.SentinelAgentExtensionSupplier;
import com.phonepe.sentinelai.workflow.agent.sentinel.model.AzureModelFactory;
import com.phonepe.sentinelai.workflow.agent.sentinel.model.ModelFactoryRegistry;
import com.phonepe.sentinelai.workflow.agent.sentinel.model.ModelRegistry;
import com.phonepe.sentinelai.workflow.agent.sentinel.model.OpenAIModelFactory;
import com.phonepe.sentinelai.workflow.agent.sentinel.tools.executor.AgentToolExecutor;
import com.phonepe.sentinelai.workflow.agent.sentinel.tools.executor.CustomToolExecutor;
import com.phonepe.sentinelai.workflow.agent.sentinel.tools.executor.CustomToolHandler;
import com.phonepe.sentinelai.workflow.agent.sentinel.tools.executor.HttpToolExecutor;
import com.phonepe.sentinelai.workflow.agent.sentinel.tools.factory.AgentToolFactory;
import com.phonepe.sentinelai.workflow.agent.sentinel.tools.factory.CustomToolFactory;
import com.phonepe.sentinelai.workflow.agent.sentinel.tools.factory.HttpToolFactory;
import com.phonepe.sentinelai.workflow.agent.sentinel.tools.factory.ToolBoxBuilder;
import com.phonepe.sentinelai.workflow.agent.sentinel.tools.factory.ToolFactoryRegistry;
import com.phonepe.sentinelai.workflow.engine.agent.AgentFactory;
import com.phonepe.sentinelai.workflow.engine.event.WorkflowEvent;
import com.phonepe.sentinelai.workflow.engine.event.WorkflowEventBus;
import com.phonepe.sentinelai.workflow.engine.expression.BooleanEvaluatorRegistry;
import com.phonepe.sentinelai.workflow.engine.expression.BooleanExpressionEvaluator;
import com.phonepe.sentinelai.workflow.engine.expression.HopeLangEvaluator;
import com.phonepe.sentinelai.workflow.engine.http.DefaultUrlResolver;
import com.phonepe.sentinelai.workflow.engine.http.HttpCallExecutor;
import com.phonepe.sentinelai.workflow.engine.http.HttpRequestExecutor;
import com.phonepe.sentinelai.workflow.engine.http.OkHttpCallExecutor;
import com.phonepe.sentinelai.workflow.engine.http.ServiceUrlResolver;
import com.phonepe.sentinelai.workflow.engine.node.executors.AgentNodeExecutor;
import com.phonepe.sentinelai.workflow.engine.node.executors.CustomNodeExecutor;
import com.phonepe.sentinelai.workflow.engine.node.executors.CustomNodeHandler;
import com.phonepe.sentinelai.workflow.engine.node.executors.HttpNodeExecutor;
import com.phonepe.sentinelai.workflow.engine.node.executors.NodeExecutor;
import com.phonepe.sentinelai.workflow.engine.node.executors.NodeExecutorRegistry;
import com.phonepe.sentinelai.workflow.engine.node.executors.TransformNodeExecutor;
import com.phonepe.sentinelai.workflow.engine.node.plugins.AgentPluginExecutor;
import com.phonepe.sentinelai.workflow.engine.node.plugins.HttpPluginExecutor;
import com.phonepe.sentinelai.workflow.engine.template.HandlebarsTemplateResolver;
import com.phonepe.sentinelai.workflow.engine.template.TemplateResolver;
import com.phonepe.sentinelai.workflow.engine.template.TemplateResolverRegistry;
import com.phonepe.sentinelai.workflow.engine.template.handlebars.HandleBarsService;
import com.phonepe.sentinelai.workflow.graph.WorkflowGraphEngine;
import com.phonepe.sentinelai.workflow.graph.WorkflowGraphValidator;
import com.phonepe.sentinelai.workflow.graph.traversal.BfsTraversalStrategy;
import com.phonepe.sentinelai.workflow.graph.traversal.TraversalStrategy;

import okhttp3.OkHttpClient;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Fluent builder that wires the workflow engine without any DI container. Mirrors the embeddable,
 * storage-free philosophy of sentinel-ai: zero infrastructure required for library use.
 *
 * <pre>{@code
 * var engine = WorkflowEngine.builder(objectMapper)
 *         .addCustomNodeHandler(new SlackNotifyHandler())
 *         .addEventConsumer(new MetricsConsumer())
 *         .agentFactory(new SentinelAgentFactory(...))
 *         .serviceUrlResolver(new MyDiscoveryResolver())
 *         .build();
 *
 * WorkflowExecution result = engine.execute(graph, inputData);
 * }</pre>
 */
public final class WorkflowEngine {

    /**
     * Builder for {@link WorkflowEngine}. All extension points are optional; sensible library-mode
     * defaults are supplied when not overridden.
     */
    public static final class Builder {

        /**
         * Finite default timeouts for model (LLM) API calls, applied when no {@link #modelHttpClient}
         * is supplied. Prevents agent execution from hanging indefinitely on an unresponsive endpoint.
         * The read timeout is generous to accommodate slower LLM completions.
         */
        private static final Duration DEFAULT_MODEL_CONNECT_TIMEOUT = Duration.ofSeconds(10);
        private static final Duration DEFAULT_MODEL_READ_TIMEOUT = Duration.ofSeconds(120);
        private static final Duration DEFAULT_MODEL_WRITE_TIMEOUT = Duration.ofSeconds(30);

        private OkHttpClient httpClient;
        private OkHttpClient modelHttpClient;
        private AgentFactory agentFactory;
        private HttpCallExecutor httpCallExecutor;
        private ServiceUrlResolver serviceUrlResolver;
        private ObjectMapper objectMapper;
        private TraversalStrategy traversalStrategy;
        private final List<NodeExecutor> nodeExecutors = new ArrayList<>();
        private final List<CustomNodeHandler> customNodeHandlers = new ArrayList<>();
        private final List<CustomToolHandler> customToolHandlers = new ArrayList<>();
        private final List<Consumer<WorkflowEvent>> eventConsumers = new ArrayList<>();
        private final List<SentinelAgentExtensionSupplier> agentExtensionSuppliers = new ArrayList<>();
        private final List<TemplateResolver> templateResolvers = new ArrayList<>();
        private final List<BooleanExpressionEvaluator> expressionEvaluators = new ArrayList<>();
        private final Map<String, Model> preRegisteredModels = new LinkedHashMap<>();

        public Builder addCustomNodeHandler(final CustomNodeHandler handler) {
            this.customNodeHandlers.add(handler);
            return this;
        }

        public Builder addCustomToolHandler(final CustomToolHandler handler) {
            this.customToolHandlers.add(Objects.requireNonNull(handler, "handler"));
            return this;
        }

        /**
         * Register a consumer for {@link WorkflowEvent}s. Consumers are invoked synchronously, in
         * registration order, on the {@link WorkflowEventBus}. Use for persistence, metrics, tracing,
         * or event streaming.
         */
        public Builder addEventConsumer(final Consumer<WorkflowEvent> consumer) {
            this.eventConsumers.add(consumer);
            return this;
        }

        /**
         * Register a supplier that creates a fresh extension for every Sentinel workflow agent.
         * Suppliers are ignored when a custom {@link #agentFactory(AgentFactory)} is configured.
         *
         * @param supplier extension supplier
         * @return this builder
         */
        public Builder addAgentExtensionSupplier(final SentinelAgentExtensionSupplier supplier) {
            this.agentExtensionSuppliers.add(Objects.requireNonNull(supplier, "supplier"));
            return this;
        }

        public Builder addExpressionEvaluator(final BooleanExpressionEvaluator evaluator) {
            this.expressionEvaluators.add(evaluator);
            return this;
        }

        public Builder addNodeExecutor(final NodeExecutor executor) {
            this.nodeExecutors.add(executor);
            return this;
        }

        public Builder addTemplateResolver(final TemplateResolver resolver) {
            this.templateResolvers.add(resolver);
            return this;
        }

        public Builder agentFactory(final AgentFactory agentFactory) {
            this.agentFactory = agentFactory;
            return this;
        }

        public WorkflowGraphEngine build() {
            // Take the supplied mapper, or fall back to a core-configured default. The resolved
            // mapper is threaded into every component instead of a shared static instance.
            final var mapper = Objects.requireNonNullElseGet(objectMapper, JsonUtils::createMapper);
            final Set<BooleanExpressionEvaluator> evaluators = new HashSet<>(expressionEvaluators);
            evaluators.add(new HopeLangEvaluator());
            final var booleanEvaluatorRegistry = new BooleanEvaluatorRegistry(evaluators);

            final var handleBarsService = new HandleBarsService(mapper);
            final Set<TemplateResolver> resolvers = new HashSet<>(templateResolvers);
            resolvers.add(new HandlebarsTemplateResolver(handleBarsService, mapper));
            final var templateResolverRegistry = new TemplateResolverRegistry(resolvers);

            final var httpPluginExecutor = getHttpPluginExecutor(handleBarsService, templateResolverRegistry, mapper);

            // AgentFactoryHolder breaks the circular construction dependency — see AgentFactoryHolder.
            // A single AgentPluginExecutor (wired against the holder) is shared by both the agent
            // tool executor and the agent node executor so agents are resolved identically in both.
            final var agentFactoryHolder = new AgentFactoryHolder();
            final var agentPluginExecutor = new AgentPluginExecutor(agentFactoryHolder,
                                                                    templateResolverRegistry,
                                                                    mapper);

            // Tool layer — all tool executors are constructed here, uniformly.
            final var httpToolExecutor = new HttpToolExecutor(httpPluginExecutor);
            final var agentToolExecutor = new AgentToolExecutor(agentPluginExecutor, mapper);
            final var customToolExecutor = new CustomToolExecutor(customToolHandlers);
            final var toolBoxBuilder = getToolBoxBuilder(httpToolExecutor,
                                                         agentToolExecutor,
                                                         customToolExecutor,
                                                         mapper);

            // Use SentinelAgentFactory by default; allow consumers to override via agentFactory().
            final var resolvedAgentFactory = Objects.requireNonNullElseGet(agentFactory,
                                                                           () -> buildDefaultSentinelFactory(toolBoxBuilder,
                                                                                                             mapper));
            // Close the cycle: the holder now delegates to the fully-constructed factory so that the
            // shared AgentPluginExecutor resolves real agents for both tools and nodes.
            agentFactoryHolder.setDelegate(resolvedAgentFactory);

            final Set<NodeExecutor> executors = new HashSet<>(nodeExecutors);
            executors.add(new HttpNodeExecutor(httpPluginExecutor, mapper));
            executors.add(new TransformNodeExecutor(templateResolverRegistry, mapper));
            executors.add(new AgentNodeExecutor(agentPluginExecutor, mapper));
            executors.add(new CustomNodeExecutor(customNodeHandlers));
            final var nodeExecutorRegistry = new NodeExecutorRegistry(executors);

            final var resolvedTraversalStrategy = Objects.requireNonNullElseGet(traversalStrategy,
                                                                                BfsTraversalStrategy::new);

            final var eventBus = new WorkflowEventBus();
            eventConsumers.forEach(eventBus::connect);

            return new WorkflowGraphEngine(nodeExecutorRegistry,
                                           new WorkflowGraphValidator(),
                                           booleanEvaluatorRegistry,
                                           eventBus,
                                           resolvedTraversalStrategy,
                                           mapper);
        }

        public Builder httpCallExecutor(final HttpCallExecutor httpCallExecutor) {
            this.httpCallExecutor = httpCallExecutor;
            return this;
        }

        public Builder httpCallHttpClient(final OkHttpClient httpClient) {
            this.httpClient = httpClient;
            return this;
        }

        /**
         * Override the {@link OkHttpClient} used for model (LLM) API calls made by the default
         * {@link SentinelAgentFactory}. This is intentionally separate from
         * {@link #httpCallHttpClient(OkHttpClient)} (which serves HTTP nodes and tools) so model traffic and
         * workflow HTTP traffic can be tuned independently.
         *
         * <p>When not supplied, a client with finite {@code connect}/{@code read}/{@code write}
         * timeouts is used to avoid indefinite hangs on an unresponsive model endpoint.</p>
         *
         * @param modelHttpClient the client to use for model API calls
         */
        public Builder modelHttpClient(final OkHttpClient modelHttpClient) {
            this.modelHttpClient = modelHttpClient;
            return this;
        }

        public Builder objectMapper(final ObjectMapper objectMapper) {
            this.objectMapper = objectMapper;
            return this;
        }

        /**
         * Register a pre-initialized {@link Model} that workflow agents can reference by ID via
         * {@code ModelConfig.source().getModelId()}. This is the counterpart to runtime model
         * creation: instead of building a model from provider configuration on each use, the engine
         * looks up an already-constructed model by its unique ID.
         *
         * <p>Only wired into the default {@link SentinelAgentFactory}. If a custom
         * {@link #agentFactory(AgentFactory)} is supplied, the consumer is responsible for model
         * resolution.</p>
         *
         * @param modelId unique identifier referenced from workflow model configuration
         * @param model   the pre-initialized model instance
         */
        public Builder registerModel(final String modelId, final Model model) {
            this.preRegisteredModels.put(modelId, model);
            return this;
        }

        public Builder serviceUrlResolver(final ServiceUrlResolver serviceUrlResolver) {
            this.serviceUrlResolver = serviceUrlResolver;
            return this;
        }

        /**
         * Override the graph-traversal algorithm. Defaults to {@link BfsTraversalStrategy} (bounded BFS
         * with loop caps and pause/resume). Supply a custom {@link TraversalStrategy} to change how the
         * engine walks the graph without modifying the engine itself.
         */
        public Builder traversalStrategy(final TraversalStrategy traversalStrategy) {
            this.traversalStrategy = traversalStrategy;
            return this;
        }


        /**
         * Builds a fully wired {@link AgentFactory} using a dedicated {@link OkHttpClient}
         * for model API calls, independent of the engine's HTTP node client.
         */
        private AgentFactory buildDefaultSentinelFactory(final ToolBoxBuilder toolBoxBuilder,
                                                         final ObjectMapper mapper) {

            final var modelRegistry = new ModelRegistry();
            preRegisteredModels.forEach(modelRegistry::registerModel);
            // Share a single, timeout-configured client across all model factories.
            final var modelClient = resolveModelHttpClient();
            final var modelFactoryRegistry = new ModelFactoryRegistry(modelRegistry,
                                                                      Set.of(new AzureModelFactory(modelClient, mapper),
                                                                             new OpenAIModelFactory(modelClient,
                                                                                                    mapper)));

            return new SentinelAgentFactory(modelFactoryRegistry,
                                            toolBoxBuilder,
                                            mapper,
                                            List.copyOf(agentExtensionSuppliers));
        }

        private HttpPluginExecutor getHttpPluginExecutor(final HandleBarsService handleBarsService,
                                                         final TemplateResolverRegistry templateResolverRegistry,
                                                         final ObjectMapper mapper) {
            final var resolvedUrlResolver = serviceUrlResolver != null
                    ? serviceUrlResolver
                    : new DefaultUrlResolver();
            final var resolvedHttpClient = httpClient != null ? httpClient : new OkHttpClient();
            final var resolvedHttpCallExecutor = httpCallExecutor != null
                    ? httpCallExecutor
                    : new OkHttpCallExecutor(new HttpRequestExecutor(resolvedHttpClient), resolvedUrlResolver);
            return new HttpPluginExecutor(handleBarsService,
                                          resolvedHttpCallExecutor,
                                          templateResolverRegistry,
                                          mapper);
        }

        private ToolBoxBuilder getToolBoxBuilder(final HttpToolExecutor httpToolExecutor,
                                                 final AgentToolExecutor agentToolExecutor,
                                                 final CustomToolExecutor customToolExecutor,
                                                 final ObjectMapper mapper) {

            final var registry = new ToolFactoryRegistry(Set.of(new HttpToolFactory(httpToolExecutor, mapper),
                                                                new AgentToolFactory(agentToolExecutor, mapper),
                                                                new CustomToolFactory(customToolExecutor, mapper)
            ));
            return new ToolBoxBuilder(registry);
        }

        /**
         * Resolves the client used for model API calls: the explicitly supplied
         * {@link #modelHttpClient(OkHttpClient)} when present, otherwise a client with finite default
         * timeouts so an unresponsive model endpoint cannot hang agent execution indefinitely.
         */
        private OkHttpClient resolveModelHttpClient() {
            if (modelHttpClient != null) {
                return modelHttpClient;
            }
            return new OkHttpClient.Builder()
                    .connectTimeout(DEFAULT_MODEL_CONNECT_TIMEOUT)
                    .readTimeout(DEFAULT_MODEL_READ_TIMEOUT)
                    .writeTimeout(DEFAULT_MODEL_WRITE_TIMEOUT)
                    .build();
        }
    }


    private WorkflowEngine() {
    }

    public static Builder builder() {
        return new Builder();
    }
}
