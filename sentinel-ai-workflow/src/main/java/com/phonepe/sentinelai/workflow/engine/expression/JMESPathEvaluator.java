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

package com.phonepe.sentinelai.workflow.engine.expression;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import io.burt.jmespath.JmesPath;
import io.burt.jmespath.jackson.JacksonRuntime;

import org.apache.commons.lang3.StringUtils;

import com.phonepe.sentinelai.workflow.models.expression.ExpressionLanguage;

import lombok.extern.slf4j.Slf4j;

import java.util.regex.Pattern;

/**
 * Evaluates JMESPath expressions against a provided JSON context.
 */
@Slf4j
public class JMESPathEvaluator implements JsonNodeExpressionEvaluator {

    /**
     * Matches an unquoted dot-separated identifier that contains a hyphen. e.g. {@code prepare-context}
     * in {@code node.prepare-context.data.field}. Already-quoted segments ({@code "prepare-context"}) are
     * left untouched.
     */
    private static final Pattern HYPHENATED_IDENTIFIER = Pattern.compile(
                                                                         "(?<=\\.|^)([a-zA-Z_][a-zA-Z0-9_]*(?:-[a-zA-Z0-9_]+)+)(?=\\.|$|\\[)");

    private final JmesPath<JsonNode> jmesPath;
    private final ObjectMapper mapper;

    public JMESPathEvaluator(final ObjectMapper mapper) {
        this.jmesPath = new JacksonRuntime();
        this.mapper = mapper;
    }

    /**
     * Auto-quote identifiers that contain hyphens so that JMESPath does not interpret the hyphen as a
     * subtraction operator. {@code node.prepare-context.data} becomes {@code node."prepare-context".data}.
     */
    static String quoteHyphenatedIdentifiers(final String expression) {

        return HYPHENATED_IDENTIFIER.matcher(expression).replaceAll("\"$1\"");
    }

    @Override
    public JsonNode evaluate(final String expression, final JsonNode context) {
        if (StringUtils.isEmpty(expression)) {
            return mapper.nullNode();
        }
        try {
            final var normalised = quoteHyphenatedIdentifiers(expression);
            final var compiled = jmesPath.compile(normalised);
            return compiled.search(context);
        }
        catch (final Exception e) {
            log.warn("Failed to evaluate JMESPath expression: {}", expression, e);
            return mapper.nullNode();
        }
    }

    @Override
    public ExpressionLanguage getLanguage() {
        return ExpressionLanguage.JMESPATH;
    }
}
