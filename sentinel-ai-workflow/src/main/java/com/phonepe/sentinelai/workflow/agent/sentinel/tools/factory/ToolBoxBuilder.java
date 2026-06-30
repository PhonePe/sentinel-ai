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

import com.phonepe.sentinelai.core.tools.ToolBox;
import com.phonepe.sentinelai.workflow.models.tools.AgentCapabilityConfig;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Builds toolboxes from agent capability configs by delegating to the
 * per-type {@link ToolFactory} looked up in the {@link ToolFactoryRegistry}.
 */
@Slf4j
@RequiredArgsConstructor
public class ToolBoxBuilder {

    private static final String NO_CAPABILITIES_LOG = "No capabilities configured, returning empty toolbox list";
    private static final String BUILDING_TOOLBOXES_LOG = "Building toolboxes from {} capability configurations";

    private final ToolFactoryRegistry toolFactoryRegistry;

    public List<ToolBox> buildToolBoxes(final List<AgentCapabilityConfig> capabilities) {

        if (Objects.isNull(capabilities) || capabilities.isEmpty()) {
            log.debug(NO_CAPABILITIES_LOG);
            return List.of();
        }

        log.info(BUILDING_TOOLBOXES_LOG, capabilities.size());

        return capabilities.stream()
                .flatMap(cap -> buildToolBox(cap).stream())
                .toList();
    }

    private Optional<ToolBox> buildToolBox(final AgentCapabilityConfig config) {

        final var factory = toolFactoryRegistry.getFactory(config.getType());
        final var tools = factory.createTools(config);
        if (tools.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(ToolBoxFactory.createSimpleToolBox(factory.toolBoxName(config), tools));
    }
}
