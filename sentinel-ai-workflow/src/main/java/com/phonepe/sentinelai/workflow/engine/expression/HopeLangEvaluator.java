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

import io.appform.hope.core.Evaluatable;
import io.appform.hope.core.exceptions.errorstrategy.InjectValueErrorHandlingStrategy;
import io.appform.hope.lang.HopeLangEngine;

import org.apache.commons.lang3.StringUtils;

import com.phonepe.sentinelai.workflow.models.expression.ExpressionLanguage;

import lombok.extern.slf4j.Slf4j;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * HopeLang-based condition evaluator for workflow edge conditions. Expressions are evaluated against
 * the edge's JSON execution data.
 */
@Slf4j
public class HopeLangEvaluator implements BooleanExpressionEvaluator {

    private final HopeLangEngine hopeLangEngine;
    private final Map<String, Evaluatable> parsedExpressions;

    public HopeLangEvaluator() {
        this.hopeLangEngine = HopeLangEngine.builder()
                .errorHandlingStrategy(new InjectValueErrorHandlingStrategy())
                .build();
        this.parsedExpressions = new ConcurrentHashMap<>();
    }

    @Override
    public Boolean evaluate(final String expression, final JsonNode data) {
        if (StringUtils.isBlank(expression)) {
            return true;
        }
        try {
            final var evaluatable = parsedExpressions.computeIfAbsent(expression, this::parseExpression);
            return hopeLangEngine.evaluate(evaluatable, data);
        }
        catch (final Exception e) {
            log.error("Failed to evaluate hope expression: {}", expression, e);
            return false;
        }
    }

    @Override
    public ExpressionLanguage getLanguage() {
        return ExpressionLanguage.HOPE_LANG;
    }

    private Evaluatable parseExpression(final String expression) {
        return hopeLangEngine.parse(expression);
    }
}
