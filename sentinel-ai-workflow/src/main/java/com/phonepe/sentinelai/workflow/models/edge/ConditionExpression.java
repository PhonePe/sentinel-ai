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

package com.phonepe.sentinelai.workflow.models.edge;

import com.fasterxml.jackson.annotation.JsonProperty;

import com.phonepe.sentinelai.workflow.models.expression.ExpressionLanguage;

import jakarta.validation.constraints.NotBlank;

/**
 * Condition expression with explicit language for extensibility.
 *
 * @param expressionLanguage expression language to use (defaults to HOPE_LANG)
 * @param expression         expression to evaluate
 */
public record ConditionExpression(
        @JsonProperty(defaultValue = "HOPE_LANG") ExpressionLanguage expressionLanguage,
        @NotBlank String expression
) {

}
