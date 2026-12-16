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

import lombok.Getter;

/**
 * Enumeration of all supported workflow node types.
 * Each type corresponds to a concrete WorkflowNode implementation.
 */
@Getter
public enum NodeType {

    /**
     * Agent node - executes Sentinel-AI agents
     */
    AGENT,

    /**
     * HTTP node - makes HTTP requests to external APIs
     */
    HTTP,

    /**
     * Transform node - performs data transformations
     */
    TRANSFORM,

    /**
     * Custom node - client-provided executor implementations registered at startup
     */
    CUSTOM
}
