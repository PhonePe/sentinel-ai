---
title: Agent Graph
description: Building and executing graph-based agent workflows in Sentinel AI
---

# Agent Graph

The `sentinel-ai-workflow` module orchestrates agents and deterministic operations as a directed graph. Each node
performs one task, while edges control which node runs next. A workflow can combine model-backed agents, HTTP calls,
data transformations, and application-specific handlers.

```mermaid
flowchart LR
    Input --> Extract[Extract request]
    Extract --> Agent[Agent]
    Agent -->|approved| Notify[HTTP notification]
    Agent -->|rejected| End[Transform result]
```

## Dependency

Add the workflow module to your project. When using the Sentinel AI BOM, the version is managed for you.

```xml
<dependency>
    <groupId>com.phonepe.sentinel-ai</groupId>
    <artifactId>sentinel-ai-workflow</artifactId>
</dependency>
```

## Graph structure

A `WorkflowGraph` is the reusable workflow definition. It contains:

| Field | Description |
|---|---|
| `templateId` | Stable identifier for the workflow definition |
| `name` and `description` | Human-readable workflow metadata |
| `active` | Whether the definition is enabled by the hosting application |
| `version` | Optional definition version |
| `nodes` | Operations available in the workflow |
| `edges` | Directed connections between nodes |
| `entryNodeId` | ID of the first node to execute |
| `createdAt` and `updatedAt` | Definition timestamps in epoch milliseconds |

Node IDs must be unique and contain only lowercase letters, numbers, hyphens, and underscores.
The engine validates graph structure before starting execution: at least one node, a valid entry node, valid
edge endpoints, and bounded back-edges are required. The hosting application is responsible for enforcing
`active`, loading the intended graph version, validating provider/plugin settings, and managing secrets.

### Node types

| Type | Class | Purpose |
|---|---|---|
| `AGENT` | `AgentNode` | Runs a Sentinel AI agent with a prompt, model, schemas, and tools |
| `HTTP` | `HttpNode` | Calls an HTTP endpoint |
| `TRANSFORM` | `TransformNode` | Produces JSON using a resolvable template |
| `CUSTOM` | `CustomNode` | Delegates execution to an application-provided handler |

## Create and execute a graph

The following graph transforms its input and passes the result to a second node.

```java
final var mapper = JsonUtils.createMapper();

final var prepare = TransformNode.builder()
        .id("prepare")
        .displayName("Prepare input")
        .type(NodeType.TRANSFORM)
        .bodyTemplate(HandlebarsTemplate.builder()
                .template("""
                        {"name": {{json "node.__input__.json.name"}} }
                        """)
                .build())
        .build();

final var greet = TransformNode.builder()
        .id("greet")
        .displayName("Create greeting")
        .type(NodeType.TRANSFORM)
        .bodyTemplate(HandlebarsTemplate.builder()
                .template("""
                        {"message": "Hello {{jmespath "node.prepare.json.name"}}"}
                        """)
                .build())
        .build();

final var graph = WorkflowGraph.builder()
        .templateId("greeting-workflow")
        .name("Greeting workflow")
        .description("Builds a greeting from the supplied name")
        .active(true)
        .version(1)
        .entryNodeId("prepare")
        .nodes(List.of(prepare, greet))
        .edges(List.of(WorkflowEdge.builder()
                .fromNodeId("prepare")
                .toNodeId("greet")
                .build()))
        .createdAt(System.currentTimeMillis())
        .updatedAt(System.currentTimeMillis())
        .build();

final var engine = WorkflowEngine.builder()
        .objectMapper(mapper)
        .build();

final var input = NodeExecutionData.builder()
        .data(mapper.readTree("""
                {"name": "Sentinel"}
                """))
        .build();

final var execution = engine.execute(graph, input);
final var greeting = execution.getContext()
        .getNodeOutputs()
        .get("greet")
        .data();
```

Initial input is available to templates as `node.__input__.json`. After a node runs, its output is available under
`node.<node-id>.json`.

The template/condition evaluation context has this shape:

