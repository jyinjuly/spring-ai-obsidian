---
title: 聊天记忆
source: https://docs.spring.io/spring-ai/reference/api/chat-memory.html
source_title: Chat Memory
project: Spring AI
version: 2.1.0
layout: zh-fold
link_mode: auto
translated_at: 2026-12-17
---

# 聊天记忆（Chat Memory）

> 阅读约定：正文以中文为主；每段之后的折叠块「英文原文」为对应英文原文，点击展开即可核对；表格、列表按整块折叠；代码保持原样。跨文档链接在目标笔记尚未翻译时指向原站对应小节；目标笔记翻译完成时，链接维护会自动把它回填成 vault 内深链。

> [!note] 说明
> `ChatMemory` API、它的各个存储库、`MessageChatMemoryAdvisor` 及其自动配置自 2.1.0 起已废弃，并将在 3.0.0 移除。请改用[[Session Memory|会话记忆]]；[[#迁移到会话记忆（Migrating to Session Memory）|迁移到会话记忆]]一节给出了两者的对应关系。Cassandra、Neo4j、MongoDB 与 Redis 的会话存储，以及 HSQLDB、Oracle 与 SQLite 的会话方言，计划在 3.0.0（这些已废弃模块被移除之时）之前提供。`VectorStoreChatMemoryAdvisor` 未废弃。

> [!quote]- 英文原文
> The `ChatMemory` API, its repositories, the `MessageChatMemoryAdvisor` and their auto-configurations are deprecated since 2.1.0 and will be removed in 3.0.0. Use [[Session Memory]] instead; [[#迁移到会话记忆（Migrating to Session Memory）|Migrating to Session Memory]] maps one onto the other. Session stores for Cassandra, Neo4j, MongoDB and Redis, and session dialects for HSQLDB, Oracle and SQLite, are planned before 3.0.0, when the deprecated modules are removed. The `VectorStoreChatMemoryAdvisor` is not deprecated.

大语言模型（LLM）是无状态的，也就是说它们不会保留之前交互的信息。当你希望在多次交互之间维持上下文或状态时，这会成为一个限制。为了解决这个问题，Spring AI 提供了聊天记忆功能，让你能够在与 LLM 的多次交互之间存储和检索信息。

> [!quote]- 英文原文
> Large language models (LLMs) are stateless, meaning they do not retain information about previous interactions. This can be a limitation when you want to maintain context or state across multiple interactions. To address this, Spring AI provides chat memory features that allow you to store and retrieve information across multiple interactions with the LLM.

`ChatMemory` 抽象允许你实现多种类型的记忆，以支持不同的用例。消息的底层存储由 `ChatMemoryRepository` 负责，它唯一的职责就是存储和检索消息。至于保留哪些消息、何时移除它们，由 `ChatMemory` 的实现自行决定。策略的例子包括：保留最后 N 条消息、保留某段时间内的消息，或保留到某个 token 上限为止的消息。

> [!quote]- 英文原文
> The `ChatMemory` abstraction allows you to implement various types of memory to support different use cases. The underlying storage of the messages is handled by the `ChatMemoryRepository`, whose sole responsibility is to store and retrieve messages. It’s up to the `ChatMemory` implementation to decide which messages to keep and when to remove them. Examples of strategies could include keeping the last N messages, keeping messages for a certain time period, or keeping messages up to a certain token limit.

在选择记忆类型之前，有必要理解聊天记忆（chat memory）与聊天历史（chat history）的区别。

> [!quote]- 英文原文
> Before choosing a memory type, it’s essential to understand the difference between chat memory and chat history.

- **聊天记忆**：大语言模型在一次对话中为维持上下文感知而保留并使用的信息。

- **聊天历史**：完整的对话历史，包括用户与模型之间交换的所有消息。

> [!quote]- 英文原文
> - **Chat Memory**. The information that a large-language model retains and uses to maintain contextual awareness throughout a conversation.
>
> - **Chat History**. The entire conversation history, including all messages exchanged between the user and the model.

`ChatMemory` 抽象是为管理*聊天记忆*而设计的。它让你存储和检索与当前对话上下文相关的消息。不过，它并不是存储*聊天历史*的最佳选择。如果你需要保留所有交换过的消息的完整记录，可以考虑其他方式，例如依靠 Spring Data 来高效地存储和检索完整的聊天历史。

> [!quote]- 英文原文
> The `ChatMemory` abstraction is designed to manage the _chat memory_. It allows you to store and retrieve messages that are relevant to the current conversation context. However, it is not the best fit for storing the _chat history_. If you need to maintain a complete record of all the messages exchanged, you should consider using a different approach, such as relying on Spring Data for efficient storage and retrieval of the complete chat history.

## 快速开始（Quick Start）

Spring AI 会自动配置一个 `ChatMemory` bean，你可以直接在应用中使用。默认情况下，它使用内存存储库存储消息（`InMemoryChatMemoryRepository`），并使用 `MessageWindowChatMemory` 实现来管理对话历史。如果已经配置了别的存储库（例如 Cassandra、JDBC 或 Neo4j），Spring AI 会改用那个。

> [!quote]- 英文原文
> Spring AI auto-configures a `ChatMemory` bean that you can use directly in your application. By default, it uses an in-memory repository to store messages (`InMemoryChatMemoryRepository`) and a `MessageWindowChatMemory` implementation to manage the conversation history. If a different repository is already configured (e.g., Cassandra, JDBC, or Neo4j), Spring AI will use that instead.

```java
@Autowired
ChatMemory chatMemory;
```

以下各节将更详细地介绍 Spring AI 中可用的各种记忆类型与存储库。

> [!quote]- 英文原文
> The following sections will describe further the different memory types and repositories available in Spring AI.

## 处理对话 ID（Working with Conversation IDs）

每个聊天记忆操作都以对话 ID（conversation ID）为键。`ChatMemory` 与 `ChatMemoryRepository` 抽象使用这个标识符来决定读取、追加或删除哪一段对话，并且它必须始终显式提供。

> [!quote]- 英文原文
> Every chat memory operation is keyed on a conversation ID. The `ChatMemory` and `ChatMemoryRepository` abstractions use this identifier to decide which conversation to read, append to, or delete, and it must always be provided explicitly.

对话 ID 是划定对话范围唯一的依据。消息的存储与检索都严格针对所提供的那个对话 ID，因此，如何分配这些 ID 决定了交互是被归在一起还是彼此隔离。

> [!quote]- 英文原文
> The conversation ID is the only thing that scopes a conversation. Messages are stored and retrieved for exactly the conversation ID that is supplied, so choosing how those IDs are assigned is what determines whether interactions are grouped together or kept apart.

在多用户应用中，要让对话 ID 对每个用户（以及每段对话，如果用户可以有多个对话）唯一，这样每个用户的消息都留在自己的对话里。常见做法是在服务端根据当前用户或会话推导出 ID，而不是使用固定或共享的值：

> [!quote]- 英文原文
> In a multi-user application, make the conversation ID unique per user (and per conversation, if a user can have more than one) so that each user’s messages stay in their own conversation. A common approach is to derive the ID on the server from the current user or session rather than using a fixed or shared value:

```java
// Build the conversation ID from the current user/session so each
// user's messages are kept in their own conversation.
String conversationId = currentUser.getId() + ":" + httpSession.getId();

chatClient.prompt()
    .user(userInput)
    .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, conversationId))
    .call()
    .content();
```

随着应用增长，以下做法有助于让对话保持有序：

> [!quote]- 英文原文
> A few practices help keep conversations organized as an application grows:

- 为每个用户分配不同的对话 ID；当单个用户可以有多个对话时，每段对话也要不同。

- 在服务端根据用户或会话推导对话 ID，而不是在多个用户之间复用同一个固定值。

- 列出或删除对话时，只操作属于当前用户的对话 ID，而不是跨所有对话 ID 操作。

> [!quote]- 英文原文
> - Assign a distinct conversation ID per user, and per conversation when a single user can hold several.
>
> - Derive the conversation ID on the server from the user or session rather than reusing a fixed value across users.
>
> - When listing or deleting conversations, operate on the conversation IDs that belong to the current user rather than across all conversation IDs.

## 记忆类型（Memory Types）

`ChatMemory` 抽象允许你实现各种类型的记忆，以适应不同的用例。记忆类型的选择会显著影响应用的性能与行为。本节介绍 Spring AI 提供的内置记忆类型及其特点。

> [!quote]- 英文原文
> The `ChatMemory` abstraction allows you to implement various types of memory to suit different use cases. The choice of memory type can significantly impact the performance and behavior of your application. This section describes the built-in memory types provided by Spring AI and their characteristics.

### 消息窗口聊天记忆（Message Window Chat Memory）

`MessageWindowChatMemory` 维护一个大小有上限的滑动消息窗口。当消息数量超过上限时，较旧的消息会被淘汰，但 `SystemMessage` 实例始终保留。默认窗口大小为 20 条消息。

> [!quote]- 英文原文
> `MessageWindowChatMemory` maintains a sliding window of messages up to a specified maximum size. When the number of messages exceeds the maximum, older messages are evicted while always preserving `SystemMessage` instances. The default window size is 20 messages.

```java
MessageWindowChatMemory memory = MessageWindowChatMemory.builder()
    .maxMessages(10)
    .build();
```

这是 Spring AI 用来自动配置 `ChatMemory` bean 的默认消息类型。

> [!quote]- 英文原文
> This is the default message type used by Spring AI to auto-configure a `ChatMemory` bean.

#### 轮次边界淘汰（Turn-boundary eviction）

需要淘汰时，`MessageWindowChatMemory` 总是移除完整的轮次，而不是从轮次中间截断。一个*轮次*（turn）从一条 `UserMessage` 开始，包含其后所有 assistant 回复、工具调用与工具响应，直到下一条 `UserMessage` 为止。如果原始的淘汰位置落在非用户消息上（例如工具调用交换中途的一条 assistant 回复），切割点会向后推进到下一条 `UserMessage`，这样保留的窗口总是从一个完整的轮次开始。

> [!quote]- 英文原文
> When eviction is needed, `MessageWindowChatMemory` always removes whole turns rather than cutting mid-turn. A _turn_ starts at a `UserMessage` and includes all subsequent assistant replies, tool calls, and tool responses up to the next `UserMessage`. If the raw eviction point lands on a non-user message (for example, an assistant reply in the middle of a tool-calling exchange), the cut is advanced forward to the next `UserMessage` so that the kept window always begins at a complete turn.

这意味着 `maxMessages` 是所存消息条数的*上限*——当需要对齐到下一个轮次边界时，实际条数可能会略少一些。

> [!quote]- 英文原文
> This means `maxMessages` is an _upper bound_ on the number of messages stored — the actual count may be somewhat lower when snapping is needed to find the next turn boundary.

> [!note] 说明
> 如果 `maxMessages` 小于一个完整的轮次（例如一次多步工具调用交换本身就超出窗口大小），那么所有非系统消息都可能被淘汰，直到加入新的 `UserMessage`。请把 `maxMessages` 设得足够大，至少能容纳你用例中一个代表性的轮次。

> [!quote]- 英文原文
> If `maxMessages` is smaller than a single complete turn (for example, a multi-step tool-calling exchange that exceeds the window size), all non-system messages may be evicted until a new `UserMessage` is added. Size `maxMessages` generously enough to hold at least one representative turn for your use case.

## 记忆存储（Memory Storage）

Spring AI 提供 `ChatMemoryRepository` 抽象来存储聊天记忆。本节介绍 Spring AI 内置的存储库以及如何使用它们；如有需要，你也可以实现自己的存储库。

> [!quote]- 英文原文
> Spring AI offers the `ChatMemoryRepository` abstraction for storing chat memory. This section describes the built-in repositories provided by Spring AI and how to use them, but you can also implement your own repository if needed.

### 内存存储库（In-Memory Repository）

`InMemoryChatMemoryRepository` 使用 `ConcurrentHashMap` 在内存中存储消息。

> [!quote]- 英文原文
> `InMemoryChatMemoryRepository` stores messages in memory using a `ConcurrentHashMap`.

默认情况下，如果尚未配置其他存储库，Spring AI 会自动配置一个类型为 `InMemoryChatMemoryRepository` 的 `ChatMemoryRepository` bean，你可以直接在应用中使用。

> [!quote]- 英文原文
> By default, if no other repository is already configured, Spring AI auto-configures a `ChatMemoryRepository` bean of type `InMemoryChatMemoryRepository` that you can use directly in your application.

```java
@Autowired
ChatMemoryRepository chatMemoryRepository;
```

如果你更愿意手动创建 `InMemoryChatMemoryRepository`，可以这样做：

> [!quote]- 英文原文
> If you’d rather create the `InMemoryChatMemoryRepository` manually, you can do so as follows:

```java
ChatMemoryRepository repository = new InMemoryChatMemoryRepository();
```

### JdbcChatMemoryRepository（JdbcChatMemoryRepository）

`JdbcChatMemoryRepository` 是一个内置实现，使用 JDBC 把消息存入关系型数据库。它开箱即支持多种数据库，适合需要对聊天记忆做持久化存储的应用。

> [!quote]- 英文原文
> `JdbcChatMemoryRepository` is a built-in implementation that uses JDBC to store messages in a relational database. It supports multiple databases out-of-the-box and is suitable for applications that require persistent storage of chat memory.

消息按升序检索（从最旧到最新），这符合 LLM 对话历史所期望的格式。顺序由 `sequence_id` 列维护，它记录每条消息在所属对话中的位置。每条消息还存储一个创建 `timestamp`，通过消息元数据在 `JdbcChatMemoryRepository.CONVERSATION_TS` 键下以 `java.time.Instant` 暴露出来，因此应用可以显示消息的创建时间。

> [!quote]- 英文原文
> Messages are retrieved in ascending order (oldest-to-newest), which is the expected format for LLM conversation history. Ordering is maintained by a `sequence_id` column that records each message’s position within its conversation. Each message also stores a creation `timestamp`, exposed in the message metadata under the `JdbcChatMemoryRepository.CONVERSATION_TS` key as a `java.time.Instant`, so applications can display when a message was created.

> [!warning] 注意
> **`JdbcChatMemoryRepository` 不支持工具调用消息。** 包含工具调用的 `AssistantMessage` 实例与 `ToolResponseMessage` 实例在保存时会被静默过滤掉，不会出现在检索到的对话历史中。若你的应用使用了工具调用，请改用[[Session Memory|会话记忆]]及其 [[JDBC Repository|JDBC 存储库]]，它能持久化所有消息类型。

> [!quote]- 英文原文
> **`JdbcChatMemoryRepository` does not support tool call messages.** `AssistantMessage` instances containing tool calls and `ToolResponseMessage` instances are silently filtered out on save and will not appear in the retrieved conversation history. If your application uses tool calling, use [[Session Memory]] with the [[JDBC Repository|JDBC session repository]], which persists all message types.

首先，把以下依赖加到项目中：

> [!quote]- 英文原文
> First, add the following dependency to your project:

```xml
<dependency>
    <groupId>org.springframework.ai</groupId>
    <artifactId>spring-ai-starter-model-chat-memory-repository-jdbc</artifactId>
</dependency>
```

```groovy
dependencies {
    implementation 'org.springframework.ai:spring-ai-starter-model-chat-memory-repository-jdbc'
}
```

Spring AI 为 `JdbcChatMemoryRepository` 提供自动配置，你可以直接在应用中使用。

> [!quote]- 英文原文
> Spring AI provides auto-configuration for the `JdbcChatMemoryRepository`, that you can use directly in your application.

```java
@Autowired
JdbcChatMemoryRepository chatMemoryRepository;

ChatMemory chatMemory = MessageWindowChatMemory.builder()
    .chatMemoryRepository(chatMemoryRepository)
    .maxMessages(10)
    .build();
```

如果你更愿意手动创建 `JdbcChatMemoryRepository`，提供一个 `JdbcTemplate` 实例与一个 `JdbcChatMemoryRepositoryDialect` 即可：

> [!quote]- 英文原文
> If you’d rather create the `JdbcChatMemoryRepository` manually, you can do so by providing a `JdbcTemplate` instance and a `JdbcChatMemoryRepositoryDialect`:

```java
ChatMemoryRepository chatMemoryRepository = JdbcChatMemoryRepository.builder()
    .jdbcTemplate(jdbcTemplate)
    .dialect(new PostgresChatMemoryRepositoryDialect())
    .build();

ChatMemory chatMemory = MessageWindowChatMemory.builder()
    .chatMemoryRepository(chatMemoryRepository)
    .maxMessages(10)
    .build();
```

#### 读取消息时间戳（Reading Message Timestamps）

每条已存储的消息都会记录创建时间。该时间戳可通过消息元数据在 `JdbcChatMemoryRepository.CONVERSATION_TS` 键下以 `java.time.Instant` 获取，适合在 UI 中显示消息时间：

> [!quote]- 英文原文
> Each stored message records when it was created. The timestamp is available in the message metadata under the `JdbcChatMemoryRepository.CONVERSATION_TS` key as a `java.time.Instant`, which is useful for displaying message times in a UI:

```java
List<Message> messages = chatMemory.get(conversationId);
for (Message message : messages) {
    Instant createdAt = (Instant) message.getMetadata().get(JdbcChatMemoryRepository.CONVERSATION_TS);
}
```

对话再次保存时，该时间戳会被保留，因此消息在其对话的整个生命周期内都保持原始的创建时间。

> [!quote]- 英文原文
> The timestamp is preserved when a conversation is saved again, so a message keeps its original creation time for the lifetime of the conversation.

#### 支持的数据库与方言抽象（Supported Databases and Dialect Abstraction）

Spring AI 通过一个方言抽象支持多种关系型数据库。开箱即支持以下数据库：

> [!quote]- 英文原文
> Spring AI supports multiple relational databases via a dialect abstraction. The following databases are supported out-of-the-box:

- PostgreSQL

- MySQL / MariaDB

- SQL Server

- HSQLDB

- Oracle Database

> [!quote]- 英文原文
> - PostgreSQL
>
> - MySQL / MariaDB
>
> - SQL Server
>
> - HSQLDB
>
> - Oracle Database

使用 `JdbcChatMemoryRepositoryDialect.from(DataSource)` 时，可以从 JDBC URL 自动检测出正确的方言。你可以通过实现 `JdbcChatMemoryRepositoryDialect` 接口来扩展对其他数据库的支持。

> [!quote]- 英文原文
> The correct dialect can be auto-detected from the JDBC URL when using `JdbcChatMemoryRepositoryDialect.from(DataSource)`. You can extend support for other databases by implementing the `JdbcChatMemoryRepositoryDialect` interface.

#### JDBC 配置属性（Configuration Properties）

| 属性 | 说明 | 默认值 |
| --- | --- | --- |
| `spring.ai.chat.memory.repository.jdbc.initialize-schema` | 控制何时初始化 schema。可选值：`embedded`（默认）、`always`、`never`。 | `embedded` |
| `spring.ai.chat.memory.repository.jdbc.schema` | 用于初始化的 schema 脚本位置。支持 `classpath:` URL 与平台占位符。 | `classpath:org/springframework/ai/chat/memory/repository/jdbc/schema-@@platform@@.sql` |
| `spring.ai.chat.memory.repository.jdbc.platform` | 使用 @@platform@@ 占位符时，初始化脚本所使用的平台。 | *自动检测* |

> [!quote]- 英文原文
> | Property | Description | Default Value |
> | --- | --- | --- |
> | `spring.ai.chat.memory.repository.jdbc.initialize-schema` | Controls when to initialize the schema. Values: `embedded` (default), `always`, `never`. | `embedded` |
> | `spring.ai.chat.memory.repository.jdbc.schema` | Location of the schema script to use for initialization. Supports `classpath:` URLs and platform placeholders. | `classpath:org/springframework/ai/chat/memory/repository/jdbc/schema-@@platform@@.sql` |
> | `spring.ai.chat.memory.repository.jdbc.platform` | Platform to use in initialization scripts if the @@platform@@ placeholder is used. | _auto-detected_ |

#### JDBC 模式初始化（Schema Initialization）

自动配置会在启动时使用针对你的数据库的厂商专用 SQL 脚本，自动创建 `SPRING_AI_CHAT_MEMORY` 表。默认情况下，schema 初始化只对嵌入式数据库（H2、HSQL、Derby 等）执行。

> [!quote]- 英文原文
> The auto-configuration will automatically create the `SPRING_AI_CHAT_MEMORY` table on startup, using a vendor-specific SQL script for your database. By default, schema initialization runs only for embedded databases (H2, HSQL, Derby, etc.).

> [!note] 说明
> 自 2.0.0 起，schema 新增了 `sequence_id` 列来决定消息顺序，并与原有的 `timestamp` 列（现在通过消息元数据暴露）并存。升级已有应用需要添加这一新列；迁移步骤见 [Upgrade Notes](https://docs.spring.io/spring-ai/reference/upgrade-notes.html)。

> [!quote]- 英文原文
> As of 2.0.0, the schema adds a `sequence_id` column that determines message ordering, alongside the existing `timestamp` column (now exposed via message metadata). Upgrading an existing application requires adding the new column; see [Upgrade Notes](https://docs.spring.io/spring-ai/reference/upgrade-notes.html) for the migration steps.

你可以用 `spring.ai.chat.memory.repository.jdbc.initialize-schema` 属性控制 schema 初始化：

> [!quote]- 英文原文
> You can control schema initialization using the `spring.ai.chat.memory.repository.jdbc.initialize-schema` property:

```properties
spring.ai.chat.memory.repository.jdbc.initialize-schema=embedded # Only for embedded DBs (default)
spring.ai.chat.memory.repository.jdbc.initialize-schema=always   # Always initialize
spring.ai.chat.memory.repository.jdbc.initialize-schema=never    # Never initialize (useful with Flyway/Liquibase)
```

要覆盖 schema 脚本的位置，请使用：

> [!quote]- 英文原文
> To override the schema script location, use:

```properties
spring.ai.chat.memory.repository.jdbc.schema=classpath:/custom/path/schema-mysql.sql
```

#### 扩展方言（Extending Dialects）

若要添加对新数据库的支持，请实现 `JdbcChatMemoryRepositoryDialect` 接口，并提供用于查询、插入和删除消息的 SQL。然后就可以把自定义方言传给存储库的 builder。

> [!quote]- 英文原文
> To add support for a new database, implement the `JdbcChatMemoryRepositoryDialect` interface and provide SQL for selecting, inserting, and deleting messages. You can then pass your custom dialect to the repository builder.

```java
ChatMemoryRepository chatMemoryRepository = JdbcChatMemoryRepository.builder()
    .jdbcTemplate(jdbcTemplate)
    .dialect(new MyCustomDbDialect())
    .build();
```

### CassandraChatMemoryRepository（CassandraChatMemoryRepository）

`CassandraChatMemoryRepository` 使用 Apache Cassandra 存储消息。它适合需要对聊天记忆做持久化存储的应用，尤其是在可用性、持久性、扩展性以及利用生存时间（TTL）特性方面有要求的场景。

> [!quote]- 英文原文
> `CassandraChatMemoryRepository` uses Apache Cassandra to store messages. It is suitable for applications that require persistent storage of chat memory, especially for availability, durability, scale, and when taking advantage of time-to-live (TTL) feature.

`CassandraChatMemoryRepository` 采用时间序列 schema，保留所有过去的聊天窗口，这对治理与审计很有价值。建议把生存时间设为一个值，例如三年。

> [!quote]- 英文原文
> `CassandraChatMemoryRepository` has a time-series schema, keeping record of all past chat windows, valuable for governance and auditing. Setting time-to-live to some value, for example three years, is recommended.

消息按时间戳升序检索（从最旧到最新），这符合 LLM 对话历史所期望的格式。

> [!quote]- 英文原文
> Messages are retrieved in ascending timestamp order (oldest-to-newest), which is the expected format for LLM conversation history.

要使用 `CassandraChatMemoryRepository`，首先把依赖加到项目中：

> [!quote]- 英文原文
> To use `CassandraChatMemoryRepository` first, add the dependency to your project:

```xml
<dependency>
    <groupId>org.springframework.ai</groupId>
    <artifactId>spring-ai-starter-model-chat-memory-repository-cassandra</artifactId>
</dependency>
```

```groovy
dependencies {
    implementation 'org.springframework.ai:spring-ai-starter-model-chat-memory-repository-cassandra'
}
```

Spring AI 为 `CassandraChatMemoryRepository` 提供自动配置，你可以直接在应用中使用。

> [!quote]- 英文原文
> Spring AI provides auto-configuration for the `CassandraChatMemoryRepository` that you can use directly in your application.

```java
@Autowired
CassandraChatMemoryRepository chatMemoryRepository;

ChatMemory chatMemory = MessageWindowChatMemory.builder()
    .chatMemoryRepository(chatMemoryRepository)
    .maxMessages(10)
    .build();
```

如果你更愿意手动创建 `CassandraChatMemoryRepository`，提供一个 `CassandraChatMemoryRepositoryConfig` 实例即可：

> [!quote]- 英文原文
> If you’d rather create the `CassandraChatMemoryRepository` manually, you can do so by providing a `CassandraChatMemoryRepositoryConfig` instance:

```java
ChatMemoryRepository chatMemoryRepository = CassandraChatMemoryRepository
    .create(CassandraChatMemoryRepositoryConfig.builder().withCqlSession(cqlSession));

ChatMemory chatMemory = MessageWindowChatMemory.builder()
    .chatMemoryRepository(chatMemoryRepository)
    .maxMessages(10)
    .build();
```

#### Cassandra 配置属性（Configuration Properties）

| 属性 | 说明 | 默认值 |
| --- | --- | --- |
| `spring.cassandra.contactPoints` | 用于发起集群发现的主机 | `127.0.0.1` |
| `spring.cassandra.port` | 要连接的 Cassandra 原生协议端口 | `9042` |
| `spring.cassandra.localDatacenter` | 要连接的 Cassandra 数据中心 | `datacenter1` |
| `spring.ai.chat.memory.cassandra.time-to-live` | 写入 Cassandra 的消息的生存时间（TTL） |  |
| `spring.ai.chat.memory.cassandra.keyspace` | Cassandra keyspace | `springframework` |
| `spring.ai.chat.memory.cassandra.messages-column` | 消息的 Cassandra 列名 | `springframework` |
| `spring.ai.chat.memory.cassandra.table` | Cassandra 表 | `ai_chat_memory` |
| `spring.ai.chat.memory.cassandra.initialize-schema` | 是否在启动时初始化 schema。 | `true` |

> [!quote]- 英文原文
> | Property | Description | Default Value |
> | --- | --- | --- |
> | `spring.cassandra.contactPoints` | Host(s) to initiate cluster discovery | `127.0.0.1` |
> | `spring.cassandra.port` | Cassandra native protocol port to connect to | `9042` |
> | `spring.cassandra.localDatacenter` | Cassandra datacenter to connect to | `datacenter1` |
> | `spring.ai.chat.memory.cassandra.time-to-live` | Time to live (TTL) for messages written in Cassandra |  |
> | `spring.ai.chat.memory.cassandra.keyspace` | Cassandra keyspace | `springframework` |
> | `spring.ai.chat.memory.cassandra.messages-column` | Cassandra column name for messages | `springframework` |
> | `spring.ai.chat.memory.cassandra.table` | Cassandra table | `ai_chat_memory` |
> | `spring.ai.chat.memory.cassandra.initialize-schema` | Whether to initialize the schema on startup. | `true` |

#### Cassandra 模式初始化（Schema Initialization）

自动配置会自动创建 `ai_chat_memory` 表。

> [!quote]- 英文原文
> The auto-configuration will automatically create the `ai_chat_memory` table.

你可以通过把属性 `spring.ai.chat.memory.repository.cassandra.initialize-schema` 设为 `false` 来禁用 schema 初始化。

> [!quote]- 英文原文
> You can disable the schema initialization by setting the property `spring.ai.chat.memory.repository.cassandra.initialize-schema` to `false`.

> [!warning] 注意
> **`CassandraChatMemoryRepository` 不支持工具调用消息。** 包含工具调用的 `AssistantMessage` 实例与 `ToolResponseMessage` 实例在保存时会被静默过滤掉，不会出现在检索到的对话历史中。若你的应用使用了工具调用，请改用[[Session Memory|会话记忆]]及其 [[JDBC Repository|JDBC 存储库]]，它能持久化所有消息类型。

> [!quote]- 英文原文
> **`CassandraChatMemoryRepository` does not support tool call messages.** `AssistantMessage` instances containing tool calls and `ToolResponseMessage` instances are silently filtered out on save and will not appear in the retrieved conversation history. If your application uses tool calling, use [[Session Memory]] with the [[JDBC Repository|JDBC session repository]], which persists all message types.

### Neo4j ChatMemoryRepository（Neo4j ChatMemoryRepository）

`Neo4jChatMemoryRepository` 是一个内置实现，使用 Neo4j 把聊天消息以节点与关系的形式存入属性图数据库。它适合希望利用 Neo4j 图能力来持久化聊天记忆的应用。

> [!quote]- 英文原文
> `Neo4jChatMemoryRepository` is a built-in implementation that uses Neo4j to store chat messages as nodes and relationships in a property graph database. It is suitable for applications that want to leverage Neo4j’s graph capabilities for chat memory persistence.

消息按消息索引升序检索（从最旧到最新），这符合 LLM 对话历史所期望的格式。

> [!quote]- 英文原文
> Messages are retrieved in ascending message index order (oldest-to-newest), which is the expected format for LLM conversation history.

首先，把以下依赖加到项目中：

> [!quote]- 英文原文
> First, add the following dependency to your project:

```xml
<dependency>
    <groupId>org.springframework.ai</groupId>
    <artifactId>spring-ai-starter-model-chat-memory-repository-neo4j</artifactId>
</dependency>
```

```groovy
dependencies {
    implementation 'org.springframework.ai:spring-ai-starter-model-chat-memory-repository-neo4j'
}
```

Spring AI 为 `Neo4jChatMemoryRepository` 提供自动配置，你可以直接在应用中使用。

> [!quote]- 英文原文
> Spring AI provides auto-configuration for the `Neo4jChatMemoryRepository`, which you can use directly in your application.

```java
@Autowired
Neo4jChatMemoryRepository chatMemoryRepository;

ChatMemory chatMemory = MessageWindowChatMemory.builder()
    .chatMemoryRepository(chatMemoryRepository)
    .maxMessages(10)
    .build();
```

如果你更愿意手动创建 `Neo4jChatMemoryRepository`，提供一个 Neo4j `Driver` 实例即可：

> [!quote]- 英文原文
> If you’d rather create the `Neo4jChatMemoryRepository` manually, you can do so by providing a Neo4j `Driver` instance:

```java
ChatMemoryRepository chatMemoryRepository = Neo4jChatMemoryRepository.builder()
    .driver(driver)
    .build();

ChatMemory chatMemory = MessageWindowChatMemory.builder()
    .chatMemoryRepository(chatMemoryRepository)
    .maxMessages(10)
    .build();
```

#### Neo4j 配置属性（Configuration Properties）

| 属性 | 说明 | 默认值 |
| --- | --- | --- |
| `spring.ai.chat.memory.repository.neo4j.session-label` | 存储对话会话的节点标签 | `Session` |
| `spring.ai.chat.memory.repository.neo4j.message-label` | 存储消息的节点标签 | `Message` |
| `spring.ai.chat.memory.repository.neo4j.tool-call-label` | 存储工具调用（例如 assistant 消息中的）的节点标签 | `ToolCall` |
| `spring.ai.chat.memory.repository.neo4j.metadata-label` | 存储消息元数据的节点标签 | `Metadata` |
| `spring.ai.chat.memory.repository.neo4j.tool-response-label` | 存储工具响应的节点标签 | `ToolResponse` |
| `spring.ai.chat.memory.repository.neo4j.media-label` | 存储与消息关联的媒体的节点标签 | `Media` |

> [!quote]- 英文原文
> | Property | Description | Default Value |
> | --- | --- | --- |
> | `spring.ai.chat.memory.repository.neo4j.session-label` | The label for the nodes that store conversation sessions | `Session` |
> | `spring.ai.chat.memory.repository.neo4j.message-label` | The label for the nodes that store messages | `Message` |
> | `spring.ai.chat.memory.repository.neo4j.tool-call-label` | The label for nodes that store tool calls (e.g. in Assistant Messages) | `ToolCall` |
> | `spring.ai.chat.memory.repository.neo4j.metadata-label` | The label for nodes that store message metadata | `Metadata` |
> | `spring.ai.chat.memory.repository.neo4j.tool-response-label` | The label for the nodes that store tool responses | `ToolResponse` |
> | `spring.ai.chat.memory.repository.neo4j.media-label` | The label for the nodes that store media associated with a message | `Media` |

> [!note] 说明
> 标签值必须是合法的 Neo4j 标识符：必须以字母或下划线开头，并且只能包含字母、数字或下划线。提供不符合这些要求的设置会在应用启动时抛出 `IllegalArgumentException`。

> [!quote]- 英文原文
> Label values must be valid Neo4j identifiers: they must start with a letter or underscore and contain only letters, digits, or underscores. Supplying a value that does not meet these requirements will cause an `IllegalArgumentException` to be thrown at application startup.

#### 索引初始化（Index Initialization）

Neo4j 存储库会自动确保为对话 ID 与消息索引创建索引，以优化性能。如果使用了自定义标签，也会为那些标签创建索引。不需要做 schema 初始化，但应确保你的 Neo4j 实例对应用可访问。

> [!quote]- 英文原文
> The Neo4j repository will automatically ensure that indexes are created for conversation IDs and message indices to optimize performance. If you use custom labels, indexes will be created for those labels as well. No schema initialization is required, but you should ensure your Neo4j instance is accessible to your application.

### CosmosDBChatMemoryRepository（CosmosDBChatMemoryRepository）

`CosmosDBChatMemoryRepository` 聊天记忆存储库支持以外部模块的形式提供，由 Azure Cosmos DB 团队维护。更多信息见[相关文档](https://azurecosmosdb.github.io/spring-ai/docs/chat-memory.html)。

> [!quote]- 英文原文
> `CosmosDBChatMemoryRepository` chat memory repository support is available as an external module maintained by the Azure Cosmos DB team. See the [related documentation](https://azurecosmosdb.github.io/spring-ai/docs/chat-memory.html) for more information.

### MongoChatMemoryRepository（MongoChatMemoryRepository）

`MongoChatMemoryRepository` 是一个内置实现，使用 MongoDB 存储消息。它适合需要对聊天记忆做持久化的应用，要求使用灵活、面向文档的数据库。

> [!quote]- 英文原文
> `MongoChatMemoryRepository` is a built-in implementation that uses MongoDB to store messages. It is suitable for applications that require a flexible, document-oriented database for chat memory persistence.

消息按时间戳升序检索（从最旧到最新），这符合 LLM 对话历史所期望的格式。所有聊天记忆存储库实现都保持这一顺序。

> [!quote]- 英文原文
> Messages are retrieved in ascending timestamp order (oldest-to-newest), which is the expected format for LLM conversation history. This ordering is consistent across all chat memory repository implementations.

> [!warning] 注意
> **`MongoChatMemoryRepository` 不支持工具调用消息。** 包含工具调用的 `AssistantMessage` 实例与 `ToolResponseMessage` 实例在保存时会被静默过滤掉，不会出现在检索到的对话历史中。若你的应用使用了工具调用，请改用[[Session Memory|会话记忆]]及其 [[JDBC Repository|JDBC 存储库]]，它能持久化所有消息类型。

> [!quote]- 英文原文
> **`MongoChatMemoryRepository` does not support tool call messages.** `AssistantMessage` instances containing tool calls and `ToolResponseMessage` instances are silently filtered out on save and will not appear in the retrieved conversation history. If your application uses tool calling, use [[Session Memory]] with the [[JDBC Repository|JDBC session repository]], which persists all message types.

首先，把以下依赖加到项目中：

> [!quote]- 英文原文
> First, add the following dependency to your project:

```xml
<dependency>
    <groupId>org.springframework.ai</groupId>
    <artifactId>spring-ai-starter-model-chat-memory-repository-mongodb</artifactId>
</dependency>
```

```groovy
dependencies {
    implementation 'org.springframework.ai:spring-ai-starter-model-chat-memory-repository-mongodb'
}
```

Spring AI 为 `MongoChatMemoryRepository` 提供自动配置，你可以直接在应用中使用。

> [!quote]- 英文原文
> Spring AI provides auto-configuration for the `MongoChatMemoryRepository`, which you can use directly in your application.

```java
@Autowired
MongoChatMemoryRepository chatMemoryRepository;

ChatMemory chatMemory = MessageWindowChatMemory.builder()
    .chatMemoryRepository(chatMemoryRepository)
    .maxMessages(10)
    .build();
```

如果你更愿意手动创建 `MongoChatMemoryRepository`，提供一个 `MongoTemplate` 实例即可：

> [!quote]- 英文原文
> If you’d rather create the `MongoChatMemoryRepository` manually, you can do so by providing a `MongoTemplate` instance:

```java
ChatMemoryRepository chatMemoryRepository = MongoChatMemoryRepository.builder()
    .mongoTemplate(mongoTemplate)
    .build();

ChatMemory chatMemory = MessageWindowChatMemory.builder()
    .chatMemoryRepository(chatMemoryRepository)
    .maxMessages(10)
    .build();
```

#### Mongo 配置属性（Configuration Properties）

| 属性 | 说明 | 默认值 |
| --- | --- | --- |
| `spring.ai.chat.memory.repository.mongo.create-indices` | 是否在启动时自动创建或重建索引。注意：修改 TTL 值会删除 TTL 索引并重新创建它 | `false` |
| `spring.ai.chat.memory.repository.mongo.ttl` | 写入 MongoDB 的消息的生存时间（TTL），单位秒。若未设置，消息将无限期存储。 | `0` |

> [!quote]- 英文原文
> | Property | Description | Default Value |
> | --- | --- | --- |
> | `spring.ai.chat.memory.repository.mongo.create-indices` | Should indices be created or recreated automatically on startup. Note: Changing the * TTL value will drop the TTL index and recreate it | `false` |
> | `spring.ai.chat.memory.repository.mongo.ttl` | Time to live (TTL) for messages written in MongoDB, in seconds. If not set, messages will be stored indefinitely. | `0` |

#### 集合初始化（Collection Initialization）

自动配置会在启动时自动创建 `ai_chat_memory` 集合（如果尚不存在）。

> [!quote]- 英文原文
> The auto-configuration will automatically create the `ai_chat_memory` collection on startup if it does not already exist.

### RedisChatMemoryRepository（RedisChatMemoryRepository）

`RedisChatMemoryRepository` 是一个内置实现，使用 Redis Stack（含 Redis Query Engine 与 RedisJSON）来存储聊天消息。它适合需要高性能、低延迟的聊天记忆持久化的应用，可选择支持 TTL（生存时间）并具备高级查询能力。

> [!quote]- 英文原文
> `RedisChatMemoryRepository` is a built-in implementation that uses Redis Stack (with Redis Query Engine and RedisJSON) to store chat messages. It is suitable for applications that require high-performance, low-latency chat memory persistence with optional TTL (time-to-live) support and advanced querying capabilities.

该存储库把消息存为 JSON 文档，并创建搜索索引以便高效查询。它还通过 `AdvancedRedisChatMemoryRepository` 接口提供扩展查询能力，可按内容、类型、时间范围和元数据搜索消息。

> [!quote]- 英文原文
> The repository stores messages as JSON documents and creates a search index for efficient querying. It also provides extended query capabilities through the `AdvancedRedisChatMemoryRepository` interface for searching messages by content, type, time range, and metadata.

消息按时间戳升序检索（从最旧到最新），这符合 LLM 对话历史所期望的格式。

> [!quote]- 英文原文
> Messages are retrieved in ascending timestamp order (oldest-to-newest), which is the expected format for LLM conversation history.

首先，把以下依赖加到项目中：

> [!quote]- 英文原文
> First, add the following dependency to your project:

```xml
<dependency>
    <groupId>org.springframework.ai</groupId>
    <artifactId>spring-ai-starter-model-chat-memory-repository-redis</artifactId>
</dependency>
```

```groovy
dependencies {
    implementation 'org.springframework.ai:spring-ai-starter-model-chat-memory-repository-redis'
}
```

Spring AI 为 `RedisChatMemoryRepository` 提供自动配置，你可以直接在应用中使用。

> [!quote]- 英文原文
> Spring AI provides auto-configuration for the `RedisChatMemoryRepository`, which you can use directly in your application.

```java
@Autowired
RedisChatMemoryRepository chatMemoryRepository;

ChatMemory chatMemory = MessageWindowChatMemory.builder()
    .chatMemoryRepository(chatMemoryRepository)
    .maxMessages(10)
    .build();
```

如果你更愿意手动创建 `RedisChatMemoryRepository`，提供一个 `RedisClient` 客户端即可：

> [!quote]- 英文原文
> If you’d rather create the `RedisChatMemoryRepository` manually, you can do so by providing a `RedisClient` client:

```java
RedisClient jedisClient = RedisClient.builder().hostAndPort("localhost", 6379).build();

ChatMemoryRepository chatMemoryRepository = RedisChatMemoryRepository.builder()
    .jedisClient(jedisClient)
    .indexName("my-chat-index")
    .keyPrefix("my-chat:")
    .timeToLive(Duration.ofHours(24))
    .build();

ChatMemory chatMemory = MessageWindowChatMemory.builder()
    .chatMemoryRepository(chatMemoryRepository)
    .maxMessages(10)
    .build();
```

#### Redis 配置属性（Configuration Properties）

| 属性 | 说明 | 默认值 |
| --- | --- | --- |
| `spring.ai.chat.memory.repository.redis.host` | Redis 服务器主机 | `localhost` |
| `spring.ai.chat.memory.repository.redis.port` | Redis 服务器端口 | `6379` |
| `spring.ai.chat.memory.repository.redis.username` | Redis ACL 用户名 | *无* |
| `spring.ai.chat.memory.repository.redis.password` | Redis 服务器密码 | *无* |
| `spring.ai.chat.memory.repository.redis.index-name` | Redis 搜索索引的名称 | `chat-memory-idx` |
| `spring.ai.chat.memory.repository.redis.key-prefix` | 聊天记忆条目的键前缀 | `chat-memory:` |
| `spring.ai.chat.memory.repository.redis.time-to-live` | 聊天记忆条目的生存时间（例如 `24h`、`30d`） | *永不过期* |
| `spring.ai.chat.memory.repository.redis.initialize-schema` | 是否在启动时初始化 Redis schema | `true` |
| `spring.ai.chat.memory.repository.redis.max-conversation-ids` | 返回的最大对话 ID 数 | `1000` |
| `spring.ai.chat.memory.repository.redis.max-messages-per-conversation` | 每个对话返回的最大消息数 | `1000` |

> [!quote]- 英文原文
> | Property | Description | Default Value |
> | --- | --- | --- |
> | `spring.ai.chat.memory.repository.redis.host` | Redis server host | `localhost` |
> | `spring.ai.chat.memory.repository.redis.port` | Redis server port | `6379` |
> | `spring.ai.chat.memory.repository.redis.username` | Redis ACL username | _none_ |
> | `spring.ai.chat.memory.repository.redis.password` | Redis server password | _none_ |
> | `spring.ai.chat.memory.repository.redis.index-name` | Name of the Redis search index | `chat-memory-idx` |
> | `spring.ai.chat.memory.repository.redis.key-prefix` | Key prefix for chat memory entries | `chat-memory:` |
> | `spring.ai.chat.memory.repository.redis.time-to-live` | Time to live for chat memory entries (e.g., `24h`, `30d`) | _no expiration_ |
> | `spring.ai.chat.memory.repository.redis.initialize-schema` | Whether to initialize the Redis schema on startup | `true` |
> | `spring.ai.chat.memory.repository.redis.max-conversation-ids` | Maximum number of conversation IDs to return | `1000` |
> | `spring.ai.chat.memory.repository.redis.max-messages-per-conversation` | Maximum number of messages to return per conversation | `1000` |

#### 高级查询（Advanced Querying）

`RedisChatMemoryRepository` 还实现了 `AdvancedRedisChatMemoryRepository`，提供扩展查询能力：

> [!quote]- 英文原文
> The `RedisChatMemoryRepository` also implements `AdvancedRedisChatMemoryRepository`, which provides extended query capabilities:

```java
// Cast to access advanced features
AdvancedRedisChatMemoryRepository advancedRepo = (AdvancedRedisChatMemoryRepository) chatMemoryRepository;

// Find messages by type across all conversations
List<MessageWithConversation> userMessages = advancedRepo.findByType(MessageType.USER, 100);

// Find messages containing specific content
List<MessageWithConversation> results = advancedRepo.findByContent("Spring AI", 50);

// Find messages within a time range
List<MessageWithConversation> recentMessages = advancedRepo.findByTimeRange(
    conversationId,
    Instant.now().minus(Duration.ofHours(1)),
    Instant.now(),
    100
);

// Find messages by metadata
List<MessageWithConversation> priorityMessages = advancedRepo.findByMetadata("priority", "high", 50);

// Execute custom Redis queries
List<MessageWithConversation> customResults = advancedRepo.executeQuery("@type:USER @content:Redis", 100);
```

#### 元数据字段索引（Metadata Field Indexing）

要高效查询自定义元数据字段，可以配置元数据字段定义：

> [!quote]- 英文原文
> To enable efficient querying on custom metadata fields, you can configure metadata field definitions:

```properties
spring.ai.chat.memory.repository.redis.metadata-fields[0].name=priority
spring.ai.chat.memory.repository.redis.metadata-fields[0].type=tag
spring.ai.chat.memory.repository.redis.metadata-fields[1].name=score
spring.ai.chat.memory.repository.redis.metadata-fields[1].type=numeric
spring.ai.chat.memory.repository.redis.metadata-fields[2].name=category
spring.ai.chat.memory.repository.redis.metadata-fields[2].type=tag
```

支持的字段类型有：`tag`（用于精确匹配过滤）、`text`（用于全文搜索）与 `numeric`（用于范围查询）。

> [!quote]- 英文原文
> Supported field types are: `tag` (for exact match filtering), `text` (for full-text search), and `numeric` (for range queries).

#### Mongo 模式初始化（Schema Initialization）

自动配置会在启动时自动创建 Redis 搜索索引（如果尚不存在）。把 `spring.ai.chat.memory.repository.redis.initialize-schema=false` 设上即可禁用这一行为。

> [!quote]- 英文原文
> The auto-configuration will automatically create the Redis search index on startup if it does not already exist. You can disable this behavior by setting `spring.ai.chat.memory.repository.redis.initialize-schema=false`.

#### 要求（Requirements）

- Redis Stack 7.0 或更高版本（包含 Redis Query Engine 与 RedisJSON 模块）。

- Jedis 客户端库（已作为依赖包含）。

> [!quote]- 英文原文
> - Redis Stack 7.0 or higher (includes Redis Query Engine and RedisJSON modules)
>
> - Jedis client library (included as a dependency)

## 在 Chat Client 中使用记忆（Memory in Chat Client）

使用 `ChatClient` API 时，你可以提供一个 `ChatMemory` 实现，在多次交互之间维持对话上下文。

> [!quote]- 英文原文
> When using the ChatClient API, you can provide a `ChatMemory` implementation to maintain conversation context across multiple interactions.

Spring AI 提供几个内置的 Advisor，你可以根据需要用它们来配置 `ChatClient` 的记忆行为。

> [!quote]- 英文原文
> Spring AI provides a few built-in Advisors that you can use to configure the memory behavior of the `ChatClient`, based on your needs.

> [!note] 说明
> 目前，执行工具调用时与大语言模型交换的中间消息不会存入记忆。这是当前实现的限制，将在未来版本中解决。如果你需要存储这些消息，请参考[[Tool Calling#用户控制的工具执行（User-Controlled Tool Execution）|用户控制的工具执行]]的说明。

> [!quote]- 英文原文
> Currently, the intermediate messages exchanged with a large-language model when performing tool calls are not stored in the memory. This is a limitation of the current implementation and will be addressed in future releases. If you need to store these messages, refer to the instructions for the [[Tool Calling#用户控制的工具执行（User-Controlled Tool Execution）|User Controlled Tool Execution]].

- `MessageChatMemoryAdvisor`。该 advisor 使用所提供的 `ChatMemory` 实现来管理对话记忆。每次交互时，它从记忆中检索对话历史，并作为一组消息包含在提示词中。

- `VectorStoreChatMemoryAdvisor`。该 advisor 使用所提供的 `VectorStore` 实现来管理对话记忆。每次交互时，它从向量存储中检索对话历史，并作为纯文本追加到系统消息中。

> [!quote]- 英文原文
> - `MessageChatMemoryAdvisor`. This advisor manages the conversation memory using the provided `ChatMemory` implementation. On each interaction, it retrieves the conversation history from the memory and includes it in the prompt as a collection of messages.
>
> - `VectorStoreChatMemoryAdvisor`. This advisor manages the conversation memory using the provided `VectorStore` implementation. On each interaction, it retrieves the conversation history from the vector store and appends it to the system message as plain text.

例如，如果你想将 `MessageWindowChatMemory` 与 `MessageChatMemoryAdvisor` 一起使用，可以这样配置：

> [!quote]- 英文原文
> For example, if you want to use `MessageWindowChatMemory` with the `MessageChatMemoryAdvisor`, you can configure it as follows:

```java
ChatMemory chatMemory = MessageWindowChatMemory.builder().build();

ChatClient chatClient = ChatClient.builder(chatModel)
    .defaultAdvisors(MessageChatMemoryAdvisor.builder(chatMemory).build())
    .build();
```

调用 `ChatClient` 时，记忆将由 `MessageChatMemoryAdvisor` 自动管理。对话历史会基于指定的对话 ID 从记忆中检索。

> [!quote]- 英文原文
> When performing a call to the `ChatClient`, the memory will be automatically managed by the `MessageChatMemoryAdvisor`. The conversation history will be retrieved from the memory based on the specified conversation ID.

> [!note] 说明
> `ChatMemory.CONVERSATION_ID` 参数对所有记忆 advisor 都是**必需的**。省略该参数的调用会在运行时抛出 `IllegalArgumentException`。没有默认的对话 ID。

> [!quote]- 英文原文
> The `ChatMemory.CONVERSATION_ID` parameter is **required** for all memory advisors. Calls that omit this parameter will throw an `IllegalArgumentException` at runtime. There is no default conversation ID.

```java
String conversationId = "007";

chatClient.prompt()
    .user("Do I have license to code?")
    .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, conversationId))
    .call()
    .content();
```

### VectorStoreChatMemoryAdvisor（VectorStoreChatMemoryAdvisor）

#### 自定义模板（Custom Template）

`VectorStoreChatMemoryAdvisor` 使用默认模板来用检索到的对话记忆增强系统消息。你可以提供一个自己的 `PromptTemplate` 对象（通过 `.promptTemplate()` builder 方法）来自定义这一行为。

> [!quote]- 英文原文
> The `VectorStoreChatMemoryAdvisor` uses a default template to augment the system message with the retrieved conversation memory. You can customize this behavior by providing your own `PromptTemplate` object via the `.promptTemplate()` builder method.

> [!note] 说明
> 这里提供的 `PromptTemplate` 定制的是 advisor 如何把检索到的记忆与系统消息合并。这与在 `ChatClient` 本身上配置 `TemplateRenderer`（使用 `.templateRenderer()`）不同，后者影响的是 advisor 运行**之前**初始用户/系统提示词内容的渲染。关于客户端级模板渲染的更多细节，见 [ChatClient Prompt Templates](https://docs.spring.io/spring-ai/reference/api/chatclient.html#_prompt_templates)。

> [!quote]- 英文原文
> The `PromptTemplate` provided here customizes how the advisor merges retrieved memory with the system message. This is distinct from configuring a `TemplateRenderer` on the `ChatClient` itself (using `.templateRenderer()`), which affects the rendering of the initial user/system prompt content **before** the advisor runs. See [ChatClient Prompt Templates](https://docs.spring.io/spring-ai/reference/api/chatclient.html#_prompt_templates) for more details on client-level template rendering.

自定义的 `PromptTemplate` 可以使用任何 `TemplateRenderer` 实现（默认使用基于 [StringTemplate](https://www.stringtemplate.org/) 引擎的 `StPromptTemplate`）。重要的要求是模板必须包含以下两个占位符：

> [!quote]- 英文原文
> The custom `PromptTemplate` can use any `TemplateRenderer` implementation (by default, it uses `StPromptTemplate` based on the [StringTemplate](https://www.stringtemplate.org/) engine). The important requirement is that the template must contain the following two placeholders:

- 一个 `instructions` 占位符，用于接收原始的系统消息。

- 一个 `long_term_memory` 占位符，用于接收检索到的对话记忆。

> [!quote]- 英文原文
> - an `instructions` placeholder to receive the original system message.
>
> - a `long_term_memory` placeholder to receive the retrieved conversation memory.

## 在 Chat Model 中使用记忆（Memory in Chat Model）

如果你直接使用 `ChatModel` 而不是 `ChatClient`，可以显式地管理记忆：

> [!quote]- 英文原文
> If you’re working directly with a `ChatModel` instead of a `ChatClient`, you can manage the memory explicitly:

```java
// Create a memory instance
ChatMemory chatMemory = MessageWindowChatMemory.builder().build();
String conversationId = "007";

// First interaction
UserMessage userMessage1 = new UserMessage("My name is James Bond");
chatMemory.add(conversationId, userMessage1);
ChatResponse response1 = chatModel.call(new Prompt(chatMemory.get(conversationId)));
chatMemory.add(conversationId, response1.getResult().getOutput());

// Second interaction
UserMessage userMessage2 = new UserMessage("What is my name?");
chatMemory.add(conversationId, userMessage2);
ChatResponse response2 = chatModel.call(new Prompt(chatMemory.get(conversationId)));
chatMemory.add(conversationId, response2.getResult().getOutput());

// The response will contain "James Bond"
```

## 迁移到会话记忆（Migrating to Session Memory）

[[Session Memory|会话记忆]]取代了 `ChatMemory` API。会话把对话保存为只追加的事件日志，提示词从这份日志的某个视图构建，因此窗口或压缩绝不会丢失说过的话，也绝不会拆分一个轮次。

> [!quote]- 英文原文
> [[Session Memory|Session memory]] replaces the `ChatMemory` API. A session keeps the conversation as an append-only log of events, and the prompt is built from a view of it, so a window or a compaction never loses what was said and never splits a turn.

| 聊天记忆 | 会话记忆 |
| --- | --- |
| `MessageChatMemoryAdvisor.builder(chatMemory)` | `SessionAdvisors.builder(sessionService)`，来自 `spring-ai-session-advisor` |
| `ChatMemory.CONVERSATION_ID` | `MemoryAdvisor.CONVERSATION_ID`，同一个键，或 `SessionAdvisors.session(conversationId)` |
| `MessageWindowChatMemory`、`maxMessages` | 记忆 advisor 上的窗口 `EventFilter.lastN`，或一次[[Compaction]] |
| `chatMemory.get(id)`、`add(id, messages)`、`clear(id)` | `sessionService.getActiveMessages(id)`、`appendMessage(id, message)`、`delete(id)`；先创建会话，`findOrCreate` |
| `ChatMemoryRepository`、`InMemoryChatMemoryRepository` | `SessionRepository`、`InMemorySessionRepository` |
| `JdbcChatMemoryRepository`、`spring-ai-starter-model-chat-memory-repository-jdbc` | `JdbcSessionRepository`、`spring-ai-starter-model-session-jdbc`：PostgreSQL、MySQL、MariaDB、Microsoft SQL Server 与 H2 |
| Cassandra、Neo4j、MongoDB 与 Redis 存储库；HSQLDB、Oracle 与 SQLite 方言 | 尚无会话对等物；它们计划在 3.0.0（这些模块被移除之时）之前提供。在此之前，存储需实现 `SessionRepository`，并使用 `spring-ai-test` 中的 `AbstractSessionRepositoryContractTests` 自检；方言则需实现 `JdbcSessionRepositoryDialect` |

> [!quote]- 英文原文
> | Chat memory | Session memory |
> | --- | --- |
> | `MessageChatMemoryAdvisor.builder(chatMemory)` | `SessionAdvisors.builder(sessionService)`, from `spring-ai-session-advisor` |
> | `ChatMemory.CONVERSATION_ID` | `MemoryAdvisor.CONVERSATION_ID`, the same key, or `SessionAdvisors.session(conversationId)` |
> | `MessageWindowChatMemory`, `maxMessages` | A window on the memory advisor, `EventFilter.lastN`, or a [[Compaction]] |
> | `chatMemory.get(id)`, `add(id, messages)`, `clear(id)` | `sessionService.getActiveMessages(id)`, `appendMessage(id, message)`, `delete(id)`; create the session first, `findOrCreate` |
> | `ChatMemoryRepository`, `InMemoryChatMemoryRepository` | `SessionRepository`, `InMemorySessionRepository` |
> | `JdbcChatMemoryRepository`, `spring-ai-starter-model-chat-memory-repository-jdbc` | `JdbcSessionRepository`, `spring-ai-starter-model-session-jdbc`: PostgreSQL, MySQL, MariaDB, Microsoft SQL Server and H2 |
> | The Cassandra, Neo4j, MongoDB and Redis repositories; the HSQLDB, Oracle and SQLite dialects | No session counterpart yet; they are planned before 3.0.0, when these modules are removed. Until then, a store implements `SessionRepository` and checks itself with `AbstractSessionRepositoryContractTests` from `spring-ai-test`, and a dialect implements `JdbcSessionRepositoryDialect`. |

上下文键保持不变，因此设置了 `ChatMemory.CONVERSATION_ID` 的请求会原封不动地到达会话 advisor：

> [!quote]- 英文原文
> The context key stays the same, so a request that sets `ChatMemory.CONVERSATION_ID` reaches the session advisors unchanged:

```java
// Before
ChatClient chatClient = ChatClient.builder(chatModel)
    .defaultAdvisors(MessageChatMemoryAdvisor.builder(chatMemory).build())
    .build();

// After
ChatClient chatClient = ChatClient.builder(chatModel)
    .defaultAdvisors(SessionAdvisors.builder(sessionService).build())
    .build();

chatClient.prompt()
    .user("Hello")
    .advisors(SessionAdvisors.session(conversationId))
    .call()
    .content();
```

classpath 上有 `spring-ai-starter-model-session-jdbc` 时，`SessionService` 会基于应用的 `DataSource` 自动配置。

> [!quote]- 英文原文
> With `spring-ai-starter-model-session-jdbc` on the classpath, the `SessionService` is auto-configured on the application’s `DataSource`.

两种存储不共享表：保存在 `SPRING_AI_CHAT_MEMORY` 中的对话不会被会话记忆读取。

> [!quote]- 英文原文
> The two stores do not share their tables: conversations kept in `SPRING_AI_CHAT_MEMORY` are not read by the session memory.

---

**来源**：[Chat Memory](https://docs.spring.io/spring-ai/reference/api/chat-memory.html) · Spring AI 2.1.0 · 译于 2026-12-17
