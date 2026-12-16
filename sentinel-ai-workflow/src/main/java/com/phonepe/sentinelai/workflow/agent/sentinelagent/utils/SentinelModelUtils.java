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

package com.phonepe.sentinelai.workflow.agent.sentinelagent.utils;

import com.phonepe.sentinelai.configuredagents.ModelConfiguration;
import com.phonepe.sentinelai.core.model.ModelSettings;
import com.phonepe.sentinelai.core.model.OutputGenerationMode;
import com.phonepe.sentinelai.workflow.models.model.ModelConfig;

import lombok.experimental.UtilityClass;

import java.util.Objects;

@UtilityClass
public class SentinelModelUtils {

    public ModelConfiguration toSentinelModelConfiguration(final ModelConfig modelConfig) {
        final var builder = ModelConfiguration.builder()
                .name(modelConfig.source().getName());

        if (!Objects.isNull(modelConfig.settings())) {
            builder.settings(toSentinelModelSettings(modelConfig.settings()));
        }
        if (!Objects.isNull(modelConfig.outputGenerationMode())) {
            builder.outputGenerationMode(toSentinelOutputGenerationMode(modelConfig.outputGenerationMode()));
        }
        return builder.build();
    }

    /**
     * One-to-one transformation from workflow ModelSettings to Sentinel ModelSettings
     */
    public ModelSettings toSentinelModelSettings(
                                                 final com.phonepe.sentinelai.workflow.models.model.ModelSettings workflowSettings) {
        return com.phonepe.sentinelai.core.model.ModelSettings.builder()
                .maxTokens(workflowSettings.maxTokens())
                .temperature(workflowSettings.temperature())
                .topP(workflowSettings.topP())
                .timeout(workflowSettings.timeout())
                .parallelToolCalls(workflowSettings.parallelToolCalls())
                .seed(workflowSettings.seed())
                .presencePenalty(workflowSettings.presencePenalty())
                .frequencyPenalty(workflowSettings.frequencyPenalty())
                .logitBias(workflowSettings.logitBias())
                .disableTools(workflowSettings.disableTools())
                .build();
    }

    /**
     * One-to-one transformation from workflow OutputGenerationMode to Sentinel OutputGenerationMode
     */
    public OutputGenerationMode toSentinelOutputGenerationMode(
                                                               final com.phonepe.sentinelai.workflow.models.node.OutputGenerationMode workflowMode) {
        return switch (workflowMode) {
            case TOOL_BASED -> com.phonepe.sentinelai.core.model.OutputGenerationMode.TOOL_BASED;
            case STRUCTURED_OUTPUT -> com.phonepe.sentinelai.core.model.OutputGenerationMode.STRUCTURED_OUTPUT;
        };
    }

}
