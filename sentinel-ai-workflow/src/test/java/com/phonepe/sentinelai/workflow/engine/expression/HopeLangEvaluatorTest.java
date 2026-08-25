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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HopeLangEvaluatorTest {

    private static final ObjectMapper MAPPER = JsonUtils.createMapper();

    private final HopeLangEvaluator evaluator = new HopeLangEvaluator();

    @Test
    void shouldCacheAndReuseParsedExpression() throws Exception {
        final var data = MAPPER.readTree("{\"n\":5}");

        // Evaluate the same expression twice; the second call hits the parsed-expression cache.
        assertTrue(evaluator.evaluate("\"$.n\" == 5", data));
        assertTrue(evaluator.evaluate("\"$.n\" == 5", data));
    }

    @Test
    void shouldEvaluateFalseCondition() throws Exception {
        final var data = MAPPER.readTree("{\"status\":\"ok\"}");

        assertFalse(evaluator.evaluate("\"$.status\" == \"fail\"", data));
    }

    @Test
    void shouldEvaluateTrueCondition() throws Exception {
        final var data = MAPPER.readTree("{\"status\":\"ok\"}");

        assertTrue(evaluator.evaluate("\"$.status\" == \"ok\"", data));
    }

    @Test
    void shouldReturnFalseForInvalidExpression() throws Exception {
        final var data = MAPPER.readTree("{\"status\":\"ok\"}");

        assertFalse(evaluator.evaluate("this is not <> valid hope", data));
    }

    @Test
    void shouldReturnLanguage() {
        assertEquals(ExpressionLanguage.HOPE_LANG, evaluator.getLanguage());
    }

    @Test
    void shouldReturnTrueForBlankExpression() throws Exception {
        assertTrue(evaluator.evaluate("", MAPPER.readTree("{}")));
        assertTrue(evaluator.evaluate("   ", MAPPER.readTree("{}")));
        assertTrue(evaluator.evaluate(null, MAPPER.readTree("{}")));
    }
}
