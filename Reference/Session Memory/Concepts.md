---
title: 会话概念
source: https://docs.spring.io/spring-ai/reference/api/session/concepts.html
source_title: Session Concepts
project: Spring AI
version: 2.1.0
layout: zh-fold
link_mode: auto
translated_at: 2026-12-14
---

# 会话概念（Session Concepts）

> 阅读约定：正文以中文为主；每段之后的折叠块「英文原文」为对应英文原文，点击展开即可核对；表格、列表按整块折叠；代码保持原样。跨文档链接在目标笔记尚未翻译时指向原站对应小节；目标笔记翻译完成时，链接维护会自动把它回填成 vault 内深链。

四个概念描述了对话如何被存储与读取：会话（session）、会话的事件（events）、由事件构成的轮次（turns），以及模型所看到的日志视图（view）。

> [!quote]- 英文原文
> Four concepts describe how a conversation is stored and read: the session, its events, the turns they form, and the view of the log the model sees.

![核心会话类型](<assets/Concepts 01.svg>)

*图 1 — 核心会话类型（The core session types）*

## 会话（Session）

`Session` 是一段连续对话的身份标识。它是只保存元数据的不可变值；事件单独存储，并按需读取。

> [!quote]- 英文原文
> A `Session` is the identity of one continuous conversation. It is an immutable value that holds only metadata; the events are stored separately and read on demand.

| 字段 | 说明 |
| --- | --- |
| `id` | 会话的标识符：来自请求，或使用随机 UUID。 |
| `createdAt` | 会话的创建时间。 |
| `expiresAt` | 会话的过期时间。由服务创建的会话总会有过期时间：请求的 `timeToLive`，或服务默认的 60 天。直接构建的 `Session` 没有过期时间，因此永不过期，除非其 builder 设置了过期时间。 |
| `metadata` | 任意元数据：所有者（owner）、agent 属性、标签，以及应用添加的任何内容。 |

> [!quote]- 英文原文
> | Field | Description |
> | --- | --- |
> | `id` | The session’s identifier: the request’s, or a random UUID. |
> | `createdAt` | When the session was created. |
> | `expiresAt` | When the session expires. A session the service creates always has one: the request’s `timeToLive`, or the service’s default of 60 days. A `Session` built directly has none, so it never expires, unless its builder sets one. |
> | `metadata` | Arbitrary metadata: the owner, the agent attributes, tags, and whatever the application adds. |

会话没有 owner 字段。它属于谁由元数据中的属性表示，形式与 Spring Session 的 principal-name 索引一致：每个存储都会为 `SessionAttributes.PRINCIPAL_NAME` 建立索引，因此 `findByMetadata(SessionAttributes.PRINCIPAL_NAME, "alice")` 会列出某个用户的会话。`SessionAttributes.AGENT_NAME`、`AGENT_VERSION` 和 `AGENT_MODEL` 用来标注会话所运行的 agent，供列表和 UI 使用；`SessionAttributes.agentName(session)` 可把它们读回来。

> [!quote]- 英文原文
> A session has no owner field. Who it belongs to is an attribute of its metadata, in the shape of Spring Session’s principal-name index: every store indexes `SessionAttributes.PRINCIPAL_NAME`, so `findByMetadata(SessionAttributes.PRINCIPAL_NAME, "alice")` lists a user’s sessions. `SessionAttributes.AGENT_NAME`, `AGENT_VERSION` and `AGENT_MODEL` label the agent a session runs, for listings and a UI; `SessionAttributes.agentName(session)` reads them back.

```java
Session session = sessionService.create(CreateSessionRequest.builder()
    .id("session-abc")                       // optional: a random UUID otherwise
    .timeToLive(Duration.ofDays(7))          // optional: the service's default otherwise
    .metadata(SessionAttributes.PRINCIPAL_NAME, "alice")
    .metadata(SessionAttributes.AGENT_NAME, "support")
    .build());
```

对已被占用的 id 调用 `create` 会抛出 `SessionAlreadyExistsException`，并保持现有会话不变：两个并发创建同一 id 的调用者会得到一个会话和一个异常，于是第二个调用者可以读取第一个调用者创建的内容。

> [!quote]- 英文原文
> A `create` for an id that is taken throws `SessionAlreadyExistsException`, and the existing session is left untouched: two callers that create the same id concurrently get one session and one exception, so the second can read what the first created.

