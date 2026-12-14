---
title: ChatClient 集成
source: https://docs.spring.io/spring-ai/reference/api/session/chat-client.html
source_title: ChatClient Integration
project: Spring AI
version: 2.1.0
layout: zh-fold
link_mode: auto
translated_at: 2026-12-14
---

# ChatClient 集成（ChatClient Integration）

> 阅读约定：正文以中文为主；每段之后的折叠块「英文原文」为对应英文原文，点击展开即可核对；表格、列表按整块折叠；代码保持原样。跨文档链接在目标笔记尚未翻译时指向原站对应小节；目标笔记翻译完成时，链接维护会自动把它回填成 vault 内深链。

`SessionAdvisors` 将会话接入 `ChatClient`，因此应用代码永远不需要手动加载或追加历史。`ChatClient` 只是会话之上的一层编排框架，自身是无状态的：advisor 读取视图并追加事件，会话则保存状态。`SessionAdvisors` 构建两个 advisor，分别对应 `ChatClient` 调用链上的两个位置：

> [!quote]- 英文原文
> `SessionAdvisors` wires a session into a `ChatClient`, so application code never loads or appends history by hand. The `ChatClient` is one harness on the session, stateless by itself: the advisors read the view and append events, the session keeps the state. `SessionAdvisors` builds two advisors, one for each place a `ChatClient` call has:

- `SessionMemoryAdvisor` 作用于每次模型调用，位于工具调用循环内部。它把当前活动视图加载到提示词中，并保存请求中的用户消息或工具结果，以及模型的回复。