```json
{
  "node": {
    "__input__": {"json": {"name": "Sentinel"}},
    "prepare": {"json": {"name": "Sentinel"}}
  },
  "execution": {
    "customData": {}
  }
}
```

`json` emits a JSON value, including any needed string quoting; `jmespath` selects a value for interpolation.
Keep whitespace between a closing Handlebars `}}` and a JSON object's closing `}` to avoid ambiguous `}}}`.
Only node business data is exposed here, not its execution metadata. Resume data appears under
`execution.customData`.

## Add an agent node

An `AgentNode` combines an `AgentPluginConfig` with an optional input template:

The Sentinel agent factory uses this configuration directly for agent identity, prompt, schemas, model,
capabilities, cache version, and extension initialization.
`SentinelModelUtils` centralizes conversion of workflow model configuration, settings, and output modes to
their Sentinel AI equivalents.

```java
final var reviewer = AgentNode.builder()
        .id("review")
        .displayName("Review request")
        .type(NodeType.AGENT)
        .bodyTemplate(HandlebarsTemplate.builder()
                .template("""
                        {"request": {{json "node.prepare.json"}} }
                        """)
                .build())
        .config(AgentPluginConfig.builder()
                .id("request-reviewer")
                .version("1")
                .description("Reviews a request and returns a decision")
                .prompt("""
                        <goal>Review the request and return a clear decision.</goal>
                        """)
                .inputSchema(mapper.readTree("""
                        {"type":"object","properties":{"request":{"type":"object"}},"required":["request"]}
                        """))
                .outputSchema(mapper.readTree("""
                        {"type":"object","properties":{"decision":{"type":"string"}},"required":["decision"]}
                        """))
                .modelConfiguration(ModelConfig.builder()
                        .source(OpenAIModelSource.builder()
                                .name("gpt-4o")
                                .baseUrl(System.getenv("OPENAI_ENDPOINT"))
                                .apiKey(System.getenv("OPENAI_API_KEY"))
                                .build())
                        .protocol(ModelProtocol.RESPONSES)
                        .settings(ModelSettings.builder()
                                .temperature(0.1F)
                                .maxTokens(500)
                                .build())
                        .modelOptions(ModelOptions.builder()
                                .responseChaining(ModelOptions.ResponseChaining.IN_RUN)
                                .reasoningReplay(ModelOptions.ReasoningReplay.ON)
                                .extras(mapper.createObjectNode().put("service_tier", "auto"))
                                .build())
                        .retryPolicy(ModelRetryPolicy.builder()
                                .maxAttempts(3)
                                .initialDelay(Duration.ofMillis(200))
                                .maxDelay(Duration.ofSeconds(2))
                                .build())
                        .build())
                .capabilities(List.of())
                .build())
        .build();
```

Runtime-created models require an explicit `protocol`: `CHAT_COMPLETIONS` or `RESPONSES`.
`ModelOptions` exposes the v2 tool-choice, token-counting, response-chaining, reasoning-replay, and
request `extras` settings. `ModelRetryPolicy` configures HTTP retry attempts and backoff; the default
is one attempt (no retry). Model settings also support `disableTools`.
Option and `extras` support depends on the selected protocol, provider, and model; forwarding a setting does not
guarantee that the endpoint supports it.

For OpenAI-compatible endpoints, `baseUrl` is the API host root; an optional `endpointPrefix` on
`OpenAIModelSource` overrides the standard `/v1` prefix. Azure OpenAI currently uses
`CHAT_COMPLETIONS` and builds the deployment URL with `api-version` query parameter and `api-key`
header. The `AZURE_OPENAI` source identifies this specific API integration, not arbitrary Azure AI
Foundry or Azure ML deployments. Azure OpenAI `RESPONSES` is rejected rather than silently routed
to an unsupported endpoint.

