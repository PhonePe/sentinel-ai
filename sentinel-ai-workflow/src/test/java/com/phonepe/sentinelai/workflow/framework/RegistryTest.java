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
import java.util.stream.IntStream;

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
    void shouldExposeReadOnlyLiveKeySet() {
        final var registry = new TestRegistry(Set.of());
        final var keys = registry.registeredKeys();
        registry.register(Key.A, new Value(Key.A, "alpha"));

        assertEquals(Set.of(Key.A), keys);
        assertThrows(UnsupportedOperationException.class, () -> keys.remove(Key.A));
        registry.clear();
        assertTrue(keys.isEmpty());
    }

    @Test
    void shouldExposeRegisteredKeys() {
        final var registry = registryWith(new Value(Key.A, "alpha"), new Value(Key.B, "beta"));

        assertEquals(Set.of(Key.A, Key.B), registry.registeredKeys());
    }

    @Test
    void shouldPreserveOptionalAndThrowingNullLookupBehavior() {
        final var registry = new TestRegistry(Set.of());

        assertTrue(registry.find(null).isEmpty());
        final var error = assertThrows(WorkflowException.class, () -> registry.get(null));
        assertEquals(WorkflowErrorType.INTERNAL_ERROR, error.getErrorType());
    }

    @Test
    void shouldRegisterReplaceAndClearValues() {
        final var registry = new TestRegistry(Set.of());
        final var original = new Value(Key.A, "original");
        final var replacement = new Value(Key.A, "replacement");

        registry.register(Key.A, original);
        assertSame(original, registry.get(Key.A));

        registry.register(Key.A, replacement);
        assertSame(replacement, registry.get(Key.A));

        registry.clear();
        assertTrue(registry.registeredKeys().isEmpty());
    }

    @Test
    void shouldRejectDuplicateKeysDuringInitialization() {
        assertThrows(IllegalStateException.class,
                     () -> registryWith(new Value(Key.A, "first"), new Value(Key.A, "second")));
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
    void shouldSupportConcurrentRegistrationWithStringKeys() {
        final var registry = new Registry<String, Integer>(WorkflowErrorType.INVALID_INPUT, key -> "missing: " + key) {
        };

        IntStream.range(0, 100).parallel().forEach(index -> registry.register("key-" + index, index));

        assertEquals(100, registry.registeredKeys().size());
        IntStream.range(0, 100).forEach(index -> assertEquals(index, registry.get("key-" + index)));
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
