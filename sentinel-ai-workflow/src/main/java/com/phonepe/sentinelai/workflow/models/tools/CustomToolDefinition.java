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

package com.phonepe.sentinelai.workflow.models.tools;

import com.fasterxml.jackson.annotation.JsonTypeInfo;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

/**
 * Abstract base for client-provided custom tool definitions.
 * <p>
 * The {@code customType} field acts as both the handler-dispatch key and the Jackson
 * type discriminator. Clients must subclass this class, annotate it with
 * {@code @JsonTypeName("their-type")}, and register the subtype with the ObjectMapper
 * (e.g. via {@code mapper.registerSubtypes(SlackToolDefinition.class)} or a Jackson
 * {@code Module}).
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
 *                              public class SlackToolDefinition extends CustomToolDefinition {
 *                              private String workspaceId;
 *                              }
 *                              }</pre>
 *                              <p>
 *                              JSON example (inside an agent capability):
 *                              <pre>{@code
 * {
 *   "type": "CUSTOM",
 *   "tools": [
 *     {
 *       "name": "slack-notify",
 *       "description": "Posts a Slack message",
 *       "customType": "slack-notify",
 *       "workspaceId": "T12345",
 *       "parameters":       {
 *                              "message": { "type": "STRING", "description": "Message to send", "required": true }
 *                              }
 *                              }
 *                              ]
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
public abstract class CustomToolDefinition extends BaseToolDefinition {

    /**
     * Client-defined sub-type string. Serves as:
     * <ol>
     * <li>The Jackson type discriminator — must match the {@code @JsonTypeName} on the
     * concrete subclass.</li>
     * <li>The handler-dispatch key — must match
     * {@code CustomToolHandler#getCustomType()} for the intended handler.</li>
     * </ol>
     */
    @NotBlank
    private String customType;
}
