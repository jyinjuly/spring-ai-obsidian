---
title: 系统消息
source: https://docs.spring.io/spring-ai/reference/api/session/system-messages.html
source_title: System Messages
project: Spring AI
version: 2.1.0
layout: zh-fold
link_mode: auto
translated_at: 2026-12-14
---

# 系统消息（System Messages）

系统消息告诉模型该如何行事：它的角色、规则、输出格式。会话把它当作**配置**，而不是对话的一部分；本页说明这项工作中的哪一部分归谁负责。

> [!quote]- 英文原文
> A system message tells the model how to behave: its persona, rules, output format. A session treats it as **configuration** rather than as part of the conversation, and this page says which part of the work belongs to whom.

简而言之：

- **不要让系统消息进入会话。** 每次请求都从你的代码中提供系统提示词，把按会话区分的设置放在 `Session.metadata` 里。这样会话中只保留对话。

- **库默认就强制这一点。** 除非启用了 `allowSystemMessages`，否则 `DefaultSessionService` 会拒绝存储 `SystemMessage`。若已启用，则**最新存储的系统消息胜出**：它就是会话的系统提示词，更早的会被取代，并在后续某次压缩切割时离开视图。

- **集成层**只使用最新存储的系统消息，把系统消息放在最前，丢弃完全重复的内容，并且在工具调用循环内部不重复发送历史。`SessionMemoryAdvisor` 为 `ChatClient` 做了这些事；其他任何集成都必须自己完成。

> [!quote]- 英文原文
> In short:
>
> - **Keep system messages out of the session.** Supply the system prompt on every request from your code, and keep per-session settings in `Session.metadata`. The session then holds only the conversation.
>
> - **The library enforces this by default.** `DefaultSessionService` rejects a stored `SystemMessage` unless `allowSystemMessages` is enabled. If it is, **the latest stored system message wins**: it is the session’s system prompt, and earlier ones are superseded and leave the view when a later compaction cuts.
>
> - **The integration** uses only the latest stored system message, puts system messages first, drops exact duplicates, and does not re-send the history inside a tool loop. `SessionMemoryAdvisor` does this for `ChatClient`; any other integration must do it itself.

## 对话还是配置？（Conversation or configuration?）

对话是参与者之间往来的记录：用户、assistant，以及 assistant 调用的工具。每条记录都是某个参与者在某个时刻说过或做过的事，其位置有意义。会话所存储、过滤和压缩的，正是这份记录。

> [!quote]- 英文原文
> A conversation is the record of an exchange between its participants: the user, the assistant, and the tools the assistant calls. Each entry is something a participant said or did at a point in time, and its position matters. That record is what a session stores, filters and compacts.

系统消息通常由另一个人撰写：部署 agent 的开发者。有几点表明它属于配置：

> [!quote]- 英文原文
> A system message is usually written by someone else: the developer who deploys the agent. Several things mark it as configuration:

- **作者不同。** 没有任何参与者说出它；它来自代码或模板。

- **生命周期不同。** 它随应用一起版本化、一起部署，对每个会话同时生效；对话记录则属于某一个会话，且永不改变。

- **没有有意义的位置。** “总是用法语回答”在第 1 轮和第 50 轮含义相同。

- **模型 API 把它当作独立输入。** Anthropic 的 `system` 参数、Gemini 的 `system_instruction` 和 OpenAI 的 `instructions` 都位于消息列表之外。

> [!quote]- 英文原文
> - **A different author.** No participant says it; it comes from code or a template.
>
> - **A different lifecycle.** It is versioned and deployed with the application and applies to every session at once; conversation entries belong to one session and never change.
>
> - **No meaningful position.** "Always answer in French" means the same at turn 1 and at turn 50.
>
> - **The model APIs treat it as a separate input.** Anthropic’s `system` parameter, Gemini’s `system_instruction` and OpenAI’s `instructions` sit outside the message list.

把配置当作对话来存储，会在记忆框架中引起一些众所周知的问题：应用改掉提示词后，存储的那份就过期了；当它同时按请求发送时，就会出现重复；它会被裁剪或被摘要掉；而在历史中重写它又会破坏提示词缓存。因此大多数对话记忆框架都在每次请求时重新发送系统提示词，并把它排除在存储的历史之外，会话也是按同样的思路设计的。

> [!quote]- 英文原文
> Storing configuration as conversation causes well-known problems in memory frameworks: the prompt goes stale after the application changes it, it is duplicated when it is also sent per request, it is trimmed or summarized away, and rewriting it inside the history breaks prompt caching. Most conversation-memory frameworks therefore re-send the system prompt on each request and keep it out of the stored history, and a session is designed for the same approach.

