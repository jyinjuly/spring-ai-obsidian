---
title: 工具调用 advisor
source: https://docs.spring.io/spring-ai/reference/api/tools/tool-calling-advisor.html
source_title: ToolCallingAdvisor
project: Spring AI
version: 2.1.0
layout: zh-fold
link_mode: auto
translated_at: 2026-12-14
---

# 工具调用 advisor（ToolCallingAdvisor）

> 阅读约定：正文以中文为主；每段之后的折叠块「英文原文」为对应英文原文，点击展开即可核对；表格、列表按整块折叠；代码保持原样。跨文档链接在目标笔记尚未翻译时指向原站对应小节；目标笔记翻译完成时，链接维护会自动把它回填成 vault 内深链。

`ToolCallingAdvisor` 是那个负责 Spring AI 2.0 中工具执行生命周期的递归 advisor。它由 `DefaultChatClient` 自动注册，并驱动请求/响应循环，直到模型产生一个不带工具调用的响应。

> [!quote]- 英文原文
> `ToolCallingAdvisor` is the recursive advisor that owns the tool execution lifecycle in Spring AI 2.0. It is auto-registered by `DefaultChatClient` and drives the request/response loop until the model produces a response without tool calls.

本页是构建器 API、配置项、钩子方法与扩展模式的参考。关于该循环的概念性介绍，见[[Tool Calling#工具调用循环（The Tool Calling Loop）|工具调用循环]]。关于更广泛的递归 advisor 模式，见[递归 advisor](https://docs.spring.io/spring-ai/reference/api/advisors-recursive.html)。

> [!quote]- 英文原文
> This page is the reference for the builder API, configuration options, hook methods, and extension patterns. For the conceptual overview of the loop, see [[Tool Calling#工具调用循环（The Tool Calling Loop）|The Tool Calling Loop]]. For the broader recursive-advisor pattern, see [Recursive Advisors](https://docs.spring.io/spring-ai/reference/api/advisors-recursive.html).

## 概览（Overview）

`ToolCallingAdvisor` 同时实现了 `CallAdvisor` 与 `StreamAdvisor`，以及 `ToolAdvisor` 标记接口。`DefaultChatClient` 正是用这个标记接口来确保链中恰好存在一个工具 advisor —— 见[[#单 ToolAdvisor 不变式（Single-ToolAdvisor Invariant）|单 ToolAdvisor 不变式]]。

> [!quote]- 英文原文
> `ToolCallingAdvisor` implements both `CallAdvisor` and `StreamAdvisor`, plus the `ToolAdvisor` marker interface. The marker interface is what `DefaultChatClient` uses to enforce that exactly one tool advisor is present in the chain — see [[#单 ToolAdvisor 不变式（Single-ToolAdvisor Invariant）|Single-ToolAdvisor Invariant]].

默认的 `ToolCallingAdvisor.DEFAULT_ORDER` 是 `Ordered.HIGHEST_PRECEDENCE + 300`。它高于 `MessageChatMemoryAdvisor` 的默认 order（`HIGHEST_PRECEDENCE + 200`），因此默认情况下 memory advisor 位于工具循环的**外部**。见[[Tool Calling#记忆与工具循环（Memory and the Tool Loop）|记忆与工具循环]]。

> [!quote]- 英文原文
> The default `ToolCallingAdvisor.DEFAULT_ORDER` is `Ordered.HIGHEST_PRECEDENCE + 300`. This is higher than the default `MessageChatMemoryAdvisor` order (`HIGHEST_PRECEDENCE + 200`), which places memory advisors **outside** the tool loop by default. See [[Tool Calling#记忆与工具循环（Memory and the Tool Loop）|Memory and the Tool Loop]].

> [!note] 说明
> `MessageChatMemoryAdvisor` 与 `ChatMemory` API 自 2.1.0 起已废弃，将在 3.0.0 移除，改用[[Session Memory|会话记忆]]；参见[迁移到会话记忆](https://docs.spring.io/spring-ai/reference/api/chat-memory.html#chat-memory-migration)。

> [!quote]- 英文原文
> `MessageChatMemoryAdvisor` and the `ChatMemory` API are deprecated since 2.1.0, for removal in 3.0.0, in favor of [[Session Memory|session memory]]; see [Migrating to Session Memory](https://docs.spring.io/spring-ai/reference/api/chat-memory.html#chat-memory-migration).

## 构建器（Builder）

通过 `ToolCallingAdvisor.builder()` 构造一个 `ToolCallingAdvisor`：

> [!quote]- 英文原文
> Construct a `ToolCallingAdvisor` via `ToolCallingAdvisor.builder()`:

```java
var toolCallingAdvisor = ToolCallingAdvisor.builder()
    .toolCallingManager(toolCallingManager)
    .advisorOrder(BaseAdvisor.HIGHEST_PRECEDENCE + 300)
    .build();

var chatClient = ChatClient.builder(chatModel)
    .defaultAdvisors(toolCallingAdvisor)
    .build();
```

> [!note] 说明
> 多数应用不会直接构造 `ToolCallingAdvisor` —— `DefaultChatClient` 会以合理的默认值自动注册一个。只有在你需要非默认设置，或要用自定义子类替换它时，才手动构造。

> [!quote]- 英文原文
> Most applications don’t construct `ToolCallingAdvisor` directly — `DefaultChatClient` auto-registers one with sensible defaults. Construct it manually only when you need non-default settings or you’re replacing it with a custom subclass.

### 构建器选项（Builder Options）

| 选项 | 说明 | 默认值 |
| --- | --- | --- |
| `toolCallingManager(ToolCallingManager)` | 用于执行工具调用的 `ToolCallingManager` 实例。 | 自动构建的实例 |
| `toolExecutionEligibilityChecker(ToolExecutionEligibilityChecker)` | 判断某个模型响应是否应触发又一次工具调用迭代的谓词。默认检查 `chatResponse.hasToolCalls()`。覆盖它可应用提供商特有的停止原因逻辑（例如在工具调用是否存在之外，再检查 finish-reason 字段）。 | `chatResponse → chatResponse != null && chatResponse.hasToolCalls()` |
| `advisorOrder(int)` | advisor 在链中应用时的 order。必须介于 `BaseAdvisor.HIGHEST_PRECEDENCE` 与 `BaseAdvisor.LOWEST_PRECEDENCE` 之间。它决定哪些其它 advisor 在循环内部、哪些在外部运行。 | `HIGHEST_PRECEDENCE + 300` |
| `conversationHistoryEnabled(boolean)` | advisor 是否在迭代之间于内部维护对话历史。为 `true`（默认）时，循环内的每次 LLM 调用都会收到先前工具调用与响应的完整历史，由 advisor 自己管理。为 `false` 时，advisor 只转发最新消息 —— 当循环内的 `MemoryAdvisor` 接管历史管理时很有用。 | `true` |
| `disableInternalConversationHistory()` | `conversationHistoryEnabled(false)` 的快捷方式。 | — |

> [!quote]- 英文原文
> | Option | Description | Default |
> | --- | --- | --- |
> | `toolCallingManager(ToolCallingManager)` | The `ToolCallingManager` instance used to execute tool calls. | Auto-built instance |
> | `toolExecutionEligibilityChecker(ToolExecutionEligibilityChecker)` | Predicate that decides whether a model response should trigger another tool-call iteration. The default checks `chatResponse.hasToolCalls()`. Override to apply provider-specific stop-reason logic (e.g. checking a finish-reason field in addition to tool-call presence). | `chatResponse → chatResponse != null && chatResponse.hasToolCalls()` |
> | `advisorOrder(int)` | Order in which the advisor is applied in the chain. Must be between `BaseAdvisor.HIGHEST_PRECEDENCE` and `BaseAdvisor.LOWEST_PRECEDENCE`. Determines which other advisors run inside vs. outside the loop. | `HIGHEST_PRECEDENCE + 300` |
> | `conversationHistoryEnabled(boolean)` | Whether the advisor maintains conversation history internally across iterations. When `true` (the default), each LLM call inside the loop receives the full history of previous tool calls and responses, managed by the advisor itself. When `false`, the advisor only forwards the latest message — useful when a `MemoryAdvisor` inside the loop is taking over history management. | `true` |
> | `disableInternalConversationHistory()` | Shortcut for `conversationHistoryEnabled(false)`. | — |

### 工具执行资格检查器（ToolExecutionEligibilityChecker）

`ToolExecutionEligibilityChecker` 是一个函数式接口：

> [!quote]- 英文原文
> `ToolExecutionEligibilityChecker` is a functional interface:

```java
@FunctionalInterface
public interface ToolExecutionEligibilityChecker {
    boolean isToolCallResponse(@Nullable ChatResponse chatResponse);
}
```

默认检查器只要响应携带工具调用，就触发下一次迭代。可为提供商特有的行为覆盖它：

> [!quote]- 英文原文
> The default checker fires the next iteration whenever the response carries tool calls. Override it for provider-specific behavior:

```java
ToolExecutionEligibilityChecker strictChecker = response ->
    response != null
        && response.hasToolCalls()
        && "tool_calls".equals(response.getMetadata().getFinishReason());

var advisor = ToolCallingAdvisor.builder()
    .toolExecutionEligibilityChecker(strictChecker)
    .build();
```

### 对话历史行为（Conversation History Behavior）

默认情况下，`ToolCallingAdvisor` 在其循环内部保留完整对话历史（用户消息、模型响应、工具调用请求、工具响应）。此后每次迭代都会把完整历史发送给模型。

> [!quote]- 英文原文
> By default, `ToolCallingAdvisor` keeps the full conversation history (user message, model responses, tool call requests, tool responses) inside its loop. Each subsequent iteration sends the model the complete history.

当记忆位于循环**外部**时，这是正确的行为，因为外层 memory advisor 只会看到最后的 user/assistant 交换 —— 每次迭代的历史是 `ToolCallingAdvisor` 的私有事务。

> [!quote]- 英文原文
> This is the right behavior when memory sits **outside** the loop, because the outer memory advisor only ever sees the final user/assistant exchange — the per-iteration history is `ToolCallingAdvisor`’s private concern.

以下情况下设置 `disableInternalConversationHistory()`：

- 你把 `MemoryAdvisor` 放在循环**内部**（它会自行管理每次迭代的历史）。

- 你自行驱动循环，只想转发最新消息。

> [!quote]- 英文原文
> Set `disableInternalConversationHistory()` when:
>
> - You’re placing a `MemoryAdvisor` **inside** the loop (it will manage per-iteration history itself).
>
> - You’re driving the loop yourself and want only the latest message forwarded.

```java
var toolCallingAdvisor = ToolCallingAdvisor.builder()
    .disableInternalConversationHistory()  // memory advisor inside the loop handles history
    .advisorOrder(BaseAdvisor.HIGHEST_PRECEDENCE + 300)
    .build();

var chatMemoryAdvisor = MessageChatMemoryAdvisor.builder(chatMemory)
    .order(BaseAdvisor.HIGHEST_PRECEDENCE + 400)  // inside the loop
    .build();

var chatClient = ChatClient.builder(chatModel)
    .defaultAdvisors(chatMemoryAdvisor, toolCallingAdvisor)
    .build();
```

> [!note] 说明
> 使用自动注册的 `ToolCallingAdvisor` 时，`DefaultChatClient` 会检测放在循环内部的任何 `MemoryAdvisor`，并自动禁用内部历史 —— 你不需要自己调用 `disableInternalConversationHistory()`。只有在你直接构造 `ToolCallingAdvisor` 时才需要手动调用。见[[Tool Calling#循环之内（Inside the Loop）|记忆：循环之内]]。

> [!quote]- 英文原文
> With the auto-registered `ToolCallingAdvisor`, `DefaultChatClient` detects any `MemoryAdvisor` placed inside the loop and disables internal history automatically — you don’t need to call `disableInternalConversationHistory()` yourself. The manual call is only needed when constructing `ToolCallingAdvisor` directly. See [[Tool Calling#循环之内（Inside the Loop）|Memory: Inside the Loop]].

## 钩子方法（Hook Methods）

`ToolCallingAdvisor` 在循环中位置明确的若干点上暴露受保护的钩子方法。子类覆盖这些钩子即可定制行为，而无需重新实现整个循环。

> [!quote]- 英文原文
> `ToolCallingAdvisor` exposes protected hook methods at well-defined points in the loop. Subclasses override these hooks to customize behavior without re-implementing the loop itself.

有两组平行的家族 —— 一组用于 call（阻塞）路径，一组用于 stream（响应式）路径。自定义子类应覆盖相应的一对钩子，以同时处理两种模式。

> [!quote]- 英文原文
> There are two parallel families — one for the call (blocking) path and one for the stream (reactive) path. A custom subclass should override the relevant pair to handle both modes.

### 调用路径钩子（Call-Path Hooks）

```java
protected ChatClientRequest doInitializeLoop(
        ChatClientRequest chatClientRequest, CallAdvisorChain callAdvisorChain);

protected ChatClientRequest doBeforeCall(
        ChatClientRequest chatClientRequest, CallAdvisorChain callAdvisorChain);

protected ChatClientResponse doAfterCall(
        ChatClientResponse chatClientResponse, CallAdvisorChain callAdvisorChain);

protected ChatClientResponse doFinalizeLoop(
        ChatClientResponse chatClientResponse, CallAdvisorChain callAdvisorChain);

protected List<Message> doGetNextInstructionsForToolCall(
        ChatClientRequest chatClientRequest,
        ChatClientResponse chatClientResponse,
        ToolExecutionResult toolExecutionResult);
```

| 钩子 | 调用时机与用途 |
| --- | --- |
| `doInitializeLoop` | 首次迭代之前调用一次。用于建立会话范围的状态（索引、缓存、增强过的提示词）。 |
| `doBeforeCall` | 每次迭代之前。用于注入或移除工具、改动选项，或添加每次迭代的上下文。返回的请求就是发给模型的那个请求。 |
| `doAfterCall` | 每次迭代的模型响应之后。用于记录每次迭代的观察，或在循环决定是否继续之前转换响应。 |
| `doFinalizeLoop` | 循环结束后调用一次。用于输出汇总指标、清理会话状态，或附加一次最终转换。 |
| `doGetNextInstructionsForToolCall` | 决定下一次迭代向模型发送哪些消息。默认行为取决于 `conversationHistoryEnabled`：为 `true` 时返回完整对话历史，为 `false` 时只返回系统消息与最新的工具响应。这只影响转发给链中其余部分的内容 —— [[Tool Calling#工具调用上限（Tool Call Limits）]]始终针对当前轮次的完整历史求值，与此设置无关。 |

> [!quote]- 英文原文
> | Hook | When and what for |
> | --- | --- |
> | `doInitializeLoop` | Once, before the first iteration. Use to set up session-scoped state (indexes, caches, augmented prompts). |
> | `doBeforeCall` | Before each iteration. Use to inject or remove tools, mutate options, or add per-iteration context. The returned request is what gets sent to the model. |
> | `doAfterCall` | After each iteration’s model response. Use to record per-iteration observations or transform the response before the loop decides whether to continue. |
> | `doFinalizeLoop` | Once, after the loop ends. Use to emit aggregate metrics, clean up session state, or attach a final transformation. |
> | `doGetNextInstructionsForToolCall` | Decides what messages the next iteration sends to the model. The default behavior depends on `conversationHistoryEnabled`: when `true`, returns the full conversation history; when `false`, returns only the system message and the latest tool response. This only affects what’s forwarded to the rest of the chain — [[Tool Calling#工具调用上限（Tool Call Limits）]] are always evaluated against the complete history for the current turn, independent of this setting. |

### 流式路径钩子（Stream-Path Hooks）

```java
protected ChatClientRequest doInitializeLoopStream(
        ChatClientRequest chatClientRequest, StreamAdvisorChain streamAdvisorChain);

protected ChatClientRequest doBeforeStream(
        ChatClientRequest chatClientRequest, StreamAdvisorChain streamAdvisorChain);

protected ChatClientResponse doAfterStream(
        ChatClientResponse chatClientResponse, StreamAdvisorChain streamAdvisorChain);

protected Flux<ChatClientResponse> doFinalizeLoopStream(
        Flux<ChatClientResponse> chatClientResponseFlux, StreamAdvisorChain streamAdvisorChain);

protected List<Message> doGetNextInstructionsForToolCallStream(
        ChatClientRequest chatClientRequest,
        ChatClientResponse chatClientResponse,
        ToolExecutionResult toolExecutionResult);
```

流式变体与调用变体语义相同。`doAfterStream` 作用于该次迭代各数据块聚合后的响应；`doFinalizeLoopStream` 可以转换整个输出 `Flux`。

> [!quote]- 英文原文
> The stream variants follow the same semantics as the call variants. `doAfterStream` operates on the response aggregated across the iteration’s chunks; `doFinalizeLoopStream` can transform the entire output `Flux`.

### 子类示例（Subclass Example）

`ToolSearchToolCallingAdvisor` 是 `ToolCallingAdvisor` 子类的一个具体示例。它覆盖 `doInitializeLoop` 与 `doInitializeLoopStream`，在会话开始时为工具集建立索引并增强系统消息；覆盖 `doBeforeCall` 与 `doBeforeStream`，在每次迭代时只注入到目前为止发现的工具。循环的其余部分从基类继承。

> [!quote]- 英文原文
> `ToolSearchToolCallingAdvisor` is a concrete example of a `ToolCallingAdvisor` subclass. It overrides `doInitializeLoop` and `doInitializeLoopStream` to index the tool set at session start and augment the system message, and `doBeforeCall` and `doBeforeStream` to inject only the tools discovered so far on each iteration. The rest of the loop is inherited from the base class.

```java
public class MyAuditingToolCallingAdvisor extends ToolCallingAdvisor {

    private final AuditService audit;

    @Override
    protected ChatClientResponse doAfterCall(
            ChatClientResponse response, CallAdvisorChain chain) {
        var toolCalls = response.chatResponse().getResult().getOutput().getToolCalls();
        for (var call : toolCalls) {
            audit.recordIntent(call.name(), call.arguments());
        }
        return response;
    }

    public static Builder<?> builder() {
        return new Builder<>();
    }

    public static class Builder<T extends Builder<T>> extends ToolCallingAdvisor.Builder<T> {

        private AuditService audit;

        public T audit(AuditService audit) {
            this.audit = audit;
            return self();
        }

        @Override
        public MyAuditingToolCallingAdvisor build() {
            // Use the inherited fields from ToolCallingAdvisor.Builder via the protected getters.
            return new MyAuditingToolCallingAdvisor(
                getToolCallingManager(),
                getToolExecutionEligibilityChecker(),
                getAdvisorOrder(),
                isConversationHistoryEnabled(),
                audit);
        }
    }
}
```

自引用的泛型模式（`Builder<T extends Builder<T>>`）让子类构建器在链式调用继承的 setter 时不丢失子类类型。若你需要支持 `DefaultChatClient` 为每次调用调整所用的复制语义，请覆盖 `newCopy()` 与 `copy()`。

> [!quote]- 英文原文
> The self-referential generic pattern (`Builder<T extends Builder<T>>`) lets subclass builders chain inherited setters without losing the subclass type. Override `newCopy()` and `copy()` if you need to support the copy semantics used by `DefaultChatClient` for per-call adjustments.

## 单 ToolAdvisor 不变式（Single-ToolAdvisor Invariant）

`ToolAdvisor` 是一个标记接口。`DefaultChatClient` 用它确保任一 advisor 链中恰好存在一个工具 advisor。该不变式可防止叠加两个工具调用 advisor 所造成的、难以察觉的重复执行缺陷。

> [!quote]- 英文原文
> `ToolAdvisor` is a marker interface. `DefaultChatClient` uses it to enforce that exactly one tool advisor is present in any given advisor chain. The invariant prevents subtle double-execution bugs from stacking two tool-calling advisors.

具体来说：

- 自动注册的 `ToolCallingAdvisor` 就充当那一个。

- 如果你注册了第二个实现 `ToolAdvisor` 的 advisor（例如一个自定义子类），`DefaultChatClient` 会跳过默认注册并使用你的那个 —— 不变式得以保持。

- 如果你同时注册两个实现 `ToolAdvisor` 的自定义 advisor，链的构造会立刻失败，并给出清晰的错误。

> [!quote]- 英文原文
> Practically:
>
> - The auto-registered `ToolCallingAdvisor` counts as the one.
>
> - If you register a second `ToolAdvisor`-implementing advisor (for example, a custom subclass), `DefaultChatClient` skips the default registration and uses yours — the invariant is preserved.
>
> - If you register two custom `ToolAdvisor`-implementing advisors at the same time, the chain construction fails fast with a clear error.

要在 Spring Boot 应用中替换默认实现，请通过自动配置注册你的子类 —— 见[[Tool Calling#自动配置集成（Auto-Configuration Integration）|自定义 ToolAdvisor：自动配置集成]]。

> [!quote]- 英文原文
> To replace the default in a Spring Boot application, register your subclass via auto-configuration — see [[Tool Calling#自动配置集成（Auto-Configuration Integration）|Custom ToolAdvisor: Auto-Configuration Integration]].

## 用户控制的流式（User-Controlled Streaming）

[[Tool Calling#用户控制的工具执行（User-Controlled Tool Execution）|用户控制的工具执行]]覆盖阻塞变体；本节覆盖流式。

> [!quote]- 英文原文
> [[Tool Calling#用户控制的工具执行（User-Controlled Tool Execution）|User-controlled tool execution]] covers the blocking variant; this section covers streaming.

用 `.stream()` 手动驱动循环时，每次迭代都会产生一个数据块 `Flux`。你用 `ChatClientMessageAggregator` 聚合这些数据块以检测工具调用，同时仍把原始流转发给下游订阅者（例如一个 SSE 端点）：

> [!quote]- 英文原文
> When driving the loop manually with `.stream()`, each iteration produces a chunk `Flux`. You aggregate the chunks for tool-call detection using `ChatClientMessageAggregator`, while still forwarding the raw stream to your downstream subscriber (e.g. an SSE endpoint):

```java
ChatClient chatClient = ...
ToolCallingManager toolCallingManager = ToolCallingManager.builder().build();

ToolCallback[] tools = ToolCallbacks.from(new WeatherTools());
ChatOptions chatOptions = ToolCallingChatOptions.builder().toolCallbacks(tools).build();

String question = "What is the weather in Amsterdam and Paris?";
Prompt prompt = new Prompt(List.of(new UserMessage(question)), chatOptions);

AtomicReference<ChatClientResponse> ref = new AtomicReference<>();

new ChatClientMessageAggregator().aggregateChatClientResponse(
    chatClient.prompt()
        .messages(prompt.getInstructions())
        .options(chatOptions)
        .advisors(AdvisorParams.toolCallingAdvisorAutoRegister(false))
        .stream()
        .chatClientResponse()
        .doOnNext(chunk -> forwardToSse(chunk)),  // side-channel emission
    ref::set
).blockLast();

ChatClientResponse response = ref.get();

while (response.chatResponse() != null && response.chatResponse().hasToolCalls()) {
    ToolExecutionResult result = toolCallingManager.executeToolCalls(prompt, response.chatResponse());
    prompt = new Prompt(result.conversationHistory(), chatOptions);

    AtomicReference<ChatClientResponse> nextRef = new AtomicReference<>();
    new ChatClientMessageAggregator().aggregateChatClientResponse(
        chatClient.prompt()
            .messages(result.conversationHistory())
            .options(chatOptions)
            .advisors(AdvisorParams.toolCallingAdvisorAutoRegister(false))
            .stream()
            .chatClientResponse()
            .doOnNext(chunk -> forwardToSse(chunk)),
        nextRef::set
    ).blockLast();

    response = nextRef.get();
}
```

这个模式很啰嗦。多数情况下，你应当优先[[#观察工具调用循环（Observing the Tool-Calling Loop）|把自定义 advisor 放在循环内部]] —— 这样保留框架的循环，只拦截数据块流。

> [!quote]- 英文原文
> This pattern is verbose. In most cases you should prefer [[#观察工具调用循环（Observing the Tool-Calling Loop）|placing a custom advisor inside the loop]] — you keep the framework’s loop and only intercept the chunk stream.

## 观察工具调用循环（Observing the Tool-Calling Loop）

对多数观察类用例 —— 把中间进度流式发送到 UI、把工具调用事件转发到审计日志、记录每次迭代的指标 —— 都不需要禁用自动注册或自行驱动循环。给自定义 advisor 一个大于 `ToolCallingAdvisor.DEFAULT_ORDER` 的 order，把它放在循环**内部**：

> [!quote]- 英文原文
> For most observation use cases — streaming intermediate progress to a UI, forwarding tool-call events to an audit log, recording per-iteration metrics — there’s no need to disable auto-registration or drive the loop yourself. Place your custom advisor **inside** the loop by giving it an order greater than `ToolCallingAdvisor.DEFAULT_ORDER`:

```java
public class ToolCallObservingAdvisor implements CallAdvisor, StreamAdvisor {

    private final Consumer<ChatClientResponse> observer;

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE + 400;  // inside ToolCallingAdvisor (order 300)
    }

    @Override
    public ChatClientResponse adviseCall(ChatClientRequest request, CallAdvisorChain chain) {
        // Each iteration's request includes ToolResponseMessages from prior iterations
        request.prompt().getInstructions().forEach(msg -> log.debug("Message: {}", msg));
        ChatClientResponse response = chain.nextCall(request);
        observer.accept(response);
        return response;
    }

    @Override
    public Flux<ChatClientResponse> adviseStream(ChatClientRequest request, StreamAdvisorChain chain) {
        // Observe every chunk including tool-call request chunks
        return chain.nextStream(request).doOnNext(observer);
    }
}
```

把观察用的 advisor 与自动注册的 `ToolCallingAdvisor` 一起注册：

> [!quote]- 英文原文
> Register the observing advisor alongside the auto-registered `ToolCallingAdvisor`:

```java
var chatClient = ChatClient.builder(chatModel)
    .defaultAdvisors(new ToolCallObservingAdvisor(chunk -> forwardToSse(chunk)))
    .build();

String response = chatClient.prompt()
    .user("What is the weather in Amsterdam and Paris?")
    .tools(new WeatherTools())
    .call()
    .content();
```

`ToolCallObservingAdvisor` 在每次迭代上运行；主调用方收不到工具调用的数据块，因为 `ToolCallingAdvisor` 把它们从返回的流中过滤掉了。流式调用方仍会收到工具调用参数的增量，它们不是工具调用（见[[Tool Calling#流式工具调用参数（Streaming Tool Call Arguments）|流式工具调用参数]]）。

> [!quote]- 英文原文
> `ToolCallObservingAdvisor` runs on every iteration; the main caller does not receive the tool-call chunks because `ToolCallingAdvisor` filters them out of its returned stream. A streaming caller still receives the tool call argument deltas, which are not tool calls (see [[Tool Calling#流式工具调用参数（Streaming Tool Call Arguments）|Streaming Tool Call Arguments]]).

## 直接返回（Return Direct）

当工具的 `ToolMetadata` 设置了 `returnDirect = true` 时，`ToolCallingAdvisor` 会：

1. 照常执行该工具调用。

2. 在 `ToolExecutionResult` 中检测到 `returnDirect` 标志。

3. 跳出循环。

4. 把工具执行结果直接作为 `ChatResponse` 返回给调用方，其 generation 的内容就是工具的输出。

> [!quote]- 英文原文
> When a tool’s `ToolMetadata` has `returnDirect = true`, `ToolCallingAdvisor`:
>
> 1. Executes the tool call as normal.
>
> 2. Detects the `returnDirect` flag in the `ToolExecutionResult`.
>
> 3. Breaks out of the loop.
>
> 4. Returns the tool execution result directly to the caller as a `ChatResponse` whose generation content is the tool’s output.

模型永远不会看到工具结果 —— 这次往返被跳过。当工具的输出就是最终答案（例如一次 RAG 检索），或当该工具应当终止 agent 的推理循环时，这很有用。

> [!quote]- 英文原文
> The model never sees the tool result — the round-trip is skipped. This is useful when the tool’s output is the final answer (e.g. a RAG retrieval) or when the tool should terminate the agent’s reasoning loop.

> [!warning] 注意
> 如果模型在单次迭代中请求多个工具调用，只有当**所有**被调用的工具都设置了 `returnDirect = true` 时，`returnDirect` 才会生效。否则结果会发回模型，循环继续。关于在工具定义上声明该标志，见[[Tool Calling#直接返回（Return Direct）|直接返回]]。

> [!quote]- 英文原文
> If the model requests multiple tool calls in a single iteration, `returnDirect` is only honored if **all** the called tools have `returnDirect = true`. Otherwise the results are sent back to the model and the loop continues. See [[Tool Calling#直接返回（Return Direct）|Return Direct]] for declaring the flag on tool definitions.

## 为确认而暂停（Pausing for Confirmation）

当 `ToolCallingManager` 通过抛出 `ToolCallConfirmationRequiredException` 报告某个工具调用需要人的确认时，`ToolCallingAdvisor` 会停止循环，不运行该回复中的任何调用。它把该回复返回给调用方，并在响应元数据的 `ToolCallDecisions.AWAITING_DECISION_METADATA_KEY` 下给出那些等待决定的调用的键。流式输出时，最后一个数据块携带这些工具调用与键，并保留该回复的结束原因。

> [!quote]- 英文原文
> When the `ToolCallingManager` reports that a tool call needs a person’s confirmation, by throwing `ToolCallConfirmationRequiredException`, `ToolCallingAdvisor` stops the loop without running any call of the reply. It returns the reply to the caller, with the keys of the calls that wait for a decision under `ToolCallDecisions.AWAITING_DECISION_METADATA_KEY` in the response metadata. When streaming, a last chunk carries the tool calls and the keys, and keeps the reply’s finish reason.

循环暂停期间 advisor 不保留任何状态。应用通过 `ToolCallingManager` 执行这些决定，并把工具结果作为下一次请求发送，这会开启一个新的循环。哪些调用需要确认是在管理器上配置的，而不是在 advisor 上。见[[Tool Call Confirmation|工具调用确认]]。

> [!quote]- 英文原文
> The advisor keeps no state while the loop is paused. The application runs the decisions through the `ToolCallingManager` and sends the tool results as its next request, which starts a new loop. Which calls need confirmation is configured on the manager, not on the advisor. See [[Tool Call Confirmation|Tool Call Confirmation]].

## 退出自动注册（Opting Out of Auto-Registration）

全局禁用 `ToolCallingAdvisor` 自动注册（对自动配置的 `ChatClient` 的每次调用）：

> [!quote]- 英文原文
> To disable `ToolCallingAdvisor` auto-registration globally (for every call from an auto-configured `ChatClient`):

```properties
spring.ai.chat.client.tool-calling.enabled=false
```

仅对单次调用禁用：

> [!quote]- 英文原文
> To disable it for a single call only:

```java
chatClient.prompt("What day is tomorrow?")
    .tools(new DateTimeTools())
    .advisors(AdvisorParams.toolCallingAdvisorAutoRegister(false))
    .call()
    .content();
```

关闭自动注册后，通过 `.tools(…)` 传入的工具会发给模型，但响应中的工具调用**不会**被自动执行。此时你就处于[[Tool Calling#用户控制的工具执行（User-Controlled Tool Execution）|用户控制模式]]。

> [!quote]- 英文原文
> With auto-registration off, tools passed via `.tools(…)` are sent to the model but tool calls in the response are **not** executed automatically. You’re then in [[Tool Calling#用户控制的工具执行（User-Controlled Tool Execution）|user-controlled mode]].

## 另见（See Also）

- [[Tool Calling#工具调用循环（The Tool Calling Loop）|工具调用：工具调用循环]] —— 概念性介绍

- [[Tool Calling#记忆与工具循环（Memory and the Tool Loop）|工具调用：记忆与工具循环]] —— 内/外顺序

- [[Tool Calling#扩展循环：自定义 ToolAdvisor（Extending the Loop: Custom ToolAdvisor）|工具调用：扩展循环]] —— 自定义子类的自动配置扩展点

- [[Tool Search Tool|工具搜索工具]] —— `ToolSearchToolCallingAdvisor`，一个实现渐进式工具揭示的具体子类

- [[Tool Call Confirmation|工具调用确认]] —— 暂停循环，直到人允许或拒绝工具调用

- [递归 advisor](https://docs.spring.io/spring-ai/reference/api/advisors-recursive.html) —— 底层的递归 advisor 模式

- [advisor](https://docs.spring.io/spring-ai/reference/api/advisors.html) —— 更广泛的 advisor 体系

> [!quote]- 英文原文
> - [[Tool Calling#工具调用循环（The Tool Calling Loop）|Tool Calling: The Tool Calling Loop]] — conceptual overview
>
> - [[Tool Calling#记忆与工具循环（Memory and the Tool Loop）|Tool Calling: Memory and the Tool Loop]] — inside/outside ordering
>
> - [[Tool Calling#扩展循环：自定义 ToolAdvisor（Extending the Loop: Custom ToolAdvisor）|Tool Calling: Extending the Loop]] — auto-configuration extension point for custom subclasses
>
> - [[Tool Search Tool]] — `ToolSearchToolCallingAdvisor`, a concrete subclass implementing progressive tool disclosure
>
> - [[Tool Call Confirmation|Tool Call Confirmation]] — pausing the loop until a person allows or denies tool calls
>
> - [Recursive Advisors](https://docs.spring.io/spring-ai/reference/api/advisors-recursive.html) — the underlying recursive advisor pattern
>
> - [Advisors](https://docs.spring.io/spring-ai/reference/api/advisors.html) — the broader advisor system

---

**来源**：[ToolCallingAdvisor](https://docs.spring.io/spring-ai/reference/api/tools/tool-calling-advisor.html) · Spring AI 2.1.0 · 译于 2026-12-14
