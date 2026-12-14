---
title: JDBC 存储库
source: https://docs.spring.io/spring-ai/reference/api/session/jdbc.html
source_title: JDBC Repository
project: Spring AI
version: 2.1.0
layout: zh-fold
link_mode: auto
translated_at: 2026-12-14
---

# JDBC 存储库（JDBC Repository）

> 阅读约定：正文以中文为主；每段之后的折叠块「英文原文」为对应英文原文，点击展开即可核对；表格、列表按整块折叠；代码保持原样。跨文档链接在目标笔记尚未翻译时指向原站对应小节；目标笔记翻译完成时，链接维护会自动把它回填成 vault 内深链。

`spring-ai-session-jdbc` 把会话存储在关系数据库中。开箱支持 PostgreSQL、MySQL、MariaDB、Microsoft SQL Server 与 H2。

> [!quote]- 英文原文
> `spring-ai-session-jdbc` stores sessions in a relational database. It supports PostgreSQL, MySQL, MariaDB, Microsoft SQL Server and H2 out of the box.

```xml
<dependency>
    <groupId>org.springframework.ai</groupId>
    <artifactId>spring-ai-session-jdbc</artifactId>
</dependency>
```

## 表（Tables）

| 表 | 内容 |
| --- | --- |
| `AI_SESSION` | 会话元数据：id、created_at、expires_at、metadata JSON、event_version。 |
| `AI_SESSION_INDEX` | 被索引的元数据属性：session_id、attr_name、attr_value（FK → AI_SESSION）。 |
| `AI_SESSION_EVENT` | 事件日志，按数据库分配的 `seq` 排序（FK → AI_SESSION，ON DELETE CASCADE）。 |

> [!quote]- 英文原文
> | Table | Contents |
> | --- | --- |
> | `AI_SESSION` | session metadata: id, created_at, expires_at, metadata JSON, event_version |
> | `AI_SESSION_INDEX` | the indexed metadata attributes: session_id, attr_name, attr_value (FK → AI_SESSION) |
> | `AI_SESSION_EVENT` | the event log, ordered by a database-assigned seq (FK → AI_SESSION, ON DELETE CASCADE) |

日志只追加：压缩会追加一行 `COMPACTION`，用事件 id 指明活动视图，而绝不会更新或删除任何一行。

> [!quote]- 英文原文
> The log is append-only: a compaction appends a `COMPACTION` row that names the active view by event id, and never updates or deletes a row.

## 模式（Schema）

模式脚本在 classpath 上。每个受支持的数据库都有一个方言（从数据库元数据中检测），以及一个脚本：

> [!quote]- 英文原文
> The schema scripts are on the classpath. Each supported database has a dialect, detected from the database metadata, and a script:

| 数据库 | 方言 | 脚本 |
| --- | --- | --- |
| PostgreSQL | `PostgresJdbcSessionRepositoryDialect` | `org/springframework/ai/session/jdbc/schema-postgresql.sql` |
| MySQL、MariaDB | `MysqlJdbcSessionRepositoryDialect` | `org/springframework/ai/session/jdbc/schema-mysql.sql` |
| Microsoft SQL Server（2016 及之后） | `SqlServerJdbcSessionRepositoryDialect` | `org/springframework/ai/session/jdbc/schema-sqlserver.sql` |
| H2 | `H2JdbcSessionRepositoryDialect` | `org/springframework/ai/session/jdbc/schema-h2.sql` |

> [!quote]- 英文原文
> | Database | Dialect | Script |
> | --- | --- | --- |
> | PostgreSQL | `PostgresJdbcSessionRepositoryDialect` | `org/springframework/ai/session/jdbc/schema-postgresql.sql` |
> | MySQL, MariaDB | `MysqlJdbcSessionRepositoryDialect` | `org/springframework/ai/session/jdbc/schema-mysql.sql` |
> | Microsoft SQL Server (2016 and later) | `SqlServerJdbcSessionRepositoryDialect` | `org/springframework/ai/session/jdbc/schema-sqlserver.sql` |
> | H2  | `H2JdbcSessionRepositoryDialect` | `org/springframework/ai/session/jdbc/schema-h2.sql` |

