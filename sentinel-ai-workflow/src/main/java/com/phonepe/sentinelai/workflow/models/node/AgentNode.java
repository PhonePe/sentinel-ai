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

package com.phonepe.sentinelai.workflow.models.node;

import com.phonepe.sentinelai.workflow.models.plugin.AgentPluginConfig;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

/**
 * Workflow node that executes a Kargo agent.
 *
 * <p>{@code bodyTemplate} lives here — not inside {@link AgentPluginConfig} — because
 * it is a workflow-execution concern: it binds prior node outputs into this agent's
 * input. {@link AgentPluginConfig} is reused for agent-as-tool definitions where
 * body templates are irrelevant.</p>
 */
@Data
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class AgentNode extends WorkflowNode {

    /**
     * Agent configuration (prompt, model, capabilities, schemas).
     */
    @Valid
    @NotNull
    private AgentPluginConfig config;

    /**
     * Template that builds the agent's input from prior node outputs.
     * Optional — when absent the agent receives an empty input payload.
     */
    @Valid
    private ResolvableTemplate bodyTemplate;
}
