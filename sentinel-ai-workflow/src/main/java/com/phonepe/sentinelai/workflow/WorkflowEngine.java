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

import com.phonepe.sentinelai.workflow.agent.sentinel.AgentFactoryHolder;
import com.phonepe.sentinelai.workflow.agent.sentinel.SentinelAgentFactory;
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
import com.phonepe.sentinelai.workflow.utils.SerDe;

import okhttp3.OkHttpClient;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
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

        private OkHttpClient httpClient;
        private AgentFactory agentFactory;
        private HttpCallExecutor httpCallExecutor;
        private ServiceUrlResolver serviceUrlResolver;
        private ObjectMapper objectMapper;
        private TraversalStrategy traversalStrategy;
        private final List<NodeExecutor> nodeExecutors = new ArrayList<>();
        private final List<CustomNodeHandler> customNodeHandlers = new ArrayList<>();
        private final List<CustomToolHandler> customToolHandlers = new ArrayList<>();
        private final List<Consumer<WorkflowEvent>> eventConsumers = new ArrayList<>();
        private final List<TemplateResolver> templateResolvers = new ArrayList<>();
        private final List<BooleanExpressionEvaluator> expressionEvaluators = new ArrayList<>();

        public Builder addCustomNodeHandler(final CustomNodeHandler handler) {
            this.customNodeHandlers.add(handler);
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
            SerDe.setMapper(objectMapper);
            final Set<BooleanExpressionEvaluator> evaluators = new HashSet<>(expressionEvaluators);
            evaluators.add(new HopeLangEvaluator());
            final var booleanEvaluatorRegistry = new BooleanEvaluatorRegistry(evaluators);

            final var handleBarsService = new HandleBarsService();
            final Set<TemplateResolver> resolvers = new HashSet<>(templateResolvers);
            resolvers.add(new HandlebarsTemplateResolver(handleBarsService));
            final var templateResolverRegistry = new TemplateResolverRegistry(resolvers);

            final var httpPluginExecutor = getHttpPluginExecutor(handleBarsService, templateResolverRegistry);

            // Tool layer
            final var httpToolExecutor = new HttpToolExecutor(httpPluginExecutor);

            // AgentFactoryHolder breaks the circular construction dependency — see AgentFactoryHolder.
            final var agentFactoryHolder = new AgentFactoryHolder();
            final var toolBoxBuilder = getKargoToolBoxBuilder(agentFactoryHolder,
                                                              templateResolverRegistry,
                                                              httpToolExecutor);

            // Use SentinelAgentFactory by default; allow consumers to override via agentFactory().
            final var resolvedAgentFactory = Objects.requireNonNullElseGet(agentFactory,
                                                                           () -> buildDefaultSentinelFactory(toolBoxBuilder));

            final var agentPluginExecutor = new AgentPluginExecutor(resolvedAgentFactory, templateResolverRegistry);

            final Set<NodeExecutor> executors = new HashSet<>(nodeExecutors);
            executors.add(new HttpNodeExecutor(httpPluginExecutor));
            executors.add(new TransformNodeExecutor(templateResolverRegistry));
            executors.add(new AgentNodeExecutor(agentPluginExecutor));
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
                                           resolvedTraversalStrategy);
        }

        public Builder httpCallExecutor(final HttpCallExecutor httpCallExecutor) {
            this.httpCallExecutor = httpCallExecutor;
            return this;
        }

        public Builder httpClient(final OkHttpClient httpClient) {
            this.httpClient = httpClient;
            return this;
        }

        public Builder objectMapper(final ObjectMapper objectMapper) {
            this.objectMapper = objectMapper;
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
        private AgentFactory buildDefaultSentinelFactory(final ToolBoxBuilder toolBoxBuilder) {

            final var modelRegistry = new ModelRegistry();
            final var modelFactoryRegistry = new ModelFactoryRegistry(
                                                                      modelRegistry,
                                                                      Set.of(new AzureModelFactory(new OkHttpClient()),
                                                                             new OpenAIModelFactory(new OkHttpClient())));

            return new SentinelAgentFactory(modelFactoryRegistry, toolBoxBuilder);
        }

        private HttpPluginExecutor getHttpPluginExecutor(HandleBarsService handleBarsService,
                                                         TemplateResolverRegistry templateResolverRegistry) {
            final var resolvedUrlResolver = serviceUrlResolver != null
                    ? serviceUrlResolver
                    : new DefaultUrlResolver();
            final var resolvedHttpClient = httpClient != null ? httpClient : new OkHttpClient();
            final var resolvedHttpCallExecutor = httpCallExecutor != null
                    ? httpCallExecutor
                    : new OkHttpCallExecutor(new HttpRequestExecutor(resolvedHttpClient), resolvedUrlResolver);
            return new HttpPluginExecutor(handleBarsService, resolvedHttpCallExecutor, templateResolverRegistry);
        }

        private ToolBoxBuilder getKargoToolBoxBuilder(
                                                      final AgentFactoryHolder agentFactoryHolder,
                                                      final TemplateResolverRegistry templateRegistry,
                                                      final HttpToolExecutor httpToolExecutor) {

            final var agentPluginExecutor = new AgentPluginExecutor(agentFactoryHolder, templateRegistry);
            final var agentToolExecutor = new AgentToolExecutor(agentPluginExecutor);
            final var customToolExecutor = new CustomToolExecutor(customToolHandlers);

            final var registry = new ToolFactoryRegistry(Set.of(
                                                                new HttpToolFactory(httpToolExecutor),
                                                                new AgentToolFactory(agentToolExecutor),
                                                                new CustomToolFactory(customToolExecutor)
            ));
            return new ToolBoxBuilder(registry);
        }
    }


    private WorkflowEngine() {
    }

    public static Builder builder() {
        return new Builder();
    }
}
