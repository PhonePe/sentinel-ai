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
import com.phonepe.sentinelai.workflow.errors.WorkflowErrorType;
import com.phonepe.sentinelai.workflow.errors.WorkflowException;
import com.phonepe.sentinelai.workflow.models.model.ModelConfig;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.Objects;
import java.util.Set;

/**
 * Registry that routes model creation to the appropriate factory based on provider.
 * Supports both pre-initialized models (by ID) and runtime model creation.
 */
@Slf4j
@RequiredArgsConstructor
public class ModelFactoryRegistry {

    private final ModelRegistry modelRegistry;
    private final Set<WorkflowModelFactory> modelFactories;

    /**
     * Resolve a model from configuration.
     * First checks for pre-initialized models by ID, then creates runtime models.
     *
     * @param modelConfig  The model configuration
     * @param defaultModel Fallback model if resolution fails
     * @return The resolved model
     */
    public Model resolveModel(final ModelConfig modelConfig,
                              final Model defaultModel) {

        if (Objects.isNull(modelConfig) || Objects.isNull(modelConfig.source())) {
            return defaultModel;
        }

        final var modelId = modelConfig.source().getModelId();
        if (!Objects.isNull(modelId) && !modelId.isBlank()) {
            return resolveByModelId(modelId, defaultModel);
        }

        return createRuntimeModel(modelConfig, defaultModel);
    }

    private Model createRuntimeModel(
                                     final ModelConfig modelConfig,
                                     final Model defaultModel) {

        for (final var factory : modelFactories) {
            if (factory.supports(modelConfig)) {
                try {
                    return factory.createModel(modelConfig);
                }
                catch (Exception e) {
                    throw WorkflowException.propagate(
                                                      WorkflowErrorType.INTERNAL_ERROR,
                                                      e,
                                                      "Failed to create model for provider: " + modelConfig.source()
                                                              .getProvider());
                }
            }
        }

        return defaultModel;
    }

    private Model resolveByModelId(
                                   final String modelId,
                                   final Model defaultModel) {

        return modelRegistry.getModel(modelId).orElse(defaultModel);
    }
}
