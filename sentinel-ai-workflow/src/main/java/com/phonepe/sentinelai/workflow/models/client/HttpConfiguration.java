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

package com.phonepe.sentinelai.workflow.models.client;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * HTTP configuration details for a client.
 * Contains connection and service discovery information.
 *
 * @param host               host address of the client service
 * @param port               port number of the client service
 * @param secure             whether the connection uses HTTPS (true) or HTTP (false)
 * @param usingRegistry      whether this client uses service registry for discovery
 * @param serviceComponentId component service ID for service discovery
 */
public record HttpConfiguration(
        String host,
        Integer port,
        @JsonProperty(defaultValue = "false") boolean secure,
        @JsonProperty(defaultValue = "false") boolean usingRegistry,
        String serviceComponentId
) {

}
