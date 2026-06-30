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

import com.fasterxml.jackson.annotation.JsonTypeInfo;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

/**
 * Abstract base for workflow nodes backed by a client-provided
 * {@link com.phonepe.sentinelai.workflow.engine.node.executors.CustomNodeHandler}.
 * <p>
 * The {@code customType} field acts as both the handler-dispatch key and the Jackson
 * type discriminator. Clients must subclass this class, annotate it with
 * {@code @JsonTypeName("their-type")}, and register the subtype with the ObjectMapper
 * (e.g. via {@code mapper.registerSubtypes(SlackNode.class)} or a Jackson {@code Module}).
 * <p>
 * Example client subclass:
 * <pre>{@code
 * @JsonTypeName("slack-notify")
 *
 * @Data
 * @SuperBuilder
 * @NoArgsConstructor
 * @AllArgsConstructor
 * @EqualsAndHashCode(callSuper = true)
 *                              public class SlackCustomNode extends CustomNode {
 *                              private String channel;
 *                              private String template;
 *                              }
 *                              }</pre>
 *                              <p>
 *                              JSON example:
 *                              <pre>{@code
 * {
 *   "type": "CUSTOM",
 *   "customType": "slack-notify",
 *   "channel": "#alerts",
 *   "template": "..."
 *                              }
 *                              }</pre>
 */
@Data
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@JsonTypeInfo(
        use = JsonTypeInfo.Id.NAME, include = JsonTypeInfo.As.EXISTING_PROPERTY, property = "customType", visible = true
)
public abstract class CustomNode extends WorkflowNode {

    /**
     * Client-defined sub-type string. Serves as:
     * <ol>
     * <li>The Jackson type discriminator — must match the {@code @JsonTypeName} on the
     * concrete subclass.</li>
     * <li>The handler-dispatch key — must match
     * {@code CustomNodeHandler#getCustomType()} for the intended executor.</li>
     * </ol>
     */
    @NotBlank
    private String customType;
}
