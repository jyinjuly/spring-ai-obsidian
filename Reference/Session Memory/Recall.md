---
title: 召回
source: https://docs.spring.io/spring-ai/reference/api/session/recall.html
source_title: Recall
project: Spring AI
version: 2.1.0
layout: zh-fold
link_mode: auto
translated_at: 2026-12-14
---

# 召回（Recall）

> 阅读约定：正文以中文为主；每段之后的折叠块「英文原文」为对应英文原文，点击展开即可核对；表格、列表按整块折叠；代码保持原样。跨文档链接在目标笔记尚未翻译时指向原站对应小节；目标笔记翻译完成时，链接维护会自动把它回填成 vault 内深链。

压缩通过把较早的消息移出活动视图来保持提示词精简，但这些消息仍留在日志里。召回就是让它们重新被找到的办法：在会话的消息上做关键字搜索，既供你的代码使用，也通过一个工具供模型使用。

> [!quote]- 英文原文
> A compaction keeps the prompt small by taking older messages out of the active view. They stay in the log. Recall is how they are found again: a keyword search over the messages of a session, for your code and, through a tool, for the model.

## 在会话中搜索（Searching a session）

`SessionService.searchEvents(id, query)` 返回 `EventQuery` 找到的消息事件，最早的在最前，按页返回。

> [!quote]- 英文原文
> `SessionService.searchEvents(id, query)` returns the message events an `EventQuery` finds, oldest first, a page at a time.

```java
// The first page of the messages that contain "invoice", ignoring case
List<SessionEvent> found = sessionService.searchEvents(id, EventQuery.keyword("invoice"));

// Messages that contain both words, from the last week, second page of 20
EventQuery query = EventQuery.builder()
    .keywords("invoice", "refund")
    .matchMode(EventQuery.MatchMode.ALL)
    .since(Instant.now().minus(7, ChronoUnit.DAYS))
    .page(1)
    .pageSize(20)
    .build();
```

| 选项 | 含义 |
| --- | --- |
| `keywords` | 一个或多个关键字，最多 20 个，每个最多 200 个字符。消息文本中包含该关键字（忽略大小写）即为命中。关键字按文本处理：`%`、`_` 和 `[` 不是通配符。 |
| `matchMode` | `ANY`（默认）匹配包含其中任一关键字的消息；`ALL` 匹配包含全部关键字的消息。 |
| `messageTypes` | 要搜索的消息类型；默认搜索全部类型。 |
| `since` | 只返回该时刻（精确到微秒）及之后的事件。 |
| `page`、`pageSize` | 从 0 开始的命中页码及其大小，默认 10，最大 100。一次搜索在前 1000 个命中之内分页；超出该范围的页会被拒绝。 |

> [!quote]- 英文原文
> | Option | Meaning |
> | --- | --- |
> | `keywords` | One or more keywords, at most 20, each at most 200 characters. A keyword matches when the text of a message contains it, ignoring case. It is taken as text: `%`, `_` and `[` are not wildcards. |
> | `matchMode` | `ANY`, the default, matches a message that contains one of the keywords; `ALL` a message that contains every one. |
> | `messageTypes` | The message types to search; every type by default. |
> | `since` | Only events at or after this instant, to the microsecond. |
> | `page`, `pageSize` | The zero-based page of matches and its size, 10 by default and at most 100. A search pages within the first 1000 matches; a page beyond them is rejected. |

这些边界让单次搜索的开销有界：存储只从第一个命中读起，一直读到所请求的那一页。

> [!quote]- 英文原文
> The bounds keep the cost of one search bounded: a store reads the matches from the first one up to the page asked for.

搜索覆盖的范围，正是它与 [[Event Filtering|EventFilter]] 读取（服务于提示词的那种读取）的区别所在：

- **整个日志。** 搜索能找到被压缩覆盖过的事件。它不看活动视图。

- **只有消息，且按其文本。** 其他类型的事件不参与搜索。工具结果的数据不在消息文本里，因此搜不到。