其他数据库会在启动时被拒绝，并抛出 `IllegalStateException`；要使用它们，请实现 `JdbcSessionRepositoryDialect` 并把它传给 builder。

> [!quote]- 英文原文
> Another database is rejected at startup with an `IllegalStateException`; to use one, implement `JdbcSessionRepositoryDialect` and pass it to the builder.

使用自动配置时，`initialize-schema` 会在启动时应用该脚本。否则请使用 Spring Boot 的 SQL 初始化：`spring.sql.init.schema-locations=classpath:org/springframework/ai/session/jdbc/schema-postgresql.sql`，或者把脚本复制进你的迁移工具。这些脚本可以安全地重复执行。

> [!quote]- 英文原文
> With the auto-configuration, `initialize-schema` applies the script on startup. Otherwise use Spring Boot’s SQL initialization, `spring.sql.init.schema-locations=classpath:org/springframework/ai/session/jdbc/schema-postgresql.sql`, or copy the script into your migration tool. The scripts are safe to re-run.

## 手动配置 bean（Manual bean setup）

```java
@Bean
SessionRepository sessionRepository(DataSource dataSource) {
    return JdbcSessionRepository.builder()
        .dataSource(dataSource)                               // the dialect is detected
        .build();
}

@Bean
SessionService sessionService(SessionRepository sessionRepository) {
    return DefaultSessionService.builder().sessionRepository(sessionRepository).build();
}
```

builder 接受可选的覆盖项：

> [!quote]- 英文原文
> The builder accepts optional overrides:

```java
JdbcSessionRepository.builder()
    .dataSource(dataSource)
    .dialect(new PostgresJdbcSessionRepositoryDialect())      // an explicit dialect
    .transactionManager(transactionManager)                   // a transaction manager of your own
    .jsonMapper(jsonMapper)                                   // the JSON serialization of metadata and payloads
    .indexedAttributes(Set.of("tenant"))                      // besides the principal name
    .build();
```

## 设计说明（Design notes）

**事件序列化。** 一个事件存放在四列中：`event_type`、`message_type`（携带消息的事件的 `MessageType`，否则为 `NULL`）、`message_content`（该消息的纯文本；单独占一列，好让存储能搜索它）以及 `payload`（JSON，永不为 `NULL`）。会话与事件的 `metadata` 列同样是 JSON，同样永不为 `NULL`；按早期脚本建的表这些列原本可空，需要补上该约束。对于携带消息的事件，payload 保存该消息有序的 Spring AI `MessagePart` 序列及其元数据，并用各部分自身多态的 JSON 序列化，因此媒体、工具调用、工具结果与提供商签名的推理都能完整往返。对于其他任何事件类型，它保存 `SessionEvent.getPayload()`。`SessionEventCodec` 定义了这一形状，因此你自己的存储也能保持同样的结构。

> [!quote]- 英文原文
> **Event serialization.** An event is stored in four columns: `event_type`, `message_type` (the `MessageType` of an event that carries a message, else `NULL`), `message_content` (the plain text of that message, its own column so a store can search it) and `payload` (JSON, never `NULL`). The `metadata` columns of a session and of an event are JSON and never `NULL` either; a table created from an earlier script, where they were nullable, needs the constraint added. For an event with a message the payload holds the message’s ordered Spring AI `MessagePart`s and its metadata, serialized with the parts' own polymorphic JSON, so media, tool calls, tool results and provider-signed reasoning all survive a round trip. For any other event type it holds `SessionEvent.getPayload()`. `SessionEventCodec` defines this shape, so a store of your own can keep the same thing.

**幂等追加。** `appendEvent` 在插入之前先在该会话的行锁下查找事件 id。同一会话中已经存储过的 id 属于重试的追加，是空操作；被另一个会话使用的 id 则会被拒绝。先做检查、而不是依赖唯一约束冲突，可以让重放不至于把调用方所在的事务标记为只能回滚，也不至于在 PostgreSQL 上、以及在开启 `XACT_ABORT ON` 的 SQL Server 上把它中断。`saveIfAbsent` 出于同样的原因在这两个数据库上避免冲突：PostgreSQL 用 `INSERT … ON CONFLICT DO NOTHING`，SQL Server 用只做插入的 `MERGE`，都通过更新计数报告某个 id 已存在。

