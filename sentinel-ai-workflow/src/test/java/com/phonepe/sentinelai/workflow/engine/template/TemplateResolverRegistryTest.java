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

import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Test;

import com.phonepe.sentinelai.core.utils.JsonUtils;
import com.phonepe.sentinelai.workflow.engine.template.handlebars.HandleBarsService;
import com.phonepe.sentinelai.workflow.models.node.TemplateResolverType;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

class TemplateResolverRegistryTest {

    private static final ObjectMapper MAPPER = JsonUtils.createMapper();

    private final HandlebarsTemplateResolver handlebarsResolver = new HandlebarsTemplateResolver(new HandleBarsService(MAPPER),
                                                                                                 MAPPER);
    private final TemplateResolverRegistry registry = new TemplateResolverRegistry(Set.of(handlebarsResolver));

    @Test
    void shouldExposeRegisteredKeys() {
        assertEquals(Set.of(TemplateResolverType.HANDLE_BAR), registry.registeredKeys());
    }

    @Test
    void shouldResolveByType() {
        assertSame(handlebarsResolver, registry.getResolver(TemplateResolverType.HANDLE_BAR));
    }
}
