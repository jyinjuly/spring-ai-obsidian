---
title: 压缩
source: https://docs.spring.io/spring-ai/reference/api/session/compaction.html
source_title: Compaction
project: Spring AI
version: 2.1.0
layout: zh-fold
link_mode: auto
translated_at: 2026-12-14
---

# 压缩（Compaction）

> 阅读约定：正文以中文为主；每段之后的折叠块「英文原文」为对应英文原文，点击展开即可核对；表格、列表按整块折叠；代码保持原样。跨文档链接在目标笔记尚未翻译时指向原站对应小节；目标笔记翻译完成时，链接维护会自动把它回填成 vault 内深链。

对话增长之后，会超出模型的上下文窗口。压缩（compaction）把活动视图缩减到放得下，同时保持对话连贯。它由两个抽象驱动：**触发器**（trigger）决定什么时候压缩，**策略**（strategy）决定什么内容离开视图。

> [!quote]- 英文原文
> As a conversation grows it exceeds the model’s context window. Compaction reduces the active view to fit while keeping the conversation coherent. Two abstractions drive it: a **trigger** says when, a **strategy** says what leaves the view.

## 入口（Entry point）

`SessionService.compact(id, trigger, strategy)` 在活动视图上评估触发器，只有触发时才运行策略。策略的结果会被记录为一个 `COMPACTION` 边界事件，其后是摘要事件，两者在同一次带版本校验的追加中写入；当没有任何内容应当离开视图时，什么都不会写。日志永远不会被修改：边界按 id 指名从此以后构成视图的那些事件。

> [!quote]- 英文原文
> `SessionService.compact(id, trigger, strategy)` evaluates the trigger on the active view and runs the strategy only when it fires. The strategy’s result is recorded as one `COMPACTION` boundary event followed by the summary events, in one version-checked append; when nothing should leave the view, nothing is written. The log is never modified: the boundary names the events that make up the view from then on.

```java
CompactionResult result = sessionService.compact(sessionId,
        new TurnCountTrigger(20),
        WindowCompactionStrategy.builder().lastTurns(10).build());

result.isUnchanged();           // nothing left the view, nothing was written
result.coveredEvents();         // the events that left the view; they stay in the log
result.pinnedEvents();          // kept first in the view: the system prompt, a preamble, a prior summary
result.preservedEvents();       // the recent events kept verbatim
result.summary();               // the summary turn, as messages; empty for a plain window
result.tokensEstimatedSaved();  // an estimate, net of the summary

// Compact unconditionally
sessionService.compact(sessionId, request -> true, strategy);
```

使用 `ChatClient` 时，[[ChatClient Integration|SessionTurnAdvisor]] 会在调用返回后调用 `compact`，因此应用很少自己调用它。

> [!quote]- 英文原文
> With `ChatClient`, the [[ChatClient Integration|SessionTurnAdvisor]] calls `compact` once the call has returned, so an application rarely calls it itself.

![压缩涉及的类型](<assets/Compaction 01.svg>)

*图 1 — 压缩涉及的类型（The compaction types）*

![一次压缩过程](<assets/Compaction 02.svg>)

*图 2 — 一次压缩过程（A compaction pass）*

## 触发器（Triggers）

`CompactionTrigger` 是一个函数式接口，针对 `CompactionRequest` 作出决定：会话、它的活动视图，以及视图的轮次数。

> [!quote]- 英文原文
> A `CompactionTrigger` is a functional interface that decides on a `CompactionRequest`: the session, its active view and the view’s turn count.

```java
// More than 20 turns in the view: the non-synthetic user messages are counted
new TurnCountTrigger(20);

// The view's estimated tokens reach 4000
TokenCountTrigger.builder().threshold(4000).build();
TokenCountTrigger.builder().threshold(4000).tokenCountEstimator(myEstimator).build();

// Any of several
CompositeCompactionTrigger.anyOf(new TurnCountTrigger(20), TokenCountTrigger.builder().threshold(4000).build());
```

`TokenCountTrigger` 统计的是发送给模型的内容：最新存储的系统消息、各个摘要以及对话本身；它使用 `TokenCountEstimator`（默认为 JTokkit），与 token 预算使用同一套度量，因此阈值和预算可以用相同的单位表达。

