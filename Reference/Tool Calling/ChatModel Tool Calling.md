---
title: ChatModel 工具调用
source: https://docs.spring.io/spring-ai/reference/api/tools/chatmodel-tool-calling.html
source_title: ChatModel Tool Calling
project: Spring AI
version: 2.1.0
layout: zh-fold
link_mode: auto
translated_at: 2026-12-14
---

# ChatModel 工具调用（ChatModel Tool Calling）

> 阅读约定：正文以中文为主；每段之后的折叠块「英文原文」为对应英文原文，点击展开即可核对；表格、列表按整块折叠；代码保持原样。跨文档链接在目标笔记尚未翻译时指向原站对应小节；目标笔记翻译完成时，链接维护会自动把它回填成 vault 内深链。

`ChatModel` 是与聊天提供商打交道的底层请求/响应接口。它接受工具定义，把它们发送给模型，并返回模型的响应。该响应中的工具调用**不会**被自动执行——那是调用方的职责。

> [!quote]- 英文原文
> `ChatModel` is the low-level request/response interface to a chat provider. It accepts tool definitions, sends them to the model, and returns the model’s response. Tool calls in that response are **not** executed automatically — that’s the caller’s responsibility.

对大多数应用而言，[[Tool Calling|ChatClient]] 才是推荐的入口：它通过 [[ToolCallingAdvisor|ToolCallingAdvisor]] 处理工具调用循环，能与记忆、可观测性 advisor 组合，并支持自动配置扩展点。本页面向那些有意选择更底层路径的用户。

> [!quote]- 英文原文
> For most applications, [[Tool Calling|ChatClient]] is the recommended entry point: it handles the tool-calling loop via [[ToolCallingAdvisor|ToolCallingAdvisor]], composes with memory and observability advisors, and supports auto-configuration extension points. This page is for users who deliberately want the lower-level path.

## 何时直接使用 `ChatModel`（When to Use `ChatModel` Directly）

以下情况适合直接使用 `ChatModel`：

- 你不想要 advisor 链（没有记忆 advisor、没有可观测性 advisor、没有 `ToolCallingAdvisor`）。

- 你正在把工具调用集成进一个自带循环的自定义编排器（领域专用的工作流引擎、非 Spring 的 agent 框架）。

- 你正在 Spring AI 之上构建基础设施——例如一个自定义的 `ChatClient` 实现，或一个暴露自己高层 API 的库。

> [!quote]- 英文原文
> `ChatModel` is the right choice when:
>
> - You don’t want the advisor chain (no memory advisor, no observability advisor, no `ToolCallingAdvisor`).
>
> - You’re integrating tool calling into a custom orchestrator (a domain-specific workflow engine, a non-Spring agent framework) that owns its own loop.
>
> - You’re building infrastructure on top of Spring AI — for example, a custom `ChatClient` implementation, or a library that exposes its own higher-level API.

除此之外的一切——聊天应用、RAG、agentic 工作流、工具密集的助手——都请使用 [[Tool Calling|ChatClient]]。

> [!quote]- 英文原文
> For everything else — chat applications, RAG, agentic workflows, tool-heavy assistants — use [[Tool Calling|ChatClient]].

## 不执行内部工具调用（No Internal Tool Execution）

