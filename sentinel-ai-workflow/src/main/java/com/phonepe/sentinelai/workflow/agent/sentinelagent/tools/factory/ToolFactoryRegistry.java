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

package com.phonepe.sentinelai.workflow.agent.sentinelagent.tools.factory;

import com.phonepe.sentinelai.workflow.errors.WorkflowErrorType;
import com.phonepe.sentinelai.workflow.framework.Registry;
import com.phonepe.sentinelai.workflow.models.tools.AgentCapabilityType;

import java.util.Set;

/**
 * Registry of all {@link ToolFactory} implementations keyed by {@link AgentCapabilityType}.
 *
 * <p><strong>Guice path</strong> — factories contributed via
 * {@code Multibinder<ToolFactory>} in the agent Guice module.</p>
 *
 * <p><strong>SDK path</strong> — constructed directly by the workflow engine builder.</p>
 */
public class ToolFactoryRegistry extends Registry<AgentCapabilityType, ToolFactory> {

    public ToolFactoryRegistry(final Set<ToolFactory> factories) {
        super(factories,
              ToolFactory::getCapabilityType,
              WorkflowErrorType.INTERNAL_ERROR,
              type -> "No ToolFactory registered for capability type: " + type);
    }

    public ToolFactory getFactory(final AgentCapabilityType type) {
        return get(type);
    }
}
