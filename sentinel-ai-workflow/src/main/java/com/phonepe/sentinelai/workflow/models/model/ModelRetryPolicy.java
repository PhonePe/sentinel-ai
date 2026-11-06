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

import com.phonepe.sentinelai.models.RequestRetryPolicy;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import lombok.Builder;

import java.time.Duration;
import java.util.Set;

/**
 * JSON/YAML-friendly retry configuration for model HTTP requests.
 */
@Builder
public record ModelRetryPolicy(
        @Min(1) Integer maxAttempts,
        Set<@Min(100) Integer> retryOnStatus,
        Duration initialDelay,
        Duration maxDelay,
        @DecimalMin("1.0") Double delayFactor,
        Boolean honorRetryAfter
) {

    public RequestRetryPolicy toRequestRetryPolicy() {
        final var builder = RequestRetryPolicy.builder();
        if (maxAttempts != null) {
            builder.maxAttempts(maxAttempts);
        }
        if (retryOnStatus != null) {
            builder.retryOnStatus(retryOnStatus);
        }
        if (initialDelay != null) {
            builder.initialDelay(initialDelay);
        }
        if (maxDelay != null) {
            builder.maxDelay(maxDelay);
        }
        if (delayFactor != null) {
            builder.delayFactor(delayFactor);
        }
        if (honorRetryAfter != null) {
            builder.honorRetryAfter(honorRetryAfter);
        }
        return builder.build();
    }
}
