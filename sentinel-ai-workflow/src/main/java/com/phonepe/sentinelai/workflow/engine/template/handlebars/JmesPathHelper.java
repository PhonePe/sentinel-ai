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

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.jknack.handlebars.Context;
import com.github.jknack.handlebars.Handlebars;
import com.github.jknack.handlebars.Helper;
import com.github.jknack.handlebars.JsonNodeValueResolver;
import com.github.jknack.handlebars.Options;
import com.github.jknack.handlebars.TagType;

import com.phonepe.sentinelai.workflow.engine.expression.JMESPathEvaluator;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;

/**
 * Handlebars helper that evaluates JMESPath expressions against the current JsonNode context.
 *
 * <p>Usage: {@code {{jmespath "expression"}}} where the string argument is the JMESPath expression and
 * the evaluation target is the enclosing Handlebars context model.</p>
 *
 * <p><b>Inline mode</b> ({@code {{jmespath "expression"}}}): evaluates the expression and returns the
 * result as a string (plain text for strings, JSON for objects/arrays/numbers).</p>
 *
 * <p><b>Block mode</b> ({@code {{#jmespath "expression"}}...{{/jmespath}}}): evaluates the expression and
 * renders the inner block. Arrays are iterated; objects/scalars set a new context; null/missing renders
 * the {@code {{else}}} block.</p>
 *
 * <p>The first positional argument in Handlebars is the "context" parameter, so {@code {{jmespath "expr"}}}
 * delivers the expression string as {@code context} and the actual JSON data is retrieved from
 * {@code options.context.model()}.</p>
 */
@Slf4j
@RequiredArgsConstructor
public class JmesPathHelper implements Helper<Object> {

    public static final String NAME = "jmespath";

    private final JMESPathEvaluator evaluator;
    private final ObjectMapper mapper;

    private static Object formatInline(final JsonNode result) {

        if (result == null || result.isNull() || result.isMissingNode()) {
            return "";
        }
        if (result.isTextual()) {
            return result.asText();
        }
        return new Handlebars.SafeString(result.toString());
    }

    @Override
    public Object apply(final Object context, final Options options) throws IOException {

        final var expression = context instanceof CharSequence cs ? cs.toString() : "";
        final var jsonData = resolveJsonData(options.context);
        final var result = evaluator.evaluate(expression, jsonData);

        if (options.tagType == TagType.VAR) {
            return formatInline(result);
        }

        final var buffer = options.buffer();

        if (result == null || result.isNull() || result.isMissingNode()) {
            buffer.append(options.inverse());
        }
        else if (result.isArray()) {
            for (final var element : result) {
                final var childCtx = Context.newBuilder(options.context, element)
                        .resolver(JsonNodeValueResolver.INSTANCE)
                        .build();
                try {
                    buffer.append(options.fn(childCtx));
                }
                finally {
                    childCtx.destroy();
                }
            }
        }
        else {
            final var childCtx = Context.newBuilder(options.context, result)
                    .resolver(JsonNodeValueResolver.INSTANCE)
                    .build();
            try {
                buffer.append(options.fn(childCtx));
            }
            finally {
                childCtx.destroy();
            }
        }

        return buffer;
    }

    /**
     * Walk up the context chain to find the underlying JsonNode model. {@link JsonNodeValueResolver} may
     * unwrap the model to a Map or primitive, so we convert back via the ObjectMapper if needed.
     */
    private JsonNode resolveJsonData(final Context context) {

        final var model = context.model();
        if (model instanceof JsonNode jn) {
            return jn;
        }
        return mapper.valueToTree(model);
    }
}
