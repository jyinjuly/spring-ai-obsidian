---
title: 事件过滤
source: https://docs.spring.io/spring-ai/reference/api/session/event-filter.html
source_title: Event Filtering
project: Spring AI
version: 2.1.0
layout: zh-fold
link_mode: auto
translated_at: 2026-12-14
---

# 事件过滤（Event Filtering）

> 阅读约定：正文以中文为主；每段之后的折叠块「英文原文」为对应英文原文，点击展开即可核对；表格、列表按整块折叠；代码保持原样。跨文档链接在目标笔记尚未翻译时指向原站对应小节；目标笔记翻译完成时，链接维护会自动把它回填成 vault 内深链。

`EventFilter` 决定 `SessionService.getEvents(id, filter)` 返回什么：整个日志还是活动视图、包含哪些事件类型与消息类型、是否包含合成的摘要事件，以及一个窗口。它是读取侧的过滤器：被它排除的事件仍留在日志中，只是从结果里被剔除而已。

> [!quote]- 英文原文
> `EventFilter` selects what `SessionService.getEvents(id, filter)` returns: the whole log or the active view, which event and message types, whether the synthetic summary events are included, and a window. It is a read-side filter: an event it excludes stays in the log and is only left out of the result.

## 便捷方法（Shortcuts）

```java
// Every event of the log, boundaries and covered events included
sessionService.getEvents(id, EventFilter.all());

// The message events of the active view: the context window
sessionService.getEvents(id, EventFilter.active());

// The newest 20 events, extended to the start of the turn the window lands in
sessionService.getEvents(id, EventFilter.lastN(20));
```

## 构建器（Builder）

```java
EventFilter filter = EventFilter.builder()
    .activeView(true)                                         // the view instead of the log
    .messageTypes(Set.of(MessageType.USER, MessageType.ASSISTANT))
    .eventTypes(Set.of(EventType.MESSAGE))                   // any type, your own included
    .excludeSynthetic(true)                                   // no summary events
    .lastN(50)                                                // window: the newest 50 matches, whole turns
    .build();

EventFilter again = filter.toBuilder().lastN(10).build();
```

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| `activeView` | `boolean` | 为 `true` 时，过滤器作用于活动视图（由最新的压缩边界定义：先是固定的事件、摘要与保留的事件，然后是此后追加的一切），而不是整个日志。`EventFilter.active()` 会设置它。 |
| `messageTypes` | `Set<MessageType>` | 只保留携带这些类型消息的事件。空集合表示不作限制。 |
| `eventTypes` | `Set<EventType>` | 只保留这些类型的事件，应用自定义的类型（`EventType.of("MY_APP.PROGRESS")`）也算在内。空集合表示全部类型。`EventFilter.active()` 会设置 `MESSAGE`。 |
| `excludeSynthetic` | `boolean` | 为 `true` 时，压缩写入的合成事件会被排除。 |
| `window` | `EventFilter.Window` | `Window.ALL`（默认），或由构建器的 `lastN(n)` 设置的 `Window.last(n)`；`n` 必须为正数。 |

> [!quote]- 英文原文
> | Field | Type | Description |
> | --- | --- | --- |
> | `activeView` | `boolean` | When `true`, the filter applies to the active view the newest compaction boundary defines, pinned events, summary and preserved events first, then everything appended since, instead of the whole log. `EventFilter.active()` sets it. |
> | `messageTypes` | `Set<MessageType>` | Keeps only the events that carry a message of these types. An empty set means no restriction. |
> | `eventTypes` | `Set<EventType>` | Keeps only the events of these types, an application’s own (`EventType.of("MY_APP.PROGRESS")`) included. An empty set means every type. `EventFilter.active()` sets `MESSAGE`. |
> | `excludeSynthetic` | `boolean` | When `true`, the synthetic events a compaction wrote are left out. |
> | `window` | `EventFilter.Window` | `Window.ALL`, the default, or `Window.last(n)`, which the builder’s `lastN(n)` sets; `n` must be positive. |

应用顺序是：视图先，这些条件次之，窗口最后——窗口作用在已经命中的事件上。

> [!quote]- 英文原文
> The criteria apply first, the view before them, and the window last, to the events that matched.

![读取请求如何被作答](<assets/Event Filtering 01.svg>)

