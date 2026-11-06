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
import com.phonepe.sentinelai.core.tools.ToolBox;

import lombok.experimental.UtilityClass;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@UtilityClass
public class ToolBoxFactory {

    public ToolBox createSimpleToolBox(final String name, final List<ExecutableTool> tools) {
        return new ToolBox() {
            @Override
            public String name() {
                return name;
            }

            @Override
            public Map<String, ExecutableTool> tools() {
                return tools.stream()
                        .collect(Collectors.toMap(
                                                  tool -> tool.getToolDefinition().getId(),
                                                  tool -> tool
                        ));
            }
        };
    }
}
