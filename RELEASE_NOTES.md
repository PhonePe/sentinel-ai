# Release Notes

## 2.0.0

- Added [`sentinel-ai-workflow`](docs/docs/agent-graph.md) to the BOM. It lets applications run agents, HTTP calls,
  transformations, and custom handlers as nodes in a directed graph.
- Replaced the `sentinel-ai-models-simple-openai` module with `sentinel-ai-models`. The new module provides
  `ConfiguredModel`, a vendor-neutral model implementation for OpenAI API compatible endpoints (Chat Completions and
  Responses protocols) over OkHttp and Jackson. No third-party LLM client SDK is used.
- A model pairs a model name with a `Provider`. The `Provider` owns the base URL, the wire protocol and the
  authentication (`HeaderAuth.bearer`, `HeaderAuth.of`, or a user supplied `OkHttpClient` with interceptors).
- Added `ModelOptions` with tool choice control (`REQUIRED`, `AUTO`, `DEFAULT`), token counting configuration and a
  free-form `extras` JSON node merged into the request body last (extras win) for open-weight server specific fields.
- Added the `RequestTransformer` SPI. Transformers mutate the request body, headers or request after authentication
  and before serialization. Declare them on the `Provider`, on the model, or per run through agent extensions.
- Added `JoltRequestTransformer`, a `RequestTransformer` that applies a chain of Jolt operations to the request body.
  Load the transform list from a typed list, a JSON string or a JSON node.
- Added `ExtraHeadersRequestTransformer`, a `RequestTransformer` that adds fixed headers to every request.
  Declare it on the `Provider` for provider-wide headers or on the model for model-specific headers.
- Added `SessionIdInjectionTransformer`, a `RequestTransformer` that sends the session id of the run to the provider
  as a cache-affinity signal through a header, a JSON pointer to a body location, or both.
- Added `RequestRetryPolicy` with Failsafe based retry for model calls: retry on IOException and HTTP 429/500/502/
  503/504, with `Retry-After` support. The default policy does not retry.
- The final endpoint is the base URL plus the endpoint prefix plus the protocol path. The default prefix is `/v1`
  (`WireProtocol.DEFAULT_ENDPOINT_PREFIX`), so `https://api.openai.com` + `/v1` + `/chat/completions`. Set the
  `endpointPrefix` on the `Provider` for endpoints that do not mount the API under `/v1`: `Provider.NO_ENDPOINT_PREFIX`
  for no prefix, or a custom prefix such as the Azure `/openai/deployments/{deployment}` path.
- Added wire payload logging. The model logs the request JSON, the final response and failed call bodies to the
  dedicated `com.phonepe.sentinelai.models.wire.WIRE` logger at `INFO` level. `WireLoggingMode` controls the level:
  `ON` (default), `FRAMES` (adds every raw stream frame) or `OFF`. The system property `sentinel.wire.logging` or the
  environment variable `SENTINEL_WIRE_LOGGING` overrides the configured mode.

## 1.2.0

- Added multimodal support. User prompts now accept images, audio, and file attachments (`MediaInput`).
- Optimized prompt cache hit rates. Dynamic data is now separated from the system prompt.
- Added deterministic ordering of tool names in extension system prompts.
- Message compactor now handles `GenericText` and `GenericResource` messages.
- Added per-user-message send time with configurable prompt time granularity.
- Fixed and enhanced the stream processing path.
- Improved `FileSystemAgentMemoryStorage` performance with pre-computed vector norms and score-first sort.
- Tool call arguments now default to `{}` when the model sends none.

## 1.1.1

- Added `sentinel-ai-examples` module with a text-to-SQL agent example.
- Added Lucene-based schema vector store with hybrid (keyword and semantic) search.
- Added an SSE-based MCP server for SQLite in the examples.
- Added `sentinel-ai-evals` module. Supports offline evals with embedding and LLM-as-a-judge.
- Added `sentinel-ai-instrumentation-otel` module for OpenTelemetry integration.
- Added `sentinel-ai-filesystem` module for agent file system operations.
- Added `sentinel-ai-reporting` module.
- Added agent skills extension.
- Added in-path and inline message compaction, with compaction events.
- Added a safe tool runner that blocks responses that are too large.
- Added tool retries and timeout support.
- Added OpenAI token counting and usage statistics in agent responses.
- Added input and error events.
- Added disk based message storage and a history store for all messages.
- Added MCP HTTP transport support and fixed the MCP tool runner.
- Added capability to register hand-crafted agents to the registry.
- Added per-agent model and model parameter configuration.
- Added LLM call timeout handling for streaming, with message preservation between retries.
- Fixed a SQL injection vulnerability and other security hotspots.

## 1.1.0

First public release.

- Agents with XML based system prompts and structured output.
- Sync and streaming model calls.
- Tool execution engine with approval callbacks.
- MCP integration through `sentinel-ai-toolbox-mcp`.
- Remote HTTP calls as tools through `sentinel-ai-toolbox-remote-http`.
- Agent memory and session extensions.
- Configured agents from JSON or YAML files.
- Handlebars template support for prompts.
- Output generation through tools for better reliability.
- Validation and retry support.
