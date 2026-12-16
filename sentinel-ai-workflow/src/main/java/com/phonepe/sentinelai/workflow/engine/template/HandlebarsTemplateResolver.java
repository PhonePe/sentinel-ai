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

package com.phonepe.sentinelai.workflow.engine.template;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.jknack.handlebars.JsonNodeValueResolver;

import com.phonepe.sentinelai.workflow.engine.template.handlebars.HandleBarsService;
import com.phonepe.sentinelai.workflow.models.node.HandlebarsTemplate;
import com.phonepe.sentinelai.workflow.models.node.ResolvableTemplate;
import com.phonepe.sentinelai.workflow.models.node.TemplateResolverType;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Resolves a {@link HandlebarsTemplate} by rendering the Handlebars template against the evaluation
 * context and parsing the result back to {@link JsonNode}.
 */
@Slf4j
@RequiredArgsConstructor
public class HandlebarsTemplateResolver implements TemplateResolver {

    private final HandleBarsService handleBarsService;
    private final ObjectMapper mapper;

    @Override
    public JsonNode resolve(final ResolvableTemplate template, final JsonNode evaluationContext) {

        final var hbTemplate = (HandlebarsTemplate) template;
        final var rendered = handleBarsService.transform(
                                                         JsonNodeValueResolver.INSTANCE,
                                                         hbTemplate.getTemplate(),
                                                         evaluationContext);

        if (rendered.isBlank()) {
            return mapper.createObjectNode();
        }

        try {
            return mapper.readTree(rendered);
        }
        catch (final Exception e) {
            log.debug("Rendered template is not JSON, wrapping as TextNode: {}", rendered);
            return mapper.getNodeFactory().textNode(rendered);
        }
    }

    @Override
    public TemplateResolverType type() {

        return TemplateResolverType.HANDLE_BAR;
    }
}