`version` is an optional cache revision for Sentinel-backed agents. Increment it whenever the agent plugin
configuration changes; the factory reuses an agent only while its ID and version match, including when both
versions are null. Configurations without a version are cached too; changing their configuration requires setting
a new version or clearing the cache. Switching between null and a non-null version rebuilds the cached agent.
The version does not change the agent's ID.
Tool factories have a separate cache keyed by tool ID. If a tool definition changes, use a new tool ID or
rebuild/explicitly clear the tool factory cache; bumping the agent version alone does not clear that cache.

`inputSchema` and `outputSchema` can be supplied as JSON Schema values on `AgentPluginConfig`. When omitted, the agent
uses strings for input and output. Capabilities can expose HTTP, custom, or nested-agent tools to the agent.
An agent node without a `bodyTemplate` receives an empty JSON object; it does not automatically receive the
previous node's output.

!!! tip "Reuse initialized models"
    Register an existing model with `WorkflowEngine.builder().registerModel(modelId, model)` and reference the same
    `modelId` from the node's model source. This avoids constructing a model for every configuration and keeps
    credentials outside the graph definition.

For example, after registering `sharedModel` as `"review-model"`, use:

```java
final var modelConfig = ModelConfig.builder()
        .source(OpenAIModelSource.builder().modelId("review-model").build())
        .settings(ModelSettings.builder().temperature(0.1F).build())
        .build();
```

Registered models already carry their protocol, HTTP options, authentication, and retry policy. Workflow
`modelOptions`, `retryPolicy`, and provider connection fields are used when constructing runtime models, not
to reconfigure an existing registered model. Agent-level `settings` and `outputGenerationMode` still apply.
A missing registered ID is an error; it does not fall back to creating another model.

### Azure OpenAI configuration

```java
final var azureConfig = ModelConfig.builder()
        .source(AzureOpenAIModelSource.builder()
                .name("review-deployment")
                .baseUrl(System.getenv("AZURE_OPENAI_ENDPOINT"))
                .apiKey(System.getenv("AZURE_OPENAI_API_KEY"))
                .apiVersion("2024-12-01-preview")
                .build())
        .protocol(ModelProtocol.CHAT_COMPLETIONS)
        .settings(ModelSettings.builder().maxTokens(500).build())
        .build();
```

Use the Azure resource root, such as `https://my-resource.openai.azure.com`, as `baseUrl`, and the deployment
name as `name`. The endpoint becomes
`/openai/deployments/review-deployment/chat/completions?api-version=2024-12-01-preview`.
Choose an API version supported by your deployment. JSON sources use `"provider": "AZURE_OPENAI"`;
OpenAI-compatible sources use `"provider": "OPENAI"`.

### Agent capabilities

Capabilities belong to `AgentPluginConfig.capabilities`, not the workflow edge list. They allow the model to
invoke tools during an agent run:

| Capability | Configuration | Behavior |
|---|---|---|
| `HTTP` | `HttpCapabilityConfig` | Calls a configured HTTP endpoint with tool arguments |
| `AGENT` | `AgentToolCapabilityConfig` | Invokes another `AgentPluginConfig` through `AgentToolDefinition` |
| `CUSTOM` | `CustomToolCapabilityConfig` | Dispatches to a registered `CustomToolHandler` by `customType` |

```java
final var lookup = HttpToolDefinition.builder()
        .id("lookup-order")
        .name("lookup_order")
        .description("Look up an order by ID")
        .parameters(Map.of("orderId", ToolParameter.builder()
                .type(ToolParameterType.STRING)
                .required(true)
                .description("Order ID")
                .build()))
        .httpConfig(HttpPluginConfig.builder()
                .requestSpec(HttpRequestSpec.builder()
                        .method(HttpMethod.GET)
                        .url("https://orders.example.com/orders/{orderId}")
                        .build())
                .build())
        .build();

final var capabilities = List.<AgentCapabilityConfig>of(
        new HttpCapabilityConfig("orders", List.of(lookup)));
```

HTTP tools replace `{argumentName}` in URLs and `{{argumentName}}` in their static body template.
For POST/PUT/PATCH without a body template, arguments are serialized as JSON. These substitutions are not the
workflow Handlebars evaluator: use safe argument values, and use the no-template JSON body form when values
may contain quotes or nested structures. Tool failures are returned to the model as tool errors; they do not
automatically fail the entire workflow.

