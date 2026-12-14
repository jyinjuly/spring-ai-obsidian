---
title: 扩展点
source: https://docs.spring.io/spring-ai/reference/api/session/extending.html
source_title: Extension Points
project: Spring AI
version: 2.1.0
layout: zh-fold
link_mode: auto
translated_at: 2026-12-14
---

# 扩展点（Extension Points）

会话是一份日志，外加关于它的若干规则。本页列出在那些规则之上、无需改动 Spring AI 就能构建的东西：自定义的事件类型、从日志推导出的状态、包在会话 advisor 外面的 advisor、被装饰的服务，以及你自己的存储。

> [!quote]- 英文原文
> A session is a log and a few rules about it. This page lists what you can build on those rules without changing Spring AI: event types of your own, state that is derived from the log, advisors around the session advisors, a decorated service and a store of your own.

## 自定义事件类型（Your own event types）

事件类型就是一个名字。`EventType.of(name)` 给你一个，每个存储都会保留它。

> [!quote]- 英文原文
> An event type is a name. `EventType.of(name)` gives you one, and every store keeps it.

```java
static final EventType AUDIT = EventType.of("ACME.AUDIT");

sessionService.appendEvent(SessionEvent.builder()
    .sessionId(sessionId)
    .type(AUDIT)
    .payload("action", "exported")
    .build());

// Every event of the type, oldest first
List<SessionEvent> audits = sessionService.getEvents(sessionId,
    EventFilter.builder().eventTypes(Set.of(AUDIT)).build());
```

- 名字由大写字母、数字、`_` 和 `.` 组成，以字母开头，最长 64 个字符。

- 用自己的前缀开头，如上面的 `ACME.`。Spring AI 可能在后续版本中新增事件类型，前缀能让你的类型与之区分开。

- 数据放进 payload，它是一个以 JSON 存储的 map。

- 自定义类型的事件不属于对话。`EventFilter.active()`（会话 advisor 与压缩所用的读取）只选择消息事件，因此这类事件永远不会发送给模型，压缩也不会读取或覆盖它。

- 如上所示，从整个日志中读取你自己的事件。活动视图不是查找它们的地方：带 `activeView(true)` 的过滤器只返回最新一次压缩之后追加的事件。

- 与每个事件一样，只要会话还存在，它就永不被修改或删除。

> [!quote]- 英文原文
> - A name is made of upper-case letters, digits, `_` and `.`, starts with a letter and is at most 64 characters long.
>
> - Start it with a prefix of your own, as `ACME.` above. Spring AI may add event types in a later release, and a prefix keeps yours apart from them.
>
> - The data goes into the payload, a map that is stored as JSON.
>
> - An event of your own type is not part of the conversation. `EventFilter.active()`, the read of the session advisors and of compaction, selects message events only, so such an event is never sent to the model, and compaction neither reads nor covers it.
>
> - Read your events from the whole log, as above. The active view is not a place to look for them: a filter with `activeView(true)` returns only the ones appended after the newest compaction.
>
> - Like every event, it is never changed or removed while the session exists.

## 状态即最新事件（State as the newest event）

日志是只追加的，因此会变化的状态不是一个被更新的字段，而是某类事件中最新的一条：谁持有这个会话、它在等待什么、它已经用掉多少。读取它，就是一次按类型的读取：

> [!quote]- 英文原文
> The log is append-only, so state that changes is not a field that is updated. It is the newest event of a type: who holds the session, what it waits for, how much it has used. Reading it is one read by type:

```java
List<SessionEvent> newest = sessionService.getEvents(sessionId,
    EventFilter.builder().eventTypes(Set.of(CLAIM)).lastN(1).build());
```

