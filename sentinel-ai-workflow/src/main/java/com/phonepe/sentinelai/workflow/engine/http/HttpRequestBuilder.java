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

package com.phonepe.sentinelai.workflow.engine.http;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.apache.commons.lang3.StringUtils;

import com.phonepe.sentinelai.workflow.models.node.HttpRequestSpec;
import com.phonepe.sentinelai.workflow.models.plugin.HttpPluginConfig;

import lombok.experimental.UtilityClass;
import lombok.extern.slf4j.Slf4j;

import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Unified HTTP request builder that converts HttpPluginConfig into HttpRequestSpec.
 * <p>
 * Works with the composition model:
 * - HttpPluginConfig: Standalone model for HTTP nodes and HTTP tools
 * - HttpToolDefinition: Composition model (HAS-A HttpPluginConfig + tool metadata)
 */
@Slf4j
@UtilityClass
public class HttpRequestBuilder {

    private static final String DEFAULT_CONTENT_TYPE = "application/json";
    private static final String EMPTY_STRING = "";
    private static final String EMPTY_JSON_BODY = "{}";
    private static final String URL_PLACEHOLDER_PREFIX = "{";
    private static final String URL_PLACEHOLDER_SUFFIX = "}";
    private static final String BODY_PLACEHOLDER_PREFIX = "{{";
    private static final String BODY_PLACEHOLDER_SUFFIX = "}}";
    private static final String REQUEST_BODY_ERROR_LOG = "Error building request body";

    /**
     * Build HttpRequestSpec from HttpPluginConfig (used by HttpNodeExecutor). Note: spec.url stores
     * relative path here and is resolved later.
     *
     * @param config HTTP configuration
     * @return HTTP request specification
     */
    public HttpRequestSpec fromHttpPluginConfig(final HttpPluginConfig config) {
        final var requestSpec = config.requestSpec();
        return requestSpec.toBuilder()
                .contentType(Objects.isNull(requestSpec.contentType())
                        ? DEFAULT_CONTENT_TYPE
                        : requestSpec.contentType())
                .build();
    }

    /**
     * Build HttpRequestSpec from HttpPluginConfig with dynamic arguments (used by agent HTTP tools).
     * <p>
     * For tools, HttpPluginConfig.requestSpec.url can contain path placeholders. Arguments are
     * substituted into path and body templates.
     *
     * @param config HTTP configuration (path may contain {param} placeholders)
     * @param args   Tool arguments (for URL/body substitution)
     * @param mapper Jackson mapper used to serialize the request body when no template is supplied
     * @return HTTP request specification
     */
    public HttpRequestSpec fromHttpPluginConfigWithArgs(
                                                        final HttpPluginConfig config,
                                                        final JsonNode args,
                                                        final ObjectMapper mapper) {

        final var requestSpec = config.requestSpec();

        final var path = expandUrlTemplate(requestSpec.url(), args);

        final var body = requestSpec.supportsBody()
                ? buildRequestBody(requestSpec.body(), args, mapper)
                : null;

        return requestSpec.toBuilder()
                .url(path)
                .body(body)
                .contentType(Objects.isNull(requestSpec.contentType())
                        ? DEFAULT_CONTENT_TYPE
                        : requestSpec.contentType())
                .build();
    }

    /**
     * Build request body from template and arguments.
     *
     * @param bodyTemplate Body template (may contain {{param}} placeholders)
     * @param args         Arguments to substitute
     * @param mapper       Jackson mapper used to serialize the args when no template is supplied
     * @return Request body string
     */
    private String buildRequestBody(final String bodyTemplate, final JsonNode args, final ObjectMapper mapper) {
        try {
            if (!StringUtils.isBlank(bodyTemplate)) {
                return expandTemplate(bodyTemplate, args);
            }
            return mapper.writeValueAsString(args);
        }
        catch (final Exception e) {
            log.error(REQUEST_BODY_ERROR_LOG, e);
            return EMPTY_JSON_BODY;
        }
    }

    /**
     * Expand template string by replacing {{param}} placeholders with argument values. Used internally for
     * agent HTTP tools where argument values are typically simple strings.
     *
     * @param template Template string
     * @param args     Arguments
     * @return Expanded string
     */
    private String expandTemplate(final String template, final JsonNode args) {
        final var expanded = new AtomicReference<>(template);

        final var fields = args.fields();
        while (fields.hasNext()) {
            final var entry = fields.next();
            final var placeholder = BODY_PLACEHOLDER_PREFIX + entry.getKey() + BODY_PLACEHOLDER_SUFFIX;
            expanded.set(expanded.get().replace(placeholder, entry.getValue().asText()));
        }

        return expanded.get();
    }

    /**
     * Expand URL template by replacing {param} placeholders with argument values.
     *
     * @param urlTemplate URL template (may contain {param} placeholders)
     * @param args        Arguments to substitute
     * @return URL with substituted parameters
     */
    private String expandUrlTemplate(final String urlTemplate, final JsonNode args) {
        if (Objects.isNull(urlTemplate)) {
            return EMPTY_STRING;
        }

        if (Objects.isNull(args)) {
            return urlTemplate;
        }

        final var expandedUrl = new AtomicReference<>(urlTemplate);

        final var fields = args.fields();
        while (fields.hasNext()) {
            final var entry = fields.next();
            final var placeholder = URL_PLACEHOLDER_PREFIX + entry.getKey() + URL_PLACEHOLDER_SUFFIX;
            final var current = expandedUrl.get();
            if (current.contains(placeholder)) {
                expandedUrl.set(current.replace(placeholder, entry.getValue().asText()));
            }
        }

        return expandedUrl.get();
    }
}
