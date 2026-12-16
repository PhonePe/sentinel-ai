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

package com.phonepe.sentinelai.workflow.engine.node.executors;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import com.phonepe.sentinelai.workflow.engine.node.models.NodeExecutionContext;
import com.phonepe.sentinelai.workflow.engine.template.TemplateResolverRegistry;
import com.phonepe.sentinelai.workflow.engine.utils.WorkflowExecutionContextUtils;
import com.phonepe.sentinelai.workflow.errors.WorkflowErrorType;
import com.phonepe.sentinelai.workflow.errors.WorkflowException;
import com.phonepe.sentinelai.workflow.models.NodeExecutionData;
import com.phonepe.sentinelai.workflow.models.node.NodeType;
import com.phonepe.sentinelai.workflow.models.node.TransformNode;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Executor for data transformation nodes. Resolves a
 * {@link com.phonepe.sentinelai.workflow.models.node.ResolvableTemplate} via the registered resolver to
 * produce the output JSON.
 */
@Slf4j
@RequiredArgsConstructor
public class TransformNodeExecutor implements NodeExecutor {

    private static final NodeType NODE_TYPE = NodeType.TRANSFORM;
    private final TemplateResolverRegistry resolverRegistry;
    private final ObjectMapper mapper;

    @Override
    public NodeExecutionData<JsonNode> execute(final NodeExecutionContext context) {

        if (!(context.getNode() instanceof TransformNode transformNode)) {
            throw WorkflowException.raise(WorkflowErrorType.INTERNAL_ERROR,
                                          "Expected TransformNode but got: " + context.getNode().getClass());
        }

        final var bodyTemplate = transformNode.getBodyTemplate();

        if (bodyTemplate == null) {
            return NodeExecutionData.<JsonNode>builder()
                    .data(mapper.createObjectNode())
                    .build();
        }

        final var evalContext = WorkflowExecutionContextUtils.buildEvaluationContext(context, mapper);
        final var resolver = resolverRegistry.getResolver(bodyTemplate.getResolverType());
        final var result = resolver.resolve(bodyTemplate, evalContext);

        return NodeExecutionData.<JsonNode>builder()
                .data(result)
                .build();
    }

    @Override
    public NodeType getNodeType() {

        return NODE_TYPE;
    }
}
