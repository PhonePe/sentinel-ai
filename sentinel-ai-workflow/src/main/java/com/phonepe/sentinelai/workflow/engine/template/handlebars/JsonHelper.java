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
import com.github.jknack.handlebars.Options;

import com.phonepe.sentinelai.workflow.engine.expression.JMESPathEvaluator;

import lombok.RequiredArgsConstructor;

import java.io.IOException;

/**
 * Handlebars helper that evaluates a JMESPath expression and outputs the result as a valid <b>JSON
 * token</b> — ready to drop directly into a JSON template without manual quoting.
 *
 * <p>Compared to {@link JmesPathHelper} ({@code {{jmespath "expr"}}}), which returns raw text for strings
 * (requiring the template author to add surrounding quotes), this helper always produces a
 * self-contained JSON value:</p>
 *
 * <ul>
 * <li>Strings → {@code "Alice"} (quoted, with JSON escaping)</li>
 * <li>Numbers → {@code 42}</li>
 * <li>Booleans → {@code true} / {@code false}</li>
 * <li>Objects / Arrays → serialized JSON</li>
 * <li>null / missing → {@code null}</li>
 * </ul>
 *
 * <p>Usage: {@code {{json "node.upstream.json.field"}}}</p>
 */
@RequiredArgsConstructor
public class JsonHelper implements Helper<Object> {

    public static final String NAME = "json";

    private final JMESPathEvaluator evaluator;
    private final ObjectMapper mapper;

    @Override
    public Object apply(final Object context, final Options options) throws IOException {

        final var expression = context instanceof CharSequence cs ? cs.toString() : "";
        final var jsonData = resolveJsonData(options.context);
        final var result = evaluator.evaluate(expression, jsonData);

        if (result == null || result.isNull() || result.isMissingNode()) {
            return new Handlebars.SafeString("null");
        }

        // JsonNode.toString() produces valid JSON for every type:
        // TextNode → "Alice" (quoted), NumericNode → 42, ObjectNode → {...}, etc.
        return new Handlebars.SafeString(result.toString());
    }

    private JsonNode resolveJsonData(final Context context) {

        final var model = context.model();
        if (model instanceof JsonNode jn) {
            return jn;
        }
        return mapper.valueToTree(model);
    }
}