*图 1 — 读取请求如何被作答（How a read is answered）*

## 窗口保持轮次完整（Windows keep turns whole）

`lastN` 窗口是一个下界。当它最旧的事件不是[[Concepts#轮次（Turn）|轮次起点]]时，窗口会向前扩展到它之前最近的那个轮次起点，因此结果绝不会从这些内容开始：问题已被切掉的 assistant 回复、没有对应工具调用的工具结果，或没有其影子提示词的摘要。于是工具调用绝不会在缺少结果的情况下被返回，由该窗口构建出的提示词也是每个提供商都能接受的那种。

> [!quote]- 英文原文
> A `lastN` window is a lower bound. When its oldest event is not a [[Concepts#轮次（Turn）|turn start]], the window is extended back to the nearest turn start before it, so the result never begins with an assistant reply whose question was cut off, a tool result without its tool call, or a summary without its shadow prompt. A tool call is therefore never returned without its results, and a prompt built from the window is one every provider accepts.

```
log:          U1 A1 U2 A2[tool call] T2[result] A2'
lastN(2):     U2 A2[tool call] T2[result] A2'      extended from "T2 A2'" to the turn start
lastN(5):     U1 A1 U2 A2[tool call] T2[result] A2'
```

这种扩展最多跨一个轮次，无法适用时会被跳过：落在第一个轮次之前那段前导事件里的窗口，或把用户消息藏起来的 `messageTypes` 过滤器，都会原样返回窗口。比日志还大的窗口则返回整个日志。

> [!quote]- 英文原文
> The extension is bounded by one turn and skipped when it cannot apply: a window that lands in a preamble of events before the first turn, or a `messageTypes` filter that hides the user messages, returns the plain window. A window larger than the log returns the log.

`EventFilter.apply(events)` 是整套读取逻辑的参考实现，适用于以列表形式持有的日志；JDBC 存储库会把条件和窗口下推到 SQL，并在窗口落在轮次中间时用一条有界的额外查询完成扩展。

> [!quote]- 英文原文
> `EventFilter.apply(events)` is the reference implementation of the whole read, for a log held as a list; the JDBC repository pushes the criteria and the window down to SQL and extends the window with one bounded extra query when it lands mid-turn.

## 合并过滤器（Merging filters）

`EventFilter.merge(other)` 合并两个过滤器：另一个过滤器的类型与窗口会替换本过滤器的，例外是 `Window.ALL` 不会改动窗口；两个标志位按逻辑或合并，因此任一侧都能启用。`SessionMemoryAdvisor` 就是这样把[[ChatClient Integration#请求级过滤器（Per-request filter）|请求级过滤器]]合并到自身的过滤器之上，并且总会再合并进 `EventFilter.active()`，使提示词永远看不到被压缩覆盖过的事件。

> [!quote]- 英文原文
> `EventFilter.merge(other)` combines two filters: the other filter’s types and window replace this filter’s, except that a `Window.ALL` leaves the window alone, and the two flags are OR-ed so either side can opt in. `SessionMemoryAdvisor` merges a [[ChatClient Integration#请求级过滤器（Per-request filter）|per-request filter]] over its own this way, and always merges in `EventFilter.active()` so the prompt never sees the events a compaction covered.

```java
EventFilter merged = EventFilter.lastN(50).merge(EventFilter.lastN(5));
// merged.window() == Window.last(5): the request-level window wins

EventFilter view = EventFilter.lastN(50).merge(EventFilter.active());
// the window stays, the view flag and the MESSAGE type come in
```

## 存储了什么（What is stored）

`EventFilter` 决定一次读取返回什么。至于一开始能存进什么是写入侧决定的：`SessionMemoryAdvisor` 上的 `MessageFilter` 决定哪些消息才会被持久化；参见[[ChatClient Integration#保存了什么（What is stored）|存储了什么]]。

> [!quote]- 英文原文
> `EventFilter` decides what a read returns. What is stored in the first place is decided on the write side: `MessageFilter` on the `SessionMemoryAdvisor` says which messages are persisted at all; see [[ChatClient Integration#保存了什么（What is stored）|What is stored]].

---

**来源**：[Event Filtering](https://docs.spring.io/spring-ai/reference/api/session/event-filter.html) · Spring AI 2.1.0 · 译于 2026-12-14
