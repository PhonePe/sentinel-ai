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
                        {"name": {{json "node.__input__.json.name"}}}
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

## Add an agent node

An `AgentNode` combines an `AgentPluginConfig` with an optional input template:

```java
final var reviewer = AgentNode.builder()
        .id("review")
        .displayName("Review request")
        .type(NodeType.AGENT)
        .bodyTemplate(HandlebarsTemplate.builder()
                .template("""
                        {"request": {{json "node.prepare.json"}}}
                        """)
                .build())
        .config(AgentPluginConfig.builder()
                .id("request-reviewer")
                .description("Reviews a request and returns a decision")
                .prompt("""
                        <goal>Review the request and return a clear decision.</goal>
                        """)
                .modelConfiguration(ModelConfig.builder()
                        .source(OpenAIModelSource.builder()
                                .name("gpt-4o")
                                .baseUrl(System.getenv("OPENAI_ENDPOINT"))
                                .apiKey(System.getenv("OPENAI_API_KEY"))
                                .build())
                        .settings(ModelSettings.builder()
                                .temperature(0.1F)
                                .maxTokens(500)
                                .build())
                        .build())
                .capabilities(List.of())
                .build())
        .build();
```

`inputSchema` and `outputSchema` can be supplied as JSON Schema values on `AgentPluginConfig`. When omitted, the agent
uses strings for input and output. Capabilities can expose HTTP, custom, or nested-agent tools to the agent.

!!! tip "Reuse initialized models"
    Register an existing model with `WorkflowEngine.builder().registerModel(modelId, model)` and reference the same
    `modelId` from the node's model source. This avoids constructing a model for every configuration and keeps
    credentials outside the graph definition.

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

## Engine extension points

`WorkflowEngine.Builder` supplies defaults for standard workflows and supports replacing or extending individual
parts:

- `addCustomNodeHandler` and `addNodeExecutor` add application-specific node behavior.
- `addEventConsumer` observes workflow and node lifecycle events.
- `addTemplateResolver` and `addExpressionEvaluator` add template or condition languages.
- `agentFactory` replaces the default Sentinel agent factory.
- `serviceUrlResolver` customizes service discovery for HTTP nodes and tools.
- `traversalStrategy` replaces the default bounded breadth-first traversal.

The result of `execute` is a `WorkflowExecution`. It contains the final status, traversed path, current node IDs, and
all node outputs in its `WorkflowExecutionContext`.