`ChatModel` 不执行工具调用。`ChatModel.call(prompt)` 与 `ChatModel.stream(prompt)` 返回模型的原始响应，其中包含任何工具调用请求，但不执行它们。执行所请求的工具并重新调用模型是调用方的职责——参见[[#手动驱动循环（Driving the Loop Manually）|手动驱动循环]]。

> [!quote]- 英文原文
> `ChatModel` does not execute tool calls. `ChatModel.call(prompt)` and `ChatModel.stream(prompt)` return the model’s raw response, including any tool call requests, without executing them. Executing the requested tools and re-calling the model is the caller’s responsibility — see [[#手动驱动循环（Driving the Loop Manually）|Driving the Loop Manually]].

> [!note] 说明
> 如果你来自 Spring AI 1.x（当时每个 `ChatModel` 都运行自己的内部工具执行循环），请参见[从 1.x 升级工具调用到 2.0](https://docs.spring.io/spring-ai/reference/upgrade-notes.html#tool-calling-1x-to-2x) 了解变化内容与迁移方式。

> [!quote]- 英文原文
> If you are coming from Spring AI 1.x, where each `ChatModel` ran its own internal tool-execution loop, see [Upgrading Tool Calling from 1.x to 2.0](https://docs.spring.io/spring-ai/reference/upgrade-notes.html#tool-calling-1x-to-2x) for what changed and how to migrate.

## 向 `ChatModel` 传入工具（Passing Tools to `ChatModel`）

工具通过 `ToolCallingChatOptions.toolCallbacks(…)` 传入。该 options 接受一个 `List<ToolCallback>` 或一个 `ToolCallback[]`。用 `ToolCallbacks.from(…)` 把带 `@Tool` 注解的对象转换成回调。

> [!quote]- 英文原文
> Tools are passed via `ToolCallingChatOptions.toolCallbacks(…)`. The options accept a `List<ToolCallback>` or a `ToolCallback[]`. Use `ToolCallbacks.from(…)` to convert `@Tool`-annotated objects into callbacks.

### 每个请求的工具（Per-Request Tools）

```java
ChatModel chatModel = ...
ToolCallback[] tools = ToolCallbacks.from(new DateTimeTools());

ChatOptions chatOptions = ToolCallingChatOptions.builder()
    .toolCallbacks(tools)
    .build();

Prompt prompt = new Prompt("What day is tomorrow?", chatOptions);
ChatResponse response = chatModel.call(prompt);
```

这样就把工具定义发送给了模型。若模型决定调用某个工具，响应中会包含该调用请求；该请求由你自己执行（参见[[#手动驱动循环（Driving the Loop Manually）|手动驱动循环]]）。

> [!quote]- 英文原文
> This sends the tool definitions to the model. If the model decides to call a tool, the response contains the call request; you execute it yourself (see [[#手动驱动循环（Driving the Loop Manually）|Driving the Loop Manually]]).

### 默认工具：配置在模型上（Default Tools (Configured on the Model)）

有些 `ChatModel` 构建器接受默认 options。设置在默认 options 中的工具会应用于每一个请求，除非被覆盖：

> [!quote]- 英文原文
> Some `ChatModel` builders accept default options. Tools set in the default options apply to every request unless overridden:

```java
ToolCallback[] dateTimeTools = ToolCallbacks.from(new DateTimeTools());

ChatModel chatModel = OllamaChatModel.builder()
    .ollamaApi(OllamaApi.builder().build())
    .options(ToolCallingChatOptions.builder()
        .toolCallbacks(dateTimeTools)
        .build())
    .build();
```

> [!warning] 注意
> 默认工具会在这一个 `ChatModel` 实例发出的每一个请求中发送给模型。对那些应当始终可用的工具来说，这很方便，但它也可能很危险——风险等级高、具破坏性的工具通常应当按请求添加，而不是作为默认值。

> [!quote]- 英文原文
> Default tools are sent to the model on every request issued through this `ChatModel` instance. This is convenient for tools that should always be available, but it can also be dangerous — risk-tier and destructive tools should typically be added per request, not as defaults.

### 覆盖语义（Override Semantics）

当工具同时设置在 `ChatModel` 的默认 options 与每次请求的 options 中时，**每次请求的工具列表会完整替换默认值**：

> [!quote]- 英文原文
> When tools are set both in the `ChatModel`’s default options and in the per-request options, **the per-request tool list replaces the defaults entirely**:

```java
ChatModel chatModel = OllamaChatModel.builder()
    .options(ToolCallingChatOptions.builder()
        .toolCallbacks(defaultTools)  // 5 default tools
        .build())
    .build();

ChatOptions runtimeOptions = ToolCallingChatOptions.builder()
    .toolCallbacks(otherTool)          // 1 tool
    .build();

ChatResponse response = chatModel.call(new Prompt("...", runtimeOptions));
// The model sees ONLY otherTool — defaultTools were replaced, not appended.
```

若要在单个请求中使用默认值再加一个额外工具，请在运行时的 options 中显式包含这些默认值：

> [!quote]- 英文原文
> To use defaults plus an extra tool on a single request, include the defaults explicitly in the runtime options:

```java
List<ToolCallback> combined = new ArrayList<>(Arrays.asList(defaultTools));
combined.add(otherTool);

ChatOptions runtimeOptions = ToolCallingChatOptions.builder()
    .toolCallbacks(combined)
    .build();
```

> [!note] 说明
> 这种覆盖行为是 `ChatModel` API 特有的。使用 `ChatClient` 时，每次调用的 `.tools(…)` 会**追加**到 `.defaultTools(…)`——这两层会自然组合。参见[[Tool Calling#向 ChatClient 传入工具（Passing Tools to ChatClient）|向 ChatClient 传入工具]]。

> [!quote]- 英文原文
> This override behavior is specific to the `ChatModel` API. When using `ChatClient`, per-call `.tools(…)` **appends** to `.defaultTools(…)` — the two layers compose naturally. See [[Tool Calling#向 ChatClient 传入工具（Passing Tools to ChatClient）|Passing Tools to ChatClient]].

## 手动驱动循环（Driving the Loop Manually）

当模型返回带工具调用的响应时，你执行这些工具，并带着结果再次调用模型。这就是 `ToolCallingAdvisor` 为 `ChatClient` 自动运行的那个循环。使用 `ChatModel` 时，这个循环由你自己编写。

> [!quote]- 英文原文
> When the model returns a response with tool calls, you execute the tools and call the model again with the results. This is the loop that `ToolCallingAdvisor` runs automatically for `ChatClient`. With `ChatModel`, you write it yourself.

### 阻塞式（Blocking）

```java
ChatModel chatModel = ...
ToolCallingManager toolCallingManager = ToolCallingManager.builder().build();

ToolCallback[] tools = ToolCallbacks.from(new WeatherTools());
ChatOptions chatOptions = ToolCallingChatOptions.builder()
    .toolCallbacks(tools)
    .build();

Prompt prompt = new Prompt("What is the weather in Amsterdam and Paris?", chatOptions);
ChatResponse response = chatModel.call(prompt);

while (response.hasToolCalls()) {
    ToolExecutionResult result = toolCallingManager.executeToolCalls(prompt, response);

    if (result.returnDirect()) {
        // Tool's returnDirect=true — break out without sending back to the model
        return result.conversationHistory();
    }

    prompt = new Prompt(result.conversationHistory(), chatOptions);
    response = chatModel.call(prompt);
}

String finalAnswer = response.getResult().getOutput().getText();
```

关键组件：

- `ToolCallingManager` —— 执行工具调用。默认的 `DefaultToolCallingManager` 由 Spring Boot 自动配置。不使用自动配置时，可以用 `ToolCallingManager.builder().build()` 手动构建一个。

- `response.hasToolCalls()` —— 若模型至少请求了一个工具，则为 `true`。

- `toolCallingManager.executeToolCalls(prompt, response)` —— 查找每个被请求的工具、执行它，并返回一个 `ToolExecutionResult`，其中包含更新后的对话历史。

- `result.returnDirect()` —— 若**所有**被调用的工具都设置了 `returnDirect = true`，则为 `true`。参见[[#直接返回（Return Direct）|直接返回]]。

- `result.conversationHistory()` —— 原始消息，加上 assistant 的工具调用请求与工具响应。把它用作下一个提示词的消息。

> [!quote]- 英文原文
> Key components:
>
> - `ToolCallingManager` — executes tool calls. The default `DefaultToolCallingManager` is auto-configured by Spring Boot. Build one manually with `ToolCallingManager.builder().build()` when you’re not using auto-configuration.
>
> - `response.hasToolCalls()` — `true` if the model requested at least one tool.
>
> - `toolCallingManager.executeToolCalls(prompt, response)` — looks up each requested tool, executes it, and returns a `ToolExecutionResult` containing the updated conversation history.
>
> - `result.returnDirect()` — `true` if **all** the called tools have `returnDirect = true`. See [[#直接返回（Return Direct）|Return Direct]].
>
> - `result.conversationHistory()` — the original messages plus the assistant’s tool-call request and the tool responses. Use this as the next prompt’s messages.

### 流式（Streaming）

流式变体在检查工具调用之前，会通过 `ChatClientMessageAggregator` 把每一轮迭代的数据块聚合起来。你可以在聚合的同时，把原始的数据块流转发给下游订阅者（例如一个 SSE 端点）：

> [!quote]- 英文原文
> The streaming variant aggregates each iteration’s chunks via `ChatClientMessageAggregator` before checking for tool calls. You can forward the raw chunk stream to a downstream subscriber (e.g. an SSE endpoint) while aggregating:

```java
ChatModel chatModel = ...
ToolCallingManager toolCallingManager = ToolCallingManager.builder().build();

ToolCallback[] tools = ToolCallbacks.from(new WeatherTools());
ChatOptions chatOptions = ToolCallingChatOptions.builder()
    .toolCallbacks(tools)
    .build();

Prompt prompt = new Prompt("What is the weather in Amsterdam and Paris?", chatOptions);

while (true) {
    AtomicReference<ChatResponse> aggregated = new AtomicReference<>();

    new MessageAggregator().aggregate(
        chatModel.stream(prompt).doOnNext(chunk -> forwardToSse(chunk)),
        aggregated::set
    ).blockLast();

    ChatResponse response = aggregated.get();
    if (!response.hasToolCalls()) {
        break;
    }

    ToolExecutionResult result = toolCallingManager.executeToolCalls(prompt, response);
    if (result.returnDirect()) {
        break;
    }
    prompt = new Prompt(result.conversationHistory(), chatOptions);
}
```

若要在 advisor 链完整的情况下用 `ChatClient` 做流式，参见 [[ToolCallingAdvisor#用户控制的流式（User-Controlled Streaming）|ToolCallingAdvisor：用户控制的流式]]。

> [!quote]- 英文原文
> For `ChatClient`-driven streaming with full advisor composition, see [[ToolCallingAdvisor#用户控制的流式（User-Controlled Streaming）|ToolCallingAdvisor: User-Controlled Streaming]].

## 工具上下文（Tool Context）

工具上下文——传给工具方法的非模型数据——在 `ChatModel` 上的用法与 `ChatClient` 相同。通过 `ToolCallingChatOptions` 设置它：

> [!quote]- 英文原文
> Tool context — non-model data passed to tool methods — works the same way with `ChatModel` as with `ChatClient`. Set it via `ToolCallingChatOptions`:

```java
ChatOptions chatOptions = ToolCallingChatOptions.builder()
    .toolCallbacks(ToolCallbacks.from(new CustomerTools()))
    .toolContext(Map.of("tenantId", "acme"))
    .build();

Prompt prompt = new Prompt("Tell me about customer 42", chatOptions);
chatModel.call(prompt);
```

当默认的与运行时的 `toolContext` 同时设置时，得到的上下文是两者的**合并**（不同于 `toolCallbacks` 是被替换的）——对相同的键，运行时的条目优先于默认值。

> [!quote]- 英文原文
> When both default and runtime `toolContext` are set, the resulting context is the **merge** of the two (unlike `toolCallbacks`, which is replaced) — runtime entries take precedence over defaults for matching keys.

工具侧的 API 参见[[Tool Calling#工具上下文（Tool Context）|工具上下文]]。

> [!quote]- 英文原文
> See [[Tool Calling#工具上下文（Tool Context）|Tool Context]] for the tool-side API.

## 直接返回（Return Direct）

`returnDirect` 标志由 `ToolCallingManager.executeToolCalls(…)` 遵循。执行之后，检查 `ToolExecutionResult.returnDirect()`：

> [!quote]- 英文原文
> `returnDirect` flags are honored by `ToolCallingManager.executeToolCalls(…)`. After execution, check `ToolExecutionResult.returnDirect()`:

```java
ToolExecutionResult result = toolCallingManager.executeToolCalls(prompt, response);

if (result.returnDirect()) {
    // Skip the next model call — return the tool result to the caller
    return result.conversationHistory();
}
```

若模型在单次迭代中请求了多个工具调用，只有在**所有**被调用的工具都设置了 `returnDirect = true` 时，`returnDirect()` 才为 `true`。如何在工具上声明该标志，参见[[Tool Calling#直接返回（Return Direct）|直接返回]]。

> [!quote]- 英文原文
> If the model requested multiple tool calls in a single iteration, `returnDirect()` is `true` only if **all** the called tools have `returnDirect = true`. See [[Tool Calling#直接返回（Return Direct）|Return Direct]] for declaring the flag on a tool.

## 另见（See Also）

- [[Tool Calling|工具调用]] —— 推荐的、基于 `ChatClient` 的路径

- [[ToolCallingAdvisor|ToolCallingAdvisor]] —— 为 `ChatClient` 运行循环的那个 advisor

- [[ToolCallingAdvisor#用户控制的流式（User-Controlled Streaming）|使用 ChatClient 的用户控制流式]] —— advisor 链仍在位时的类似做法

- [从 1.x 升级工具调用到 2.0](https://docs.spring.io/spring-ai/reference/upgrade-notes.html#tool-calling-1x-to-2x)

> [!quote]- 英文原文
> - [[Tool Calling|Tool Calling]] — the recommended `ChatClient`-based path
>
> - [[ToolCallingAdvisor|ToolCallingAdvisor]] — the advisor that runs the loop for `ChatClient`
>
> - [[ToolCallingAdvisor#用户控制的流式（User-Controlled Streaming）|User-Controlled Streaming with ChatClient]] — analogous pattern with the advisor chain still in place
>
> - [Upgrading Tool Calling from 1.x to 2.0](https://docs.spring.io/spring-ai/reference/upgrade-notes.html#tool-calling-1x-to-2x)

---

**来源**：[ChatModel Tool Calling](https://docs.spring.io/spring-ai/reference/api/tools/chatmodel-tool-calling.html) · Spring AI 2.1.0 · 译于 2026-12-14
