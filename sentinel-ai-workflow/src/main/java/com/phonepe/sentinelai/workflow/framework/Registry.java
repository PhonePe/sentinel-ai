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

import com.phonepe.sentinelai.workflow.errors.WorkflowErrorType;
import com.phonepe.sentinelai.workflow.errors.WorkflowException;

import lombok.extern.slf4j.Slf4j;

import java.util.Collections;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Generic registry that indexes values by keys derived from each value.
 *
 * <p>Registries can be initialized from a set of values or populated dynamically. A missing lookup
 * can be handled either with {@link #find(Object)} or by using {@link #get(Object)}, which raises a
 * {@link WorkflowException}.</p>
 *
 * @param <K> the key type
 * @param <V> the value type stored in the registry
 */
@Slf4j
public abstract class Registry<K, V> {

    private final Map<K, V> registry = new ConcurrentHashMap<>();

    private final WorkflowErrorType notFoundErrorType;

    private final Function<K, String> notFoundMessageFactory;

    /**
     * @param values                 the values to register
     * @param keyExtractor           function that derives the key from a value
     * @param notFoundErrorType      error type raised when a lookup misses
     * @param notFoundMessageFactory builds the detail message for a missing key
     */
    protected Registry(final Set<V> values,
                       final Function<V, K> keyExtractor,
                       final WorkflowErrorType notFoundErrorType,
                       final Function<K, String> notFoundMessageFactory) {
        this(notFoundErrorType, notFoundMessageFactory);
        registry.putAll(values.stream()
                .collect(Collectors.toMap(keyExtractor, Function.identity())));
        log.debug("Registered {} entries in {}: {}",
                  registry.size(),
                  getClass().getSimpleName(),
                  registry.keySet());
    }

    /**
     * Create an empty registry for values that will be registered dynamically.
     *
     * @param notFoundErrorType      error type raised when a lookup misses
     * @param notFoundMessageFactory builds the detail message for a missing key
     */
    protected Registry(final WorkflowErrorType notFoundErrorType,
                       final Function<K, String> notFoundMessageFactory) {
        this.notFoundErrorType = notFoundErrorType;
        this.notFoundMessageFactory = notFoundMessageFactory;
    }

    /**
     * Remove all registered values.
     */
    public void clear() {
        registry.clear();
    }

    /**
     * Look up the value registered for the given key without throwing.
     *
     * @param key the key to resolve
     * @return an {@link Optional} containing the registered value, or empty if none is registered
     */
    public Optional<V> find(final K key) {
        return Optional.ofNullable(key == null ? null : registry.get(key));
    }

    /**
     * Look up the value registered for the given key, throwing if none is registered.
     *
     * @param key the key to resolve
     * @return the registered value
     * @throws WorkflowException if no value is registered for the key
     */
    public V get(final K key) {
        final var value = key == null ? null : registry.get(key);
        if (Objects.isNull(value)) {
            throw WorkflowException.raise(notFoundErrorType, notFoundMessageFactory.apply(key));
        }
        return value;
    }

    /**
     * Register or replace a value for the given key.
     *
     * @param key   the key to register
     * @param value the value to store
     */
    public void register(final K key, final V value) {
        registry.put(key, value);
    }

    /**
     * @return the set of keys that have a registered value
     */
    public Set<K> registeredKeys() {
        return Collections.unmodifiableSet(registry.keySet());
    }
}
