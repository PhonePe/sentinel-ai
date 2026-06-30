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

package com.phonepe.sentinelai.workflow.agent.sentinel.tools.factory;

import com.phonepe.sentinelai.workflow.errors.WorkflowErrorType;
import com.phonepe.sentinelai.workflow.errors.WorkflowException;
import com.phonepe.sentinelai.workflow.models.tools.AgentCapabilityType;

import lombok.extern.slf4j.Slf4j;

import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Registry of all {@link ToolFactory} implementations keyed by {@link AgentCapabilityType}.
 *
 * <p><strong>Guice path</strong> — factories contributed via
 * {@code Multibinder<ToolFactory>} in the agent Guice module.</p>
 *
 * <p><strong>SDK path</strong> — constructed directly by the workflow engine builder.</p>
 */
@Slf4j
public class ToolFactoryRegistry {

    private final Map<AgentCapabilityType, ToolFactory> registry;

    public ToolFactoryRegistry(final Set<ToolFactory> factories) {
        this.registry = factories.stream()
                .collect(Collectors.toMap(ToolFactory::getCapabilityType, Function.identity()));
        log.info("Registered {} tool factories: {}", registry.size(), registry.keySet());
    }

    public ToolFactory getFactory(final AgentCapabilityType type) {
        final var factory = registry.get(type);
        if (factory == null) {
            throw WorkflowException.raise(
                                          WorkflowErrorType.INTERNAL_ERROR,
                                          "No ToolFactory registered for capability type: " + type);
        }
        return factory;
    }
}