- `SessionTurnAdvisor` 作用于每次 `ChatClient` 调用，位于循环外部，因此无论循环以何种方式结束，它都能看到该调用的最终响应。一次调用就是会话的一[[Concepts#轮次（Turn）|“轮”（turn）]]：用户消息、若干工具轮次以及回复。它在首次使用时创建会话，保存未经模型轮次便结束的工具循环的结果，并在调用返回后压缩会话。

> [!quote]- 英文原文
> - `SessionMemoryAdvisor` works on each model call, inside the tool-calling loop. It loads the active view into the prompt and stores the request’s user message or tool results and the model’s reply.
>
> - `SessionTurnAdvisor` works on each `ChatClient` call, outside the loop, so it sees the call’s final response however the loop ended. A call is one [[Concepts#轮次（Turn）|turn]] of the session: the user message, the tool rounds and the reply. It creates the session on first use, stores the results of a tool loop that ended without a model round, and compacts the session once the call has returned.

各自单独使用时：

| 注册的 advisor | 你获得的能力 |
| --- | --- |
| 两者，通过 `SessionAdvisors` | 完整会话：历史、压缩，以及未经模型轮次便结束的循环的结果。 |
| 仅 `SessionMemoryAdvisor` | 历史记录，但没有压缩；`returnDirect` 工具的结果不会被保存。 |
| 仅 `SessionTurnAdvisor` | 对话内容一概没有：它不保存任何消息。 |

> [!quote]- 英文原文
> What each gives on its own:
>
> | Registered | You get |
> | --- | --- |
> | Both, through `SessionAdvisors` | The session: history, compaction, and the results of a loop that ended without a model round. |
> | `SessionMemoryAdvisor` alone | The history, without compaction; a `returnDirect` tool’s results are not stored. |
> | `SessionTurnAdvisor` alone | Nothing of the conversation: it stores no messages. |

两者都位于 `spring-ai-session-advisor` 中；核心模块不依赖 `ChatClient`。

> [!quote]- 英文原文
> Both live in `spring-ai-session-advisor`; the core module has no dependency on `ChatClient`.

![会话 advisor 围绕工具调用循环](<assets/ChatClient Integration 01.png>)

*图 1 — 会话 advisor 围绕工具调用循环的布局（The session advisors around the tool-calling loop）*

## advisor 的工作内容（What the advisors do）

![一次 ChatClient 调用穿过会话 advisor](<assets/ChatClient Integration 02.png>)

*图 2 — 一次 ChatClient 调用穿过会话 advisor 的时序（A ChatClient call through the session advisors）*

在每次模型调用时，memory advisor 会：

1. 从 `SESSION_ID_CONTEXT_KEY` 解析会话 ID，该键必须出现在每一个请求上；若会话不存在则创建它。由 advisor 创建的会话会携带 `SESSION_METADATA_CONTEXT_KEY` 中的元数据，例如 [[Concepts#会话（Session）|agent 属性]]。

2. 使用配置好的 `eventFilter` 读取活动视图，并与请求级过滤器合并，且始终限定在视图之内：被压缩覆盖过的事件绝不会进入提示词。

3. 构建提示词：先放入最新存储的系统消息（如果有）以及请求自身的系统消息，完全重复的只保留一份；然后放入请求尚未携带的历史；最后放入请求的消息。从工具循环的第二轮开始，循环的提示词已经携带该轮到目前为止的内容，因此只在其前面追加更早的历史。

4. 保存请求末尾的用户消息（受 `MessageFilter` 约束），或者保存其工具结果（总是保存）。

5. 在模型响应之后保存回复（受 `MessageFilter` 约束），但带工具调用的回复总是会被保存。

> [!quote]- 英文原文
> On every model call the memory advisor:
>
> 1. Resolves the session id from `SESSION_ID_CONTEXT_KEY`, which must be present on every request, and creates the session if it does not exist. A session the advisor creates gets the metadata of `SESSION_METADATA_CONTEXT_KEY`, such as the [[Concepts#会话（Session）|agent attributes]].
>
> 2. Reads the active view with the configured `eventFilter`, merged with a per-request one, and always within the view: the events a compaction covered never reach the prompt.
>
> 3. Builds the prompt: the latest stored system message, if any, and the request’s system messages first, exact duplicates once; then the history the request does not carry yet; then the request’s messages. From the second round of a tool loop on, the loop’s prompt carries the turn so far, so only the history before it is prepended.
>
> 4. Stores the request’s trailing user message, subject to the `MessageFilter`, or its tool results, always.
>
> 5. After the model responds, stores the reply, subject to the `MessageFilter`, except a reply with tool calls, which is always stored.

在每次 `ChatClient` 调用时，turn advisor 会查找或创建会话，并为上一轮遗留的、没有结果的工具调用补上结果；调用返回后，它保存未经模型轮次便结束的循环（`returnDirect` 工具，或突破了工具调用上限）的工具结果，并执行压缩触发器。

> [!quote]- 英文原文
> On every `ChatClient` call the turn advisor finds or creates the session, and answers the tool calls an earlier turn left without results; once the call has returned it stores the tool results of a loop that ended without a model round (a `returnDirect` tool, or a breached tool call limit) and runs the compaction trigger.

## 配置（Setup）

`SessionAdvisors` 按各自的默认顺序构建两个 advisor，围绕由 `ChatClient` 自行注册的工具调用循环：turn advisor 在循环之外（`Ordered.HIGHEST_PRECEDENCE + 200`），memory advisor 在循环之内（`HIGHEST_PRECEDENCE + 1000`）。

> [!quote]- 英文原文
> `SessionAdvisors` builds both advisors at their default order around the tool-calling loop that the `ChatClient` registers itself: the turn advisor outside it (`Ordered.HIGHEST_PRECEDENCE + 200`) and the memory advisor inside it (`HIGHEST_PRECEDENCE + 1000`).

![会话 advisor 的类结构](<assets/ChatClient Integration 03.png>)

*图 3 — 会话 advisor 的类结构（The session advisors）*

```java
ChatClient chatClient = ChatClient.builder(chatModel)
    .defaultAdvisors(SessionAdvisors.builder(sessionService)
        .compaction(new TurnCountTrigger(20), WindowCompactionStrategy.builder().lastTurns(10).build())
        .asyncCompaction(true)                                    // compact after the reply is returned
        .sessionIdInToolContext(true)                             // let the session tools find the session id
        .memory(memory -> memory.eventFilter(EventFilter.lastN(50)))  // customize the memory advisor
        .build())                                                 // a List<Advisor>: the turn, then the memory
    .build();

String answer = chatClient.prompt()
    .user("Hello")
    .advisors(SessionAdvisors.session(sessionId))
    .call()
    .content();
```

若要自行决定 advisor 的放置方式，可以逐个构建它们：

> [!quote]- 英文原文
> To place the advisors yourself, build them one by one:

```java
SessionTurnAdvisor turn = SessionTurnAdvisor.builder(sessionService)
    .compactionTrigger(new TurnCountTrigger(20))
    .compactionStrategy(WindowCompactionStrategy.builder().lastTurns(10).build())
    .asyncCompaction(true)
    .build();

SessionMemoryAdvisor memory = SessionMemoryAdvisor.builder(sessionService)
    .eventFilter(EventFilter.lastN(50))
    .messageFilter(MessageFilter.skipEmptyMessages())
    .build();

ChatClient chatClient = ChatClient.builder(chatModel)
    .defaultAdvisors(turn, memory)
    .build();
```

压缩触发器与压缩策略必须一起设置：只设置其中一个会让 `build()` 抛出异常。启用 `asyncCompaction(true)` 后，压缩会在回复返回之后、在 advisor 的 `Scheduler` 上运行，因此采用摘要式策略不会给回复延迟增加任何模型调用；调用方的上下文（例如安全上下文）也会随之传递：阻塞式调用方的线程局部变量，或响应式调用方在 Reactor 上下文中携带的内容。每个会话在同一时间只由一个 advisor 执行一次压缩；若新一轮的写入赶超了正在进行的那次压缩，这些写入仍会保留在视图中，并与同一份摘要一起落定；只有另一次压缩的边界，或持续赶超它的轮次，才会让该压缩退让，直到下一轮开始。压缩是尽力而为的：失败会被记录，回复照常返回。

> [!quote]- 英文原文
> The compaction trigger and strategy are set together: setting only one makes `build()` throw. With `asyncCompaction(true)` the compaction runs on the advisor’s `Scheduler` after the reply is returned, so a summarizing strategy adds no model call to the reply’s latency; the caller’s context, the security context for example, goes with it: the thread locals of a blocking caller, or what a reactive caller carries in the Reactor context. One compaction per session runs at a time from one advisor; a compaction that a new turn’s writes overtake keeps them in the view and lands with the same summary, and only another compaction’s boundary, or turns that keep overtaking it, make it stand down until the next turn. Compaction is best-effort: a failure is logged and the reply returned.

启用 `sessionIdInToolContext(true)` 后，turn advisor 会把会话 ID 放入每次调用的工具上下文中，这样 [[Recall#conversation_search 工具（The conversation_search tool）|会话召回工具]] 无需在调用上写 `toolContext(..)` 就能找到它。该选项默认关闭：一旦开启，本次调用的每个工具都能看到会话 ID，MCP 服务器也会把它作为请求元数据收到。[[Recall#给工具传入会话 ID（Giving the tool the session id）|把会话 ID 交给工具]] 一节列出了由此带来的后果。

> [!quote]- 英文原文
> With `sessionIdInToolContext(true)` the turn advisor puts the session id into the tool context of each call, so that the [[Recall#conversation_search 工具（The conversation_search tool）|session recall tool]] finds it without `toolContext(..)` on the call. It is off by default: every tool of the call then sees the session id, and MCP servers receive it as request metadata. [[Recall#给工具传入会话 ID（Giving the tool the session id）|Giving the tool the session id]] lists the consequences.

> [!note] 说明
> memory advisor 的默认顺序把它放在 `ToolCallingAdvisor` 的循环内部，因此它每轮运行一次。这是有意为之：每轮的提示词都会根据会话重新构建，并且只保存每轮末尾的消息和模型的回复。`SessionMemoryAdvisor` 是一个 `MemoryAdvisor`，因此 `ChatClient` 自行注册的循环会在关闭自身历史的情况下运行，只发送系统提示词和最后一条工具结果；若循环被配置为开启历史，则会发送该轮到目前为止的内容，而加载的历史以这段内容结尾，于是只会在重叠部分之前追加更早的历史。消息按内容而非按身份比较，因此即使存储库不保留消息元数据，该检查依然成立。空白的系统消息（循环用它来替代“请求没有系统消息”的情况）不会被发送。

> [!quote]- 英文原文
> The memory advisor’s default order puts it inside the `ToolCallingAdvisor`’s loop, so it runs once per round. That is deliberate: each round’s prompt is rebuilt from the session, and only each round’s trailing message and the model’s reply are stored. `SessionMemoryAdvisor` is a `MemoryAdvisor`, so the loop the `ChatClient` registers itself runs with its own history off and sends only the system prompt and the last tool result; a loop configured with its history on sends the turn so far, which the loaded history ends with, and only the history before the overlap is prepended. Messages are compared by content, not by identity, so the check also holds when the repository does not keep message metadata. A blank system message, the loop’s stand-in for a request without one, is not sent.

## 上下文键（Context keys）

| 键 | 值 | 用途 |
| --- | --- | --- |
| `SessionMemoryAdvisor.SESSION_ID_CONTEXT_KEY` | `"chat_memory_conversation_id"`，等同于 `MemoryAdvisor.CONVERSATION_ID` | 调用所运行的会话。由 `SessionAdvisors.session(id)` 设置。省略它会抛出 `IllegalStateException`：共享的默认会话会悄悄合并不同用户的历史。 |
| `SessionMemoryAdvisor.SESSION_METADATA_CONTEXT_KEY` | `"chat_memory_session_metadata"` | 一个 `Map<String, Object>`，用于 advisor 首次使用时创建的会话的元数据；对已存在的会话会被忽略。可通过 `.defaultAdvisors(a -> a.param(SESSION_METADATA_CONTEXT_KEY, Map.of(SessionAttributes.AGENT_NAME, "support")))` 一次性设置 agent 属性；请求若传入自己的 map，会整体替换该默认值。 |
| `SessionMemoryAdvisor.EVENT_FILTER_CONTEXT_KEY` | `"chat_memory_event_filter"` | 请求级的 `EventFilter`，会合并到 advisor 的过滤器之上。 |
| `SessionMemoryAdvisor.REQUEST_EVENT_ID_CONTEXT_KEY` | `"chat_memory_request_event_id"` | 由 advisor 设置：保存请求末尾用户消息或工具消息的那个事件的 ID；若没有保存任何内容则不存在。可从被转发的请求或 `call().chatClientResponse().context()` 中读取。 |
| `SessionMemoryAdvisor.RESPONSE_EVENT_IDS_CONTEXT_KEY` | `"chat_memory_response_event_ids"` | 由 advisor 设置在响应上：保存回复中 assistant 消息的事件 ID，类型为 `List<String>`；若没有保存任何内容则为空。 |

> [!quote]- 英文原文
> | Key | Value | Purpose |
> | --- | --- | --- |
> | `SessionMemoryAdvisor.SESSION_ID_CONTEXT_KEY` | `"chat_memory_conversation_id"`, equal to `MemoryAdvisor.CONVERSATION_ID` | The session a call runs on. `SessionAdvisors.session(id)` sets it. Omitting it throws `IllegalStateException`: a shared default session would silently merge the history of different users. |
> | `SessionMemoryAdvisor.SESSION_METADATA_CONTEXT_KEY` | `"chat_memory_session_metadata"` | A `Map<String, Object>` of metadata for a session the advisor creates on first use; ignored for an existing session. Set the agent attributes once with `.defaultAdvisors(a -> a.param(SESSION_METADATA_CONTEXT_KEY, Map.of(SessionAttributes.AGENT_NAME, "support")))`; a request that passes its own map replaces that default as a whole. |
> | `SessionMemoryAdvisor.EVENT_FILTER_CONTEXT_KEY` | `"chat_memory_event_filter"` | A per-request `EventFilter` merged over the advisor’s. |
> | `SessionMemoryAdvisor.REQUEST_EVENT_ID_CONTEXT_KEY` | `"chat_memory_request_event_id"` | Set by the advisor: the id of the event that stored the request’s trailing user or tool message; absent when none was stored. Read it from the forwarded request or from `call().chatClientResponse().context()`. |
> | `SessionMemoryAdvisor.RESPONSE_EVENT_IDS_CONTEXT_KEY` | `"chat_memory_response_event_ids"` | Set by the advisor on the response: the ids of the events that stored the reply’s assistant messages, a `List<String>`, empty when none was stored. |

## 请求级过滤器（Per-request filter）

通过 `EVENT_FILTER_CONTEXT_KEY` 传入 `EventFilter`，即可收窄单次调用的历史范围，而无需重新配置 advisor：

> [!quote]- 英文原文
> Pass an `EventFilter` with `EVENT_FILTER_CONTEXT_KEY` to narrow the history of one call without reconfiguring the advisor:

```java
String answer = chatClient.prompt()
    .user("Quick summary please")
    .advisors(a -> a
        .param(SessionMemoryAdvisor.SESSION_ID_CONTEXT_KEY, sessionId)
        .param(SessionMemoryAdvisor.EVENT_FILTER_CONTEXT_KEY, EventFilter.lastN(5)))
    .call()
    .content();
```

请求的过滤器通过 `EventFilter.merge` 合并到 advisor 的过滤器之上：它的类型和窗口优先，标志位按逻辑或合并，视图则始终会被合并进来。参见 [[Event Filtering]]。

> [!quote]- 英文原文
> The request’s filter is merged over the advisor’s with `EventFilter.merge`: its types and window win, the flags are OR-ed, and the view is always merged in. See [[Event Filtering]].

## 保存了什么（What is stored）

`EventFilter` 控制哪些已存储的事件会被加载进提示词，而 `MessageFilter` 控制哪些消息会被保存。被过滤器拒绝的消息永远不会持久化；发出的提示词不受影响。

> [!quote]- 英文原文
> While `EventFilter` controls which stored events are loaded into the prompt, `MessageFilter` controls which messages get stored at all. A message the filter rejects is never persisted; the outgoing prompt is unaffected.

|  | `EventFilter`（读取侧） | `MessageFilter`（写入侧） |
| --- | --- | --- |
| 生效时机 | 在模型调用前加载历史时 | 追加请求的消息和回复时 |
| 作用对象 | 已存储的 `SessionEvent` | 即将被存储的 `Message` |
| 被拒绝的项 | 保留在日志中，但对提示词隐藏 | 永远不会写入 |
| 工具消息 | 没有对应配对的工具调用或结果会从提示词中丢弃 | 无论过滤器如何设置，总是保存 |

> [!quote]- 英文原文
> |  | `EventFilter` (read side) | `MessageFilter` (write side) |
> | --- | --- | --- |
> | Applies when | Loading the history before the model call | Appending the request’s message and the reply |
> | Operates on | Stored `SessionEvent`s | `Message`s about to be stored |
> | Rejected items | Stay in the log, hidden from the prompt | Never written |
> | Tool messages | A tool call or result left without its counterpart is dropped from the prompt | Always stored, whatever the filter says |

```java
SessionMemoryAdvisor.builder(sessionService)
    // Never store messages containing "confidential", still skipping empty replies
    .messageFilter(MessageFilter.containsText("confidential").negate().and(MessageFilter.skipEmptyMessages()))
    .build();
```

| 工厂方法 | 行为 |
| --- | --- |
| `MessageFilter.all()` | 保存所有消息。 |
| `MessageFilter.skipEmptyMessages()` | 跳过既无文本、又无工具调用、也无媒体的 assistant 消息；这是默认行为。有些模型会拒绝把空的 assistant 消息作为历史重放。 |
| `MessageFilter.byMessageType(types…​)` | 仅保存列出的消息类型。 |
| `MessageFilter.containsText(keyword)` | 仅保存文本中包含该关键字的消息，不区分大小写。 |

> [!quote]- 英文原文
> | Factory | Behaviour |
> | --- | --- |
> | `MessageFilter.all()` | Stores every message. |
> | `MessageFilter.skipEmptyMessages()` | Skips assistant messages with no text, no tool calls and no media; the default. Some models reject an empty assistant message replayed as history. |
> | `MessageFilter.byMessageType(types…​)` | Stores only the listed message types. |
> | `MessageFilter.containsText(keyword)` | Stores only the messages whose text contains the keyword, case-insensitively. |

`MessageFilter` 是函数式接口，过滤器可通过 `and()`、`or()` 和 `negate()` 组合。自定义过滤器会替换默认过滤器，因此请把它与 `skipEmptyMessages()` 组合，以保留这项保护。

> [!quote]- 英文原文
> `MessageFilter` is a functional interface, and filters compose with `and()`, `or()` and `negate()`. A custom filter replaces the default, so compose it with `skipEmptyMessages()` to keep that protection.

无论过滤器如何设置，工具调用和工具结果总会被保存：只有其中一半的提示词会被所有提供商拒绝。若想让工具流量不进入提示词，应在读取侧隐藏它；此时 advisor 会丢弃那些没有对应结果的工具调用：

> [!quote]- 英文原文
> Tool calls and tool results are always stored, whatever the filter says: either half alone makes a prompt every provider rejects. To keep tool traffic out of the prompt, hide it on read instead; the advisor then drops a tool call left without its results:

```java
SessionMemoryAdvisor.builder(sessionService)
    .eventFilter(EventFilter.builder().messageTypes(Set.of(MessageType.USER, MessageType.ASSISTANT)).build())
    .build();
```

## 工具调用完整性（Tool-call integrity）

每个提供商都会拒绝这样的提示词：带工具调用的 assistant 消息后面没有应答它的工具消息。advisor 在读取端和写入端同时防止这种情况发生，且不修改日志：

> [!quote]- 英文原文
> Every provider rejects a prompt in which an assistant message with tool calls is not followed by the tool messages answering it. The advisors keep that from happening at both ends, without touching the log:

- **窗口保持轮次完整。** 存储库会把 `lastN` 窗口向前扩展到它所落轮次的起点，因此绝不会读到没有结果的工具调用。

- **读取守卫。** 加载历史后，若某条 assistant 工具调用没有全部被紧随其后的工具消息应答，该调用会从提示词中丢弃；同样，若某条工具消息没有应答前面的任何调用，也会被丢弃。advisor 会记录一条 `WARN`，指出可能的原因：`messageTypes` 过滤器隐藏了 `TOOL` 事件，或循环中途失败。

- **写入侧。** 工具调用和工具结果总会被保存。若循环在调用之后未经模型轮次便结束，它自身不会保存任何结果：例如 `returnDirect` 工具，或突破了工具调用上限。此时由 `SessionTurnAdvisor` 保存这些结果：直接返回的结果；对于突破上限的情况，则是已执行调用的结果、突破上限那次调用的违规结果，以及其后各调用的说明。

- **上一轮遗留的未决调用。** 一轮结束时，可能留下已存储的工具调用却没有结果：循环因等待一个 [[Tool Call Confirmation|需要确认的工具调用]] 而暂停，而用户没有给出决定、直接发了新消息；或者循环在回复被保存之后失败。下一轮开始时，`SessionTurnAdvisor` 会在日志中用 `SessionTurnAdvisor.UNANSWERED_TOOL_RESULT`（“No result was recorded for this tool call.”）应答每一个此类调用，这样模型能看到该调用，读取守卫也就无物可丢。这段文本只陈述日志已知的内容，不多不少：循环失败之后，工具可能已经运行过。若某个请求为这些调用带来了结果（确认流程正是这样恢复的），则不会改动它。该写入会做版本校验：如果另一个写入方先保存了结果，则不会再添加任何内容。

> [!quote]- 英文原文
> - **Windows keep turns whole.** A `lastN` window is extended by the repository to the start of the turn it lands in, so a tool call is never read without its results.
>
> - **The read guard.** After loading the history, an assistant tool call whose calls are not all answered by the tool messages that directly follow it is dropped from the prompt, and so is a tool message that answers no preceding call. The advisor logs a `WARN` naming the likely causes: a `messageTypes` filter hiding `TOOL` events, or a loop that failed mid-way.
>
> - **The write side.** Tool calls and tool results are always stored. A loop that ends without a model round after the calls stores no results of its own: a `returnDirect` tool, or a breached tool call limit. The `SessionTurnAdvisor` stores them then: the results that came back directly, or, for a breach, the results of the calls that ran, the breach for the call that broke the limit, and a note for the calls after it.
>
> - **Calls an earlier turn left open.** A turn can end with a stored tool call and no results: the loop paused on a [[Tool Call Confirmation|tool call that needs confirmation]] and the user sent a new message instead of a decision, or the loop failed after the reply was stored. When the next turn starts, the `SessionTurnAdvisor` answers each such call in the log with `SessionTurnAdvisor.UNANSWERED_TOOL_RESULT`, "No result was recorded for this tool call.", so the model sees the call, and the read guard has nothing to drop. The text says what the log knows and no more: after a failed loop the tool may have run. A request that brings results for those calls, which is how a confirmation is resumed, is left alone. The write is version-checked: if another writer stored results first, nothing is added.

由日志所记录的内容，可以推出三个限制：

- **每个会话同一时间只能有一次调用。** 日志不会说明某一轮是否仍在运行。若在某会话的工具仍在运行时发起第二次调用，它会发现与“被放弃的暂停”之后相同的未决工具调用，并对其作出应答；真正的结果随后作为第二个应答到达，而读取守卫会丢弃它。同一会话上的两个并发调用还会交错彼此的消息。请在你的应用中串行化同一会话的调用。

- **新输入会关闭暂停。** 一旦新消息被接受，暂停中的调用就已经被应答。此后不要再恢复那个确认：它的工具结果会成为第二个应答。若要记录用户拒绝了调用，请在接受新消息之前自行拒绝这些调用；参见 [[Tool Call Confirmation#被放弃的暂停（Abandoned Pauses）|Abandoned Pauses]]。

- **全有或全无。** 若请求只为部分未决调用带来了结果，则整个请求都不会被处理；随后读取守卫会把回复和这些结果一并从提示词中丢弃。

> [!quote]- 英文原文
> Three limits follow from what the log records:
>
> - **One call per session at a time.** The log does not say whether a turn is still running. A second call on a session whose tool is still running finds the same open tool call as after an abandoned pause, and answers it; the real result then arrives as a second answer, which the read guard drops. Two concurrent calls on one session also interleave their messages. Serialize the calls of a session in your application.
>
> - **New input closes a pause.** Once a new message was accepted, the paused calls are answered. Do not resume that confirmation afterwards: its tool results would be a second answer. To record that the person declined, deny the calls yourself before you accept the new message; see [[Tool Call Confirmation#被放弃的暂停（Abandoned Pauses）|Abandoned Pauses]].
>
> - **All or nothing.** A request that brings results for some of the open calls is left alone as a whole; the read guard then drops the reply and those results from the prompt.

## 流式与线程（Streaming and threads）

无论是 `call()` 还是 `stream()`，两个 advisor 都会在 `Scheduler`（默认为 `BaseAdvisor.DEFAULT_SCHEDULER`）上执行会话读写。在流式调用中，回复的聚合和压缩都会被发布回该 scheduler，因此不会有任何工作运行在模型的流式线程上。流式返回的 chunk 不携带 `RESPONSE_EVENT_IDS_CONTEXT_KEY`。

> [!quote]- 英文原文
> Both advisors run their session reads and writes on a `Scheduler`, `BaseAdvisor.DEFAULT_SCHEDULER` by default, for a `call()` and for a `stream()`. In a stream the aggregation of the reply and the compaction are published back onto the scheduler, so nothing runs on the model’s streaming thread. Streamed chunks do not carry `RESPONSE_EVENT_IDS_CONTEXT_KEY`.

---

**来源**：[ChatClient Integration](https://docs.spring.io/spring-ai/reference/api/session/chat-client.html) · Spring AI 2.1.0 · 译于 2026-12-14
