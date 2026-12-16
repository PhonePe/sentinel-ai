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
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

/**
 * Abstract base for client-provided {@link CustomNode} configuration.
 * <p>
 * The {@code configType} field acts as both the handler-dispatch key and the Jackson
 * type discriminator. Clients must subclass this class, annotate it with
 * {@code @JsonTypeName("their-type")}, and register the subtype with the ObjectMapper
 * (e.g. via {@code mapper.registerSubtypes(SlackNodeConfig.class)} or a Jackson {@code Module}).
 * <p>
 * Example client subclass:
 * <pre>{@code
 * &#64;JsonTypeName("slack-notify")
 * &#64;Data
 * &#64;SuperBuilder
 * &#64;NoArgsConstructor
 * &#64;EqualsAndHashCode(callSuper = true)
 * public class SlackNodeConfig extends CustomNodeConfig {
 *     private String channel;
 * }
 * }</pre>
 */
@Data
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@JsonTypeInfo(
        use = JsonTypeInfo.Id.NAME, include = JsonTypeInfo.As.EXISTING_PROPERTY, property = "configType", visible = true
)
public abstract class CustomNodeConfig {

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
    private String configType;
}