不过，并非每条指令都是配置。有些指令发生在某个时间点，其位置有意义：“用户刚刚升级到高级版”“现在由账单 agent 接管”。这些属于对话：把它们作为用户消息发送，或作为应用自己的事件发送，让它们随所属轮次一起被压缩。

> [!quote]- 英文原文
> Not every instruction is configuration, though. Some happen at a point in time, and their position matters: "the user just upgraded to premium", "you are now handed off to the billing agent". Those are conversation: send them as a user message, or as an event of the application’s own, and let them be compacted with their turn.

## 库做了什么（What the library does）

这些规则对每个集成都成立，因为 `SessionService`、各存储库与压缩策略都实现了它们。

> [!quote]- 英文原文
> These rules hold for every integration, because `SessionService`, the repositories and the compaction strategies implement them.

**它只存储你追加的内容，默认不存系统消息。** 库从不创建或注入系统消息：日志里恰好就是集成层传给 `appendEvent` 或 `appendMessage` 的那些消息。`DefaultSessionService` 会拒绝包裹 `SystemMessage` 的事件，并抛出 `IllegalArgumentException` 说明有哪些替代做法。这样可以抓住自定义集成中的一个常见错误：每一轮都把整个提示词（含系统提示词）追加进去。只有 `DefaultSessionService` 会强制这条规则；自定义的 `SessionService` 或直接访问 `SessionRepository` 都不会被检查。

> [!quote]- 英文原文
> **It stores only what you append, and no system messages by default.** The library never creates or injects a system message: the log holds exactly the messages the integration passes to `appendEvent` or `appendMessage`. `DefaultSessionService` rejects an event that wraps a `SystemMessage` with an `IllegalArgumentException` that explains the alternatives. This catches a common mistake in custom integrations: appending the whole prompt, system prompt included, on every turn. Only `DefaultSessionService` enforces the rule; a custom `SessionService` or direct `SessionRepository` access is not checked.

**它返回视图，而不是日志。** 在第一次压缩之前，`getActiveMessages(id)` 与 `getEvents(id, EventFilter.active())` 按日志顺序返回视图；一次压缩之后，视图以被固定的最新系统消息开头，然后是摘要，再是保留的以及其后的事件。读取不会对系统消息去重，这一步留给集成层。

> [!quote]- 英文原文
> **It returns the view, not the log.** `getActiveMessages(id)` and `getEvents(id, EventFilter.active())` return the view in log order until the first compaction; after one, the view starts with the pinned latest system message, then the summary, then the preserved and later events. Reads do not deduplicate system messages; that is left to the integration.

**压缩：最新存储的系统消息胜出。** 若存储了系统消息，最新的一条就是会话的系统提示词；存储新的一条会替换旧的，因此它必须携带完整的目标内容。压缩会把它固定在视图最前，绝不覆盖或摘要它，也不为它分配事件窗口或轮次窗口的名额；token 预算会扣减它的 token，因为它随对话一起发送。更早的会被取代：下一次发生切割的压缩会在它们所在之处将它们覆盖，即使就在被保留的窗口中，并且绝不摘要它们。同一时间至多只有一条已存储的系统消息处于活动状态，因此每轮都存储一条的集成也无法让视图不断膨胀。

> [!quote]- 英文原文
> **Compaction: the latest stored system message wins.** If system messages are stored, the latest one is the session’s system prompt; storing a new one replaces the previous one, so it must carry the complete intended content. Compaction pins it first in the view, never covers or summarizes it, and gives it no slot of an event or turn window; a token budget subtracts its tokens, because it is sent with the conversation. Earlier ones are superseded: the next compaction that cuts covers them wherever they sit, even inside the kept window, and never summarizes them. At most one stored system message is ever active, so an integration that stores one per turn cannot grow the view.

## 集成层做了什么（What the integration does）

无论由谁构建发给模型的提示词，这些步骤都归它负责：

1. **每次请求都提供系统提示词**：用代码提供，或从 `Session.metadata` 渲染出来；不要把它追加到会话中。

2. **只加载活动视图**：`getActiveMessages(id)` 或 `getEvents(id, EventFilter.active())`。

3. **只使用加载到的历史中最新的已存储系统消息**，并把系统消息放在最前：许多模型会拒绝或忽略不在开头的系统消息。

4. **丢弃完全重复的内容**，例如一条既已存储、又随请求提供的系统消息；不要合并或改写文本，这样提示词对提示词缓存而言保持字节稳定。

5. **只持久化对话**：用户消息、模型的回复，以及工具调用和工具结果。

6. **在工具调用循环中**，不要往已经携带历史内容的提示词里再加已存储的历史。

7. **在轮次结束后**，当触发器触发时执行**压缩**。

