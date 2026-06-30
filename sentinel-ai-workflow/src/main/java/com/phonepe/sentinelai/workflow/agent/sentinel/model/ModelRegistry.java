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

package com.phonepe.sentinelai.workflow.agent.sentinel.model;

import com.phonepe.sentinelai.core.model.Model;

import lombok.extern.slf4j.Slf4j;

import java.util.Collections;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Registry for pre-initialized models that can be referenced by ID.
 * Models are registered at startup and can be looked up by their unique ID.
 */
@Slf4j
public class ModelRegistry {

    private final Map<String, Model> models = new ConcurrentHashMap<>();

    /**
     * Clear all registered models
     */
    public void clear() {
        models.clear();
        log.info("Cleared all registered models");
    }

    /**
     * Get a model by ID
     *
     * @param modelId The model ID
     * @return Optional containing the model if found
     */
    public Optional<Model> getModel(final String modelId) {
        return Optional.ofNullable(models.get(modelId));
    }

    /**
     * Get all registered model IDs
     *
     * @return Set of model IDs
     */
    public Set<String> getRegisteredModelIds() {
        return Collections.unmodifiableSet(models.keySet());
    }

    /**
     * Check if a model is registered
     *
     * @param modelId The model ID
     * @return true if model exists
     */
    public boolean hasModel(final String modelId) {
        return models.containsKey(modelId);
    }

    /**
     * Register a model with a unique ID
     *
     * @param modelId Unique identifier for the model
     * @param model   The model instance
     */
    public void registerModel(final String modelId, final Model model) {
        models.put(modelId, model);
        log.info("Registered model: {}", modelId);
    }
}
