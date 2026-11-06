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

import org.apache.commons.lang3.StringUtils;

import com.phonepe.sentinelai.core.model.Model;
import com.phonepe.sentinelai.workflow.errors.WorkflowErrorType;
import com.phonepe.sentinelai.workflow.errors.WorkflowException;
import com.phonepe.sentinelai.workflow.models.model.ModelConfig;

import lombok.extern.slf4j.Slf4j;

import java.util.Objects;
import java.util.Set;

/**
 * Registry that routes model creation to the appropriate factory based on provider.
 * Supports both pre-initialized models (by ID) and runtime model creation.
 */
@Slf4j
public record ModelFactoryRegistry(
        ModelRegistry modelRegistry,
        Set<WorkflowModelFactory> modelFactories
) {

    /**
     * Resolve a model from configuration.
     * First checks for pre-initialized models by ID, then creates runtime models.
     *
     * @param modelConfig  The model configuration
     * @param defaultModel Model used when no model configuration is supplied
     * @return The resolved model
     */
    public Model resolveModel(final ModelConfig modelConfig,
                              final Model defaultModel) {

        if (Objects.isNull(modelConfig) || Objects.isNull(modelConfig.source())) {
            return defaultModel;
        }

        if (StringUtils.isNotBlank(modelConfig.source().getModelId())) {
            return resolveByModelId(modelConfig.source().getModelId());
        }

        return createModel(modelConfig);
    }

    private Model createModel(final ModelConfig modelConfig) {

        for (final var factory : modelFactories) {
            if (factory.supports(modelConfig)) {
                try {
                    return factory.createModel(modelConfig);
                }
                catch (WorkflowException e) {
                    throw e;
                }
                catch (IllegalArgumentException e) {
                    throw WorkflowException.propagate(WorkflowErrorType.INVALID_INPUT,
                                                      e,
                                                      "Invalid model configuration: " + e.getMessage());
                }
                catch (Exception e) {
                    throw WorkflowException.propagate(
                                                      WorkflowErrorType.INTERNAL_ERROR,
                                                      e,
                                                      "Failed to create model for provider: " + modelConfig.source()
                                                              .getProvider()
                    );
                }
            }
        }

        throw WorkflowException.raise(WorkflowErrorType.INVALID_INPUT,
                                      "No model factory supports provider: " + modelConfig.source()
                                              .getProvider());
    }

    private Model resolveByModelId(final String modelId) {

        return modelRegistry.getModel(modelId)
                .orElseThrow(() -> WorkflowException.raise(WorkflowErrorType.INVALID_INPUT,
                                                           "No registered model found for ID: " + modelId));
    }
}
