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

package com.phonepe.sentinelai.workflow.agent.sentinelagent;

import com.phonepe.sentinelai.configuredagents.ConfiguredAgent;
import com.phonepe.sentinelai.core.agent.AgentExtension;
import com.phonepe.sentinelai.workflow.models.plugin.AgentPluginConfig;

/**
 * Creates a fresh Sentinel extension for a configured workflow agent.
 */
@FunctionalInterface
public interface SentinelAgentExtensionSupplier {

    AgentExtension<String, String, ConfiguredAgent.RootAgent> create(AgentPluginConfig config);
}