Custom tools subclass `CustomToolDefinition`, use `@JsonTypeName` matching `customType`, and register the
subtype with the mapper. Register matching handlers with `addCustomToolHandler`. A handler receives the
definition, serialized arguments, and parent `AgentRunContext`.

## Agent memory

Workflow data flow and agent memory are separate:

- `bodyTemplate` explicitly selects initial input and previous node outputs for the current request.
- `oldMessages` supplies short-term conversation history.
- `facts` supplies explicit knowledge for the current execution.
- Session and memory extensions retrieve and persist context automatically.

Pass explicit metadata, facts, or messages to individual nodes with `AgentNodeExecutionOptions`:

```java
final var reviewOptions = AgentNodeExecutionOptions.builder()
        .requestMetadata(AgentRequestMetadata.builder()
                .sessionId("customer-session-123")
                .userId("customer-456")
                .build())
        .facts(List.of(customerFacts))
        .oldMessages(previousMessages)
        .build();

final var execution = engine.execute(
        graph,
        input,
        Map.of("review", reviewOptions));
```

The map key is the workflow node ID. Nodes without an entry receive empty options. The existing
`execute(graph, input)` overload remains available and runs without caller-provided node options.

### Automatic session and long-term memory

Agent extensions are stateful, so register suppliers that create a fresh extension for each configured workflow
agent:

```java
final var engine = WorkflowEngine.builder()
        .objectMapper(mapper)
        .addAgentExtensionSupplier(config ->
                AgentSessionExtension
                        .<String, String, ConfiguredAgent.RootAgent>builder()
                        .sessionStore(sessionStore)
                        .mapper(mapper)
                        .build())
        .addAgentExtensionSupplier(config ->
                AgentMemoryExtension
                        .<String, String, ConfiguredAgent.RootAgent>builder()
                        .memoryStore(memoryStore)
                        .objectMapper(mapper)
                        .build())
        .build();
```

Add `sentinel-ai-session` and `sentinel-ai-agent-memory` as application dependencies when using these extensions.
The workflow module intentionally does not require either implementation.

The session extension loads and saves conversation messages. The memory extension retrieves reusable agent or entity
memories and can extract new memories from completed runs. Explicit facts are combined with extension-provided facts.
Explicit `oldMessages` are forwarded to Sentinel alongside any history supplied by registered extensions.

### Session isolation

Each agent node receives a derived session ID:

```text
<caller-session-id>:<workflow-template-id>:<node-id>
```

This prevents unrelated agent nodes from sharing conversational history while preserving continuity across repeated
executions for the same caller, workflow, and node. The original `userId`, `runId`, custom parameters, and usage
tracking metadata are preserved.

When an agent invokes another agent as a tool, the nested agent inherits the parent agent's user ID, custom parameters,
and usage tracking metadata. Its session ID is derived from the parent agent session:

```text
<parent-agent-session-id>:tool:<tool-id>
```

Tool context types live in `com.phonepe.sentinelai.workflow.agent.sentinel.tools.context`, separate from executors.
Each tool invocation receives its own `ToolExecutionContext` containing the parsed JSON input. Agent tools use the
specialized `AgentToolContext`, which also carries the parent `AgentRunContext`. If an agent tool is invoked without a
parent context, the nested agent runs without inherited request metadata.

Agent node outputs include typed conversation and usage metadata separately from the node's business data:

```java
final var nodeOutput = execution.getContext().getNodeOutputs().get("review");
final var agentMetadata = (AgentNodeExecutionMetadata) nodeOutput.metadata();

final var nextRunOptions = AgentNodeExecutionOptions.builder()
        .oldMessages(agentMetadata.allMessages())
        .build();
```

`newMessages()` can be appended to an external conversation store, `allMessages()` can be passed directly as
`oldMessages` on the next run, `usage()` exposes the Sentinel `ModelUsageStats`, and `error()` provides the structured
`WorkflowAgentError`. This metadata is not included in template evaluation or downstream node input unless the client
explicitly supplies it.

