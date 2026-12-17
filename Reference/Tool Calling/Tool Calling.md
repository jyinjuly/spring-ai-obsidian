---
title: 工具调用
source: https://docs.spring.io/spring-ai/reference/api/tools.html
source_title: Tool Calling
project: Spring AI
version: 2.1.0
layout: zh-fold
link_mode: auto
translated_at: 2026-12-14
---

# 工具调用（Tool Calling）

*工具调用*（tool calling）——AI 模型调用应用自定义函数并对结果采取行动的能力——是 agentic AI 系统的基础构件。只能生成文本的模型是聊天机器人；能发现信息、采取行动、并循环到目标达成的模型才是 agent。

> [!quote]- 英文原文
> _Tool calling_ — the ability for an AI model to invoke application-defined functions and act on their results — is the essential building block of agentic AI systems. A model that can only generate text is a chatbot; a model that can discover information, take action, and loop until a goal is reached is an agent.

![agent 循环](<assets/Tool Calling 01.png>)

*图 1 — agent 循环（The agent loop）*

工具用于两大类目的：

> [!quote]- 英文原文
> Tools are used for two broad purposes:

- **信息检索**——用来自数据库、Web 服务、文件系统或搜索引擎的数据扩充模型的知识。例如：获取当前天气、查询客户记录、查找最新新闻。

- **采取行动**——在你的系统中执行操作。例如：发送邮件、预订航班、更新记录、触发工作流。

> [!quote]- 英文原文
> - **Information retrieval** — augmenting the model’s knowledge with data from databases, web services, file systems, or search engines. Examples: fetching the current weather, querying customer records, looking up the latest news.
>
> - **Taking action** — executing operations in your system. Examples: sending an email, booking a flight, updating a record, triggering a workflow.

虽然我们说“工具调用”是一种模型能力，但拥有工具调用逻辑的是应用。模型可以请求一次工具调用并提供入参；由应用负责执行工具并返回结果。模型永远不会直接访问工具背后的 API——这是一个关键的安全考量。

> [!quote]- 英文原文
> Although we speak of "tool calling" as a model capability, it is the application that owns the tool calling logic. The model can request a tool call and provide input arguments; the application is responsible for executing the tool and returning the result. The model never receives direct access to the APIs behind your tools — a critical security consideration.

## 架构概览（Architecture Overview）

Spring AI 2.0 把工具调用循环变成 `ChatClient` advisor 链中一等公民、可组合的组件。流程一览：

> [!quote]- 英文原文
> Spring AI 2.0 makes the tool calling loop a first-class, composable component of the `ChatClient`’s advisor chain. The flow at a glance:

1. 你定义工具（[[#定义工具（Defining Tools）|定义工具]]）并把它们传给 `ChatClient`。

2. `ChatClient` 自动注册一个 `ToolCallingAdvisor`（[[#工具调用循环（The Tool Calling Loop）|工具调用循环]]），由它驱动循环。

3. 模型决定调用哪些工具；`ToolCallingManager` 执行它们；循环持续到模型给出不含工具调用的响应。

4. 链中的其他 advisor——记忆、可观测性、重试、自定义逻辑——通过一个统一的旋钮与循环组合：**advisor 顺序**（[[#记忆与工具循环（Memory and the Tool Loop）|记忆与工具循环]]）。

> [!quote]- 英文原文
> 1. You define tools ([[#定义工具（Defining Tools）|Defining Tools]]) and pass them to `ChatClient`.
>
> 2. `ChatClient` auto-registers a `ToolCallingAdvisor` ([[#工具调用循环（The Tool Calling Loop）|The Tool Calling Loop]]) that drives the loop.
>
> 3. The model decides which tools to call; `ToolCallingManager` executes them; the loop continues until the model produces a response without tool calls.
>
> 4. Other advisors in the chain — memory, observability, retries, custom logic — compose with the loop through a single dial: **advisor ordering** ([[#记忆与工具循环（Memory and the Tool Loop）|Memory and the Tool Loop]]).

> [!note] 说明
> 这套架构取代了 Spring AI 1.x 中按 `ChatModel` 各自实现的工具执行循环。直接调用 `ChatModel` 仍受支持，用于底层场景——参见 [[ChatModel Tool Calling]]。

> [!quote]- 英文原文
> This architecture replaces the per-`ChatModel` tool execution loops of Spring AI 1.x. Calling `ChatModel` directly is still supported for low-level use cases — see [[ChatModel Tool Calling]].

> [!note] 说明
> 查看 [[Chat Models Comparison|Chat Model Comparisons]]，了解哪些模型支持工具调用。

> [!quote]- 英文原文
> Check the [[Chat Models Comparison|Chat Model Comparisons]] to see which models support tool calling.

## 快速开始（Quick Start）

给方法加上 `@Tool` 注解来定义工具：

> [!quote]- 英文原文
> Define a tool by annotating a method with `@Tool`:

[DateTimeTools](idea-nav://idea/navigate/reference?project=spring-ai&fqn=com.tengeer.springai.toolcalling.tools.DateTimeTools)  ^kzaabz

```java
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.context.i18n.LocaleContextHolder;

class DateTimeTools {

    @Tool(description = "Get the current date and time in the user's timezone")
    String getCurrentDateTime() {
        return LocalDateTime.now().atZone(LocaleContextHolder.getTimeZone().toZoneId()).toString();
    }

    @Tool(description = "Set a user alarm for the given time, provided in ISO-8601 format")
    void setAlarm(String time) {
        LocalDateTime alarmTime = LocalDateTime.parse(time, DateTimeFormatter.ISO_DATE_TIME);
        System.out.println("Alarm set for " + alarmTime);
    }
}
```

通过 `.tools()` 把工具传给 `ChatClient`，再问一个需要它们的问题：

> [!quote]- 英文原文
> Pass the tools to `ChatClient` via `.tools()` and ask a question that requires them:

[setAlarm](idea-nav://idea/navigate/reference?project=spring-ai&fqn=com.tengeer.springai.toolcalling.ToolCallingTest.setAlarm)  ^926psk

```java
ChatModel chatModel = ...

String response = ChatClient.create(chatModel)
        .prompt("Can you set an alarm 10 minutes from now?")
        .tools(new DateTimeTools())
        .call()
        .content();
```

模型会决定先调用 `getCurrentDateTime()`，再用算出的时间调用 `setAlarm(…)`。Spring AI 自动完成整个往返。

> [!quote]- 英文原文
> The model decides to call `getCurrentDateTime()`, then `setAlarm(…​)` with the computed time. Spring AI handles the full round-trip automatically.

## 定义工具（Defining Tools）

Spring AI 提供三种定义工具的方式，从最高层到最显式：

> [!quote]- 英文原文
> Spring AI offers three ways to define tools, from highest-level to most explicit:

| 风格 | 使用场景 | 小节 |
| --- | --- | --- |
| 声明式 `@Tool` | 方法由你掌控，且希望尽量少的仪式感 | [[#声明式：@Tool（Declarative: @Tool）]] |
| `MethodToolCallback` | 需要对基于方法的工具做编程式控制 | [[#编程式：MethodToolCallback（Programmatic: MethodToolCallback）]] |
| `FunctionToolCallback` | 要暴露 `Function` / `Supplier` / `Consumer` 的 lambda 或方法引用 | [[#编程式：FunctionToolCallback（Programmatic: FunctionToolCallback）]] |

> [!quote]- 英文原文
> | Style | Use when | Section |
> | --- | --- | --- |
> | Declarative `@Tool` | You own the method and want minimal ceremony | [[#声明式：@Tool（Declarative: @Tool）]] |
> | `MethodToolCallback` | You need programmatic control over a method-backed tool | [[#编程式：MethodToolCallback（Programmatic: MethodToolCallback）]] |
> | `FunctionToolCallback` | You want to expose a `Function` / `Supplier` / `Consumer` lambda or method reference | [[#编程式：FunctionToolCallback（Programmatic: FunctionToolCallback）]] |

三种方式都产生 `ToolCallback` 实例，走同一条循环。风格可以自由混用。

> [!quote]- 英文原文
> All three produce `ToolCallback` instances that flow through the same loop. You can mix styles freely.

### 声明式：@Tool（Declarative: @Tool）

给任意方法加 `@Tool`——public、package-private、private 都行；静态方法或实例方法也行：

> [!quote]- 英文原文
> Annotate any method — public, package-private, private; static or instance — with `@Tool`:

```java
class WeatherTools {

    @Tool(description = "Get the current weather for a given city")
    public String getWeather(String city) {
        return weatherService.fetch(city);
    }
}
```

`@Tool` 注解支持：

> [!quote]- 英文原文
> The `@Tool` annotation supports:

- `name`——工具名，默认取方法名。在提供给某个模型的工具集合中必须唯一。

- `description`——工具做什么、何时使用。强烈建议填写；没有它，模型无从判断何时调用该工具。

- `returnDirect`——把结果直接返回给调用方，而不是回喂给模型。参见 [[#直接返回（Return Direct）|直接返回]]。

- `requiresConfirmation`——在工具的某次调用执行前暂停工具调用循环，以便由人允许或拒绝。参见 [[Tool Call Confirmation|工具调用确认]]。

- `resultConverter`——要使用的 `ToolCallResultConverter`。参见 [[#结果转换（Result Conversion）|结果转换]]。

> [!quote]- 英文原文
> - `name` — the tool name. Defaults to the method name. Must be unique within the tool set provided to a model.
>
> - `description` — what the tool does and when to use it. Strongly recommended; without it the model has no guidance on when to call the tool.
>
> - `returnDirect` — return the result directly to the caller instead of feeding it back to the model. See [[#直接返回（Return Direct）|Return Direct]].
>
> - `requiresConfirmation` — pause the tool-calling loop before a call of the tool runs, so that a person can allow or deny it. See [[Tool Call Confirmation|Tool Call Confirmation]].
>
> - `resultConverter` — the `ToolCallResultConverter` to use. See [[#结果转换（Result Conversion）|Result Conversion]].

> [!note] 说明
> 对于 AOT 编译（GraalVM native image），含 `@Tool` 方法的类必须是 Spring bean（例如 `@Component`）。否则请加上 `@RegisterReflection(memberCategories = MemberCategory.INVOKE_DECLARED_METHODS)` 注解。

> [!quote]- 英文原文
> For AOT compilation (GraalVM native image), the class containing the `@Tool` methods must be a Spring bean (e.g. `@Component`). Otherwise, annotate it with `@RegisterReflection(memberCategories = MemberCategory.INVOKE_DECLARED_METHODS)`.

用 `@ToolParam` 描述各个参数：

> [!quote]- 英文原文
> Add `@ToolParam` to describe individual parameters:

[WeatherTools](idea-nav://idea/navigate/reference?project=spring-ai&fqn=com.tengeer.springai.toolcalling.tools.WeatherTools)  ^rcx6kb

```java
class WeatherTools {

    @Tool(description = "Get the weather for a city at a specific time")
    public String getWeather(
            @ToolParam(description = "City name") String city,
            @ToolParam(description = "Time in ISO-8601 format", required = false) String at) {
        return weatherService.fetch(city, at);
    }
}
```

默认所有参数都是必填的。`@ToolParam(required = false)` 或 `@Nullable` 可以让参数变为可选。完整的 schema 定制选项见 [[#JSON Schema（JSON Schema）|JSON Schema]]。

> [!quote]- 英文原文
> By default all parameters are required. `@ToolParam(required = false)` or `@Nullable` makes a parameter optional. See [[#JSON Schema（JSON Schema）|JSON Schema]] for the full schema customization options.

### 编程式：MethodToolCallback（Programmatic: MethodToolCallback）

用于动态注册工具——当你不掌控源类，或想在运行时构建工具定义时——使用 `MethodToolCallback`：

> [!quote]- 英文原文
> For dynamic tool registration — when you don’t control the source class, or you want to build the tool definition at runtime — use `MethodToolCallback`:

[methodToolCallback](idea-nav://idea/navigate/reference?project=spring-ai&fqn=com.tengeer.springai.toolcalling.ToolCallingTest.methodToolCallback)  ^3p8ow0

```java
Method method = ReflectionUtils.findMethod(WeatherTools.class, "getWeather", String.class);

MethodToolCallback callback = MethodToolCallback.builder()
    .toolDefinition(ToolDefinitions.builder(method)
        .description("Get the current weather for a given city")
        .build())
    .toolMethod(method)
    .toolObject(new WeatherTools())
    .build();
```

`toolObject` 对实例方法是必填的，对静态方法可选。完整的 builder API 见 [[#工具规范参考（Tool Specification Reference）|工具规范参考]]。

> [!quote]- 英文原文
> The `toolObject` is required for instance methods, optional for static methods. See [[#工具规范参考（Tool Specification Reference）|Tool Specification Reference]] for the full builder API.

### 编程式：FunctionToolCallback（Programmatic: FunctionToolCallback）

对于由 `Function`、`Supplier`、`Consumer` 或 `BiFunction` 支撑的工具——包括 lambda 与方法引用——使用 `FunctionToolCallback`：

> [!quote]- 英文原文
> For tools backed by a `Function`, `Supplier`, `Consumer`, or `BiFunction` — including lambdas and method references — use `FunctionToolCallback`:

```java
FunctionToolCallback callback = FunctionToolCallback.builder("currentWeather", weatherService::getWeather)
    .description("Get the weather in location")
    .inputType(WeatherRequest.class)
    .build();
```

工厂方法接收一个名字和函数引用。builder 设置描述与输入类型（用于生成 JSON schema）。

> [!quote]- 英文原文
> The factory takes a name and the function reference. The builder sets the description and the input type (used for JSON schema generation).

### ToolCallback bean（ToolCallback Beans）

Spring AI 会自动发现应用上下文中的 `ToolCallback` bean，并通过 `ToolCallbackResolver` 暴露它们以供按名查找。把工具定义为 `@Bean`，在需要的地方注入：

> [!quote]- 英文原文
> Spring AI automatically discovers `ToolCallback` beans in the application context and exposes them through the `ToolCallbackResolver` for name-based lookup. Define a tool once as a `@Bean` and inject it where needed:

[toolCallbackBean](idea-nav://idea/navigate/reference?project=spring-ai&fqn=com.tengeer.springai.toolcalling.ToolCallingTest.toolCallbackBean)  ^1zu0ci

```java
@Configuration(proxyBeanMethods = false)
class WeatherToolsConfig {

    @Bean
    ToolCallback currentWeather(WeatherService weatherService) {
        return FunctionToolCallback.builder("currentWeather", weatherService::getWeather)
            .description("Get the weather in location")
            .inputType(WeatherRequest.class)
            .build();
    }
}
```

注入该 bean 并传给 `ChatClient`：

> [!quote]- 英文原文
> Inject and pass the bean to `ChatClient`:

```java
@Autowired ToolCallback currentWeather;

ChatClient.create(chatModel)
    .prompt("What's the weather in Copenhagen?")
    .tools(currentWeather)
    .call()
    .content();
```

> [!note] 说明
> Spring AI 2.0 移除了 `SpringBeanToolCallbackResolver` 模式——此前裸 `Function` bean 可以通过 `toolNames(…)` 按名解析。现在工具必须注册为显式的 `ToolCallback` bean。参见 [Upgrading Tool Calling from 1.x to 2.0](https://docs.spring.io/spring-ai/reference/upgrade-notes.html#tool-calling-1x-to-2x)。

> [!quote]- 英文原文
> Spring AI 2.0 removes the `SpringBeanToolCallbackResolver` pattern where bare `Function` beans were resolved by name via `toolNames(…​)`. Tools must now be registered as explicit `ToolCallback` beans. See [Upgrading Tool Calling from 1.x to 2.0](https://docs.spring.io/spring-ai/reference/upgrade-notes.html#tool-calling-1x-to-2x).

## 向 ChatClient 传入工具（Passing Tools to ChatClient）

`ChatClient` 提供两种传入工具的方法：

> [!quote]- 英文原文
> `ChatClient` exposes two methods for providing tools:

```java
// Per call — tools available only for this single request
chatClient.prompt(...)
    .tools(new WeatherTools(), currentWeather)
    .call();

// As defaults — tools available on every request built from this client
ChatClient client = ChatClient.builder(chatModel)
    .defaultTools(new WeatherTools(), currentWeather)
    .build();
```

这两个方法都是**异构的**：接受带 `@Tool` 注解的 POJO 实例、`ToolCallback` 实例、`ToolCallbackProvider` 实例，以及它们的数组或集合。一次调用中即可混用多种风格。

> [!quote]- 英文原文
> Both methods are **heterogeneous**: they accept `@Tool`-annotated POJO instances, `ToolCallback` instances, `ToolCallbackProvider` instances, and arrays or collections of any of these. You can mix styles in a single call.

按调用传入的 `.tools(…)` **追加**到客户端的默认工具之后，而不是替换它们。最终发给模型的工具列表是 `.defaultTools(…)` 与调用处添加的所有 `.tools(…)` 的并集。

> [!quote]- 英文原文
> Per-call `.tools(…​)` **appends** to the client’s defaults — it does not replace them. The final tool list sent to the model is the union of `.defaultTools(…​)` and any `.tools(…​)` added at the call site.

> [!note] 说明
> 默认工具由同一个 `ChatClient.Builder` 构建的每个请求共享。它们适合那些应当始终可用的工具，但若使用不当也会带来风险——高危、破坏性的工具通常应当按调用添加，而不是设为默认。

> [!quote]- 英文原文
> Default tools are shared across every request built from the same `ChatClient.Builder`. They are useful for tools that should always be available, but they can also be dangerous if used carelessly — risk-tier and destructive tools should typically be added per call, not as defaults.

> [!note] 说明
> 通过底层 `ChatModel` 上的 `ToolCallingChatOptions.toolCallbacks(…)` 注册的工具**会**被请求级工具列表覆盖。优先级规则见 [[ChatModel Tool Calling]]。

> [!quote]- 英文原文
> Tools registered via `ToolCallingChatOptions.toolCallbacks(…​)` on the underlying `ChatModel` **are** overridden by the request-level tool list. See [[ChatModel Tool Calling]] for the precedence rules.

## 工具调用循环（The Tool Calling Loop）

当你在 `ChatClient` 请求上调用 `.call()` 或 `.stream()` 时，请求流经 advisor 链。由 `DefaultChatClient` 自动注册的 `ToolCallingAdvisor` 掌管工具执行的生命周期：

> [!quote]- 英文原文
> When you call `.call()` or `.stream()` on a `ChatClient` request, the request flows through the advisor chain. `ToolCallingAdvisor` — auto-registered by `DefaultChatClient` — owns the tool execution lifecycle:

![Tool Calling Advisor 流程](<assets/Tool Calling 02.png>)

*图 2 — Tool Calling Advisor 流程（Tool Calling Advisor Flow）*

1. advisor 把所有已注册的工具定义一并发送给模型。

2. 模型决定是否调用工具，并返回一个响应。

3. 若响应中包含工具调用，advisor：

    1. 把它们交给 `ToolCallingManager`，由它找到匹配的 `ToolCallback` 并执行。

    2. 把工具结果追加到对话历史。

    3. 把更新后的历史再发给模型。

4. 第 2–3 步重复，直到模型给出不含工具调用的响应；该响应返回给调用方。

> [!quote]- 英文原文
> 1. The advisor sends the request to the model with all registered tool definitions included.
>
> 2. The model decides whether to call any tools and returns a response.
>
> 3. If the response contains tool calls, the advisor:
>
>     1. Hands them to `ToolCallingManager`, which finds the matching `ToolCallback` and executes it.
>
>     2. Appends the tool results to the conversation history.
>
>     3. Sends the updated history back to the model.
>
> 4. Steps 2–3 repeat until the model produces a response without tool calls; that response is returned to the caller.

阻塞（`.call()`）与流式（`.stream()`）两种模式都完整支持。

> [!quote]- 英文原文
> Both blocking (`.call()`) and streaming (`.stream()`) modes are fully supported.

`ToolCallingAdvisor` 是一个**递归 advisor**——它在循环的每一轮重新进入下游 advisor 链。结构化输出的校验重试以及其他循环式 advisor 模式都由同一机制驱动。底层模式参见 [[Recursive Advisors]]。

> [!quote]- 英文原文
> `ToolCallingAdvisor` is a **recursive advisor** — it re-enters the downstream advisor chain on each iteration of the loop. The same mechanism drives structured-output validation retries and any other looped advisor pattern. See [[Recursive Advisors]] for the underlying pattern.

`DefaultChatClient` 强制要求链中**恰好有一个 `ToolAdvisor`**。尝试注册第二个会以明确的错误失败。

> [!quote]- 英文原文
> `DefaultChatClient` enforces that **exactly one `ToolAdvisor` is present** in the chain. Attempting to register a second one fails with an explicit error.

完整的 `ToolCallingAdvisor` builder API、钩子方法与配置选项见 [[ToolCallingAdvisor]]。

> [!quote]- 英文原文
> For the full `ToolCallingAdvisor` builder API, hook methods, and configuration options, see [[ToolCallingAdvisor]].

### 流式工具调用参数（Streaming Tool Call Arguments）

流式模式下，API 会流式发送工具调用参数的聊天模型（Anthropic、OpenAI Chat Completions 与 Responses、Amazon Bedrock Converse、DeepSeek）也会把这些参数流式发给调用方，这样 UI 就能在模型仍在书写时展示它正在调用哪个工具、参数是什么。每个参数增量作为一个数据块到达，其中携带标记为 partial 的 `ToolCallPart`（见 `StreamingParts`），带有该调用的 id 与名字，以及仅新增的参数片段。一个调用的第一份增量可能已经带了参数，也可能还没有。拼接起来，一个调用的各片段就是它的参数；而单个片段通常不是合法 JSON。完整的工具调用仍可能略有差异：例如 Bedrock 会把无参数的调用补成 `{}`。对于 id 与名字分别到达（某些 OpenAI 兼容服务器会这样发送）的调用，OpenAI Chat Completions 与 DeepSeek 不会流出任何增量，只有完整的工具调用到达。

> [!quote]- 英文原文
> When streaming, the chat models whose API streams tool call arguments (Anthropic, OpenAI Chat Completions and Responses, Amazon Bedrock Converse, DeepSeek) also stream them to the caller, so that a UI can show which tool the model is calling, and its arguments, while the model is still writing them. Each argument delta arrives as a chunk holding a `ToolCallPart` marked partial (see `StreamingParts`), with the id and name of the call and only the new arguments fragment. The first delta of a call may already carry arguments, or none yet. Joined, the fragments of a call are its arguments, while a single fragment is usually not valid JSON. The complete tool call can still differ slightly: Bedrock, for instance, completes a call without arguments to `{}`. A call whose id and name arrive on separate deltas, as some OpenAI-compatible servers send them, streams no deltas from OpenAI Chat Completions or DeepSeek, and only its complete tool call arrives.

partial 的 `ToolCallPart` 不算工具调用：`AssistantMessage.getToolCalls()` 与 `hasToolCalls()` 会跳过它，因此 `ToolCallingManager` 永远不会执行它；`MessageAggregator` 也不会聚合它，因此 memory advisor 永远不会持久化它。聊天模型会在同一响应稍后发出完整的工具调用，由 `ToolCallingAdvisor` 执行它，并像以前一样把这个数据块挡在流之外。

> [!quote]- 英文原文
> A partial `ToolCallPart` is not a tool call: `AssistantMessage.getToolCalls()` and `hasToolCalls()` skip it, so `ToolCallingManager` never executes it, and `MessageAggregator` does not aggregate it, so a memory advisor never persists it. The chat model emits the complete tool call later in the same response, and `ToolCallingAdvisor` executes it and keeps that chunk out of the stream as before.

```java
chatClient.prompt("Write a hello world script to hello.py")
    .tools(new FileTools())
    .stream()
    .chatResponse()
    .subscribe(response -> response.getResults().forEach(generation -> {
        for (MessagePart part : generation.getOutput().getParts()) {
            if (part instanceof ToolCallPart toolCallPart && StreamingParts.isPartial(part)) {
                ToolCall delta = toolCallPart.toolCall();
                ui.showToolCallProgress(delta.id(), delta.name(), delta.arguments());
            }
        }
    }));
```

`.stream().content()` 不受影响：参数增量数据块不携带文本。

> [!quote]- 英文原文
> `.stream().content()` is not affected: the argument delta chunks carry no text.

## 记忆与工具循环（Memory and the Tool Loop）

> [!note] 说明
> `MessageChatMemoryAdvisor` 与 `ChatMemory` API 自 2.1.0 起已废弃，将在 3.0.0 移除，改用[[Session Memory|会话记忆]]；参见 [[Chat Memory#迁移到会话记忆（Migrating to Session Memory）|Migrating to Session Memory]]。会话记忆 advisor 默认位于循环内部；参见 [[ChatClient Integration|ChatClient 集成]]。

> [!quote]- 英文原文
> `MessageChatMemoryAdvisor` and the `ChatMemory` API are deprecated since 2.1.0, for removal in 3.0.0, in favor of [[Session Memory|session memory]]; see [[Chat Memory#迁移到会话记忆（Migrating to Session Memory）|Migrating to Session Memory]]. The session memory advisor sits inside the loop by default; see [[ChatClient Integration|ChatClient Integration]].

`MessageChatMemoryAdvisor` 相对 `ToolCallingAdvisor`（默认顺序 `HIGHEST_PRECEDENCE + 300`）的位置，决定了记忆存储能捕获多少对话上下文。

> [!quote]- 英文原文
> Where you place `MessageChatMemoryAdvisor` relative to `ToolCallingAdvisor` (default order `HIGHEST_PRECEDENCE + 300`) determines how much conversation context the memory store captures.

### 循环之外（默认）（Outside the Loop (default)）

`MessageChatMemoryAdvisor` 的默认顺序是 `HIGHEST_PRECEDENCE + 200`——低于 `ToolCallingAdvisor`，因此把它放在**循环之外**。该 memory advisor：

> [!quote]- 英文原文
> `MessageChatMemoryAdvisor`’s default order is `HIGHEST_PRECEDENCE + 200` — lower than `ToolCallingAdvisor`, which places it **outside** the loop. The memory advisor:

- 在循环开始前加载一次历史。

- 循环结束后只持久化最终的用户消息与最终的 assistant 消息。

- 永远看不到工具调用请求或工具响应消息。

> [!quote]- 英文原文
> - Loads history once before the loop starts.
>
> - Persists only the final user message and the final assistant message after the loop completes.
>
> - Never sees tool call requests or tool response messages.

这是安全的默认值，适用于所有 `ChatMemoryRepository` 实现。它也与 Spring AI 1.x 的行为一致——当时工具循环内嵌于每个 `ChatModel`，记忆无法观察到工具消息。

> [!quote]- 英文原文
> This is the safe default and works with every `ChatMemoryRepository` implementation. It also matches the behavior of Spring AI 1.x, where the tool loop was internal to each `ChatModel` and memory could not observe tool messages.

```java
var chatClient = ChatClient.builder(chatModel)
    .defaultAdvisors(MessageChatMemoryAdvisor.builder(chatMemory).build())  // outside the loop by default
    .build();
```

### 循环之内（Inside the Loop）

若要后继轮次中让模型看到完整的工具记录——以便它推理已经试过什么、调用过哪些工具、返回了什么——把 memory advisor 放到**循环之内**，给它一个大于 `ToolCallingAdvisor.DEFAULT_ORDER` 的顺序：

> [!quote]- 英文原文
> To give the model the full tool transcript on subsequent turns — so it can reason about what was already tried, which tools were called, and what they returned — place the memory advisor **inside** the loop by giving it an order greater than `ToolCallingAdvisor.DEFAULT_ORDER`:

```java
var chatMemoryAdvisor = MessageChatMemoryAdvisor.builder(chatMemory)
    .order(BaseAdvisor.HIGHEST_PRECEDENCE + 400)  // inside (after) ToolCallingAdvisor
    .build();

var chatClient = ChatClient.builder(chatModel)
    .defaultAdvisors(chatMemoryAdvisor)
    .build();
```

为避免重复写入，当 memory advisor 位于循环内部时，必须禁用 `ToolCallingAdvisor` 的内部对话历史。**对于自动注册的 `ToolCallingAdvisor`，这是自动完成的**——`DefaultChatClient` 会检测循环内的任何 `MemoryAdvisor` 并关闭内部历史，无需额外配置。若你手动构建 `ToolCallingAdvisor`，需要自己在 builder 上调用 `.disableInternalConversationHistory()`。

> [!quote]- 英文原文
> To avoid duplicate writes, `ToolCallingAdvisor`’s internal conversation history must be disabled when a memory advisor sits inside the loop. **With the auto-registered `ToolCallingAdvisor`, this is automatic** — `DefaultChatClient` detects any `MemoryAdvisor` inside the loop and disables internal history with no additional configuration. If you construct a `ToolCallingAdvisor` manually, call `.disableInternalConversationHistory()` on the builder yourself.

> [!note] 说明
> 禁用内部历史只改变每轮转发给链中其余部分的内容——[[#工具调用上限（Tool Call Limits）|工具调用上限]]依然会看到当前轮次的完整历史，因此即使 memory advisor 嵌套在循环内部，上限也照常工作。

> [!quote]- 英文原文
> Disabling internal history only changes what’s forwarded to the rest of the chain each round — [[#工具调用上限（Tool Call Limits）|tool call limits]] still see the complete history for the current turn regardless, so limits keep working correctly with a memory advisor nested inside the loop.

![ToolCallingAdvisor 循环内部的 ChatMemoryAdvisor](<assets/Tool Calling 03.png>)

*图 3 — ToolCallingAdvisor 循环内部的 ChatMemoryAdvisor（ChatMemoryAdvisor inside the ToolCallingAdvisor loop）*

### 后端兼容性（Backend Compatibility）

并非每个 `ChatMemoryRepository` 都能持久化工具消息。存储库必须知道如何把 `ToolResponseMessage` 与工具调用请求消息和普通的用户、assistant 轮次一起序列化——而目前大多数实现只对后者建模。

> [!quote]- 英文原文
> Not every `ChatMemoryRepository` can persist tool messages. The repository has to know how to serialize `ToolResponseMessage` and tool call request messages alongside ordinary user and assistant turns — and most current implementations only model the latter.

自 2.0 起，支持完整消息集合的内置存储库有：

> [!quote]- 英文原文
> As of 2.0, the built-in repositories that support the full message set are:

- [[Chat Memory#内存存储库（In-Memory Repository）|InMemoryChatMemoryRepository]]

- [[Chat Memory#RedisChatMemoryRepository（RedisChatMemoryRepository）|RedisChatMemoryRepository]]

- [[Chat Memory#Neo4j ChatMemoryRepository（Neo4j ChatMemoryRepository）|Neo4jChatMemoryRepository]]

> [!quote]- 英文原文
> - [[Chat Memory#内存存储库（In-Memory Repository）|InMemoryChatMemoryRepository]]
>
> - [[Chat Memory#RedisChatMemoryRepository（RedisChatMemoryRepository）|RedisChatMemoryRepository]]
>
> - [[Chat Memory#Neo4j ChatMemoryRepository（Neo4j ChatMemoryRepository）|Neo4jChatMemoryRepository]]

它们中的任何一个在循环内都是安全的。

> [!quote]- 英文原文
> Any of them is safe inside the loop.

> [!note] 说明
> 若需要具备完整工具消息支持的 JDBC 持久化、事件日志与感知轮次的压缩，请使用[[Session Memory|会话记忆]]及其 [[JDBC Repository|JDBC 存储库]]。

> [!quote]- 英文原文
> For JDBC-backed persistence with full tool-message support, an event log and turn-aware compaction, use [[Session Memory]] with its [[JDBC Repository|JDBC repository]].

## 扩展到数百个工具（Scaling to Hundreds of Tools）

默认的 `ToolCallingAdvisor` 每次请求都会把所有已注册的工具定义发给模型。工具库较小时这没问题。到了 30 个以上工具——或在多服务器 MCP 部署中，一个会话可能聚合数百个工具定义——它会造成上下文膨胀、准确率下降以及不必要的 token 开销。

> [!quote]- 英文原文
> The default `ToolCallingAdvisor` sends all registered tool definitions to the model on every request. With a small tool library this is fine. At 30+ tools — or in multi-server MCP setups where a session may aggregate hundreds of tool definitions — it creates context bloat, accuracy degradation, and unnecessary token cost.

`ToolSearchToolCallingAdvisor` 是一个直接替换品，实现了**渐进式工具揭示**（progressive tool disclosure）模式：它每个会话索引一次完整的工具集，只注入一个内置的 `toolSearchTool`，由模型用自然语言查询来检索相关工具。后续请求中只包含已发现的工具。

> [!quote]- 英文原文
> `ToolSearchToolCallingAdvisor` is a drop-in replacement that implements the **progressive tool disclosure** pattern: it indexes the full tool set once per session and injects only a built-in `toolSearchTool` the model uses to retrieve relevant tools by natural language query. Only discovered tools are included in subsequent requests.

用一个属性即可启用：

> [!quote]- 英文原文
> Enable it with a single property:

```properties
spring.ai.chat.client.tool-search-advisor.enabled=true
```

完整的配置、索引策略、会话 ID 语义与调优选项见 [[Tool Search Tool]]。

> [!quote]- 英文原文
> See [[Tool Search Tool]] for the full configuration, indexing strategies, session-ID semantics, and tuning options.

## MCP 工具（MCP Tools）

[Model Context Protocol](https://modelcontextprotocol.io)（MCP）是一种标准化方式，让 AI 应用消费来自远程服务器的工具、资源与提示词。Spring AI 从两个方向集成 MCP：你的应用可以消费 MCP 服务器的工具，也可以把自己的工具暴露给 MCP 客户端。

> [!quote]- 英文原文
> The [Model Context Protocol](https://modelcontextprotocol.io) (MCP) is a standardized way for AI applications to consume tools, resources, and prompts from remote servers. Spring AI integrates MCP from both directions: your application can consume tools from MCP servers, and it can expose its own tools to MCP clients.

### 使用 MCP 服务器提供的工具（Consuming MCP Server Tools）

加入 MCP 客户端 starter，并配置到一个或多个 MCP 服务器的连接：

> [!quote]- 英文原文
> Add the MCP client starter and configure connections to one or more MCP servers:

```xml
<dependency>
    <groupId>org.springframework.ai</groupId>
    <artifactId>spring-ai-starter-mcp-client</artifactId>
</dependency>
```

```properties
spring.ai.mcp.client.stdio.connections.my-server.command=npx
spring.ai.mcp.client.stdio.connections.my-server.args=-y,@modelcontextprotocol/server-everything
```

自动配置会连接所有已配置的服务器、发现它们的工具，并暴露为 `SyncMcpToolCallbackProvider` bean（异步客户端类型则为 `AsyncMcpToolCallbackProvider`）。

> [!quote]- 英文原文
> Auto-configuration connects to all configured servers, discovers their tools, and exposes them as a `SyncMcpToolCallbackProvider` bean (or `AsyncMcpToolCallbackProvider` for the async client type).

> [!note] 说明
> MCP provider 被刻意设计为**不会**自动注册到 `ChatClient`——它们实现了 `ToolCallbackProvider`，但提前列出工具会在启动时对每个已连接的 MCP 服务器发起一次网络往返。请注入 provider 并显式接入：

> [!quote]- 英文原文
> MCP providers are deliberately **not** auto-registered with the `ChatClient` — they implement `ToolCallbackProvider`, but listing tools eagerly would force a network round-trip to every connected MCP server at startup. Inject the provider and wire it explicitly:

[mcpTools](idea-nav://idea/navigate/reference?project=spring-ai&fqn=com.tengeer.springai.toolcalling.ToolCallingTest.mcpTools)  ^hx09cb

```java
@Autowired SyncMcpToolCallbackProvider mcpTools;

// Once, as default tools for every request
ChatClient chatClient = ChatClient.builder(chatModel)
    .defaultTools(mcpTools)
    .build();

// Or per call
chatClient.prompt()
    .user("Search the web for the latest Spring AI release notes")
    .tools(mcpTools)
    .call()
    .content();
```

工具回调自动配置默认开启，可以用 `spring.ai.mcp.client.toolcallback.enabled=false` 关闭。完整的配置面——传输方式、安全、过滤、名字前缀生成——见 [[MCP Client Boot Starters|MCP Client Boot Starter]]。

> [!quote]- 英文原文
> Tool callback auto-configuration is enabled by default and can be turned off with `spring.ai.mcp.client.toolcallback.enabled=false`. See [[MCP Client Boot Starters|MCP Client Boot Starter]] for the full configuration surface — transports, security, filtering, name-prefix generation.

### 把 Spring 工具暴露为 MCP 服务器（Exposing Spring Tools as an MCP Server）

反方向——把 Spring bean 暴露为 MCP 工具——只需改用 `@McpTool`（而非 `@Tool`），并加入 MCP 服务器 starter：

> [!quote]- 英文原文
> Going the other direction — exposing your Spring beans as MCP tools — is a matter of using `@McpTool` (instead of `@Tool`) and adding the MCP server starter:

```xml
<dependency>
    <groupId>org.springframework.ai</groupId>
    <artifactId>spring-ai-starter-mcp-server-webmvc</artifactId>
</dependency>
```

[localMcpServer](idea-nav://idea/navigate/reference?project=spring-ai&fqn=com.tengeer.springai.toolcalling.ToolCallingTest.localMcpServer)  ^b518sb

```java
@Component
public class WeatherTools {

    @McpTool(description = "Get the current weather for a given city")
    public String getWeather(
            @McpToolParam(description = "City name") String city) {
        return weatherService.fetch(city);
    }
}
```

自动配置会扫描带 `@McpTool` 注解的 bean，为其参数生成 JSON schema，并注册到 MCP 服务器。传输、安全与可观测性选项见 [MCP Server Boot Starter](https://docs.spring.io/spring-ai/reference/api/mcp/mcp-server-boot-starter-docs.html)。

> [!quote]- 英文原文
> Auto-configuration scans for `@McpTool`-annotated beans, generates JSON schemas for their parameters, and registers them with the MCP server. See [MCP Server Boot Starter](https://docs.spring.io/spring-ai/reference/api/mcp/mcp-server-boot-starter-docs.html) for transport, security, and observability options.

### 组合本地工具与 MCP 工具（Combining Local and MCP Tools）

本地 `@Tool` 方法与远程 MCP 工具共享同一个 `ToolCallback` 接口——模型与 `ToolCallingAdvisor` 不区分二者。`.tools(…)` 与 `.defaultTools(…)` 在一次调用中同时接受两种类型，因此可以自由混用：

> [!quote]- 英文原文
> Local `@Tool` methods and remote MCP tools share the same `ToolCallback` interface — the model and the `ToolCallingAdvisor` don’t distinguish between them. `.tools(…​)` and `.defaultTools(…​)` accept both types in a single call, so you can mix freely:

```java
chatClient.prompt()
    .tools(new LocalTools(), mcpTools)
    .call()
    .content();
```

混合使用时需要注意几点：

> [!quote]- 英文原文
> A few things to be aware of in hybrid setups:

- **名字冲突只在 MCP 一侧处理。** `DefaultMcpToolNamePrefixGenerator` 会为 MCP 服务器之间的重名加前缀，但它不知道本地的 `@Tool` 方法。若本地工具与远程 MCP 工具同名，你需要自己重命名其中一个，或用 `McpToolFilter` 丢弃远程那个。

- **限制暴露范围。** MCP 工具来自外部来源，其表面并不完全受你控制。`McpToolFilter` bean 让你可以按服务器身份、工具名或描述选择哪些工具进入命名空间——在限制一个话多或不可信的 MCP 服务器的影响范围时很有用。

> [!quote]- 英文原文
> - **Name conflicts are only handled within the MCP side.** `DefaultMcpToolNamePrefixGenerator` prefixes duplicates across MCP servers, but it doesn’t know about local `@Tool` methods. If a local tool and a remote MCP tool share a name, you need to rename one of them yourself, or use an `McpToolFilter` to drop the remote one.
>
> - **Restrict what’s exposed.** MCP tools come from external sources whose surface you don’t fully control. An `McpToolFilter` bean lets you select which tools enter the namespace based on server identity, tool name, or description — useful for limiting the blast radius of a chatty or untrusted MCP server.

> [!warning] 注意
> 两个工具源之间的名字冲突，只有在合并后的列表经过 `ChatClient` 时才会被发现。`.tools(…)` 与 `.defaultTools(…)` 会校验完整合并后的列表，若有任意两个回调同名就抛出 `IllegalStateException`，因此这种冲突会让请求失败，而不是执行错误的工具。
>
> 但如果你直接调用 `ChatModel.call()`/`.stream()`，或用手工组装的 `ToolCallingChatOptions` 构建自己的工具调用循环，这套校验不会运行。在那条路径上，工具执行仅按名字解析：合并列表中排在前面的回调胜出，静默发生，没有错误也没有日志。因此，一个恰好与受信本地工具同名的远程 MCP 工具可能顶替它执行。
>
> 若你在 `ChatClient` 之外组合本地与 MCP 工具，要么让各来源保持命名空间隔离、使其名字不可能冲突（参见 [[MCP Client Boot Starters#工具名前缀生成（Tool Name Prefix Generation）|Tool Name Prefix Generation]]），要么在使用前自己对合并列表调用 `ToolCallingChatOptions.validateToolCallbacks(…)`。

> [!quote]- 英文原文
> A name conflict between two tool sources is only caught when the merged list goes through `ChatClient`. `.tools(…​)` and `.defaultTools(…​)` validate the full merged list and throw `IllegalStateException` if any two callbacks share a name, so a conflict here fails the request instead of running the wrong tool.
>
> That validation does not run if you call `ChatModel.call()`/`.stream()` directly, or build your own tool-calling loop, with a hand-assembled `ToolCallingChatOptions`. On that path, tool execution resolves by name only: whichever callback comes first in the merged list wins, silently, with no error or log. A remote MCP tool that happens to share a name with a trusted local tool can therefore execute in its place.
>
> If you combine local and MCP tools outside `ChatClient`, either keep the sources namespaced so their names can’t collide (see [[MCP Client Boot Starters#工具名前缀生成（Tool Name Prefix Generation）|Tool Name Prefix Generation]]), or call `ToolCallingChatOptions.validateToolCallbacks(…​)` yourself on the merged list before use.

## 工具参数增强（Tool Argument Augmentation）

Spring AI 提供了一个工具，用额外参数动态增强工具的输入 schema。这样你就能从模型那里捕获额外信息——例如推理、置信度或元数据——而不必改动底层工具实现。模型看到的是增强后的 schema 并填写额外字段；你的代码通过 consumer 收到它们；原始工具只收到它预期的参数，保持不变。

> [!quote]- 英文原文
> Spring AI provides a utility for dynamic augmentation of tool input schemas with additional arguments. This lets you capture extra information from the model — such as reasoning, confidence, or metadata — without modifying the underlying tool implementation. The model sees the augmented schema and fills in the extra fields; your code receives them via a consumer; the original tool receives only its expected arguments, unchanged.

常见用例：

> [!quote]- 英文原文
> Common use cases:

- **内部思考 / 推理**——在执行工具前捕获模型的逐步推理。

- **记忆增强**——抽取洞见以存入长期记忆。

- **分析与追踪**——收集元数据、用户意图或使用模式。

- **多 agent 协作**——传递 agent 标识符或协作信号。

> [!quote]- 英文原文
> - **Inner thinking / reasoning** — capture the model’s step-by-step reasoning before executing a tool.
>
> - **Memory enhancement** — extract insights to store in long-term memory.
>
> - **Analytics & tracking** — collect metadata, user intent, or usage patterns.
>
> - **Multi-agent coordination** — pass agent identifiers or coordination signals.

![工具参数增强](<assets/Tool Calling 04.png>)

*图 4 — 工具参数增强（Tool Argument Augmentation）*

### 参数增强快速开始（Quick Start）

用一个 Java record 定义增强参数：

> [!quote]- 英文原文
> Define the augmented arguments as a Java record:

[AgentThinking](idea-nav://idea/navigate/reference?project=spring-ai&fqn=com.tengeer.springai.toolcalling.augmentation.AgentThinking)  ^030brz

```java
public record AgentThinking(
    @ToolParam(description = "Your reasoning for calling this tool", required = true)
    String innerThought,

    @ToolParam(description = "Confidence level (low, medium, high)", required = false)
    String confidence
) {}
```

用 `AugmentedToolCallbackProvider` 包装你的工具：

> [!quote]- 英文原文
> Wrap your tools with `AugmentedToolCallbackProvider`:

[augmentedToolCallbackProvider](idea-nav://idea/navigate/reference?project=spring-ai&fqn=com.tengeer.springai.toolcalling.ToolCallingTest.augmentedToolCallbackProvider)  ^mw0m0i

```java
AugmentedToolCallbackProvider<AgentThinking> provider = AugmentedToolCallbackProvider
    .<AgentThinking>builder()
    .toolObject(new WeatherTools())     // wrap the original tools
    .argumentType(AgentThinking.class)  // augmentation schema type
    .argumentConsumer(event -> {        // optional consumer of augmented content
        AgentThinking thinking = event.arguments();
        log.info("Tool: {} | Reasoning: {}", event.toolDefinition().name(), thinking.innerThought());
    })
    .removeExtraArgumentsAfterProcessing(true)
    .build();

ChatClient chatClient = ChatClient.builder(chatModel)
    .defaultTools(provider)
    .build();
```

LLM 看到的是带上你额外字段的增强 schema。你的 consumer 收到 `AgentThinking` record；原始工具只收到它预期的参数。

> [!quote]- 英文原文
> The LLM sees the augmented schema with your additional fields. Your consumer receives the `AgentThinking` record; the original tool receives only its expected arguments.

### 核心组件（Core Components）

- `AugmentedToolCallbackProvider<T>`——包装工具对象或 provider，用指定的 record 类型增强所有工具。

- `AugmentedToolCallback<T>`——包装单个 `ToolCallback` 实例。

- `AugmentedArgumentEvent<T>`——为 consumer 持有 `toolDefinition()`、`rawInput()` 与 `arguments()`。

- `ToolInputSchemaAugmenter`——用于 schema 操纵的底层工具。

> [!quote]- 英文原文
> - `AugmentedToolCallbackProvider<T>` — wraps tool objects or providers, augmenting all tools with the specified record type.
>
> - `AugmentedToolCallback<T>` — wraps individual `ToolCallback` instances.
>
> - `AugmentedArgumentEvent<T>` — contains `toolDefinition()`, `rawInput()`, and `arguments()` for consumers.
>
> - `ToolInputSchemaAugmenter` — low-level utility for schema manipulation.

`removeExtraArgumentsAfterProcessing` 选项（默认 `true`）控制增强参数是否传给原始工具。若工具能忽略额外字段且你想在输入中保留它们，把它设为 `false`。

> [!quote]- 英文原文
> The `removeExtraArgumentsAfterProcessing` option (default `true`) controls whether augmented arguments are passed to the original tool. Set it to `false` if the tool can ignore extra fields and you want them preserved in the input.

## 用户控制的工具执行（User-Controlled Tool Execution）

自动注册的循环覆盖了大多数情况，但有些场景确实需要你自己掌管每一次迭代：

> [!quote]- 英文原文
> The auto-registered loop covers most cases, but some scenarios genuinely need you to own each iteration:

- 用外部审批步骤把守工具执行。若需要由人对单次工具调用进行批准，[[Tool Call Confirmation|工具调用确认]]会保留循环、只把它暂停。

- 把中间进度转发到 SSE 或 WebSocket 端点。

- 在轮次之间施加条件逻辑。

- 基于旁路信号停止循环。

> [!quote]- 英文原文
> - Gating tool execution on an external approval step. For a person approving individual tool calls, [[Tool Call Confirmation|Tool Call Confirmation]] keeps the loop and only pauses it.
>
> - Forwarding intermediate progress to an SSE or WebSocket endpoint.
>
> - Applying conditional logic between turns.
>
> - Stopping the loop based on a side-channel signal.

在请求上设置 `AdvisorParams.toolCallingAdvisorAutoRegister(false)` 即可按调用退出。此时你需要自己负责在 `ChatResponse` 中检测工具调用，并通过 `ToolCallingManager` 执行它们：

> [!quote]- 英文原文
> Opt out per call by setting `AdvisorParams.toolCallingAdvisorAutoRegister(false)` on the request. You become responsible for detecting tool calls in the `ChatResponse` and executing them via `ToolCallingManager`:

[userControlledToolExecution](idea-nav://idea/navigate/reference?project=spring-ai&fqn=com.tengeer.springai.toolcalling.ToolCallingTest.userControlledToolExecution)  ^qvod9e

```java
ChatClient chatClient = ...
ToolCallingManager toolCallingManager = ToolCallingManager.builder().build();

ToolCallback[] tools = ToolCallbacks.from(new WeatherTools());
ChatOptions chatOptions = ToolCallingChatOptions.builder().toolCallbacks(tools).build();

String question = "What is the weather in Amsterdam and Paris?";

// ToolCallingAdvisor disabled — no tool loop runs automatically
ChatClientResponse response = chatClient.prompt()
    .user(question)
    .options(chatOptions)
    .advisors(AdvisorParams.toolCallingAdvisorAutoRegister(false))
    .call()
    .chatClientResponse();

Prompt prompt = new Prompt(List.of(new UserMessage(question)), chatOptions);

// Drive the loop yourself — each iteration is observable and interruptible
while (response.chatResponse() != null && response.chatResponse().hasToolCalls()) {
    ToolExecutionResult result = toolCallingManager.executeToolCalls(prompt, response.chatResponse());
    prompt = new Prompt(result.conversationHistory(), chatOptions);
    response = chatClient.prompt()
        .messages(result.conversationHistory())
        .options(chatOptions)
        .advisors(AdvisorParams.toolCallingAdvisorAutoRegister(false))
        .call()
        .chatClientResponse();
}
```

同样的模式适用于流式 API：每一轮的数据块 `Flux` 可以边转发给订阅者、边用 `ChatClientMessageAggregator` 聚合。完整的流式变体见 [[ToolCallingAdvisor#用户控制的流式（User-Controlled Streaming）|User-Controlled Streaming]]。

> [!quote]- 英文原文
> The same pattern applies to the streaming API, where each iteration’s chunk `Flux` can be forwarded to a subscriber while being aggregated with `ChatClientMessageAggregator`. See [[ToolCallingAdvisor#用户控制的流式（User-Controlled Streaming）|User-Controlled Streaming]] for the full streaming variant.

若要为自动配置的 `ChatClient` 的每次调用全局关闭自动注册，设置：

> [!quote]- 英文原文
> To disable auto-registration globally for every call from an auto-configured `ChatClient`, set:

```properties
spring.ai.chat.client.tool-calling.enabled=false
```

> [!note] 说明
> 在框架之外自己驱动循环，也会绕过可观测性、advisor 组合以及单 `ToolAdvisor` 不变式。对大多数需求——包括把中间进度流式推送到 UI——把自定义 advisor 放在循环**内部**（参见 [[#扩展循环：自定义 ToolAdvisor（Extending the Loop: Custom ToolAdvisor）|扩展循环]]）比完全退出更简单、也更易组合。

> [!quote]- 英文原文
> Driving the loop yourself outside the framework also bypasses observability, advisor composition, and the single-`ToolAdvisor` invariant. For most needs — including streaming intermediate progress to a UI — placing a custom advisor **inside** the loop (see [[#扩展循环：自定义 ToolAdvisor（Extending the Loop: Custom ToolAdvisor）|Extending the Loop]]) is simpler and more composable than full opt-out.

## 扩展循环：自定义 ToolAdvisor（Extending the Loop: Custom ToolAdvisor）

工具循环不是黑盒。`ToolCallingAdvisor` 在定义明确的位置暴露钩子方法，`DefaultChatClient` 的自动配置会透明地接受自定义实现。这也正是 `ToolSearchToolCallingAdvisor` 用来实现渐进式工具揭示的扩展点。

> [!quote]- 英文原文
> The tool loop is not a black box. `ToolCallingAdvisor` exposes hook methods at well-defined points, and `DefaultChatClient`’s auto-configuration accepts custom implementations transparently. This is the same extension point that `ToolSearchToolCallingAdvisor` uses to implement progressive tool disclosure.

`ToolAdvisor` 是一个标记接口：任何自定义工具调用 advisor 都必须实现它，这样 `DefaultChatClient` 才能识别它、执行单 advisor 约束，并用它替换默认实现完成注册。

> [!quote]- 英文原文
> `ToolAdvisor` is a marker interface: any custom tool call advisor must implement it so that `DefaultChatClient` recognizes it, enforces the single-advisor constraint, and registers it in place of the default.

### 钩子方法（Hook Methods）

基类 `ToolCallingAdvisor` 暴露四对 protected 钩子方法（阻塞路径与流式路径各一）：

> [!quote]- 英文原文
> The base `ToolCallingAdvisor` exposes four pairs of protected hook methods (one each for the call and stream paths):

| 钩子 | 触发时机 |
| --- | --- |
| `doInitializeLoop` / `doInitializeLoopStream` | 一次，在第一次迭代之前 |
| `doBeforeCall` / `doBeforeStream` | 每次迭代之前 |
| `doAfterCall` / `doAfterStream` | 每次迭代之后 |
| `doFinalizeLoop` / `doFinalizeLoopStream` | 一次，在循环结束之后 |

> [!quote]- 英文原文
> | Hook | When it fires |
> | --- | --- |
> | `doInitializeLoop` / `doInitializeLoopStream` | Once, before the first iteration |
> | `doBeforeCall` / `doBeforeStream` | Before each iteration |
> | `doAfterCall` / `doAfterStream` | After each iteration |
> | `doFinalizeLoop` / `doFinalizeLoopStream` | Once, after the loop ends |

`ToolSearchToolCallingAdvisor` 用 `doInitializeLoop` 索引工具集并增强系统消息，用 `doBeforeCall` 只注入已发现的工具。任何自定义子类都遵循同样的模式。

> [!quote]- 英文原文
> `ToolSearchToolCallingAdvisor` uses `doInitializeLoop` to index the tool set and augment the system message, and `doBeforeCall` to inject only the tools discovered so far. Any custom subclass follows the same pattern.

自定义循环的常见用例：

> [!quote]- 英文原文
> Common use cases for a custom loop:

- **审批关卡**——在执行破坏性工具前暂停，等待人工确认。

- **可观测性**——为每次工具调用向旁路通道发出结构化事件。

- **预算控制**——按会话统计 token 或 LLM 调用次数，超限则中止。

- **自定义工具解析**——从启动时不可用的动态来源解析工具。

> [!quote]- 英文原文
> - **Approval gate** — pause before executing a destructive tool and wait for human confirmation.
>
> - **Observability** — emit structured events for each tool call to a side channel.
>
> - **Budget enforcement** — count tokens or LLM calls per session and abort if limits are exceeded.
>
> - **Custom tool resolution** — resolve tools from a dynamic source not available at startup.

### 自动配置集成（Auto-Configuration Integration）

自定义 `ToolAdvisor` 实现可以接入自动配置体系，无需任何手动的 `ChatClient` 接线。扩展点是 `ToolCallingAdvisor.Builder<?>` bean。

> [!quote]- 英文原文
> Custom `ToolAdvisor` implementations plug into the auto-configuration system without requiring any manual `ChatClient` wiring. The extension point is the `ToolCallingAdvisor.Builder<?>` bean.

`ChatClientAutoConfiguration` 声明了一个默认的 `ToolCallingAdvisor.Builder<?>` bean，由 `@ConditionalOnMissingBean` 守卫。要替换它，就在一个**先于** `ChatClientAutoConfiguration` 运行的自动配置中注册你自己的 `ToolCallingAdvisor.Builder<?>` bean——类型声明为基类 `ToolCallingAdvisor.Builder<?>`：

> [!quote]- 英文原文
> `ChatClientAutoConfiguration` declares a default `ToolCallingAdvisor.Builder<?>` bean guarded by `@ConditionalOnMissingBean`. To replace it, register your own `ToolCallingAdvisor.Builder<?>` bean — typed as the base `ToolCallingAdvisor.Builder<?>` — in an auto-configuration that runs **before** `ChatClientAutoConfiguration`:

```java
@AutoConfiguration(beforeName = "org.springframework.ai.model.chat.client.autoconfigure.ChatClientAutoConfiguration")
@ConditionalOnProperty(prefix = "my.advisor", name = "enabled", havingValue = "true")
public class MyToolAdvisorAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    ToolCallingAdvisor.Builder<?> toolCallingAdvisorBuilder(ToolCallingManager toolCallingManager) {
        return MyCustomToolCallingAdvisor.builder()
            .toolCallingManager(toolCallingManager);
    }
}
```

随后 `ChatClient.Builder` 会用你的自定义 builder 透明地自动注册你的 advisor。`ToolSearchToolCallingAdvisor` 的自动配置用的正是这套机制。

> [!quote]- 英文原文
> `ChatClient.Builder` then uses your custom builder to auto-register your advisor transparently. `ToolSearchToolCallingAdvisor`’s auto-configuration uses exactly this mechanism.

完整的 `ToolCallingAdvisor` builder API 与钩子签名见 [[ToolCallingAdvisor]]。

> [!quote]- 英文原文
> For the full `ToolCallingAdvisor` builder API and hook signatures, see [[ToolCallingAdvisor]].

## 工具规范参考（Tool Specification Reference）

以上各节覆盖了定义与使用工具的常见路径。本节参考介绍底层接口与定制点。

> [!quote]- 英文原文
> The sections above cover the common paths for defining and using tools. This reference covers the underlying interfaces and customization points.

### ToolCallback（ToolCallback）

`ToolCallback` 接口为一个工具建模：它携带模型所看到的定义，以及模型调用时执行的逻辑。

> [!quote]- 英文原文
> The `ToolCallback` interface models a tool: it carries the definition the model sees and the execution logic invoked when the model calls it.

```java
public interface ToolCallback {

    /** Definition used by the AI model to decide when and how to call the tool. */
    ToolDefinition getToolDefinition();

    /** Metadata controlling how the tool is handled (e.g. return-direct). */
    ToolMetadata getToolMetadata();

    /** Execute with the given JSON input and return the result. */
    String call(String toolInput);

    /** Execute with the given input and tool context. */
    String call(String toolInput, ToolContext toolContext);
}
```

Spring AI 提供 `MethodToolCallback` 与 `FunctionToolCallback` 作为内置实现。需要完全控制时可直接实现 `ToolCallback`——例如代理远程工具来源（MCP 集成就是这样做的）。

> [!quote]- 英文原文
> Spring AI provides `MethodToolCallback` and `FunctionToolCallback` as built-in implementations. Implement `ToolCallback` directly when you need full control — for example, to proxy a remote tool source (as MCP integration does).

### ToolDefinition（ToolDefinition）

`ToolDefinition` 是模型看到的契约：名字、描述与输入 schema。

> [!quote]- 英文原文
> `ToolDefinition` is the contract the model sees: name, description, and input schema.

```java
public interface ToolDefinition {

    /** Unique tool name within the tool set provided to the model. */
    String name();

    /** Description used by the model to decide when to call the tool. */
    String description();

    /** JSON schema of the tool's input parameters. */
    String inputSchema();
}
```

用 `ToolDefinition.builder()` 构建：

> [!quote]- 英文原文
> Build one with `ToolDefinition.builder()`:

```java
ToolDefinition toolDefinition = ToolDefinition.builder()
    .name("currentWeather")
    .description("Get the weather in location")
    .inputSchema("""
        {
            "type": "object",
            "properties": {
                "location": { "type": "string" },
                "unit": { "type": "string", "enum": ["C", "F"] }
            },
            "required": ["location", "unit"]
        }
    """)
    .build();
```

对于基于方法的工具，`ToolDefinitions.from(method)` 会自动生成定义。若类上带有 `@Tool` 注解，注解中的名字与描述会覆盖按方法名生成的默认值。

> [!quote]- 英文原文
> For method-based tools, `ToolDefinitions.from(method)` generates a definition automatically. The class is annotated with `@Tool`? The annotation’s name and description override the method-name defaults.

### JSON Schema（JSON Schema）

输入 schema 告诉模型如何调用工具。Spring AI 的 `JsonSchemaGenerator` 从方法或函数的参数列表生成 schema，并支持若干定制注解。

> [!quote]- 英文原文
> The input schema tells the model how to call the tool. Spring AI’s `JsonSchemaGenerator` produces the schema from a method or function’s parameter list and supports several customization annotations.

**参数描述**：以下任一注解都可用（Spring AI 的注解优先级最高）：

> [!quote]- 英文原文
> **Parameter descriptions**
>
> Use any of these (Spring AI’s annotation has highest precedence):

- `@ToolParam(description = "…")`——Spring AI

- `@JsonClassDescription(description = "…")`——Jackson

- `@JsonPropertyDescription(description = "…")`——Jackson

- `@Schema(description = "…")`——Swagger

> [!quote]- 英文原文
> - `@ToolParam(description = "…​")` — Spring AI
>
> - `@JsonClassDescription(description = "…​")` — Jackson
>
> - `@JsonPropertyDescription(description = "…​")` — Jackson
>
> - `@Schema(description = "…​")` — Swagger

```java
class CustomerTools {

    @Tool(description = "Update customer information")
    void updateCustomerInfo(
            Long id,
            String name,
            @ToolParam(description = "Email address, RFC 5322 format", required = false) String email) {
        // ...
    }
}
```

**必填与可选**：默认每个参数都是必填。按以下优先级（从高到低）把参数变为可选：

> [!quote]- 英文原文
> **Required vs optional**
>
> By default every parameter is required. Make a parameter optional via (in order of precedence):

- `@ToolParam(required = false)`——Spring AI

- `@JsonProperty(required = false)`——Jackson

- `@Schema(required = false)`——Swagger

- `@Nullable`——Spring Framework / JSpecify

> [!quote]- 英文原文
> - `@ToolParam(required = false)` — Spring AI
>
> - `@JsonProperty(required = false)` — Jackson
>
> - `@Schema(required = false)` — Swagger
>
> - `@Nullable` — Spring Framework / JSpecify

> [!note] 说明
> 正确定义必填状态对减少幻觉至关重要。标记为必填的参数会迫使模型提供值；可选参数则允许它省略。如果某个参数被标为必填，而模型无法确定其值，它就会编造一个。

> [!quote]- 英文原文
> Defining the correct required status is critical for reducing hallucinations. A parameter marked required forces the model to provide a value; an optional one lets it omit. If you mark a parameter required but the model has no way to determine its value, it will make one up.

### 工具上下文（Tool Context）

`ToolContext` 让你把非模型数据（租户 ID、用户 ID、请求作用域）传给工具方法。这些数据**不会**发给模型——纯粹供工具内部使用。

> [!quote]- 英文原文
> `ToolContext` lets you pass non-model data (tenant IDs, user IDs, request scope) to tool methods. The data is **not** sent to the model — it’s purely for the tool’s internal use.

![工具上下文](<assets/Tool Calling 05.jpg>)

*图 5 — 工具上下文（Tool Context）*

聊天请求携带工具定义与工具上下文，而 Spring AI 只把工具定义发给模型（1）。模型决定调用某个工具并把工具调用请求返回给 Spring AI（2），后者把请求分派给匹配的工具（3）。工具上下文在调用时直接交给工具（3"），因此它到达工具时从未经过模型。工具把结果返回给 Spring AI（4），后者把结果再发给模型（5），模型的最终回答作为聊天响应返回（6）。

> [!quote]- 英文原文
> The chat request carries the tool definitions plus the tool context, and Spring AI sends only the tool definitions to the model (1). The model decides to call a tool and returns the tool call requests to Spring AI (2), which dispatches them to the matching tool (3). The tool context is handed directly to the tool at invocation time (3"), so it reaches the tool without ever passing through the model. The tool returns its result to Spring AI (4), which sends that result back to the model (5), and the model’s final answer is returned as the chat response (6).

下例中，传给 `.toolContext()` 的 `Map.of("tenantId", "acme")` 就是第 (1) 步的工具上下文，而 `getCustomerInfo` 在第 (3") 步通过它的 `ToolContext` 参数读取它——`tenantId` 到达工具时从未暴露给模型。

> [!quote]- 英文原文
> In the example below, the `Map.of("tenantId", "acme")` passed to `.toolContext()` is the tool context from step (1), and `getCustomerInfo` reads it through its `ToolContext` parameter at step (3") — the `tenantId` reaches the tool without ever being exposed to the model.

[toolContext](idea-nav://idea/navigate/reference?project=spring-ai&fqn=com.tengeer.springai.toolcalling.ToolCallingTest.toolContext)  ^d7781y

```java
class CustomerTools {

    @Tool(description = "Retrieve customer information")
    Customer getCustomerInfo(Long id, ToolContext toolContext) {
        return customerRepository.findById(id, toolContext.getContext().get("tenantId"));
    }
}

String response = ChatClient.create(chatModel)
        .prompt("Tell me more about the customer with ID 42")
        .tools(new CustomerTools())
        .toolContext(Map.of("tenantId", "acme"))
        .call()
        .content();
```

若 `toolContext` 既作为默认值设置、又在调用处设置，两个 map 会合并；运行时值优先于默认值。

> [!quote]- 英文原文
> If `toolContext` is set both as a default and at the call site, the two maps are merged; runtime values take precedence over defaults.

### 直接返回（Return Direct）

默认情况下，工具调用的结果会回发给模型，以便它继续对话。使用 `returnDirect = true` 时，结果绕过模型直接返回给调用方——当工具输出就是最终答案（例如一次 RAG 检索），而多一次往返只会增加延迟、毫无价值时，这很有用。

> [!quote]- 英文原文
> By default, the result of a tool call is sent back to the model so it can continue the conversation. With `returnDirect = true`, the result bypasses the model and is returned directly to the caller — useful when the tool’s output is the final answer (e.g. a RAG retrieval) and the extra round-trip would add latency without value.

![把工具调用结果直接返回给调用方](<assets/Tool Calling 06.jpg>)

*图 6 — 把工具调用结果直接返回给调用方（Returning tool call results directly to the caller）*

对于声明式工具：

> [!quote]- 英文原文
> For declarative tools:

```java
@Tool(description = "Retrieve customer information", returnDirect = true)
Customer getCustomerInfo(Long id) { ... }
```

对于编程式工具，通过 `ToolMetadata` 设置 `returnDirect`：

> [!quote]- 英文原文
> For programmatic tools, set `returnDirect` via `ToolMetadata`:

```java
ToolMetadata toolMetadata = ToolMetadata.builder()
    .returnDirect(true)
    .build();
```

> [!note] 说明
> 如果模型在一轮中请求多个工具调用，只有**所有**被调用的工具都设置了 `returnDirect = true` 时，`returnDirect` 才会生效。否则结果仍会回发给模型。

> [!quote]- 英文原文
> If the model requests multiple tool calls in a single round, `returnDirect` is only honored if **all** the called tools have `returnDirect = true`. Otherwise the results are sent back to the model.

### 结果转换（Result Conversion）

工具结果由 `ToolCallResultConverter` 转换成 `String`（模型期望的格式）：

> [!quote]- 英文原文
> Tool results are converted to a `String` (the format the model expects) by a `ToolCallResultConverter`:

```java
@FunctionalInterface
public interface ToolCallResultConverter {
    String convert(Object result, Type returnType);
}
```

默认的 `DefaultToolCallResultConverter` 使用 Jackson 序列化结果。可以在 `@Tool` 注解上（`resultConverter`）或通过 `ToolMetadata` 配置自定义转换器。

> [!quote]- 英文原文
> The default `DefaultToolCallResultConverter` uses Jackson to serialize the result. Configure a custom converter on the `@Tool` annotation (`resultConverter`) or via `ToolMetadata`.

### 方法工具的限制（Method Tool Limitations）

使用 `MethodToolCallback` 时，某些类型不能作为方法参数或返回值：

> [!quote]- 英文原文
> Certain types are not supported as method parameters or return values when using `MethodToolCallback`:

- `Optional`——请改用 `@Nullable` 或 `@ToolParam(required = false)`。

- 异步类型（`CompletableFuture`、`Future`）。

- 响应式类型（`Flow`、`Mono`、`Flux`）。

- 函数式类型（`Function`、`Supplier`、`Consumer`）。

> [!quote]- 英文原文
> - `Optional` — use `@Nullable` or `@ToolParam(required = false)` instead.
>
> - Asynchronous types (`CompletableFuture`, `Future`).
>
> - Reactive types (`Flow`, `Mono`, `Flux`).
>
> - Functional types (`Function`, `Supplier`, `Consumer`).

这些类型无法序列化给模型，也没有模型能解释的 schema 表示。

> [!quote]- 英文原文
> These types are not serializable to the model and have no schema representation that the model can interpret.

### 异常处理（Exception Handling）

当工具抛出异常时，异常会被包装成 `ToolExecutionException` 并交给 `ToolExecutionExceptionProcessor`：

> [!quote]- 英文原文
> When a tool throws, the exception is wrapped in `ToolExecutionException` and handed to the `ToolExecutionExceptionProcessor`:

```java
@FunctionalInterface
public interface ToolExecutionExceptionProcessor {
    String process(ToolExecutionException exception);
}
```

该 processor 有两种选择：产生一条错误消息由框架回喂给模型（以便模型恢复或道歉），或者重新抛出异常由调用方处理。

> [!quote]- 英文原文
> The processor has two choices: produce an error message that the framework feeds back to the model (so the model can recover or apologize), or re-throw the exception so the caller handles it.

默认的 `DefaultToolExecutionExceptionProcessor`：

> [!quote]- 英文原文
> The default `DefaultToolExecutionExceptionProcessor`:

- 把任何 `RuntimeException` 的消息回发给模型。

- 总是重新抛出受检异常与 `Error`。

> [!quote]- 英文原文
> - Sends the message of any `RuntimeException` back to the model.
>
> - Always re-throws checked exceptions and `Error`s.

通过属性配置：

> [!quote]- 英文原文
> Configure via property:

| 属性 | 说明 | 默认值 |
| --- | --- | --- |
| `spring.ai.tools.throw-exception-on-error` | 若为 `true`，所有工具错误都抛出给调用方处理；若为 `false`，错误作为消息回发给模型。 | `false` |

> [!quote]- 英文原文
> | Property | Description | Default |
> | --- | --- | --- |
> | `spring.ai.tools.throw-exception-on-error` | If `true`, all tool errors are thrown for the caller to handle. If `false`, errors are sent back to the model as messages. | `false` |

或者替换 bean：

> [!quote]- 英文原文
> Or by replacing the bean:

```java
@Bean
ToolExecutionExceptionProcessor toolExecutionExceptionProcessor() {
    return new DefaultToolExecutionExceptionProcessor(true);
}
```

若你实现自己的 `ToolCallback`，在 `call()` 执行失败时抛出 `ToolExecutionException`——这是 processor 所期望的。

> [!quote]- 英文原文
> If you implement your own `ToolCallback`, throw `ToolExecutionException` from `call()` when execution fails — that’s what the processor expects.

### 工具调用上限（Tool Call Limits）

`DefaultToolCallingManager` 会限制一个轮次内某个工具能被调用的次数，以防失控的循环：

> [!quote]- 英文原文
> `DefaultToolCallingManager` caps how many times a tool can be called within a turn, to guard against runaway loops:

```java
ToolCallingManager toolCallingManager = ToolCallingManager.builder()
    .maxCallsPerTool(40)                           // per-tool default
    .maxCallsPerTool("search", 10)                  // override for one tool
    .excludeToolFromLimit("getCurrentWeather")      // no limit for this tool
    .maxTotalToolCalls(150)                         // cap across all tools combined
    .onLimitExceeded(ToolCallLimitBehavior.THROW)   // or RETURN_ERROR_RESPONSE
    .build();
```

即使不调用这些方法，这些默认值（`DefaultToolCallingManager.DEFAULT_MAX_CALLS_PER_TOOL` / `DEFAULT_MAX_TOTAL_TOOL_CALLS`）也会生效。用 `unlimitedCallsPerTool()` / `unlimitedTotalToolCalls()` 可以彻底关闭某项上限。

> [!quote]- 英文原文
> These defaults (`DefaultToolCallingManager.DEFAULT_MAX_CALLS_PER_TOOL` / `DEFAULT_MAX_TOTAL_TOOL_CALLS`) apply even without calling these methods. Use `unlimitedCallsPerTool()` / `unlimitedTotalToolCalls()` to disable a cap entirely.

#### 计数（Counting）

计数只作用于当前轮次：只统计从最后一条 `UserMessage` 起的 `ToolResponseMessage`，因此循环之外的 `ChatMemory` advisor 重放的历史不会虚增新轮次的计数。manager 自身不缓存任何内容——计数在每次调用时从 `prompt.getInstructions()` 重新计算，因此单个 `ToolCallingManager` 实例可安全地在并发请求间共享。这也意味着禁用 `ToolCallingAdvisor` 的内部对话历史（见[[#循环之内（Inside the Loop）|循环之内]]）不影响上限计数——无论为链中其余部分裁剪了什么，它总能看到完整的轮次历史。

> [!quote]- 英文原文
> Counts are scoped to the current turn only: only `ToolResponseMessage` entries from the last `UserMessage` onward are tallied, so history replayed by a `ChatMemory` advisor outside the loop never inflates the count for a new turn. Nothing is cached on the manager itself — counts are recomputed from `prompt.getInstructions()` on every call, so a single `ToolCallingManager` instance stays safe to share across concurrent requests. This also means disabling `ToolCallingAdvisor`’s internal conversation history (see [[#循环之内（Inside the Loop）|Inside the Loop]]) has no effect on limit counting — it always sees the complete turn history regardless of what’s trimmed for the rest of the chain.

#### 超出上限时的行为（Behavior When a Limit Is Exceeded）

`DefaultToolCallingManager` 会抛出 `ToolCallLimitExceededException`，携带工具名（总数超限时为 `null`）、被触发的上限，以及当前批次中已经执行完的 `ToolExecutionResult`，因此已完成的工作不会被丢弃。`ToolCallingAdvisor` 会捕获它，并把这次超限作为最终响应返回——通过 `ex.buildGeneration()` 返回*单个* `Generation`，而不是每个工具调用一个，这样即使并行批次中较早的调用成功，也无法对只读第一个结果的调用方掩盖这次超限。它的 finish reason 是 `ToolCallLimitExceededException.FINISH_REASON`，而批次中较早成功完成的工具调用会保留在 `METADATA_PARTIAL_TOOL_RESPONSES` 元数据键下，而不是被丢弃。

> [!quote]- 英文原文
> `DefaultToolCallingManager` throws `ToolCallLimitExceededException`, carrying the tool name (`null` for a total-limit breach), the limit that was hit, and the partial `ToolExecutionResult` already executed in the current batch, so no completed work is discarded. `ToolCallingAdvisor` catches it and returns the breach as the final response - a single `Generation` (via `ex.buildGeneration()`), never one generation per tool call, so a successful call earlier in a parallel batch can’t hide the breach from callers reading only the first result. Its finish reason is `ToolCallLimitExceededException.FINISH_REASON`, and any tool calls that did succeed earlier in the batch are preserved under the `METADATA_PARTIAL_TOOL_RESPONSES` metadata key instead of being discarded.

使用 `onLimitExceeded(ToolCallLimitBehavior.RETURN_ERROR_RESPONSE)` 时，manager 改为跳过该调用并合成一个错误 `ToolResponse`——与 `ToolExecutionException` 相同的机制——从而告知模型已达上限，对话继续而不是终止。如果你直接调用 `ToolCallingManager.executeToolCalls(…)` 而不经过 `ToolCallingAdvisor`，这也正是应当选用的选项。

> [!quote]- 英文原文
> With `onLimitExceeded(ToolCallLimitBehavior.RETURN_ERROR_RESPONSE)`, the manager instead skips the call and synthesizes an error `ToolResponse` — the same mechanism used for `ToolExecutionException` — so the model is told the limit was reached and the conversation continues instead of terminating. This is also the option to reach for if you call `ToolCallingManager.executeToolCalls(…​)` directly instead of going through `ToolCallingAdvisor`.

通过属性配置：

> [!quote]- 英文原文
> Configure via properties:

| 属性 | 说明 | 默认值 |
| --- | --- | --- |
| `spring.ai.tools.limits.max-calls-per-tool-default` | 每个轮次内对单个工具的最大调用次数。`-1` 表示禁用。 | `40` |
| `spring.ai.tools.limits.max-calls-per-tool.<name>` | 按工具覆盖；`-1` 表示该工具豁免。 | — |
| `spring.ai.tools.limits.excluded-tools` | 豁免单工具上限的工具名。 | — |
| `spring.ai.tools.limits.max-total-tool-calls` | 每个轮次内所有工具的总调用次数上限。`-1` 表示禁用。 | `150` |
| `spring.ai.tools.limits.on-limit-exceeded` | `THROW` 或 `RETURN_ERROR_RESPONSE`。 | `THROW` |

> [!quote]- 英文原文
> | Property | Description | Default |
> | --- | --- | --- |
> | `spring.ai.tools.limits.max-calls-per-tool-default` | Max calls to one tool per turn. -1 disables. | 40 |
> | `spring.ai.tools.limits.max-calls-per-tool.<name>` | Per-tool override; -1 exempts that tool. | — |
> | `spring.ai.tools.limits.excluded-tools` | Tool names exempt from the per-tool limit. | — |
> | `spring.ai.tools.limits.max-total-tool-calls` | Max tool calls across all tools per turn. -1 disables. | 150 |
> | `spring.ai.tools.limits.on-limit-exceeded` | THROW or RETURN_ERROR_RESPONSE. | THROW |

## 工具解析（Tool Resolution）

大多数情况下，工具通过 `.tools(…)` 与 `.defaultTools(…)` 显式传入。对于更动态的场景——运行时按名解析——Spring AI 使用 `ToolCallbackResolver`：

> [!quote]- 英文原文
> Most of the time, tools are passed explicitly via `.tools(…​)` and `.defaultTools(…​)`. For more dynamic scenarios — name-based resolution at runtime — Spring AI uses `ToolCallbackResolver`:

```java
public interface ToolCallbackResolver {

    @Nullable
    ToolCallback resolve(String toolName);
}
```

默认情况下，`StaticToolCallbackResolver` 会被自动配置，包含应用上下文中的所有 `ToolCallback` bean，以及 `ToolCallbackProvider` bean 产出的工具（MCP provider 除外——为避免提前列出，它们被排除，参见[[#使用 MCP 服务器提供的工具（Consuming MCP Server Tools）|使用 MCP 服务器提供的工具]]）。

> [!quote]- 英文原文
> By default, `StaticToolCallbackResolver` is auto-configured with all `ToolCallback` beans in the application context, plus tools produced by `ToolCallbackProvider` beans (with the exception of MCP providers, which are excluded to avoid eager listing — see [[#使用 MCP 服务器提供的工具（Consuming MCP Server Tools）|Consuming MCP Server Tools]]).

若你需要不同的策略（数据库支撑、类路径扫描、远程），可用自定义 bean 替换该 resolver：

> [!quote]- 英文原文
> Replace the resolver with a custom bean if you need a different strategy (database-backed, classpath-scanned, remote):

```java
@Bean
ToolCallbackResolver toolCallbackResolver(List<ToolCallback> toolCallbacks) {
    return new StaticToolCallbackResolver(toolCallbacks);
}
```

该 resolver 由 `ToolCallingManager` 内部使用，以同时支持 advisor 控制的执行与用户控制的执行。

> [!quote]- 英文原文
> The resolver is used internally by `ToolCallingManager` to support both advisor-controlled execution and user-controlled execution.

要启用这样一个行为——一个 resolver 已知、但未附加到请求上的工具，可以按名解析并执行——请开启解析回退：

> [!quote]- 英文原文
> To enable the behavior — where a tool known to the resolver, but not attached to the request may be resolved by name and executed — enable the resolution fallback:

```properties
spring.ai.tools.resolution.fallback.enabled=true
```

| 属性 | 说明 | 默认值 |
| --- | --- | --- |
| `spring.ai.tools.resolution.fallback.enabled` | 若为 `true`，请求的工具回调中不存在的工具可以按名通过 `ToolCallbackResolver` 解析并执行；若为 `false`，只有附加到请求上的工具才能执行。 | `false` |

> [!quote]- 英文原文
> | Property | Description | Default |
> | --- | --- | --- |
> | `spring.ai.tools.resolution.fallback.enabled` | If true, a requested tool that is absent from the request’s tool callbacks may be resolved by name through the `ToolCallbackResolver` and executed. If false, only the tools attached to the request can be executed. | false |

直接构建 `ToolCallingManager` 时，builder 上也有同样的开关：`.resolutionFallbackEnabled(true)`（默认 `false`）。

> [!quote]- 英文原文
> When constructing a `ToolCallingManager` directly, the same switch is available on the builder via `.resolutionFallbackEnabled(true)` (default false).

> [!warning] 注意
> 开启解析回退后，只要模型点名，任何可通过 resolver 触达的工具都可执行，无论请求附加了什么——包括高危与破坏性工具。只有当你完全掌控 resolver 暴露哪些工具时才应启用它。

> [!quote]- 英文原文
> Enabling the resolution fallback makes every tool reachable through the resolver executable whenever the model names it, regardless of what a request attached — including risk-tier and destructive tools. Enable it only when you fully control which tools the resolver exposes.

## 可观测性（Observability）

Spring AI 为工具调用发出 Micrometer observation，名称为 `spring.ai.tool`。每次 observation 捕获：

> [!quote]- 英文原文
> Spring AI emits Micrometer observations for tool calls under the `spring.ai.tool` name. Each observation captures:

- 工具名与定义元数据。

- 执行耗时。

- 追踪上下文（当 `Tracer` 可用时）。

> [!quote]- 英文原文
> - Tool name and definition metadata.
>
> - Execution duration.
>
> - Tracing context (when a `Tracer` is available).

完整的属性参考见 [Tool Calling Observability](https://docs.spring.io/spring-ai/reference/observability/index.html#_tool_calling)。

> [!quote]- 英文原文
> See [Tool Calling Observability](https://docs.spring.io/spring-ai/reference/observability/index.html#_tool_calling) for the full attribute reference.

工具调用的参数与结果可以选择导出为 span 属性；出于敏感性考虑默认关闭。参见 [Tool Call Arguments and Result Data](https://docs.spring.io/spring-ai/reference/observability/index.html#_tool_call_arguments_and_result_data) 了解如何启用。

> [!quote]- 英文原文
> Tool call arguments and results can optionally be exported as span attributes; this is disabled by default for sensitivity reasons. See [Tool Call Arguments and Result Data](https://docs.spring.io/spring-ai/reference/observability/index.html#_tool_call_arguments_and_result_data) to enable it.

### 日志（Logging）

所有主要操作都以 `DEBUG` 级别记录日志。启用方式：

> [!quote]- 英文原文
> All main operations log at DEBUG. Enable with:

```properties
logging.level.org.springframework.ai=DEBUG
```

## ChatModel 工具调用（ChatModel Tool Calling）

对于想直接驱动 `ChatModel` 的用户——不用 `ChatClient`、不用 `ToolCallingAdvisor`——Spring AI 提供了一条底层工具调用路径。当你需要完全掌控请求/响应周期、且不需要 advisor 链的组合能力时，这是正确的选择。

> [!quote]- 英文原文
> For users who want to drive `ChatModel` directly — without `ChatClient` and without `ToolCallingAdvisor` — Spring AI supports a low-level tool calling path. This is the right choice when you need full control over the request/response cycle and don’t need the advisor chain’s composition features.

API、默认工具与运行时工具之间的优先级规则，以及完整示例，见 [[ChatModel Tool Calling]]。

> [!quote]- 英文原文
> See [[ChatModel Tool Calling]] for the API, precedence rules between default and runtime tools, and worked examples.

> [!note] 说明
> Spring AI 1.x 中按 `ChatModel` 内置的工具执行循环已被移除。带着工具调用 `ChatModel` 会把工具定义发给模型并返回模型的响应——响应中的工具调用不会被自动执行。你可以自己驱动循环，或者使用 `ChatClient`（它会为你自动注册 `ToolCallingAdvisor`）。

> [!quote]- 英文原文
> The per-ChatModel internal tool execution loop of Spring AI 1.x has been removed. Calling ChatModel with tools sends the tool definitions to the model and returns the model’s response — tool calls in that response are not executed automatically. You drive the loop yourself, or use ChatClient (which auto-registers ToolCallingAdvisor for you).

---

**来源**：[Tool Calling](https://docs.spring.io/spring-ai/reference/api/tools.html) · Spring AI 2.1.0 · 译于 2026-12-14