- **绝不搜索合成事件。** 摘要重复的是日志中仍然保留着的内容。

- **只限一个会话。** 搜索绝不会读取另一个会话。要搜索某个用户的多个会话，先用 `findByMetadata(SessionAttributes.PRINCIPAL_NAME, name)` 列出它们，再逐个搜索。

- **ASCII 之外的字母取决于存储库。** ASCII 文本在任何地方都以相同方式匹配。至于其他文本，则由数据库按其排序规则（collation）决定：例如 MySQL 和 MariaDB 默认忽略变音符号，所以在它们那里 `cafe` 能搜到 `café`，而在 PostgreSQL 上则不能。数据库会对关键字和文本都做大小写折叠，因此一条消息总能命中它自己包含的词句。

> [!quote]- 英文原文
> What a search covers is the difference from an [[Event Filtering|EventFilter]] read, which serves the prompt:
>
> - **The whole log.** A search finds the events a compaction covered. It does not look at the active view.
>
> - **Messages only, by their text.** Events of other types are not searched. A tool result carries its data outside the message text, so it is not found.
>
> - **Never synthetic events.** A summary repeats what the log still holds.
>
> - **One session.** A search never reads another session. To search the sessions of one user, list them with `findByMetadata(SessionAttributes.PRINCIPAL_NAME, name)` and search each.
>
> - **Letters beyond ASCII follow the store.** ASCII text is matched the same way everywhere. For other text a database decides by its collation: MySQL and MariaDB, for example, ignore accents by default, so `cafe` finds `café` there and not on PostgreSQL. The database folds the case of both the keyword and the text, so a message always matches its own words.

`JdbcSessionRepository` 用 SQL 执行这次搜索。未实现该查询的存储库会读取会话的日志并在内存中匹配，这正是 `EventQuery.apply(events)` 所做的事。

> [!quote]- 英文原文
> `JdbcSessionRepository` runs the search in SQL. A repository that does not implement it reads the session’s log and matches in memory, which is what `EventQuery.apply(events)` does.

## conversation_search 工具（The conversation_search tool）

`SessionRecallTools` 把同样的搜索以一个工具的形式交给模型。当模型需要已经不在其上下文中的内容时，它会调用这个工具。

> [!quote]- 英文原文
> `SessionRecallTools` gives the model the same search as a tool. The model calls it when it needs something that is no longer in its context.

```java
ChatClient client = ChatClient.builder(chatModel)
    .defaultAdvisors(SessionAdvisors.builder(sessionService).build())
    .defaultTools(SessionRecallTools.builder(sessionService).build())
    .build();

String reply = client.prompt()
    .user(text)
    .advisors(SessionAdvisors.session(sessionId))
    .toolContext(Map.of(SessionRecallTools.SESSION_ID_CONTEXT_KEY, sessionId))   (1)
    .call()
    .content();
```

