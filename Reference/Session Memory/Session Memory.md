---
title: 会话记忆
source: https://docs.spring.io/spring-ai/reference/api/session.html
source_title: Session Memory
project: Spring AI
version: 2.1.0
layout: zh-fold
link_mode: auto
translated_at: 2026-12-14
---

# 会话记忆（Session Memory）

会话记忆把一段对话保存为只追加的事件日志，并从这份日志的一个视图构建模型所看到的提示词。[Chat Memory](https://docs.spring.io/spring-ai/reference/api/chat-memory.html) 按 conversation id 存储一份扁平的消息列表；相比之下，会话为长时间对话中的 agent 补充了它需要的东西：

> [!quote]- 英文原文
> Session memory keeps a conversation as an append-only log of events, and builds the prompt the model sees from a view of that log. Where [Chat Memory](https://docs.spring.io/spring-ai/reference/api/chat-memory.html) stores a flat list of messages per conversation id, a session adds what an agent needs over a long conversation:

- **结构化事件。** 每条消息都是一个 `SessionEvent`，带有 id、时间戳、所属会话与元数据；其他事件类型把发生的事记录在同一份日志里。

- **感知轮次的压缩。** 触发器决定历史何时长得过大，策略决定什么内容离开视图，且总是在轮次边界上，因此模型绝不会看到缺少结果的工具调用，也不会看到缺少问题的回答。压缩绝不改动日志：它追加一个边界，由此定义视图。

- **一个存储库 SPI。** `SessionRepository` 有针对测试的内存实现，也有面向生产的 JDBC 实现；你自己的存储要能通过同一套契约测试。

> [!quote]- 英文原文
> - **Structured events.** Every message is a `SessionEvent` with an id, a timestamp, its session and metadata; other event types record what happened in the same log.
>
> - **Turn-aware compaction.** Triggers decide when the history grew too large, and a strategy decides what leaves the view, always on a turn boundary, so the model never sees a tool call without its result or an answer without its question. A compaction never changes the log: it appends a boundary that defines the view from then on.
>
> - **A repository SPI.** `SessionRepository` has an in-memory implementation for tests and a JDBC one for production; a store of your own passes the same contract tests.

会话是状态，运行在它之上的东西则不是。带会话 advisor 的 `ChatClient` 就是这样一个运行时、一个编排框架：它读取视图、调用模型、追加发生的一切，自身不保留任何东西，因此一轮可以由任意实例执行，下一轮再由另一个实例执行。另一个编排框架（例如你自己的循环）通过同一个 `SessionService` 运行在同一个会话上。后续内容都建立在这一分工之上：会话将携带自己的状态、正在运行的轮次、等待决定的那个轮次，而每个编排框架都会以同样的方式读取并设置它。

> [!quote]- 英文原文
> The session is the state; what runs on it is not. A `ChatClient` with the session advisors is one such runtime, a harness: it reads the view, calls the model, appends what happened, and keeps nothing of its own, so a turn can be run by any instance, and the next turn by another one. Another harness, a loop of your own for example, runs on the same session through the same `SessionService`. The follow-ups build on this split: the session will carry its status, the turn that runs, the one that waits for a decision, and every harness will read and set it the same way.

## 模块（Modules）

| 模块 | 构件 | 内容 |
| --- | --- | --- |
| Session | `spring-ai-session` | 核心：`Session`、`SessionEvent`、`SessionService`、`SessionRepository`（含 `InMemorySessionRepository`）、`EventFilter` 与压缩，`ChatModelSummarizer` 也在其中。不依赖 `ChatClient`。 |
| Session Advisor | `spring-ai-session-advisor` | `ChatClient` 集成：`SessionMemoryAdvisor`、`SessionTurnAdvisor` 与 `SessionAdvisors`。 |
| JDBC Session | `spring-ai-session-jdbc` | 面向 PostgreSQL、MySQL、MariaDB、Microsoft SQL Server 与 H2 的 `JdbcSessionRepository`，随附 schema 脚本。 |
| Auto-configuration | `spring-ai-autoconfigure-model-session`、`spring-ai-autoconfigure-model-session-jdbc` | `SessionService` 与 `JdbcSessionRepository` bean 及其属性。 |
| Starter | `spring-ai-starter-model-session-jdbc` | 以上全部，外加 Spring Boot 的 JDBC starter。 |

> [!quote]- 英文原文
> | Module | Artifact | Contents |
> | --- | --- | --- |
> | Session | `spring-ai-session` | The core: `Session`, `SessionEvent`, `SessionService`, `SessionRepository` with `InMemorySessionRepository`, `EventFilter` and compaction, the `ChatModelSummarizer` included. No dependency on `ChatClient`. |
> | Session Advisor | `spring-ai-session-advisor` | The `ChatClient` integration: `SessionMemoryAdvisor`, `SessionTurnAdvisor` and `SessionAdvisors`. |
> | JDBC Session | `spring-ai-session-jdbc` | `JdbcSessionRepository` for PostgreSQL, MySQL, MariaDB, Microsoft SQL Server and H2, with the schema scripts. |
> | Auto-configuration | `spring-ai-autoconfigure-model-session`, `spring-ai-autoconfigure-model-session-jdbc` | The `SessionService` and `JdbcSessionRepository` beans and their properties. |
> | Starter | `spring-ai-starter-model-session-jdbc` | All of the above with Spring Boot’s JDBC starter. |

## 快速开始（Quick Start）

先加入 starter：

> [!quote]- 英文原文
> Add the starter:

```xml
<dependency>
    <groupId>org.springframework.ai</groupId>
    <artifactId>spring-ai-starter-model-session-jdbc</artifactId>
</dependency>
```

classpath 上有 `DataSource` 时，Spring Boot 会创建 `JdbcSessionRepository` 与 `SessionService` bean，从数据库元数据中识别 SQL 方言，并为嵌入式数据库初始化 schema。开发阶段使用 PostgreSQL 或 MySQL 时，用 `spring.ai.session.repository.jdbc.initialize-schema=always` 初始化 schema。

> [!quote]- 英文原文
> With a `DataSource` on the classpath, Spring Boot creates a `JdbcSessionRepository` and a `SessionService` bean, detects the SQL dialect from the database metadata, and initializes the schema of an embedded database. For PostgreSQL or MySQL in development, initialize the schema with `spring.ai.session.repository.jdbc.initialize-schema=always`.

把 advisor 接入 `ChatClient`，并在每次调用时传入会话 ID：

> [!quote]- 英文原文
> Wire the advisors into a `ChatClient` and pass a session id with every call:

```java
@Bean
ChatClient chatClient(ChatModel chatModel, SessionService sessionService) {
    return ChatClient.builder(chatModel)
        .defaultAdvisors(SessionAdvisors.builder(sessionService)
            .compaction(new TurnCountTrigger(20), WindowCompactionStrategy.builder().lastTurns(10).build())
            .build())
        .build();
}

String answer = chatClient.prompt()
    .user("Hello!")
    .advisors(SessionAdvisors.session("session-abc"))
    .call()
    .content();
```

尚不存在的会话会在首次使用时创建。每次调用都必须提供会话 ID：没有回退方案，因为共享的默认会话会悄悄合并不同用户的历史。

> [!quote]- 英文原文
> A session that does not exist yet is created on first use. The session id is required on every call: there is no fallback, because a shared default session would silently merge the history of different users.

不使用 Spring Boot，或在测试中，可以基于内存存储库构建服务：

> [!quote]- 英文原文
> Without Spring Boot, or in a test, build the service on the in-memory repository:

```java
SessionService sessionService = DefaultSessionService.builder()
    .sessionRepository(InMemorySessionRepository.builder().build())
    .build();
```

> [!note] 说明
> `InMemorySessionRepository` 只用于测试与演示：重启后会话即丢失，也不会跨实例共享。

> [!quote]- 英文原文
> `InMemorySessionRepository` is for tests and demos: sessions are lost on restart and not shared across instances.

## 接下来读什么（Where to go next）

- [[Concepts|会话概念]]：会话、事件、轮次、活动视图，以及 `SessionService` API。

- [[Event Filtering|事件过滤]]：一次读取会返回什么，以及窗口为何要保持轮次完整。

- [[Compaction|压缩]]：触发器、窗口策略、摘要，以及一次过程是如何被记录的。

- [[Recall|召回]]：对日志做关键字搜索，以及把这项能力交给模型的 `conversation_search` 工具。

- [[System Messages|系统消息]]：系统提示词为何属于配置，以及选择存储它的开关。

- [[ChatClient Integration|ChatClient 集成]]：两个 advisor、它们的上下文键，以及它们存储了什么。

- [[JDBC Repository|JDBC 存储库]]：表结构、各数据库方言、自动配置属性，以及如何编写你自己的存储库。

- [[Extension Points|扩展点]]：自定义事件类型、从日志推导的状态、包在会话 advisor 外面的 advisor，以及被装饰的服务。

> [!quote]- 英文原文
> - [[Concepts]]: sessions, events, turns, the active view and the `SessionService` API.
>
> - [[Event Filtering]]: what a read returns, and why a window keeps turns whole.
>
> - [[Compaction]]: triggers, the window strategy, summarization and how a pass is recorded.
>
> - [[Recall]]: a keyword search over the log, and the `conversation_search` tool that gives it to the model.
>
> - [[System Messages]]: why the system prompt is configuration, and the opt-in to store it.
>
> - [[ChatClient Integration]]: the advisors, their context keys and what they store.
>
> - [[JDBC Repository]]: the tables, the dialects, the auto-configuration properties, and how to write a repository of your own.
>
> - [[Extension Points]]: event types of your own, state derived from the log, advisors around the session advisors, and a decorated service.

---

**来源**：[Session Memory](https://docs.spring.io/spring-ai/reference/api/session.html) · Spring AI 2.1.0 · 译于 2026-12-14
