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

package com.phonepe.sentinelai.workflow.agent.sentinelagent.model;

import com.phonepe.sentinelai.core.model.Model;
import com.phonepe.sentinelai.workflow.models.model.ModelConfig;

/**
 * Factory interface for creating models from workflow configuration.
 * Each provider integration (OpenAI, Azure OpenAI, Anthropic) should implement this interface.
 */
public interface WorkflowModelFactory {

    /**
     * Create a model from configuration.
     *
     * @param modelConfig The model configuration from workflow
     * @return The created model instance
     */
    Model createModel(ModelConfig modelConfig);

    /**
     * Check if this factory can handle the given configuration.
     *
     * @param modelConfig The model configuration
     * @return true if this factory can create a model from this config
     */
    boolean supports(ModelConfig modelConfig);
}