> [!quote]- 英文原文
> **Idempotent append.** `appendEvent` looks the event id up under the session row lock before inserting. An id already stored for the same session is a retried append and a no-op; an id used by another session is rejected. Checking first, rather than relying on a unique-constraint violation, keeps a replay from marking a caller’s surrounding transaction rollback-only, or aborting it on PostgreSQL and, with `XACT_ABORT ON`, on SQL Server. `saveIfAbsent` avoids the violation on these two databases for the same reason: `INSERT … ON CONFLICT DO NOTHING` on PostgreSQL and an insert-only `MERGE` on SQL Server report an existing id through the update count.

**乐观并发。** `AI_SESSION` 的 `event_version` 列在每次追加新事件、以及每次成功的 `appendEvents` 时推进。`appendEvents` 在插入之前用 `UPDATE … WHERE event_version = ?` 抢占该版本，因此两个并发的压缩不可能都落下一个边界。`appendEvent` 同样先在同一行锁下推进版本，因此压缩绝不会漏掉正在被追加的事件：该事件的 `seq` 只在压缩提交之后才会被赋予，于是它以“此后追加”的身份进入视图。

> [!quote]- 英文原文
> **Optimistic concurrency.** The `event_version` column of `AI_SESSION` advances on every append of a new event and every successful `appendEvents`. `appendEvents` claims the version with `UPDATE … WHERE event_version = ?` before inserting, so two concurrent compactions cannot both land a boundary. An `appendEvent` bumps the version first too, under the same row lock, so a compaction never misses an event that is being appended: the event’s `seq` is assigned only once the compaction has committed, and it enters the view as appended since.

![一次压缩与一次并发追加](<assets/JDBC Repository 01.svg>)

*图 1 — 一次压缩与一次并发追加（A compaction and a concurrent append）*

**活动视图。** 带视图标志的读取会选中该会话最新的 `COMPACTION` 行，用一次查询取出它指名的那些行以及从该边界起的每一行（按 `seq` 排序），再交给 `EventFilter.apply` 按视图顺序排列、过滤并套用窗口。

> [!quote]- 英文原文
> **The active view.** A read with the view flag selects the session’s newest `COMPACTION` row, fetches in one query the rows it names plus every row from the boundary on, ordered by `seq`, and lets `EventFilter.apply` put them in view order, filter and window them.

**窗口。** `lastN` 窗口是 `ORDER BY seq DESC LIMIT ?`，在 SQL Server 上则是 `OFFSET 0 ROWS FETCH NEXT ? ROWS ONLY`。当窗口落在轮次中间时，一条有界的额外查询会取出最近的、位于其前的用户消息与窗口之间的那些行，由 `(session_id, seq)` 索引支撑，因此窗口能保持轮次完整。每次读视图之前都要读的会话最新边界，由 `(session_id, event_type, seq)` 索引支撑。

> [!quote]- 英文原文
> **Windows.** A `lastN` window is `ORDER BY seq DESC LIMIT ?`, or `OFFSET 0 ROWS FETCH NEXT ? ROWS ONLY` on SQL Server. When the window lands mid-turn, one bounded extra query fetches the rows between the nearest preceding user message and the window, served by the `(session_id, seq)` index, so the window keeps turns whole. The newest boundary of a session, read before every view, is served by the `(session_id, event_type, seq)` index.

**键区分大小写。** 在 MySQL 和 MariaDB 上，id 列与索引列使用 `utf8mb4_bin` 排序规则；在 SQL Server 上使用 `Latin1_General_100_BIN2` 排序规则，因此 `findByMetadata` 与按 id 的查找都区分大小写，与其他数据库上一致。这三个数据库在比较键时会忽略尾随空格，因此一个会话 id 或事件 id 不能只靠尾随空格与另一个相区分：`abc` 与后面多一个空格的 `abc` 在它们那里是同一个 id，而在 PostgreSQL 和 H2 上则是不同的 id。`findByMetadata` 不受影响，因为它会在查询返回的会话上再次比较完整值。