> [!quote]- 英文原文
> Whatever builds the prompt sent to the model owns these steps:
>
> 1. **Supply the system prompt on every request**, from code or rendered from `Session.metadata`; do not append it to the session.
>
> 2. **Load only the active view**: `getActiveMessages(id)` or `getEvents(id, EventFilter.active())`.
>
> 3. **Use only the latest stored system message** from the loaded history, and put system messages first: many models reject or ignore a system message that is not at the start.
>
> 4. **Drop exact duplicates**, for example a stored system message that is also supplied with the request; do not merge or rewrite texts, so the prompt stays byte-stable for prompt caching.
>
> 5. **Persist only the conversation**: the user message, the model’s reply, and the tool calls and results.
>
> 6. **In a tool-calling loop**, do not add the stored history to a prompt that already carries it.
>
> 7. **Compact** after a turn when the trigger fires.

`SessionMemoryAdvisor` 为 `ChatClient` 实现了上述全部步骤。

> [!quote]- 英文原文
> `SessionMemoryAdvisor` implements all of these for `ChatClient`.

![memory advisor 如何组装提示词](<assets/System Messages 01.svg>)

*图 1 — memory advisor 如何组装提示词（How the memory advisor builds the prompt）*

系统提示词来自 `defaultSystem` 或 `.system(…)`，永远不会被持久化；在已存储的系统消息中，advisor 只发送最新的一条，把每条 `SystemMessage` 放在最前，完全重复的内容只发送一次；在工具调用循环内部，只在其前面补上本轮提示词尚未携带的历史。

> [!quote]- 英文原文
> The system prompt comes from `defaultSystem` or `.system(…)` and is never persisted; of the stored system messages the advisor sends only the latest one, puts every `SystemMessage` first, sends exact duplicates once, and inside a tool loop prepends only the history the round’s prompt does not carry yet.

```java
ChatClient chatClient = ChatClient.builder(chatModel)
    .defaultSystem("You are a helpful travel assistant. Answer concisely in {language}.")
    .defaultAdvisors(SessionAdvisors.builder(sessionService).build())
    .build();

// Session setup rendered from Session.metadata on each request; a per-request
// .system(s -> s.text(...)) would replace the default system text, so pass only the parameter
String answer = chatClient.prompt()
    .system(s -> s.param("language", session.metadata().get("language")))
    .user(question)
    .advisors(SessionAdvisors.session(session.id()))
    .call()
    .content();
```

直接构建在会话服务之上的 agent（自带循环或使用其他框架）要自己实现这些步骤：读取 `getEvents(id, EventFilter.active())`，若有已存储的提示词，就取最新的非合成 `SYSTEM` 事件；把系统消息放在最前，并按文本去重；追加对话消息；调用模型；只持久化用户消息和回复。

> [!quote]- 英文原文
> An agent built on the session services directly, with its own loop or another framework, implements the steps itself: read `getEvents(id, EventFilter.active())`, take the latest non-synthetic `SYSTEM` event as the stored prompt if there is one, put the system messages first and deduplicate by text, append the conversation messages, call the model, and persist only the user message and the reply.

## 何时可以存储系统消息（When storing a system message is acceptable）

当指令无法在每次请求时来自代码时（例如会话由某个服务创建、再由另一个不知道其配置的服务继续），可以存储系统消息。先启用它，因为默认是关闭的：

> [!quote]- 英文原文
> Storing is supported for the cases where the instruction cannot come from code on each request, for example when a session is created by one service and continued by another that does not know its setup. Enable it first, because it is disabled by default:

```java
SessionService sessionService = DefaultSessionService.builder()
    .sessionRepository(sessionRepository)
    .allowSystemMessages(true)
    .build();
```

或者使用自动配置：`spring.ai.session.allow-system-messages=true`。然后存储会话的系统提示词；它会一直处于活动状态并受压缩保护，直到存入新的一条：

> [!quote]- 英文原文
> or, with the auto-configuration, `spring.ai.session.allow-system-messages=true`. Then store the session’s system prompt; it stays active and protected from compaction until a new one is stored:

```java
sessionService.appendMessage(session.id(), new SystemMessage("Answer in French."));
// later: the latest one wins, the previous one is superseded
sessionService.appendMessage(session.id(), new SystemMessage("Answer in German."));
```

请记住这些取舍：它不会随你的代码改变而改变；它的 token 每次请求都会发送，并计入 token 预算；自定义循环仍然必须选取最新的一条、把它放在最前，并丢弃重复内容。

> [!quote]- 英文原文
> Keep the trade-offs in mind: it does not change when your code changes, its tokens are sent on every request and count toward a token budget, and a custom loop must still pick the latest one, put it first and drop duplicates.

---

**来源**：[System Messages](https://docs.spring.io/spring-ai/reference/api/session/system-messages.html) · Spring AI 2.1.0 · 译于 2026-12-14