!!! note "Custom agent factories"
    Extension suppliers configure the default `SentinelAgentFactory`. When a custom `AgentFactory` is registered, that
    factory is responsible for forwarding workflow context and configuring memory.

## Conditional edges

Attach a `ConditionExpression` to an edge to create branches. Conditions evaluate against the workflow execution
context.

```java
final var approved = WorkflowEdge.builder()
        .fromNodeId("review")
        .toNodeId("notify")
        .label("Approved")
        .priority(1)
        .condition(new ConditionExpression(
                ExpressionLanguage.HOPE_LANG,
                "\"$.node.review.json.decision\" == \"approved\""))
        .build();
```

An edge without a condition always matches. When multiple outgoing edges match, lower `priority` values run first.
`HOPE_LANG` is the default condition language; custom evaluators can be registered through
`WorkflowEngine.Builder.addExpressionEvaluator`.
All matching edges are followed, not just the first one. Traversal is synchronous, breadth-first, and
priority-ordered; matching branches are not executed in parallel. A shared target is deduplicated within the next
frontier, not globally across the execution. JMESPath selection is available inside template helpers, but the
provided `JMESPathEvaluator` returns JSON rather than booleans. To use `ExpressionLanguage.JMESPATH` for edges,
register a `BooleanExpressionEvaluator` adapter with explicit boolean conversion through `addExpressionEvaluator`.

## Loops

Cycles are supported, but every back-edge must define both a stable `id` and a positive `maxIterations` value:

```java
final var retry = WorkflowEdge.builder()
        .id("retry-review")
        .fromNodeId("review")
        .toNodeId("prepare")
        .maxIterations(3)
        .condition(new ConditionExpression(
                ExpressionLanguage.HOPE_LANG,
                "\"$.node.review.json.retry\" == \"true\""))
        .build();
```

The graph validator rejects uncapped back-edges to prevent infinite workflows.
The limit counts edge traversals, not node executions: a self-loop capped at two executes its node three
times. Counts live in `execution.context.edgeIterationCounts` and survive pause/resume. In the default
strategy, encountering a matching capped edge makes the final status `MAX_ITERATIONS_REACHED` if traversal
otherwise empties, even when another branch also runs.

## HTTP nodes

HTTP nodes reuse `HttpPluginConfig`, but render URLs and optional node `bodyTemplate` values against workflow
data rather than tool arguments:

```java
final var notify = HttpNode.builder()
        .id("notify")
        .type(NodeType.HTTP)
        .config(HttpPluginConfig.builder()
                .requestSpec(HttpRequestSpec.builder()
                        .method(HttpMethod.POST)
                        .url("https://orders.example.com/orders/{{jmespath \"node.__input__.json.orderId\"}}")
                        .headers(Map.of("X-Tenant", "tenant-1"))
                        .build())
                .build())
        .bodyTemplate(HandlebarsTemplate.builder()
                .template("""
                        {"decision": {{json "node.review.json.decision"}} }
                        """)
                .build())
        .build();
```

Without `bodyTemplate`, the configured static `requestSpec.body` is used. POST/PUT/PATCH support bodies;
GET/DELETE/HEAD do not. Content type defaults to `application/json`. Headers are configured as static values;
the default HTTP plugin does not interpolate header templates.

The default URL resolver accepts an absolute URL or combines a relative path (starting with `/`) with
`HttpConfiguration(host, port, secure, usingRegistry, serviceComponentId)`. `clientId` discovery requires a custom
`serviceUrlResolver` or `httpCallExecutor`; it is not provided by the library default.

HTTP JSON response bodies become node business data directly. Non-JSON bodies are wrapped as
`{"statusCode": ..., "body": "...", "success": ...}`. HTTP status failures are data, not automatically
workflow failures; in particular, a valid JSON error body is still exposed directly without a status wrapper.
Use explicit branch conditions for business errors, or a custom executor if non-2xx responses must abort the run.

## Custom nodes and external input

Custom nodes are application-provided operations. The configuration's `configType` selects the handler:

```java
@JsonTypeName("approval")
public class ApprovalConfig extends CustomNodeConfig {
    public ApprovalConfig() {
        setConfigType("approval");
    }
}

public class ApprovalHandler implements CustomNodeHandler {
    @Override
    public String getCustomType() {
        return "approval";
    }

    @Override
    public NodeExecutionData<?> execute(NodeExecutionContext context) {
        throw new WaitForInputException("Waiting for approval");
    }
}
```

Register `ApprovalConfig` using `mapper.registerSubtypes(ApprovalConfig.class)`, register the handler with
`addCustomNodeHandler(new ApprovalHandler())`, and attach `new ApprovalConfig()` to a `CustomNode`.
After executing a graph containing that node:

```java
if (execution.getStatus() == ExecutionStatus.PAUSED) {
    engine.resume(execution, graph, Map.of(
            "decision", mapper.getNodeFactory().textNode("approved")));
}
```

An outgoing edge can test `"$.execution.customData.decision" == "approved"` in HOPE.
Resume merges data into `workflowData`, re-evaluates outgoing edges, and **does not rerun the paused node**.
The paused node therefore has no new output unless the application supplied it separately. Resuming a
non-`PAUSED` execution throws `WorkflowException` with `INVALID_INPUT`. The library does not persist or schedule
resumes: retain/load the execution and the matching graph in the hosting application.
Place pause nodes on a linear frontier: the default strategy parks only the paused node, not pending sibling
branches from the same frontier.

## Execution results and events

| Status | Meaning |
|---|---|
| `COMPLETED` | Traversal finished naturally |
| `FAILED` | A node/condition/traversal raised an unhandled exception |
| `PAUSED` | A node raised `WaitForInputException` |
| `MAX_ITERATIONS_REACHED` | Traversal stopped after encountering an exhausted edge cap |
| `RUNNING` | In-progress lifecycle state |

`path` contains per-node run records and timing; `currentNodeIds` is parked on the paused node when waiting.
`finishedAt` is set for completed, failed, and capped executions, but not for a paused execution.
Graph validation errors are thrown before any execution starts. Agent-reported errors may instead be returned as
`{"error": "...", "success": false}` with typed metadata, so `COMPLETED` alone does not guarantee business success.

```java
final var engine = WorkflowEngine.builder()
        .objectMapper(mapper)
        .addEventConsumer(event -> log.info("Workflow event: {}", event.getType()))
        .build();
```

The bus publishes workflow started/resumed/paused/completed/failed/max-iterations events and node
started/succeeded/failed events. Consumers run synchronously in registration order. Consumer exceptions are
logged and isolated; keep handlers short or hand off to application infrastructure. Events carry live execution
objects, so create a snapshot if retaining an event for later processing.

## Engine extension points

`WorkflowEngine.Builder` supplies defaults for standard workflows and supports replacing or extending individual
parts:

- `addCustomNodeHandler` and `addCustomToolHandler` register application-specific handlers.
- `addNodeExecutor` adds executors for otherwise unregistered node types.
- `addEventConsumer` observes workflow and node lifecycle events.
- `addTemplateResolver` and `addExpressionEvaluator` add template or condition languages.
- `agentFactory` replaces the default Sentinel agent factory.
- `serviceUrlResolver` customizes service discovery for HTTP nodes and tools.
- `traversalStrategy` replaces the default bounded breadth-first traversal.

Built-in node executors, the Handlebars resolver, and the HOPE evaluator are always installed. Adding another
implementation for the same registry key is rejected as a duplicate; these `add...` methods are not overrides.
Model HTTP traffic can be configured independently with `modelHttpClient`; HTTP nodes/tools use
`httpCallHttpClient` or a custom `httpCallExecutor`. Default model connect/read/write timeouts are 10/120/30 seconds.
The engine's public `execute` API is synchronous; it does not expose a workflow streaming API.

The result of `execute` is a `WorkflowExecution`. It contains the final status, traversed path, current node IDs, and
all node outputs in its `WorkflowExecutionContext`.