## 会话事件（SessionEvent）

`SessionEvent` 是带有 `EventType` 的不可变值。`MESSAGE` 事件包裹一条 Spring AI `Message`，只补充消息有意省略的内容：身份、归属、顺序和框架标志。其他所有事件类型都在同一份日志中记录运行时状态，数据放在 `payload` map 中而不是消息里。

> [!quote]- 英文原文
> A `SessionEvent` is an immutable value with an `EventType`. A `MESSAGE` event wraps a Spring AI `Message` and adds only what the message intentionally omits: identity, ownership, ordering and framework flags. Every other event type records runtime state in the same log and carries its data in a `payload` map instead of a message.

| 字段 | 说明 |
| --- | --- |
| `id` | 事件的身份，默认是随机 UUID。事件 id 在跨会话范围内唯一。 |
| `sessionId` | 事件所属的会话。 |
| `timestamp` | 事件被记录的时间，默认 `Instant.now()`。 |
| `type` | 事件记录的内容；默认 `MESSAGE`，表示一条对话消息。 |
| `message` | `MESSAGE` 事件的 Spring AI 消息。对于没有消息的事件，`getMessage()` 会抛出异常；先用 `hasMessage()` 判断。 |
| `payload` | 非消息事件的可 JSON 序列化数据；消息事件的该字段为空。 |
| `metadata` | 框架标志，如 `METADATA_SYNTHETIC`、`METADATA_COMPACTION_SOURCE` 和 `METADATA_COMPACTION_ID`，以及应用添加的任何内容。 |

> [!quote]- 英文原文
> | Field | Description |
> | --- | --- |
> | `id` | The event’s identity, a random UUID by default. Event ids are unique across sessions. |
> | `sessionId` | The session the event belongs to. |
> | `timestamp` | When the event was recorded, `Instant.now()` by default. |
> | `type` | What the event records; `MESSAGE`, the default, for a conversation message. |
> | `message` | The Spring AI message of a `MESSAGE` event. `getMessage()` throws for an event without one; test with `hasMessage()` first. |
> | `payload` | The JSON-serializable data of an event that is not a message; empty for a message event. |
> | `metadata` | Framework flags such as `METADATA_SYNTHETIC`, `METADATA_COMPACTION_SOURCE` and `METADATA_COMPACTION_ID`, and whatever the application adds. |