> [!quote]- 英文原文
> **Keys are case-sensitive.** On MySQL and MariaDB the id and index columns use the `utf8mb4_bin` collation, and on SQL Server the `Latin1_General_100_BIN2` collation, so `findByMetadata` and the id lookups are case-sensitive, as on the other databases. These three databases ignore trailing spaces when they compare keys, so a session id or an event id must not differ from another only by trailing spaces: `abc` and `abc` followed by a space are the same id there, and different ids on PostgreSQL and H2. `findByMetadata` is not affected, because it compares the whole value again on the sessions the query returns.

**索引属性。** 每次保存时，存储库会把键被配置为索引的元数据条目（始终包括 `SessionAttributes.PRINCIPAL_NAME`）复制到 `AI_SESSION_INDEX`，每个属性一行，只取值的头 512 个字符；随后再在查询返回的会话上比较完整值，因此那一行只是前缀索引，并非匹配本身。`findByMetadata(name, value)` 是该表上的一次查询，再加上对返回结果的精确匹配。

> [!quote]- 英文原文
> **Indexed attributes.** On every save the repository copies the metadata entries whose keys are configured as indexed, always including `SessionAttributes.PRINCIPAL_NAME`, into `AI_SESSION_INDEX`, one row per attribute, on the first 512 characters of the value; the whole value is then compared on the sessions the query returns, so the row is a prefix index, not the match. `findByMetadata(name, value)` is one query over that table and an exact match on what it returns.

**`synthetic` 列**单独存储，而不是只放在元数据 JSON 里，因此 `excludeSynthetic` 是 SQL 谓词，而不是进程内扫描。

> [!quote]- 英文原文
> **The `synthetic` column** is stored on its own, not only in the metadata JSON, so `excludeSynthetic` is a SQL predicate rather than an in-process scan.

**搜索。** `searchEvents` 是在该会话的消息行上的一次查询：每个关键字对应一个 `LOWER(COALESCE(message_content, '')) LIKE LOWER(?) ESCAPE '!'` 谓词，用 `OR` 或 `AND` 连接，按 `seq` 排序。数据库会对两侧都做小写转换，因此关键字与文本遵循同一套大小写折叠规则。关键字被绑定在两个 `%` 之间，并把 `!`、`%`、`_` 转义，在 SQL Server 上还包括 `[`，于是它按文本匹配。分页从第一个命中开始读：查询被限制到该页及其之前的各页，存储库保留这一页。这里没有文本索引：搜索只扫描一个会话的行，由 `(session_id, seq)` 索引限定范围。方言可以用 `getKeywordPredicate()` 与 `toKeywordParameter(keyword)` 改变谓词与绑定值。

> [!quote]- 英文原文
> **Search.** `searchEvents` is one query over the session’s message rows: one `LOWER(COALESCE(message_content, '')) LIKE LOWER(?) ESCAPE '!'` predicate per keyword, joined with `OR` or `AND`, ordered by `seq`. The database lower-cases both sides, so one set of rules folds the keyword and the text. The keyword is bound between two `%`, with `!`, `%` and `_` escaped, and `[` too on SQL Server, so it matches as text. A page is read from the first match on: the query is limited to the page and the pages before it, and the repository keeps the page. There is no text index: the search scans the rows of one session, which the `(session_id, seq)` index bounds. A dialect can change the predicate and the bound value with `getKeywordPredicate()` and `toKeywordParameter(keyword)`.

## 自动配置（Auto-configuration）

起步依赖 `spring-ai-starter-model-session-jdbc` 连同 Spring Boot 的 JDBC 起步依赖一起带来这两个自动配置。`JdbcSessionRepositoryAutoConfiguration` 在存在单个 `DataSource` bean 时创建 `JdbcSessionRepository`，`SessionServiceAutoConfiguration` 则在那个唯一的 `SessionRepository` bean（无论其实现是什么）之上创建 `DefaultSessionService`。两者都使用 `@ConditionalOnMissingBean`：只要你自行声明其中任一类型的 bean，自动配置就会退让。当应用的唯一 `PlatformTransactionManager` 基于同一个 `DataSource`（JDBC 或 JPA），或者是 JTA 事务管理器时，存储库就在其中执行写入；对于任何其他管理器（例如面向消息代理或文档存储的管理器），它使用自己的 `DataSourceTransactionManager`。`SessionServiceDecorator` bean 会包装自动配置的服务，用于授权之类的横切关注点，而无需对每个 `SessionService` bean 做后处理。

