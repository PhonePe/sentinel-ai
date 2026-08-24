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
import com.phonepe.sentinelai.workflow.framework.Registry;
import com.phonepe.sentinelai.workflow.models.expression.ExpressionLanguage;

import java.util.Objects;
import java.util.Set;

/**
 * Registry for resolving {@link BooleanExpressionEvaluator} by language.
 */
public class BooleanEvaluatorRegistry extends Registry<ExpressionLanguage, BooleanExpressionEvaluator> {

    private static final ExpressionLanguage DEFAULT_LANGUAGE = ExpressionLanguage.HOPE_LANG;

    public BooleanEvaluatorRegistry(final Set<BooleanExpressionEvaluator> evaluators) {
        super(evaluators,
              BooleanExpressionEvaluator::getLanguage,
              WorkflowErrorType.INTERNAL_ERROR,
              language -> "No condition evaluator registered for language: " + language);
    }

    public BooleanExpressionEvaluator getEvaluator(final ExpressionLanguage language) {
        return get(Objects.isNull(language) ? DEFAULT_LANGUAGE : language);
    }
}