> [!quote]- 英文原文
> `TokenCountTrigger` counts what is sent to the model, the latest stored system message, the summaries and the conversation, with a `TokenCountEstimator` (JTokkit by default), the same measure a token budget uses, so a threshold and a budget are expressed in the same units.

## 窗口策略（The window strategy）

`WindowCompactionStrategy` 把近期的对话留在视图中，其余部分覆盖掉。`CompactionWindow` 说明留下多少：最后的事件、最后的轮次，或者能放进 token 预算的部分。

> [!quote]- 英文原文
> `WindowCompactionStrategy` keeps the recent conversation in the view and covers the rest. A `CompactionWindow` says how much stays: the last events, the last turns, or what fits a token budget.

```java
WindowCompactionStrategy.builder().lastEvents(20).build();     // the default window: the last 20 events
WindowCompactionStrategy.builder().lastTurns(10).build();      // the last 10 turns
WindowCompactionStrategy.builder().tokenBudget(4000).build();  // what fits in 4000 estimated tokens

WindowCompactionStrategy.builder()
    .window(CompactionWindow.lastTurns(10))
    .tokenCountEstimator(myEstimator)                           // for a token budget and the saved estimate
    .build();
```

| 窗口 | 保留的内容 | 适用场景 |
| --- | --- | --- |
| `lastEvents(n)` | 最后 `n` 个对话事件 | 可预测、无额外开销的窗口 |
| `lastTurns(n)` | 最后 `n` 个完整轮次，因此窗口跟随对话的形状：十个短轮次和十个工具密集的轮次都算十个 | 轮次结构化的对话 |
| `tokenBudget(maxTokens)` | 估计 token 能放进预算的最新事件，作为一个连续后缀；固定事件的 token 已先从中扣除 | 硬性的上下文窗口上限 |

> [!quote]- 英文原文
> | Window | Keeps | Best for |
> | --- | --- | --- |
> | `lastEvents(n)` | The last `n` conversation events | A predictable, cost-free window |
> | `lastTurns(n)` | The last `n` complete turns, so the window follows the conversation’s shape: ten short turns and ten tool-heavy turns both count as ten | Turn-structured dialogues |
> | `tokenBudget(maxTokens)` | The newest events whose estimated tokens fit the budget, as a contiguous suffix, after the pinned events' tokens came off it | A hard context window limit |

### 一次压缩过程（One pass）

无论采用哪种窗口，一次过程做的事情都相同：

![窗口策略如何选择切割点](<assets/Compaction 03.svg>)

*图 3 — 窗口策略如何选择切割点（How the window strategy chooses the cut）*

1. 最新存储的系统消息被固定在视图最前，绝不参与摘要。更早的每条已存储系统消息都会被取代：只要有一次会切割的过程，无论它位于哪里，即使就在被保留的窗口内部，都会被移出视图。

2. 第一个轮次之前的事件（预先放入的前言）也会被固定。

3. 没有摘要器时，上一次过程留下的摘要会被固定并继续沿用；有摘要器时，它作为先前摘要交给摘要器，并被新的摘要覆盖。

4. 窗口在轮次之间给出初步的切割点。切割点会前移到下一个轮次起点，因此轮次绝不会被拆分；当窗口会覆盖全部内容时，切割点回退到最新的轮次，因此即使最新轮次单独就超出窗口，它仍会留下。

5. 切割点之前的轮次离开视图（被覆盖），其余留下（被保留）。

> [!quote]- 英文原文
> Whatever the window, a pass does the same thing:
>
> 1. The latest stored system message is pinned at the front of the view and never summarized. Every earlier stored system message is superseded and leaves the view with a pass that cuts, wherever it sits, even inside the kept window.
>
> 2. The events before the first turn, a pre-seeded preamble, are pinned too.
>
> 3. Without a summarizer, the summary a previous pass left is pinned and carried forward; with one, it is handed to the summarizer as the prior summary and covered by the new summary.
>
> 4. The window gives the raw cut among the turns. The cut moves forward to the next turn start, so a turn is never split, and back to the newest turn when it would cover everything, so the newest turn stays even when it alone exceeds the window.
>
> 5. The turns before the cut leave the view (covered), the rest stay (preserved).

