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

import com.fasterxml.jackson.annotation.JsonTypeName;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

/**
 * Resolvable template backed by the Handlebars engine.
 * The {@code template} field contains a Handlebars template string
 * that may use the {@code jmespath} helper for path resolution.
 */
@Data
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@JsonTypeName("HANDLE_BAR")
@EqualsAndHashCode(callSuper = true)
public class HandlebarsTemplate extends ResolvableTemplate {

    /**
     * Handlebars template string, e.g.
     * {@code {"price": {{jmespath "node.Http.data.price"}}, "currency": "USD"}}
     */
    @NotBlank
    private String template;

    @Override
    public TemplateResolverType getResolverType() {

        return TemplateResolverType.HANDLE_BAR;
    }
}
