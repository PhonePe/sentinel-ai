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

package com.phonepe.sentinelai.workflow.models.model;

import com.phonepe.sentinelai.models.openai.ChatCompletionsProtocol;
import com.phonepe.sentinelai.models.openai.ResponsesProtocol;
import com.phonepe.sentinelai.models.wire.WireProtocol;

/**
 * Wire protocol selected for a runtime-created model.
 */
public enum ModelProtocol {
    CHAT_COMPLETIONS,
    RESPONSES;

    public WireProtocol toWireProtocol() {
        return switch (this) {
            case CHAT_COMPLETIONS -> new ChatCompletionsProtocol();
            case RESPONSES -> new ResponsesProtocol();
        };
    }
}