固定的事件不占用事件窗口或轮次窗口的名额，并且在 token 预算中最先被扣除。设定 token 预算时，要让扣除固定事件之后仍给对话留出空间；或者干脆不要把系统提示词放进会话。

> [!quote]- 英文原文
> Pinned events use no slot of an event or turn window and come off a token budget first. Size a token budget so that the pinned events leave room for the conversation, or keep the system prompt out of the session.

无论采用哪种窗口，都有两条保证随之成立：

- **保留的窗口从某个轮次开始。** 工具结果或 assistant 回复绝不会在开启其轮次的用户消息缺席的情况下被保留。

- **最新轮次永远被保留。** 当它单独就超出窗口时（例如一段很长的工具调用循环），它依然留下，因此压缩绝不会覆盖正在进行中的轮次。当没有可切割的轮次时，什么都不会被覆盖，也不会调用摘要器。

> [!quote]- 英文原文
> Two guarantees follow, whatever the window:
>
> - **The kept window starts at a turn.** A tool result or an assistant reply is never kept without the user message that started its turn.
>
> - **The newest turn is always kept.** When it alone exceeds the window, a long tool-calling loop for example, it stays anyway, so a compaction never covers the turn in progress. When there is no turn to cut at, nothing is covered and no summarizer is called.

```text
Window of 3 events   [u1, a1, u2, a2a, | a2b, u3, a3]   the raw cut lands inside turn 2
Kept                 [u1, a1, u2, a2a, a2b, | u3, a3]   moved to the next turn start
```

### 棘手的情形（The tricky cases）

`S` 表示已存储的系统消息，`U` 与 `A` 分别表示用户消息和 assistant 消息，`Σ` 表示一个摘要轮次。

> [!quote]- 英文原文
> `S` is a stored system message, `U` and `A` are user and assistant messages, `Σ` a summary turn.

| 情形 | 压缩前的视图 | 窗口 | 压缩后的视图 | 被覆盖 |
| --- | --- | --- | --- | --- |
| 切割落在轮次中间 | `U1 A1 U2 A2a A2b U3 A3` | `lastEvents(3)` | `U3 A3` | `U1 A1 U2 A2a A2b` |
| 最新轮次本身就超出窗口 | `U1 A1 U2 A2 A3 A4` | `lastEvents(2)` | `U2 A2 A3 A4` | `U1 A1` |
| 整个历史就是一个超大的轮次 | `U1 A1 A2 A3` | `lastEvents(2)` | 不变 | 无 |
| 会话中途更新系统消息，无需切割 | `S:v1 U1 A1 S:v2 U2 A2` | `lastEvents(20)` | 不变 | 无 |
| 系统提示词存储在旧轮次中 | `U1 S A1 U2 A2 U3 A3` | `lastEvents(2)` | `S U3 A3` | `U1 A1 U2 A2` |
| 带系统提示词的 token 预算（系统提示词 11 tokens，每个轮次 21 tokens） | `S U A U A` | `tokenBudget(45)` | `S U A` | 更早的那个轮次 |
| 带先前摘要的摘要器 | `Σold U1 A1 U2 A2 U3 A3` | `lastEvents(2)` + 摘要器 | `Σnew U3 A3` | `Σold U1 A1 U2 A2` |

> [!quote]- 英文原文
> | Case | View before | Window | View after | Covered |
> | --- | --- | --- | --- | --- |
> | Cut lands mid-turn | `U1 A1 U2 A2a A2b U3 A3` | `lastEvents(3)` | `U3 A3` | `U1 A1 U2 A2a A2b` |
> | Newest turn alone is over the window | `U1 A1 U2 A2 A3 A4` | `lastEvents(2)` | `U2 A2 A3 A4` | `U1 A1` |
> | The whole history is one oversize turn | `U1 A1 A2 A3` | `lastEvents(2)` | unchanged | nothing |
> | System message updated mid-session, no cut needed | `S:v1 U1 A1 S:v2 U2 A2` | `lastEvents(20)` | unchanged | nothing |
> | System prompt stored in an old turn | `U1 S A1 U2 A2 U3 A3` | `lastEvents(2)` | `S U3 A3` | `U1 A1 U2 A2` |
> | Token budget with a system prompt (11 tokens, turns of 21) | `S U A U A` | `tokenBudget(45)` | `S U A` | the older turn |
> | A summarizer with a prior summary | `Σold U1 A1 U2 A2 U3 A3` | `lastEvents(2)` + summarizer | `Σnew U3 A3` | `Σold U1 A1 U2 A2` |

