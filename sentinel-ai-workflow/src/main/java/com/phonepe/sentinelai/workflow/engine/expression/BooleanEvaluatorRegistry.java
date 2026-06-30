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

import com.phonepe.sentinelai.workflow.errors.WorkflowErrorType;
import com.phonepe.sentinelai.workflow.errors.WorkflowException;
import com.phonepe.sentinelai.workflow.models.expression.ExpressionLanguage;

import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Registry for resolving {@link BooleanExpressionEvaluator} by language.
 */
public class BooleanEvaluatorRegistry {

    private static final ExpressionLanguage DEFAULT_LANGUAGE = ExpressionLanguage.HOPE_LANG;

    private final Map<ExpressionLanguage, BooleanExpressionEvaluator> evaluatorsByLanguage;

    public BooleanEvaluatorRegistry(final Set<BooleanExpressionEvaluator> evaluators) {
        this.evaluatorsByLanguage = evaluators.stream()
                .collect(Collectors.toMap(BooleanExpressionEvaluator::getLanguage, Function.identity()));
    }

    public BooleanExpressionEvaluator getEvaluator(final ExpressionLanguage language) {
        final var resolved = Objects.isNull(language) ? DEFAULT_LANGUAGE : language;
        final var evaluator = evaluatorsByLanguage.get(resolved);
        if (Objects.isNull(evaluator)) {
            throw WorkflowException.raise(WorkflowErrorType.INTERNAL_ERROR,
                                          "No condition evaluator registered for language: " + resolved);
        }
        return evaluator;
    }
}