事件只追加一次，之后永不修改。压缩不会给它打标记或移动它：压缩会追加一个 `COMPACTION` 事件，从那时起由它定义视图（见 [[#活动视图（The active view）|活动视图]]）。

> [!quote]- 英文原文
> An event is appended once and never changed. Compaction does not flag or move it: it appends a `COMPACTION` event that defines the view from then on (see [[#活动视图（The active view）|The active view]]).

```java
// A message event, timestamped now
SessionEvent event = SessionEvent.builder()
    .sessionId(sessionId)
    .message(new UserMessage("Hello"))
    .build();

// With metadata and a deterministic timestamp
SessionEvent custom = SessionEvent.builder()
    .sessionId(sessionId)
    .timestamp(Instant.parse("2026-06-01T12:00:00Z"))
    .message(new AssistantMessage("Response"))
    .metadata("model", "gpt-5")
    .build();

// An event of the application's own: no message, a payload instead
SessionEvent progress = SessionEvent.builder()
    .sessionId(sessionId)
    .type(EventType.of("MY_APP.PROGRESS"))
    .payload("step", "research")
    .build();
```

### 事件类型（Event types）

`EventType` 是开放的：类型就是它的名字。已知类型有 `MESSAGE`（一条对话消息）和 `COMPACTION`（一个压缩边界，其 payload 是 `CompactionBoundary`）。应用可以用 `EventType.of("MY_APP.PROGRESS")` 定义自己的类型：大写字母、数字、下划线和点，最多 64 个字符。每个存储都会保留类型名，按类型过滤对任何类型都有效；只有 `MESSAGE` 事件参与提示词组装和压缩。

> [!quote]- 英文原文
> `EventType` is open: a type is its name. The well-known types are `MESSAGE`, a conversation message, and `COMPACTION`, a compaction boundary whose payload is a `CompactionBoundary`. An application defines its own with `EventType.of("MY_APP.PROGRESS")`: upper case, digits, underscores and dots, at most 64 characters. Every store keeps the name and a filter by type works for any of them; only `MESSAGE` events take part in prompt assembly and compaction.

`EventType.canCarryMessage()` 表示该类型的事件是否能携带消息。`SessionService.getMessages()` 和 `getActiveMessages()` 会跳过不能携带消息的事件。

> [!quote]- 英文原文
> `EventType.canCarryMessage()` says whether an event of the type holds a message. `SessionService.getMessages()` and `getActiveMessages()` skip the events that do not.

### 消息类型（Message types）

| 消息 | 合成 | 含义 | 压缩 |
| --- | --- | --- | --- |
| `UserMessage` | 否 | 真实的用户输入；它开启一个轮次 | 随其轮次一起被覆盖 |
| `AssistantMessage` | 否 | agent 的回复，可带工具调用 | 随其轮次一起被覆盖，绝不与它的工具结果分离 |
| `ToolResponseMessage` | 否 | 工具的输出 | 随其轮次一起被覆盖 |
| `SystemMessage` | 否 | 已存储的系统提示词：属于配置而非对话；存储它是可选项 | 最新的会固定在视图最前，更早的会被覆盖；绝不参与摘要。见 [System Messages](https://docs.spring.io/spring-ai/reference/api/session/system-messages.html) |
| `UserMessage` | 是 | 开启摘要轮次的影子提示词 | 由普通窗口固定；被下一个摘要替换并覆盖 |
| `AssistantMessage` | 是 | 结束摘要轮次的摘要 | 同上；其文本作为先前的摘要提供给下一次摘要 |

> [!quote]- 英文原文
> | Message | Synthetic | Meaning | Compaction |
> | --- | --- | --- | --- |
> | `UserMessage` | no | Real user input; it starts a turn | Covered with its turn |
> | `AssistantMessage` | no | The agent’s reply, with or without tool calls | Covered with its turn, never separated from its tool results |
> | `ToolResponseMessage` | no | A tool’s output | Covered with its turn |
> | `SystemMessage` | no | A stored system prompt: configuration, not conversation; storing one is opt-in | The latest one is pinned first in the view, earlier ones are covered; never summarized. See [System Messages](https://docs.spring.io/spring-ai/reference/api/session/system-messages.html) |
> | `UserMessage` | yes | The shadow prompt that opens a summary turn | Pinned by a plain window; replaced and covered by the next summary |
> | `AssistantMessage` | yes | The summary that closes a summary turn | As above; its text is fed to the next summary as the prior summary |

对于压缩写入的事件，`SessionEvent.isSynthetic()` 为 `true`；`EventFilter.excludeSynthetic(true)` 会在读取时隐藏它们。

> [!quote]- 英文原文
> `SessionEvent.isSynthetic()` is `true` for the events a compaction wrote; `EventFilter.excludeSynthetic(true)` hides them from a read.

## 轮次（Turn）

轮次是对话的原子单位：一条用户消息，加上直到下一条用户消息之前的全部内容，也就是 assistant 回复、工具调用和工具结果。它也是[聊天记忆](https://docs.spring.io/spring-ai/reference/api/chat-memory.html)执行淘汰时使用的单位，并且等同于一次 `ChatClient` 调用连同其若干工具轮次所包含的内容；其中的一次模型调用称为一个 round（回合）。

> [!quote]- 英文原文
> A turn is the atomic unit of a conversation: one user message plus everything up to the next user message, that is, the assistant replies, the tool calls and the tool results. It is the unit [chat memory](https://docs.spring.io/spring-ai/reference/api/chat-memory.html) evicts by too, and what one `ChatClient` call with its tool rounds amounts to; one model call within it is a round.

```text
Turn 1: [USER "What is Spring AI?"]  [ASSISTANT "Spring AI is..."]
Turn 2: [USER "Can it use tools?"]   [ASSISTANT (tool call)]  [TOOL result]  [ASSISTANT "Yes, ..."]
Turn 3: [USER "Show me an example"]  [ASSISTANT "Here is..."]
```

以轮次而不是消息条数作为单位，可以避免压缩把一次工具调用和它的结果拆开，或覆盖回复却保留触发它的提问。读取遵循同样的规则：`lastN` 窗口会向前扩展到它所落轮次的起点（`SessionEvent.isTurnStart()` 标记用户消息），因此由窗口构建的提示词也绝不会从轮次中间开始。`CompactionRequest.currentTurnCount()` 统计非合成的用户消息，因此摘要轮次的影子提示词不会虚增 `TurnCountTrigger` 看到的计数。

> [!quote]- 英文原文
> Working with turns rather than message counts keeps a compaction from splitting a tool call and its result, or from covering a reply while keeping the question that prompted it. Reads follow the same rule: a `lastN` window is extended back to the start of the turn it lands in (`SessionEvent.isTurnStart()` marks the user messages), so a prompt built from a window never begins mid-turn either. `CompactionRequest.currentTurnCount()` counts the non-synthetic user messages, so the shadow prompt of a summary turn does not inflate the count a `TurnCountTrigger` sees.

## 活动视图（The active view）

日志是只追加的：事件只追加一次，之后永不编辑、移动或打标记。随时间变化的是**视图**（view），即日志中发送给模型的那部分。一次压缩会追加一个 `COMPACTION` 边界事件，按 id 指明视图从哪些事件开始：固定的事件（最新存储的系统消息，以及普通窗口情形下更早的摘要）、代表被覆盖内容的摘要事件，以及保留的近期事件。边界之后追加的所有事件也在视图中；边界之前的所有其他事件则被**覆盖**（covered）。

> [!quote]- 英文原文
> The log is append-only: an event is appended once and never edited, moved or flagged. What changes over time is the **view**, the part of the log that is sent to the model. A compaction appends a `COMPACTION` boundary event that names, by id, the events the view starts with: the pinned events (the latest stored system message and, for a plain window, the earlier summary), the summary events that stand in for what was covered, and the preserved recent events. Everything appended after the boundary is in the view too; everything else before it is **covered**.

![事件的生命周期](<assets/Concepts 02.svg>)

*图 2 — 事件的生命周期（The lifecycle of an event）*

- **在视图中：** 属于上下文窗口的一部分。

- **被覆盖：** 最新的边界没有指名它：例如一个旧轮次、被更新的系统消息取代的已存储系统消息，或被更新的摘要替换掉的摘要。后续边界只会指名它所压缩的那个视图中的事件，因此被覆盖的事件会一直处于被覆盖状态。它仍留在日志中，`EventFilter.all()` 依然能读到它。

- **消失：** 只有整个会话被删除时才会发生，通过 `delete` 或 `deleteExpiredSessions`。压缩从不删除。

> [!quote]- 英文原文
> - **In the view:** part of the context window.
>
> - **Covered:** the newest boundary does not name it: an old turn, a stored system message superseded by a newer one, or a summary that a newer summary replaces. A later boundary only ever names events from the view it compacted, so a covered event stays covered. It stays in the log, where `EventFilter.all()` still reads it.
>
> - **Gone:** only when the whole session is deleted, with `delete` or `deleteExpiredSessions`. Compaction never deletes.

视图是一种投影。用 `EventFilter.active()` 读取，会按顺序返回最新边界指名的事件，随后是自那以后追加的所有内容；`CompactionBoundary.project(log)` 是参考实现。视图就是对话：边界指名的是消息事件，因此在它之前记录的其他类型事件不在视图中，而在它之后记录的其他类型事件则在视图中。若要读取运行时状态，请从日志读取，使用 `eventTypes` 且不套用视图。

> [!quote]- 英文原文
> The view is a projection. A read with `EventFilter.active()` returns the events the newest boundary names, in its order, followed by everything appended since; `CompactionBoundary.project(log)` is the reference implementation. The view is the conversation: a boundary names message events, so an event of another type logged before it is not in the view, while one logged after it is. Read runtime state from the log, with `eventTypes` and without the view.

## SessionService

`SessionService` 是应用和 advisor 使用的 API；`DefaultSessionService` 在 `SessionRepository` 之上实现它。一个会话从创建到清理的完整过程，可由任意集成、你自己的循环或 `ChatClient` advisor 驱动：

> [!quote]- 英文原文
> `SessionService` is the API an application and the advisors use; `DefaultSessionService` implements it on top of a `SessionRepository`. A session from creation to cleanup, driven by any integration, your own loop or the `ChatClient` advisors:

![会话从创建到清理](<assets/Concepts 03.svg>)

*图 3 — 会话从创建到清理（A session from creation to cleanup）*

```java
SessionService sessionService = DefaultSessionService.builder()
    .sessionRepository(InMemorySessionRepository.builder().build())
    .defaultTimeToLive(Duration.ofDays(30))    // 60 days by default
    .allowSystemMessages(false)                // the default; see System Messages
    .build();

// 1. Create
Session session = sessionService.create(CreateSessionRequest.builder().build());

// 2. Append events; the shorthand wraps a Message in a SessionEvent
sessionService.appendMessage(session.id(), new UserMessage("What is Spring AI?"));
sessionService.appendMessage(session.id(), new AssistantMessage("Spring AI is..."));

// 3. The active view, as messages for a prompt
List<Message> history = sessionService.getActiveMessages(session.id());

// 4. The whole log, as events
List<SessionEvent> log = sessionService.getEvents(session.id(), EventFilter.all());

// 5. Compact when a trigger fires
sessionService.compact(session.id(), new TurnCountTrigger(20),
        WindowCompactionStrategy.builder().lastTurns(10).build());

// 6. Delete one session, or every expired one from a scheduler
sessionService.delete(session.id());
int removed = sessionService.deleteExpiredSessions(Instant.now());
```

| 方法 | 说明 |
| --- | --- |
| `create(CreateSessionRequest)` | 用请求中的 id、存活时间（time to live）和元数据创建会话。id 已被占用时抛出 `SessionAlreadyExistsException`。 |
| `findOrCreate(CreateSessionRequest)` | 返回请求 id 对应的会话；不存在时按请求创建。并发首次使用时是安全的：已存储的会话胜出。 |
| `findById(id)` | 返回会话，或 `null`。 |
| `findByMetadata(name, value)` | 返回元数据在某个已建索引的键下持有该值的会话，按从旧到新排序。 |
| `appendEvent(event)`, `appendMessage(id, message)` | 向日志追加一个事件。除非设置了 `allowSystemMessages(true)`，否则 `SystemMessage` 会被拒绝。 |
| `appendEvents(id, events, expectedVersion)`, `getEventVersion(id)` | 仅当日志版本仍是读取时的版本时，批量追加多个事件；版本已变化则返回 `false`。每追加一个新事件、每次成功的批量追加都会推进版本。见 [[#乐观并发（Optimistic concurrency）]]。 |
| `getEvents(id, filter)`, `getEvents(id)` | 返回[[Event Filtering]]选中的事件，按日志顺序排列；不带过滤器时返回整个日志。 |
| `getMessages(id)`, `getActiveMessages(id)` | 返回整个日志或活动视图中的消息。 |
| `searchEvents(id, query)` | 在全日志中做关键字搜索，按页返回命中的消息事件；见 [[Recall]]。 |
| `compact(id, trigger, strategy)` | 在活动视图上评估触发器，触发后运行策略并记录结果。见 [Compaction](https://docs.spring.io/spring-ai/reference/api/session/compaction.html)。 |
| `delete(id)` | 删除会话及其事件。没有墓碑记录。 |
| `deleteExpiredSessions(before)` | 删除在指定时刻之前过期的所有会话及其事件，并返回数量。会话不会被自动清扫：请从调度器调用它。 |

> [!quote]- 英文原文
> | Method | Description |
> | --- | --- |
> | `create(CreateSessionRequest)` | Creates a session with the request’s id, time to live and metadata. Throws `SessionAlreadyExistsException` for a taken id. |
> | `findOrCreate(CreateSessionRequest)` | The session with the request’s id, created from the request when there is none. Safe under concurrent first use: the stored session wins. |
> | `findById(id)` | The session, or `null`. |
> | `findByMetadata(name, value)` | The sessions whose metadata holds the value under an indexed key, oldest first. |
> | `appendEvent(event)`, `appendMessage(id, message)` | Appends an event to the log. A `SystemMessage` is rejected unless `allowSystemMessages(true)` is set. |
> | `appendEvents(id, events, expectedVersion)`, `getEventVersion(id)` | Appends several events at once, only if the log’s version is still the one read; `false` when it moved. The version advances on every append of a new event and once per successful batch. See [[#乐观并发（Optimistic concurrency）]] below. |
> | `getEvents(id, filter)`, `getEvents(id)` | The events a [[Event Filtering]] selects, in log order; the whole log without one. |
> | `getMessages(id)`, `getActiveMessages(id)` | The messages of the whole log, or of the active view. |
> | `searchEvents(id, query)` | The message events a keyword search finds in the whole log, a page at a time; see [[Recall]]. |
> | `compact(id, trigger, strategy)` | Evaluates the trigger on the active view and, when it fires, runs the strategy and records the result. See [Compaction](https://docs.spring.io/spring-ai/reference/api/session/compaction.html). |
> | `delete(id)` | Deletes the session and its events. There is no tombstone. |
> | `deleteExpiredSessions(before)` | Deletes every session that expired before the instant, with their events, and returns the count. Sessions are not swept automatically: call it from a scheduler. |

### 幂等追加（Idempotent appends）

对已提交的 id 重试 `appendEvent` 是空操作，既不会报错也不会产生重复，并且不会推进日志版本。`InMemorySessionRepository` 会在会话的事件中检查该 id；`JdbcSessionRepository` 会在插入前查询它。在 JDBC 存储中，事件 id 是整个事件表的主键，因此复用属于另一个会话的 id 会抛出 `IllegalStateException`，而不会被当作重放。默认 id 是随机 UUID，所以只有调用方自带 id 时才需要关注这一点。

> [!quote]- 英文原文
> A retried `appendEvent` for an id that was already committed is a no-op, not an error or a duplicate, and does not advance the log’s version. `InMemorySessionRepository` checks the session’s events for the id; `JdbcSessionRepository` looks it up before inserting. In the JDBC store the event id is the primary key of the whole event table, so reusing an id that belongs to another session throws `IllegalStateException` rather than being treated as a replay. The default id is a random UUID, so this only matters when a caller supplies its own ids.

### 乐观并发（Optimistic concurrency）

`SessionRepository.getEventVersion(sessionId)` 是一个计数器，每追加一个新事件、每次成功的 `appendEvents` 调用都会推进。`SessionService` 上也有同样的两个方法，含义相同，因此任何构建在日志之上的组件都能像压缩那样写入：读取版本，读取写入所依赖的内容，然后调用 `appendEvents(sessionId, events, expectedVersion)`，若返回 `false` 则重新读取。`DefaultSessionService.compact` 先读版本，再读最新边界，然后读视图，根据策略结果构建边界和摘要事件，并把版本传给 `appendEvents(sessionId, events, expectedVersion)`。如果这期间另一个写入方改变了日志，比较并交换就返回 `false`。如果在此期间写入了更新的边界，本次结果会被丢弃：它基于的视图已经不存在了。如果变化来自一次追加，则结果会被重基（rebase）：自读取视图以来追加的事件原样并入保留的尾部，同一份摘要继续成立，写入最多重试两次。因此，追加不会浪费摘要，压缩也绝不会覆盖模型即将看到的内容，只有持续赶超写入的会话才会让压缩退让，直到下一轮处理。

> [!quote]- 英文原文
> `SessionRepository.getEventVersion(sessionId)` is a counter that advances on every append of a new event and on every successful `appendEvents` call. Both are on `SessionService` too, with the same meaning, so anything built on the log can write the same way compaction does: read the version, read what the write depends on, then `appendEvents(sessionId, events, expectedVersion)`, and read again on `false`. `DefaultSessionService.compact` reads it, then the newest boundary, then the view, builds the boundary and the summary events from the strategy’s result, and passes the version to `appendEvents(sessionId, events, expectedVersion)`. When another writer changed the log in between, the compare-and-swap returns `false`. If a newer boundary landed, this result is dropped: it stands on a view that is gone. If it was an append, the result is rebased: the events appended since the view was read join the preserved tail verbatim, the same summary stands, and the write is retried, twice at most. So an append does not waste the summary, a compaction never covers what the model was about to see, and only a session that keeps overtaking the write makes it stand down until the next pass.

### 排序（Ordering）

事件按插入顺序返回，而不是按墙上时钟时间戳。JDBC 存储库为此维护一个单调递增的 `seq` 列，因此压缩写入的摘要事件（带有压缩时间戳）会位于边界所指定的位置。

> [!quote]- 英文原文
> Events are returned in insertion order, not by wall-clock timestamp. The JDBC repository keeps a monotonic `seq` column for this, so the summary events a compaction writes, stamped with the compaction time, sit where the boundary places them.

---

**来源**：[Session Concepts](https://docs.spring.io/spring-ai/reference/api/session/concepts.html) · Spring AI 2.1.0 · 译于 2026-12-14
