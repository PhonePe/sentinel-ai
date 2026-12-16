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

import com.phonepe.sentinelai.core.tools.ExecutableTool;
import com.phonepe.sentinelai.workflow.models.tools.AgentCapabilityConfig;
import com.phonepe.sentinelai.workflow.models.tools.AgentCapabilityType;

import java.util.List;

/**
 * Single abstraction for all per-capability-type tool knowledge.
 * Each implementation handles one {@link AgentCapabilityType} and knows:
 * <ul>
 * <li>Which capability type it supports ({@link #getCapabilityType()}).</li>
 * <li>What to name the resulting toolbox ({@link #toolBoxName(AgentCapabilityConfig)}).</li>
 * <li>How to build executable tools from its config ({@link #createTools(AgentCapabilityConfig)}).</li>
 * <li>How to clear its cached tools ({@link #clearCache()}).</li>
 * </ul>
 */
public interface ToolFactory {

    void clearCache();

    List<ExecutableTool> createTools(AgentCapabilityConfig config);

    AgentCapabilityType getCapabilityType();

    String toolBoxName(AgentCapabilityConfig config);
}