第四种情形中，`S:v1` 会一直留在视图里，直到某次切割把它覆盖；何况 advisor 只使用最新存储的系统消息。第六种情形中，系统提示词的 token 最先从预算中扣除，剩下 34，因此只有最新的轮次放得下；若没有系统提示词，两个轮次（42）都能放下。

> [!quote]- 英文原文
> In the fourth case `S:v1` stays in the view until a cut covers it; the advisor uses only the latest stored system message anyway. In the sixth, the system prompt’s tokens come off the budget first, leaving 34, so only the newest turn fits; without it both turns (42) would.

## 摘要离开视图的内容（Summarizing what leaves the view）

`CompactionSummarizer` 把被覆盖的轮次浓缩成一个摘要轮次来代表它们：一条用户的“影子提示词”（shadow prompt）加一条 assistant 摘要，因此模型看到的仍是 user/assistant 交替。它是一个函数式接口，接收 `SummaryRequest`（会话、可供接续的先前摘要、被覆盖的事件，以及为保持连贯而保留的事件），返回摘要轮次的各条消息。返回空消息的摘要器表示放弃：视图保持原样，什么都不会写，因此一次失败的模型调用永远不会丢失历史。

> [!quote]- 英文原文
> A `CompactionSummarizer` condenses the covered turns into a summary turn that stands in for them: a user "shadow prompt" and an assistant summary, so the model keeps seeing a user/assistant alternation. It is a functional interface that receives a `SummaryRequest`, the session, the prior summary to build on, the covered events and the preserved ones for continuity, and returns the messages of the summary turn. A summarizer that returns no messages declines: the view stays as it is and nothing is written, so a failed model call never loses history.

`ChatModelSummarizer` 借助 `ChatModel` 生成滚动摘要；若希望让更小的模型来做，它可以带自己的 `ChatOptions`。先前摘要会作为上下文回灌，因此每份摘要都建立在前几份之上；为保持连贯，保留事件中的前 `overlapSize` 条会被引用；已存储的系统消息永远不会被包含进来。

> [!quote]- 英文原文
> `ChatModelSummarizer` asks a `ChatModel` for a rolling summary, with `ChatOptions` of its own if a smaller model should do it. The prior summary is fed back as context, so each summary builds on its predecessors, and the first `overlapSize` preserved events are quoted for continuity; stored system messages are never included.

```java
CompactionStrategy strategy = WindowCompactionStrategy.builder()
    .lastTurns(10)
    .summarizer(ChatModelSummarizer.builder(chatModel)
        .chatOptions(ChatOptions.builder().model("small-model").build())  // optional: the summarizing call's options
        .overlapSize(2)                             // preserved events quoted for continuity; 2 by default
        .systemPrompt("...")                        // optional: the summarizing call's system prompt
        .shadowPrompt("Fasse unser Gespräch zusammen.")  // optional: the user message that opens the summary turn
        .eventFormatter(event -> ...)               // optional: how an event is rendered in the prompt
        .onSummarizationFailure(request -> ...)     // optional: called on a failed call or a blank reply
        .build())
    .build();
```

摘要调用直接发给 `ChatModel`：任何 advisor 都看不到它，它也绝不会作为对话被存储。

> [!quote]- 英文原文
> The summarizing call goes to the `ChatModel` directly: no advisor sees it, and it is never stored as conversation.

模型调用失败，或返回 null、空白回复时，会以 `WARN` 级别记录日志，调用失败回调，视图保持不变。模型调用抛出的异常会从 `SessionService.compact` 传播出去；`SessionTurnAdvisor` 会捕获并记录它，因此用户的调用仍然成功。