写入它必须能安全应对第二个同时读取同一状态的写入方。带版本号的 `appendEvents` 正是为此：只有当日志自读取版本以来没有变化时它才会追加，正如[[Concepts#乐观并发（Optimistic concurrency）|乐观并发]]所述。

> [!quote]- 英文原文
> Writing it has to be safe against a second writer that reads the same state at the same time. `appendEvents` with a version does that: it appends only if the log has not changed since the version was read, as [[Concepts#乐观并发（Optimistic concurrency）|Optimistic concurrency]] describes.

```java
for (int attempt = 0; attempt < 3; attempt++) {
    long version = sessionService.getEventVersion(sessionId);       (1)
    Optional<SessionEvent> current = newestClaim(sessionId);        (2)
    if (current.isPresent() && !isFree(current.get())) {
        throw new IllegalStateException("The session is taken");
    }
    SessionEvent claim = SessionEvent.builder().sessionId(sessionId).type(CLAIM).payload("owner", me).build();
    if (sessionService.appendEvents(sessionId, List.of(claim), version)) {   (3)
        return;
    }
}
throw new IllegalStateException("The session kept changing");       (4)
```

|  |  |
| --- | --- |
| **1** | 先读取版本。 |
| **2** | 然后读取决定所依赖的内容。 |
| **3** | `false` 表示其间另一个写入方追加过：重新读取并重新决定。 |
| **4** | 限定尝试次数：不断变化的日志不能把调用方永远卡住。 |

> [!quote]- 英文原文
> |     |     |
> | --- | --- |
> | **1** | The version first. |
> | **2** | Then what the decision depends on. |
> | **3** | `false` means another writer appended in between: read again and decide again. |
> | **4** | Bound the attempts: a log that keeps moving must not hold the caller forever. |

有三条规则让这件事安全：

- **用带版本校验的 `appendEvents` 写入状态事件。** 多个写入方以同一版本追加时，只有一个会追加成功。每个存储都保证这一点，存储库的契约测试也会检查它。普通的 `appendEvent` 没有校验，总会写入，因此只要有一个写入方用它来写状态事件，所有写入方的这条规则就都被破坏了。

- **在周围事务之外执行它。** 自动配置的 `JdbcSessionRepository` 在应用的事务管理器中运行（当该管理器位于同一个 `DataSource` 上时），因此调用方的事务会包含在其中发起的会话调用。在隔离级别为可重复读或更高的事务中（MySQL 与 MariaDB 的默认值），读取版本看不到另一个写入方在此期间提交的内容。于是每次尝试读到的都是同一个旧版本并失败，而且在某些数据库上，失败的那次写入会抛出异常，而不是返回 `false`。

- **预期任何追加都会推进版本**，而不只是另一个状态事件：memory advisor 存储的一条消息、一次压缩，都会推进它。这就是循环要重新读取状态、并且不在第一次 `false` 时就放弃的原因。

> [!quote]- 英文原文
> Three rules make this safe:
>
> - **Write a state event only with the version-checked `appendEvents`.** Of several writers that append with the same version, exactly one is appended. Every store guarantees it, and the repository contract tests check it. A plain `appendEvent` has no check and always lands, so one writer that uses it for a state event breaks the rule for all of them.
>
> - **Run it outside a surrounding transaction.** The auto-configured `JdbcSessionRepository` runs in the application’s transaction manager when that manager is on the same `DataSource`, so a caller’s transaction includes the session calls made inside it. Inside a transaction with an isolation of repeatable read or higher, the default on MySQL and MariaDB, the version read does not see what another writer committed meanwhile. Every attempt then reads the same old version and fails, and on some databases the losing write throws an exception where it would return `false`.
>
> - **Expect any append to move the version**, not only another state event: a message the memory advisor stores, or a compaction. That is why the loop reads the state again and does not give up on the first `false`.

## 围绕会话 advisor 的 advisor（Advisors around the session advisors）

你自己的 advisor 的位置由其他 advisor 的顺序决定。顺序值越小，越靠外层。

> [!quote]- 英文原文
> An advisor of your own takes its place from the orders of the others. A lower order runs further out.

| advisor | 顺序 | 运行时机 |
| --- | --- | --- |
| `SessionTurnAdvisor.DEFAULT_ORDER` | `HIGHEST_PRECEDENCE + 200` | 每次 `ChatClient` 调用一次，位于工具调用循环之外。 |
| `ToolCallingAdvisor.DEFAULT_ORDER` | `HIGHEST_PRECEDENCE + 300` | 循环本身。 |
| `SessionMemoryAdvisor.DEFAULT_ORDER` | `HIGHEST_PRECEDENCE + 1000` | 循环的每一轮一次。 |

> [!quote]- 英文原文
> | Advisor | Order | Runs |
> | --- | --- | --- |
> | `SessionTurnAdvisor.DEFAULT_ORDER` | `HIGHEST_PRECEDENCE + 200` | Once per `ChatClient` call, around the tool-calling loop. |
> | `ToolCallingAdvisor.DEFAULT_ORDER` | `HIGHEST_PRECEDENCE + 300` | The loop itself. |
> | `SessionMemoryAdvisor.DEFAULT_ORDER` | `HIGHEST_PRECEDENCE + 1000` | Once per round of the loop. |

因此，顺序值低于 `SessionTurnAdvisor.DEFAULT_ORDER` 的 advisor 能看到整个轮次（包括会话 advisor），顺序值高于循环的那个 advisor 则在每一轮中运行。表中给出的是默认值。若你用另一个顺序注册工具调用循环，那条分界线会随之移动；没有工具调用循环的 `ChatClient` 也就没有轮次。

> [!quote]- 英文原文
> So an advisor with an order below `SessionTurnAdvisor.DEFAULT_ORDER` sees the whole turn, the session advisors included, and one with an order above the loop’s runs in every round. The table gives the defaults. A tool-calling loop that you register with another order moves that line with it, and a `ChatClient` without a loop has no rounds.

`SessionContexts` 从 advisor 上下文中读取的，正是会话 advisor 所读取的内容，因此你的 advisor 可以完全按它们的方式命名并创建会话：

> [!quote]- 英文原文
> `SessionContexts` reads from the advisor context what the session advisors read, so that your advisor names and creates the session exactly as they do:

```java
public ChatClientResponse adviseCall(ChatClientRequest request, CallAdvisorChain chain) {
    String sessionId = SessionContexts.sessionId(request.context());                          (1)
    sessionService.findOrCreate(SessionContexts.createRequest(sessionId, request.context())); (2)
    // ... before the turn
    ChatClientResponse response = chain.nextCall(request);
    // ... after the turn
    return response;
}
```

|  |  |
| --- | --- |
| **1** | 调用所属的会话 ID；若该调用没有会话 ID，则抛出 `IllegalStateException`。 |
| **2** | 在 `SessionTurnAdvisor` 之前运行的 advisor 会自行创建会话，并携带同样的元数据。 |

> [!quote]- 英文原文
> |     |     |
> | --- | --- |
> | **1** | The session id of the call; an `IllegalStateException` when the call has none. |
> | **2** | An advisor that runs before the `SessionTurnAdvisor` creates the session itself, with the same metadata. |

这是阻塞式路径。在 `adviseStream` 中，轮次结束之后的工作属于返回的 flux，例如放在 `doOnComplete` 里：写在 `chain.nextStream(request)` 之后的代码会在 flux 组装时执行，也就是在轮次开始之前。

> [!quote]- 英文原文
> This is the blocking path. In `adviseStream`, the work after the turn belongs in the returned flux, in `doOnComplete` for example: code placed after `chain.nextStream(request)` runs when the flux is assembled, before the turn.

这些上下文键是 `SessionMemoryAdvisor` 的常量：会话 ID、会话元数据，以及 memory advisor 为该请求和为回复所存储事件的 ID，[[ChatClient Integration#上下文键（Context keys）|上下文键]]一节将它们列出。

> [!quote]- 英文原文
> The context keys are constants of `SessionMemoryAdvisor`: the session id, the session metadata, and the ids of the events the memory advisor stored for the request and for the reply, as [[ChatClient Integration#上下文键（Context keys）|Context keys]] lists them.

## 装饰服务（Decorating the service）

`SessionService` 是一个接口，会话 advisor 接收一个这样的实例。装饰器可以为每次读和写加上横切关注点，例如授权。使用 Spring Boot 时，声明一个 `SessionServiceDecorator` bean：

> [!quote]- 英文原文
> `SessionService` is an interface, and the session advisors take one. A decorator adds a cross-cutting concern, authorization for example, to every read and write. With Spring Boot, declare a `SessionServiceDecorator` bean:

```java
@Bean
SessionServiceDecorator authorizingSessionService() {
    return sessionService -> new AuthorizingSessionService(sessionService);
}
```

- **装饰器只作用于自动配置的服务。** 当上下文中恰好有一个 `SessionRepository` bean（由 JDBC starter 提供）时，Spring AI 会创建该服务。你自己的 `SessionService` bean 会替换它；手工基于 `InMemorySessionRepository` 构建的服务同样如此：装饰器对这两者都不会应用，因此这类服务需要你自己包装。

- **最后一个装饰器在最外层。** 装饰器按 bean 顺序应用：第一个包装服务本身，之后每一个包装前一个的结果。因此一次调用最先经过最后一个装饰器。需要先于其他装饰器做检查的装饰器，应设为最低优先级。

> [!quote]- 英文原文
> - **The decorators apply to the auto-configured service only.** Spring AI creates it when the context holds exactly one `SessionRepository` bean, which the JDBC starter contributes. A `SessionService` bean of your own replaces it, and so does a service you build by hand on an `InMemorySessionRepository`: the decorators are not applied to either, so wrap such a service yourself.
>
> - **The last decorator is the outermost.** The decorators are applied in bean order: the first wraps the service itself, each next one wraps the result. A call therefore passes the last decorator first. Give a decorator that has to check before the others the lowest precedence.

## 自己的存储（A store of your own）

[[JDBC Repository#实现存储库（Implementing a repository）|实现存储库]]描述了 `SessionRepository` 的契约。`spring-ai-test` 中的 `AbstractSessionRepositoryContractTests` 会检查它：继承它并返回你的存储库即可。其中的测试包含本页要求存储必须遵守的规则：自定义类型的事件能通过存储往返（包括最长长度的名字）；按类型读取会返回该类型的事件；多个写入方以同一版本追加时，只有一个会成功。

> [!quote]- 英文原文
> [[JDBC Repository#实现存储库（Implementing a repository）|Implementing a repository]] describes the contract of a `SessionRepository`. `AbstractSessionRepositoryContractTests` in `spring-ai-test` checks it: subclass it and return your repository. Among its tests are the rules of this page that a store has to keep: an event type of your own goes through the store, with a name of the longest length too; a read by type returns the events of that type; and of several writers that append with the same version, exactly one is appended.

---

**来源**：[Extension Points](https://docs.spring.io/spring-ai/reference/api/session/extending.html) · Spring AI 2.1.0 · 译于 2026-12-14