> [!note] 说明（对应代码标注 1）
> 工具从 tool context 中读取要搜索的会话。不是 `String` 的值（例如 `UUID`）按其文本处理。advisor 参数不会传到工具，所以会话 ID 被传了两次：一次给 advisor，一次给 tool context，两者使用的是同一个键。[[#给工具传入会话 ID（Giving the tool the session id）|给工具传入会话 ID]] 说明了如何只传一次。

> [!quote]- 英文原文
> The tool reads the session to search from the tool context. A value that is not a `String`, a `UUID` for example, is taken by its text. Advisor parameters do not reach a tool, so the session id is passed twice: to the advisors and to the tool context. Both use the same key. [[#给工具传入会话 ID（Giving the tool the session id）|Giving the tool the session id]] shows how to pass it once.

工具从模型接收以下参数：

| 参数 | 含义 |
| --- | --- |
| `query` | 一个或多个关键字，用逗号分隔。关键字是字面文本：`invoice, refund` 查找两个词，`invoice refund` 查找这个确切的短语。 |
| `match` | `any`（默认）或 `all`。其他值会得到一条错误文本。 |
| `page` | 命中的页码，从 0 开始。 |

> [!quote]- 英文原文
> The tool takes these arguments from the model:
>
> | Argument | Meaning |
> | --- | --- |
> | `query` | One or more keywords, separated by commas. A keyword is literal text: `invoice, refund` looks for two words, `invoice refund` for that exact phrase. |
> | `match` | `any`, the default, or `all`. Another value gets an error text. |
> | `page` | The page of matches, starting at 0. |

它把一页命中以 JSON 返回，最早的在最前：

> [!quote]- 英文原文
> It returns one page of matches as JSON, oldest first:

```json
{
  "results": [
    { "timestamp": "2026-11-11T09:30:00Z", "type": "user", "text": "Where is my invoice?" }
  ],
  "nextPage": 1
}
```

当页已满时才会出现 `nextPage`，表示可能还有更多命中，而搜索仍能读取那一页。没有命中时，工具回答 "No results found."；在后续页上则回答 "No more results."。超出上述边界的查询会得到一条错误文本，模型可以据此调整。

> [!quote]- 英文原文
> `nextPage` is there when the page is full, so more matches may follow, and the search can still read that page. Without a match the tool answers "No results found.", and "No more results." on a later page. A query beyond the bounds above gets an error text the model can act on.

两个 builder 选项限制单次调用放进提示词的内容量：

- `pageSize(n)`：每页的命中数，默认 10。

- `maxTextLength(n)`：单条结果文本的最大长度，默认 1000 个字符。更长的消息会被裁剪为围绕它包含的第一个关键字的摘录，裁剪处标以 `…`。没有这个限制，一次搜索就可能把压缩刚刚移出提示词的内容又放回去。

> [!quote]- 英文原文
> Two builder options bound what one call puts into the prompt:
>
> - `pageSize(n)`: the matches on a page, 10 by default.
>
> - `maxTextLength(n)`: the longest text of a result, 1000 characters by default. A longer message is cut to an excerpt around the first keyword it holds, with `…` where it was cut. Without this bound a search could put back into the prompt what a compaction took out.

搜索覆盖整个日志，当前轮次也包括在内，因此提出问题的这条消息本身也可能出现在它的命中里。

> [!quote]- 英文原文
> The search covers the whole log, the current turn included, so the message that asks the question can be among its own matches.

模型从不需要指明会话。工具只搜索 tool context 中的那个会话，别的不搜，而且只读。

> [!quote]- 英文原文
> The model never names the session. The tool searches the session of the tool context and nothing else, and it only reads.

## 给工具传入会话 ID（Giving the tool the session id）

工具需要会话 ID 出现在本次调用的 tool context 中。有两种方式把它放进去。

> [!quote]- 英文原文
> The tool needs the session id in the tool context of the call. There are two ways to put it there.

### 每次调用都传（Pass it on every call）

这是默认方式，如上面的示例所示：`toolContext(Map.of(SessionRecallTools.SESSION_ID_CONTEXT_KEY, sessionId))` 与 `advisors(SessionAdvisors.session(sessionId))` 并列。凡是你的代码没有放进去的内容，都不会进入 tool context。

> [!quote]- 英文原文
> This is the default, shown above: `toolContext(Map.of(SessionRecallTools.SESSION_ID_CONTEXT_KEY, sessionId))` next to `advisors(SessionAdvisors.session(sessionId))`. Nothing reaches the tool context that your code did not put there.

漏掉它的调用会以两种方式之一出错，而且只在模型决定搜索时才会发生：

- 若 tool context 中没有会话 ID，工具什么都搜不到，并告诉模型搜索不可用。

- 若完全没有 tool context，调用会以 `IllegalArgumentException` 失败：这种情况下 Spring AI 不会调用接受 `ToolContext` 的工具。

> [!quote]- 英文原文
> A call that leaves it out goes wrong in one of two ways, and only when the model decides to search:
>
> - With a tool context that does not hold the session id, the tool searches nothing and tells the model that the search is unavailable.
>
> - With no tool context at all, the call fails with an `IllegalArgumentException`: Spring AI does not call a tool that takes a `ToolContext` then.

### 让 turn advisor 来添加（Let the turn advisor add it）

使用 `sessionIdInToolContext(true)` 时，`SessionTurnAdvisor` 会把会话 ID 放进它所建议的每次调用的 tool context 中。这样会话 ID 只需传一次：

> [!quote]- 英文原文
> With `sessionIdInToolContext(true)` the `SessionTurnAdvisor` puts the session id into the tool context of every call it advises. The session id is then passed once:

```java
ChatClient client = ChatClient.builder(chatModel)
    .defaultAdvisors(SessionAdvisors.builder(sessionService)
        .sessionIdInToolContext(true)
        .build())
    .defaultTools(SessionRecallTools.builder(sessionService).build())
    .build();

String reply = client.prompt()
    .user(text)
    .advisors(SessionAdvisors.session(sessionId))
    .call()
    .content();
```

你的代码在 tool context 中设置的会话 ID 会保留，tool context 的其他条目也都会保留。该选项在 turn advisor 上，因此需要 `SessionAdvisors` 或你自己的 `SessionTurnAdvisor`；只靠 memory advisor 不会添加这个 ID。

> [!quote]- 英文原文
> A session id your code sets in the tool context stands, and the other entries of the tool context are kept. The option is on the turn advisor, so it needs `SessionAdvisors` or a `SessionTurnAdvisor` of your own; the memory advisor alone does not add the id.

它默认关闭，因为 tool context 并不专属于会话工具：它会传给本次调用的每一个工具。打开该选项会带来以下后果：

- **每个接受 `ToolContext` 的工具都能看到会话 ID**，不只是 `conversation_search`。

- **MCP 服务器会收到它。** Spring AI 会把 tool context 的条目作为工具调用的元数据发给 MCP 服务器。开启该选项后，模型调用的每个 MCP 工具都会把会话 ID 带到它的服务器。若要把它排除在外，请声明一个把该键去掉的 `ToolContextToMcpMetaConverter` bean：

- **接受 `ToolContext` 的工具不再因为缺少 tool context 而被拒绝。** 没有该选项时，若某次调用触达这样的工具却没有 tool context，Spring AI 会让它失败。开启后 tool context 永不为空，于是工具会运行，只是它拿到的上下文里只有会话 ID，工具可能期待的其他条目一个都没有。

> [!quote]- 英文原文
> It is off by default because the tool context is not private to the session tools. It goes to every tool of the call. Turning the option on has these consequences:
>
> - **Every tool that takes a `ToolContext` sees the session id**, not only `conversation_search`.
>
> - **MCP servers receive it.** Spring AI sends the entries of the tool context to an MCP server as the metadata of a tool call. With the option on, every MCP tool the model calls carries the session id to its server. To keep it out, declare a `ToolContextToMcpMetaConverter` bean that leaves the key out:
>
> - **A tool that takes a `ToolContext` is no longer refused for a missing tool context.** Without the option, Spring AI fails a call that reaches such a tool with no tool context. With it, the tool context is never empty, so the tool runs, with a context that holds the session id and none of the entries the tool may expect.

```java
@Bean
ToolContextToMcpMetaConverter toolContextToMcpMetaConverter() {
    ToolContextToMcpMetaConverter defaults = ToolContextToMcpMetaConverter.defaultConverter();
    return toolContext -> {
        Map<String, Object> meta = new HashMap<>(defaults.convert(toolContext));
        meta.remove(SessionRecallTools.SESSION_ID_CONTEXT_KEY);
        return meta;
    };
}
```

前两条后果对第一种方式同样适用——从你的代码把会话 ID 放进 tool context 那一刻起。区别在于，那里是由你的代码逐次调用自行决定的。

> [!quote]- 英文原文
> The first two consequences apply to the first way as well, from the moment your code puts the session id into the tool context. The difference is that there it is your code’s choice, call by call.

---

**来源**：[Recall](https://docs.spring.io/spring-ai/reference/api/session/recall.html) · Spring AI 2.1.0 · 译于 2026-12-14
