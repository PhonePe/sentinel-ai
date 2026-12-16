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

/**
 * HTTP methods supported by the HTTP execution layer.
 * Used by both workflow HTTP nodes and agent HTTP tools.
 */
public enum HttpMethod {
    /**
     * GET - Retrieve data
     */
    GET,

    /**
     * POST - Create new resource
     */
    POST,

    /**
     * PUT - Update/replace resource
     */
    PUT,

    /**
     * PATCH - Partially update resource
     */
    PATCH,

    /**
     * DELETE - Remove resource
     */
    DELETE,

    /**
     * HEAD - Retrieve headers only
     */
    HEAD;

    /**
     * Check if this method supports a request body
     */
    public boolean supportsBody() {
        return POST.equals(this) || PUT.equals(this) || PATCH.equals(this);
    }
}
