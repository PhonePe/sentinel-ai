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

import lombok.Builder;

import java.time.Duration;
import java.util.Map;

/**
 * Model settings for controlling AI model behavior.
 * This class mirrors Sentinel's ModelSettings for seamless one-to-one transformation.
 *
 * @param topP              defines the probabilistic sum of tokens that should be considered for each
 *                          subsequent token. Range: 0-1. So 0.1 means only the tokens comprising the top
 *                          10% probability mass are considered. You should either alter
 *                          {@code temperature} or {@code topP}, but not both.
 * @param seed              seed for random number generator. Can be used to make output more predictable.
 * @param timeout           timeout for calls
 * @param maxTokens         maximum number of tokens to generate
 * @param logitBias         map of logit bias for tokens. Controls the likelihood of tokens being generated.
 * @param temperature       amount of randomness to inject in output. Varies from model to model.
 *                          Lower generally means more predictable output.
 * @param presencePenalty   penalty for adding new tokens to the output based on if they have already
 *                          appeared in the output so far.
 * @param frequencyPenalty  penalty for adding new tokens to the output based on how many times they
 *                          have appeared in the output so far.
 * @param parallelToolCalls whether to call tools in parallel tool calls or not
 * @param disableTools       disable tool execution for this model call
 */
@Builder
public record ModelSettings(
        Float topP,
        Integer seed,
        Duration timeout,
        Integer maxTokens,
        Map<String, Integer> logitBias,
        Float temperature,
        Float presencePenalty,
        Float frequencyPenalty,
        Boolean parallelToolCalls,
        Boolean disableTools
) {

}
