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

import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Test;

import com.phonepe.sentinelai.core.utils.JsonUtils;
import com.phonepe.sentinelai.workflow.models.expression.ExpressionLanguage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JMESPathEvaluatorTest {

    private static final ObjectMapper MAPPER = JsonUtils.createMapper();

    private final JMESPathEvaluator evaluator = new JMESPathEvaluator(MAPPER);

    @Test
    void shouldEvaluateHyphenatedIdentifierPathEndToEnd() throws Exception {
        final var context = MAPPER.readTree("{\"node\":{\"prepare-context\":{\"value\":42}}}");

        assertEquals(42, evaluator.evaluate("node.prepare-context.value", context).asInt());
    }

    @Test
    void shouldEvaluateSimplePath() throws Exception {
        final var context = MAPPER.readTree("{\"user\":{\"name\":\"alice\"}}");

        assertEquals("alice", evaluator.evaluate("user.name", context).asText());
    }

    @Test
    void shouldLeaveNonHyphenatedExpressionUnchanged() {
        assertEquals("node.context.data",
                     JMESPathEvaluator.quoteHyphenatedIdentifiers("node.context.data"));
    }

    @Test
    void shouldQuoteHyphenatedIdentifiersForNestedSegment() {
        assertEquals("node.\"prepare-context\".data",
                     JMESPathEvaluator.quoteHyphenatedIdentifiers("node.prepare-context.data"));
    }

    @Test
    void shouldQuoteHyphenatedIdentifiersForRootSegment() {
        assertEquals("\"prepare-context\".data.field",
                     JMESPathEvaluator.quoteHyphenatedIdentifiers("prepare-context.data.field"));
    }

    @Test
    void shouldReturnLanguage() {
        assertEquals(ExpressionLanguage.JMESPATH, evaluator.getLanguage());
    }

    @Test
    void shouldReturnNullNodeForEmptyExpression() throws Exception {
        final var result = evaluator.evaluate("", MAPPER.readTree("{\"a\":1}"));

        assertTrue(result.isNull());
    }

    @Test
    void shouldReturnNullNodeForInvalidExpression() throws Exception {
        final var context = MAPPER.readTree("{\"a\":1}");

        // Unterminated bracket is a compile error -> null node (graceful failure)
        assertTrue(evaluator.evaluate("a[", context).isNull());
    }
}
