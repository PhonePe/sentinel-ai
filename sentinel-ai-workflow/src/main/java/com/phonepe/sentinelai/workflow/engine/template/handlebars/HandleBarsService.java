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

package com.phonepe.sentinelai.workflow.engine.template.handlebars;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.jknack.handlebars.Context;
import com.github.jknack.handlebars.Handlebars;
import com.github.jknack.handlebars.JsonNodeValueResolver;
import com.github.jknack.handlebars.Template;
import com.github.jknack.handlebars.ValueResolver;
import com.github.jknack.handlebars.context.FieldValueResolver;
import com.github.jknack.handlebars.context.JavaBeanValueResolver;
import com.github.jknack.handlebars.context.MapValueResolver;
import com.github.jknack.handlebars.context.MethodValueResolver;

import com.phonepe.sentinelai.workflow.engine.expression.JMESPathEvaluator;
import com.phonepe.sentinelai.workflow.errors.WorkflowErrorType;
import com.phonepe.sentinelai.workflow.errors.WorkflowException;

import lombok.extern.slf4j.Slf4j;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Template service wrapping the Handlebars library for rendering body templates with full support for
 * nested objects, arrays, conditionals, and iteration.
 *
 * <p>Templates are compiled once and cached in a {@link ConcurrentHashMap}. HTML escaping is disabled
 * since templates produce JSON, not HTML.</p>
 */
@Slf4j
public class HandleBarsService {

    private static final ValueResolver[] VALUE_RESOLVERS = {
            JavaBeanValueResolver.INSTANCE,
            FieldValueResolver.INSTANCE,
            MapValueResolver.INSTANCE,
            JsonNodeValueResolver.INSTANCE,
            MethodValueResolver.INSTANCE
    };

    private final Handlebars handlebars;
    private final Map<String, Template> compiledTemplates = new ConcurrentHashMap<>();

    public HandleBarsService(final JMESPathEvaluator evaluator, final ObjectMapper mapper) {

        this.handlebars = new Handlebars();
        // Disable HTML escaping — templates produce JSON, not HTML.
        this.handlebars.with(CharSequence::toString);
        this.handlebars.registerHelper(JmesPathHelper.NAME, new JmesPathHelper(evaluator, mapper));
        this.handlebars.registerHelper(JsonHelper.NAME, new JsonHelper(evaluator, mapper));
    }

    /**
     * Constructs the service with a {@link JMESPathEvaluator} backed by the supplied mapper.
     *
     * @param mapper Jackson mapper used by the JMESPath/JSON helpers
     */
    public HandleBarsService(final ObjectMapper mapper) {

        this(new JMESPathEvaluator(mapper), mapper);
    }

    /**
     * Render a template against data using all default value resolvers.
     *
     * @param template Handlebars template string
     * @param data     Context data (JsonNode, Map, or POJO)
     * @return Rendered string, or empty string if template is blank
     */
    public String transform(final String template, final Object data) {

        if (template == null || template.isEmpty()) {
            return "";
        }
        try {
            final var compiled = compiledTemplates.computeIfAbsent(template, this::compile);
            return compiled.apply(Context.newBuilder(data)
                    .resolver(VALUE_RESOLVERS)
                    .build());
        }
        catch (final Exception e) {
            log.error("Handlebars template transformation failed for template: {}", template, e);
            throw WorkflowException.propagate(WorkflowErrorType.TEMPLATE_RESOLUTION_FAILURE,
                                              e,
                                              "Template transformation failed: " + template);
        }
    }

    /**
     * Render a template using a single specific resolver. Use {@link JsonNodeValueResolver#INSTANCE} when
     * data is a raw JsonNode.
     *
     * @param resolver Value resolver to use
     * @param template Handlebars template string
     * @param data     Context data
     * @return Rendered string, or empty string if template is blank
     */
    public String transform(final ValueResolver resolver,
                            final String template,
                            final Object data) {

        if (template == null || template.isEmpty()) {
            return "";
        }
        try {
            final var compiled = compiledTemplates.computeIfAbsent(template, this::compile);
            return compiled.apply(Context.newBuilder(data)
                    .resolver(resolver)
                    .build());
        }
        catch (final Exception e) {
            log.error("Handlebars template transformation failed for template: {}", template, e);
            throw WorkflowException.propagate(WorkflowErrorType.TEMPLATE_RESOLUTION_FAILURE,
                                              e,
                                              "Template transformation failed: " + template);
        }
    }

    private Template compile(final String template) {

        try {
            return handlebars.compileInline(template);
        }
        catch (final Exception e) {
            log.error("Handlebars template compilation failed: {}", template, e);
            throw WorkflowException.propagate(WorkflowErrorType.TEMPLATE_RESOLUTION_FAILURE,
                                              e,
                                              "Template compilation failed: " + template);
        }
    }
}