> [!quote]- 英文原文
> A failed model call or a null or blank reply is logged at `WARN`, the failure callback is called, and the view is unchanged. An exception from the model call propagates out of `SessionService.compact`; the `SessionTurnAdvisor` catches and logs it, so the user’s call still succeeds.

`EventText.of(event)` 是事件的一行式渲染，token 估算与默认提示词都使用它：`User: …`、`Assistant: …`、`Assistant [tool calls: name(args)]`、`Tool [responses: name → data]`。因此工具调用和工具结果按其完整渲染计数，而不是按它们的 `getText()` 计数，后者的值对两者都是 `null`。

> [!quote]- 英文原文
> `EventText.of(event)` is the one-line rendering of an event that the token estimates and the default prompt use: `User: …​`, `Assistant: …​`, `Assistant [tool calls: name(args)]`, `Tool [responses: name → data]`. Tool calls and tool results therefore count their full rendering, not their `getText()`, which is `null` for both.

## 一次过程如何被记录（How a pass is recorded）

策略只回答一个问题：视图现在应该是什么样子？存储库被问的是另一个问题：我该写什么？无论采用哪种策略，答案只有一种形状：一个 `COMPACTION` 事件，其 payload 是 `CompactionBoundary`；随后每条摘要消息对应一个合成的 `MESSAGE` 事件，一起通过 `appendEvents(sessionId, events, expectedVersion)` 追加。

> [!quote]- 英文原文
> A strategy answers one question: what should the view look like now? The store is asked another: what do I write? The answer has one shape, whatever the strategy: one `COMPACTION` event whose payload is a `CompactionBoundary`, followed by one synthetic `MESSAGE` event per summary message, appended with `appendEvents(sessionId, events, expectedVersion)`.

- **视图按 id 指名，而不是按位置。** 边界按视图顺序列出被固定、摘要和保留事件的 id；在边界之前存储的、被固定的系统消息，会被之后的每一个边界重新指名。

- **未被指名的即被覆盖。** 被覆盖的事件不会被列出；`coveredEventCount` 与 `tokensEstimatedSaved` 只用于报告。

- **每次读取都会投影出视图。** `CompactionBoundary.project(log)` 把最新边界的 id 解析到日志上，然后追加该边界之后的所有事件。边界本身以及更早的边界都不在视图中。

> [!quote]- 英文原文
> - **The view is named by id, not by position.** The boundary lists the ids of the pinned, summary and preserved events, in view order; a pinned system message stored before the first boundary is named again by every later one.
>
> - **What is not named is covered.** The covered events are not listed; `coveredEventCount` and `tokensEstimatedSaved` are kept for reporting.
>
> - **The view is projected on every read.** `CompactionBoundary.project(log)` resolves the ids of the newest boundary against the log, then appends every event after the boundary. Neither the boundary itself nor an older boundary is in the view.

```text
log before      U1 A1 ⊥1 Σold U2 A2 U3 A3
view before     Σold U2 A2 U3 A3                 (⊥1 names Σold; U2 A2 U3 A3 follow it)

a summarizing pass with lastEvents(2):
  covered   = [Σold U2 A2]      pinned = []      preserved = [U3 A3]      summary = [Σnew]

appended        ⊥2 {summary: [Σnew], preserved: [U3, A3]}   Σnew

log after       U1 A1 ⊥1 Σold U2 A2 U3 A3 ⊥2 Σnew
view after      Σnew U3 A3
```

每个已有事件都保持自己的位置与内容。`Σold` 仍留在日志中，因此它依然显示这一轮压缩之前模型被告知了什么。新摘要之所以出现在 `U3` 之前，是投影的结果，而不是写入的结果：写入只是一次普通追加，这既让它开销很小，也让日志保持为忠实的记录。

> [!quote]- 英文原文
> Every existing event keeps its position and its content. `Σold` stays in the log, so it still shows what the model was told before this pass. The new summary is placed in front of `U3` by the projection, not by the write: the write is a plain append, which keeps it cheap and keeps the log a faithful record.

---

**来源**：[Compaction](https://docs.spring.io/spring-ai/reference/api/session/compaction.html) · Spring AI 2.1.0 · 译于 2026-12-14
