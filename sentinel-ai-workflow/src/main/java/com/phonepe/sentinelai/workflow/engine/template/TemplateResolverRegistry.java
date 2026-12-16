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
import com.phonepe.sentinelai.workflow.framework.Registry;
import com.phonepe.sentinelai.workflow.models.node.TemplateResolverType;

import java.util.Set;

/**
 * Registry for resolving {@link TemplateResolver} by {@link TemplateResolverType}.
 */
public class TemplateResolverRegistry extends Registry<TemplateResolverType, TemplateResolver> {

    public TemplateResolverRegistry(final Set<TemplateResolver> resolvers) {
        super(resolvers,
              TemplateResolver::type,
              WorkflowErrorType.TEMPLATE_RESOLUTION_FAILURE,
              type -> "No template resolver registered for type: " + type);
    }

    public TemplateResolver getResolver(final TemplateResolverType type) {
        return get(type);
    }
}
