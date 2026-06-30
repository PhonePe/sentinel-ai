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

import com.phonepe.sentinelai.workflow.errors.WorkflowErrorType;
import com.phonepe.sentinelai.workflow.errors.WorkflowException;
import com.phonepe.sentinelai.workflow.models.node.TemplateResolverType;

import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Registry for resolving {@link TemplateResolver} by {@link TemplateResolverType}.
 */
public class TemplateResolverRegistry {

    private final Map<TemplateResolverType, TemplateResolver> resolversByType;

    public TemplateResolverRegistry(final Set<TemplateResolver> resolvers) {

        this.resolversByType = resolvers.stream()
                .collect(Collectors.toMap(TemplateResolver::type, Function.identity()));
    }

    public TemplateResolver getResolver(final TemplateResolverType type) {

        final var resolver = resolversByType.get(type);
        if (Objects.isNull(resolver)) {
            throw WorkflowException.raise(WorkflowErrorType.TEMPLATE_RESOLUTION_FAILURE,
                                          "No template resolver registered for type: " + type);
        }
        return resolver;
    }
}