> [!quote]- 英文原文
> The starter, `spring-ai-starter-model-session-jdbc`, brings the two auto-configurations with Spring Boot’s JDBC starter. `JdbcSessionRepositoryAutoConfiguration` creates a `JdbcSessionRepository` when a single `DataSource` bean is present, and `SessionServiceAutoConfiguration` a `DefaultSessionService` on top of the single `SessionRepository` bean, whatever its implementation. Both use `@ConditionalOnMissingBean`: declare your own bean of either type and the auto-configuration backs off. The repository runs its writes in the application’s single `PlatformTransactionManager` when that manager is on the same `DataSource`, JDBC or JPA, or a JTA one; with any other manager, one for a message broker or a document store for example, it uses a `DataSourceTransactionManager` of its own. A `SessionServiceDecorator` bean wraps the auto-configured service, for a cross-cutting concern such as authorization, without post-processing every `SessionService` bean.

| 属性 | 默认值 | 说明 |
| --- | --- | --- |
| `spring.ai.session.time-to-live` | `60d` | 服务自己创建、未自带存活时间的会话的存活时间；任意 `Duration`，例如 `2h` 或 `30d`。 |
| `spring.ai.session.allow-system-messages` | `false` | 是否允许把 `SystemMessage` 存入会话；见 [系统消息](https://docs.spring.io/spring-ai/reference/api/session/system-messages.html)。 |
| `spring.ai.session.repository.jdbc.initialize-schema` | `embedded` | 何时运行模式脚本：`embedded`（H2 之类的内嵌数据库）、`always` 或 `never`。 |
| `spring.ai.session.repository.jdbc.schema` | `classpath:org/springframework/ai/session/jdbc/schema-@@platform@@.sql` | 模式脚本；`@@platform@@` 会解析为检测到的数据库。 |
| `spring.ai.session.repository.jdbc.platform` | 自动检测 | 覆盖用于解析 `@@platform@@` 的平台检测结果。 |
| `spring.ai.session.repository.jdbc.continue-on-error` | `true` | 模式脚本执行失败时是否继续启动。 |
| `spring.ai.session.repository.jdbc.indexed-attributes` | 空 | 除 principal 名称之外要索引的元数据键，好让 `findByMetadata` 能对它们作答。 |

> [!quote]- 英文原文
> | Property | Default | Description |
> | --- | --- | --- |
> | `spring.ai.session.time-to-live` | `60d` | The time to live of a session the service creates without one of its own; any `Duration`, such as `2h` or `30d`. |
> | `spring.ai.session.allow-system-messages` | `false` | Whether a `SystemMessage` may be stored in a session; see [System Messages](https://docs.spring.io/spring-ai/reference/api/session/system-messages.html). |
> | `spring.ai.session.repository.jdbc.initialize-schema` | `embedded` | When the schema script runs: `embedded` (an embedded database such as H2), `always` or `never`. |
> | `spring.ai.session.repository.jdbc.schema` | `classpath:org/springframework/ai/session/jdbc/schema-@@platform@@.sql` | The schema script; `@@platform@@` resolves to the detected database. |
> | `spring.ai.session.repository.jdbc.platform` | detected | Overrides the platform detection used to resolve `@@platform@@`. |
> | `spring.ai.session.repository.jdbc.continue-on-error` | `true` | Whether to continue startup if the schema script fails. |
> | `spring.ai.session.repository.jdbc.indexed-attributes` | empty | The metadata keys indexed besides the principal name, so `findByMetadata` answers for them. |

## 实现存储库（Implementing a repository）

一个存储实现 `SessionRepository` 只需遵守一条规则：后端负责选择，核心负责解释。过滤与窗口是后端的职责，因为它们的开销随日志增长；压缩的含义由核心决定，再以纯写入的形式交给后端。

> [!quote]- 英文原文
> A store implements `SessionRepository` under one rule: the backend owns selection, the core owns interpretation. Filtering and windowing are the backend’s job, because their cost grows with the log; what a compaction means is decided in the core and handed to the backend as plain writes.

- **读取会把过滤器下推。** `findEvents(sessionId, filter)` 在查询中评估类型、合成标志与窗口。`EventFilter.apply(events)` 是以列表形式持有日志时的参考实现；存储无法表达的部分就用它。视图读取会取出最新边界指名的行以及从该边界起的行，再让 `EventFilter.apply` 投影、过滤并套用窗口。`lastN` 窗口会保持轮次完整，如[[Event Filtering#窗口保持轮次完整（Windows keep turns whole）|事件过滤器页面]]所述。

- **搜索也可以下推。** `searchEvents(sessionId, query)` 有一个默认实现：读取日志并运行 `EventQuery.apply(events)`。当存储能在自己的查询里匹配文本时就覆盖它，但要与参考实现保持一致：整个日志、仅消息事件、绝不含合成事件、最早的在最前。

- **事件只有一种持久化形状。** `SessionEventCodec` 把一个事件编码为它的类型、消息类型、文本与 JSON payload，并能解码回来。

- **压缩就是一次追加。** `appendEvents(sessionId, events, expectedVersion)` 用一次带版本校验的写入追加边界及其摘要事件，版本过期时返回 `false`。已有事件永不移动、改变或消失；`CompactionBoundary.project(log)` 是参考投影。

- **`findByMetadata` 是唯一的按范围查找**：每个存储都会为 `SessionAttributes.PRINCIPAL_NAME` 建立索引。

> [!quote]- 英文原文
> - **Reads push the filter down.** `findEvents(sessionId, filter)` evaluates the types, the synthetic flag and the window in the query. `EventFilter.apply(events)` is the reference implementation for a log held as a list; use it for what the store cannot express. A view read fetches the rows the newest boundary names plus the rows from the boundary on, and lets `EventFilter.apply` project, filter and window them. A `lastN` window keeps turns whole, as [[Event Filtering#窗口保持轮次完整（Windows keep turns whole）|the filter page]] describes.
>
> - **A search can be pushed down too.** `searchEvents(sessionId, query)` has a default that reads the log and runs `EventQuery.apply(events)`. Override it when the store can match text in its query, and agree with the reference: the whole log, message events only, never synthetic ones, oldest first.
>
> - **Events have one persisted shape.** `SessionEventCodec` encodes an event into its type, message type, text and JSON payload, and decodes it back.
>
> - **Compaction is an append.** `appendEvents(sessionId, events, expectedVersion)` appends the boundary and its summary events in one version-checked write and returns `false` on a stale version. Existing events never move, change or disappear; `CompactionBoundary.project(log)` is the reference projection.
>
> - **`findByMetadata` is the one scoped lookup**: every store indexes `SessionAttributes.PRINCIPAL_NAME`.

`spring-ai-test` 提供了 `AbstractSessionRepositoryContractTests`，也就是内存、H2、PostgreSQL、MySQL、MariaDB 与 SQL Server 各存储都要跑的那套测试。继承它并返回你的存储库：

> [!quote]- 英文原文
> `spring-ai-test` ships `AbstractSessionRepositoryContractTests`, the suite the in-memory, H2, PostgreSQL, MySQL, MariaDB and SQL Server repositories run. Extend it and return your repository:

```xml
<dependency>
    <groupId>org.springframework.ai</groupId>
    <artifactId>spring-ai-test</artifactId>
    <scope>test</scope>
</dependency>
```

```java
class MySessionRepositoryContractTests extends AbstractSessionRepositoryContractTests {

    @Override
    protected SessionRepository createRepository() {
        return new MySessionRepository(/* a fresh or emptied store */);
    }

}
```

它覆盖幂等追加、版本规则、并发创建下的 `saveIfAbsent`、过期清理、每一项过滤条件与窗口，以及每一条压缩规则：过期版本下的原子追加、被拒绝的 id，以及边界所定义的视图（跨越串联的多个边界）。

> [!quote]- 英文原文
> It covers idempotent append, the version rules, `saveIfAbsent` under concurrent creates, expiry cleanup, every filter criterion and window, and every compaction rule: an atomic append under a stale version, rejected ids, and the view a boundary defines, across chained boundaries.

---

**来源**：[JDBC Repository](https://docs.spring.io/spring-ai/reference/api/session/jdbc.html) · Spring AI 2.1.0 · 译于 2026-12-14
