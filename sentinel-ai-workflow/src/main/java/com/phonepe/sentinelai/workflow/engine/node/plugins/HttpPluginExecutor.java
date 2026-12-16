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

package com.phonepe.sentinelai.workflow.engine.node.plugins;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.jknack.handlebars.JsonNodeValueResolver;

import com.phonepe.sentinelai.workflow.agent.sentinelagent.tools.context.HttpToolContext;
import com.phonepe.sentinelai.workflow.engine.http.HttpCallExecutor;
import com.phonepe.sentinelai.workflow.engine.http.HttpRequestBuilder;
import com.phonepe.sentinelai.workflow.engine.http.HttpResponse;
import com.phonepe.sentinelai.workflow.engine.http.ServiceUrlResolver;
import com.phonepe.sentinelai.workflow.engine.node.models.NodeExecutionContext;
import com.phonepe.sentinelai.workflow.engine.template.TemplateResolverRegistry;
import com.phonepe.sentinelai.workflow.engine.template.handlebars.HandleBarsService;
import com.phonepe.sentinelai.workflow.engine.utils.WorkflowExecutionContextUtils;
import com.phonepe.sentinelai.workflow.models.node.HttpNode;
import com.phonepe.sentinelai.workflow.models.plugin.HttpPluginConfig;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Shared execution for HTTP plugins across nodes and tools.
 *
 * <p>All HTTP execution is delegated to an {@link HttpCallExecutor} implementation, giving callers full
 * control over how calls are made:
 * <ul>
 * <li><b>Library default</b>: {@code OkHttpCallExecutor} — uses a plain {@code OkHttpClient} combined
 * with a pluggable {@link ServiceUrlResolver}.</li>
 * <li><b>Platform</b>: consumer-supplied executor that routes each call through per-client factories
 * carrying auth interceptors, SSL settings, and discovery.</li>
 * </ul>
 * The active implementation is chosen at wiring time.</p>
 */
@Slf4j
@RequiredArgsConstructor
public class HttpPluginExecutor extends PluginExecutor<HttpPluginConfig, HttpResponse, HttpToolContext> {

    private final HandleBarsService handleBarsService;
    private final HttpCallExecutor httpCallExecutor;
    private final TemplateResolverRegistry resolverRegistry;
    private final ObjectMapper mapper;

    /**
     * Argument-based execution (agent HTTP tools).
     */
    @Override
    public HttpResponse execute(final HttpPluginConfig config, final HttpToolContext context) {

        final var requestSpec = HttpRequestBuilder.fromHttpPluginConfigWithArgs(config, context.inputData(), mapper);

        return httpCallExecutor.execute(config, requestSpec);
    }

    /**
     * Context-based execution (workflow HTTP nodes).
     *
     * <p>When the node carries a non-null {@code bodyTemplate}, the template is resolved against the
     * evaluation context and the result is set as the request body.</p>
     * <p>When absent, the static {@code body} from {@code requestSpec} is used as-is.</p>
     */
    @Override
    public HttpResponse execute(final HttpPluginConfig config, final NodeExecutionContext context) {

        final var node = context.getNode();
        final var bodyTemplate = (node instanceof HttpNode hn) ? hn.getBodyTemplate() : null;
        final var requestSpec = HttpRequestBuilder.fromHttpPluginConfig(config);
        final var evalContext = WorkflowExecutionContextUtils.buildEvaluationContext(context, mapper);

        var builder = requestSpec.toBuilder();

        // URL template resolution: render {{…}} placeholders (including jmespath helper)
        // in the URL against the evaluation context.
        final var url = requestSpec.url();
        if (url != null && url.contains("{{")) {
            builder.url(handleBarsService.transform(
                                                    JsonNodeValueResolver.INSTANCE,
                                                    url,
                                                    evalContext));
        }

        if (requestSpec.supportsBody() && bodyTemplate != null) {
            final var resolver = resolverRegistry.getResolver(bodyTemplate.getResolverType());
            final var resolved = resolver.resolve(bodyTemplate, evalContext);
            builder.body(resolved.toString());
        }

        return httpCallExecutor.execute(config, builder.build());
    }
}
