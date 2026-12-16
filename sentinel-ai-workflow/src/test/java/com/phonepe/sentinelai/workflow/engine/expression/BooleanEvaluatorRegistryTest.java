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

import org.junit.jupiter.api.Test;

import com.phonepe.sentinelai.workflow.errors.WorkflowErrorType;
import com.phonepe.sentinelai.workflow.errors.WorkflowException;
import com.phonepe.sentinelai.workflow.models.expression.ExpressionLanguage;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BooleanEvaluatorRegistryTest {

    private final HopeLangEvaluator hopeLangEvaluator = new HopeLangEvaluator();
    private final BooleanEvaluatorRegistry registry = new BooleanEvaluatorRegistry(Set.of(hopeLangEvaluator));

    @Test
    void shouldExposeRegisteredKeys() {
        assertEquals(Set.of(ExpressionLanguage.HOPE_LANG), registry.registeredKeys());
    }

    @Test
    void shouldFallBackToDefaultLanguageWhenNull() {
        assertSame(hopeLangEvaluator, registry.getEvaluator(null));
    }

    @Test
    void shouldResolveEvaluatorByLanguage() {
        assertSame(hopeLangEvaluator, registry.getEvaluator(ExpressionLanguage.HOPE_LANG));
    }

    @Test
    void shouldThrowWhenLanguageNotRegistered() {
        final var ex = assertThrows(WorkflowException.class,
                                    () -> registry.getEvaluator(ExpressionLanguage.JMESPATH));
        assertEquals(WorkflowErrorType.INTERNAL_ERROR, ex.getErrorType());
    }
}
