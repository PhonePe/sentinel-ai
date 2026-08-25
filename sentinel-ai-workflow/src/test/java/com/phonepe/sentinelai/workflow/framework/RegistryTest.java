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

package com.phonepe.sentinelai.workflow.framework;

import org.junit.jupiter.api.Test;

import com.phonepe.sentinelai.workflow.errors.WorkflowErrorType;
import com.phonepe.sentinelai.workflow.errors.WorkflowException;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RegistryTest {

    private enum Key {
        A,
        B,
        C
    }

    /**
     * Concrete test double for the abstract {@link Registry} so its shared behaviour can be exercised.
     */
    private static final class TestRegistry extends Registry<Key, Value> {
        private TestRegistry(final Set<Value> values) {
            super(values,
                  Value::key,
                  WorkflowErrorType.INTERNAL_ERROR,
                  key -> "missing: " + key);
        }
    }

    private static TestRegistry registryWith(final Value... values) {
        return new TestRegistry(Set.of(values));
    }

    @Test
    void shouldExposeRegisteredKeys() {
        final var registry = registryWith(new Value(Key.A, "alpha"), new Value(Key.B, "beta"));

        assertEquals(Set.of(Key.A, Key.B), registry.registeredKeys());
    }

    @Test
    void shouldReturnEmptyOptionalWhenNotFound() {
        final var registry = registryWith(new Value(Key.A, "alpha"));

        assertFalse(registry.find(Key.C).isPresent());
    }

    @Test
    void shouldReturnPresentOptionalWhenFound() {
        final var b = new Value(Key.B, "beta");
        final var registry = registryWith(b);

        assertTrue(registry.find(Key.B).isPresent());
        assertSame(b, registry.find(Key.B).orElseThrow());
    }

    @Test
    void shouldReturnRegisteredValueOnGet() {
        final var a = new Value(Key.A, "alpha");
        final var registry = registryWith(a, new Value(Key.B, "beta"));

        assertSame(a, registry.get(Key.A));
    }

    @Test
    void shouldSupportEmptyRegistry() {
        final var registry = new TestRegistry(Set.of());

        assertTrue(registry.registeredKeys().isEmpty());
        assertFalse(registry.find(Key.A).isPresent());
        assertThrows(WorkflowException.class, () -> registry.get(Key.A));
    }

    @Test
    void shouldThrowWorkflowExceptionWhenKeyMissingOnGet() {
        final var registry = registryWith(new Value(Key.A, "alpha"));

        final var ex = assertThrows(WorkflowException.class, () -> registry.get(Key.C));
        assertEquals(WorkflowErrorType.INTERNAL_ERROR, ex.getErrorType());
        assertTrue(ex.getMessage().contains("missing: C"));
    }

    private record Value(
            Key key,
            String payload
    ) {
    }
}
