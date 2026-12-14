---
title: 工具搜索工具
source: https://docs.spring.io/spring-ai/reference/api/tools/tool-search-tool.html
source_title: Tool Search Tool
project: Spring AI
version: 2.1.0
layout: zh-fold
link_mode: auto
translated_at: 2026-12-14
---

# 工具搜索工具（Tool Search Tool）

> 阅读约定：正文以中文为主；每段之后的折叠块「英文原文」为对应英文原文，点击展开即可核对；表格、列表按整块折叠；代码保持原样。跨文档链接在目标笔记尚未翻译时指向原站对应小节；目标笔记翻译完成时，链接维护会自动把它回填成 vault 内深链。

随着 AI agent 连接越来越多的服务——Slack、GitHub、Jira、MCP 服务器——工具库会迅速膨胀。一个典型的多服务器配置在对话开始之前就能轻松聚合出 50 多个工具，消耗 **55,000 多个 token**。当模型面对 30 多个名称相似的工具时，工具选择的准确率也会下降。

> [!quote]- 英文原文
> As AI agents connect to more services — Slack, GitHub, Jira, MCP servers — tool libraries grow rapidly. A typical multi-server setup can easily aggregate 50+ tools consuming **55,000+ tokens** before any conversation starts. Tool selection accuracy also degrades when models face 30+ similarly-named tools.

`ToolSearchToolCallingAdvisor` 用一个**渐进式工具揭示**（progressive tool disclosure）模式的实现替换默认的 `ToolCallingAdvisor`，从而解决这个问题：工具定义按需逐步暴露给模型，而不是一开始就全部发送。跨 OpenAI、Anthropic 与 Gemini 的基准测试显示，在保留对大型工具目录访问能力的同时 **token 减少 34–64%**——测量方法与结果见 [Smart Tool Selection 博客文章](https://spring.io/blog/2025/12/11/spring-ai-tool-search-tools-tzolov)。

> [!quote]- 英文原文
> `ToolSearchToolCallingAdvisor` solves this by replacing the default `ToolCallingAdvisor` with an implementation of the **progressive tool disclosure** pattern: tool definitions are exposed to the model incrementally, on demand, rather than sent upfront. Benchmarks across OpenAI, Anthropic, and Gemini show **34–64% token reduction** while maintaining access to large tool catalogs — see the [Smart Tool Selection blog post](https://spring.io/blog/2025/12/11/spring-ai-tool-search-tools-tzolov) for measurements and methodology.

本页是该 advisor、它的 `ToolIndex` 策略、配置以及 Spring Boot 自动配置的参考。关于这个 advisor 在更广的工具调用架构中的概念位置，参见[[Tool Calling#扩展到数百个工具（Scaling to Hundreds of Tools）|扩展到数百个工具]]。

> [!quote]- 英文原文
> This page is the reference for the advisor, its `ToolIndex` strategies, configuration, and Spring Boot auto-configuration. For the conceptual placement of this advisor in the broader tool calling architecture, see [[Tool Calling#扩展到数百个工具（Scaling to Hundreds of Tools）|Scaling to Hundreds of Tools]].

## 工作原理（How It Works）

![工具搜索工具的调用流程](<assets/Tool Search Tool 01.png>)

*图 1 — 工具搜索工具的调用流程（Tool Search Tool Calling Flow）*

`ToolSearchToolCallingAdvisor` 扩展 `ToolCallingAdvisor`，并重写循环的初始化钩子与每次迭代的钩子。运行时流程：

1. **索引**——在会话开始时，所有已注册的工具都被索引到配置的 `ToolIndex` 中。**不会向模型发送任何工具定义。**

2. **首次请求**——发给 LLM 的第一个请求只包含内置的 `toolSearchTool` 定义。

3. **发现调用**——当模型需要某项能力时，它用自然语言查询调用 `toolSearchTool`。

4. **搜索与展开**——`ToolIndex` 找到匹配的工具；它们的定义被追加到对话中，供下一次迭代使用。

5. **工具调用**——模型此时已具备相关定义，发出一个普通的工具调用。

6. **工具执行**——`ToolCallingManager` 执行被发现的工具并返回其结果。

7. **响应**——模型使用工具结果给出最终答案。

> [!quote]- 英文原文
> `ToolSearchToolCallingAdvisor` extends `ToolCallingAdvisor` and overrides the loop’s initialization and per-iteration hooks. The runtime flow:
>
> 1. **Indexing** — at session start, all registered tools are indexed in the configured `ToolIndex`. **No tool definitions are sent to the model.**
>
> 2. **Initial request** — the first request to the LLM contains only the built-in `toolSearchTool` definition.
>
> 3. **Discovery call** — when the model needs a capability, it calls `toolSearchTool` with a natural-language query.
>
> 4. **Search & expand** — the `ToolIndex` finds matching tools; their definitions are appended to the conversation for the next iteration.
>
> 5. **Tool invocation** — the model, now equipped with the relevant definition, issues a normal tool call.
>
> 6. **Tool execution** — `ToolCallingManager` executes the discovered tool and returns its result.
>
> 7. **Response** — the model produces the final answer using the tool result.

被索引的工具集以会话为范围（见[[#会话作用域（Session Scoping）|会话作用域]]）；并发的对话拥有相互隔离的索引。

> [!quote]- 英文原文
> The indexed tool set is scoped per session (see [[#会话作用域（Session Scoping）|Session Scoping]]); concurrent conversations have isolated indexes.

## 适用场景（When to Use）

**适合使用：**

- 在 `ChatClient` 中注册了 10 个以上的工具。

- 工具定义在每个请求中消耗超过 10K token。

- 聚合后的工具目录很大的多服务器 MCP 配置。

- 在大型工具集下出现工具选择准确率问题的迹象。

> [!quote]- 英文原文
> **Good fit:**
>
> - 10+ tools registered with the `ChatClient`.
>
> - Tool definitions consuming more than 10K tokens per request.
>
> - Multi-server MCP setups where the aggregated tool catalog is large.
>
> - Symptoms of tool-selection accuracy issues with large tool sets.

**出现以下情况时，请继续使用默认的 `ToolCallingAdvisor`：**

- 你的工具库很小（少于 10 个工具）。

- 所有工具在每次会话中都会被频繁使用。

- 工具定义非常紧凑（搜索的往返开销会超过省下的 token）。

> [!quote]- 英文原文
> **Stick with the default `ToolCallingAdvisor` when:**
>
> - Your tool library is small (under 10 tools).
>
> - All tools are frequently used in every session.
>
> - Tool definitions are very compact (the search round-trips would outweigh the token savings).

## 安装（Installation）

使用 Spring Boot starter 是最简单的配置方式（包含 Lucene 与自动配置）：

> [!quote]- 英文原文
> Use the Spring Boot starter for the simplest setup (includes Lucene and auto-configuration):

**Maven**

```xml
<dependency>
    <groupId>org.springframework.ai</groupId>
    <artifactId>spring-ai-starter-tool-search-advisor</artifactId>
</dependency>
```

**Gradle**

```gradle
dependencies {
    implementation 'org.springframework.ai:spring-ai-starter-tool-search-advisor'
}
```

或者直接使用该库进行手动配置：

> [!quote]- 英文原文
> Or use the library directly for manual configuration:

**Maven**

```xml
<dependency>
    <groupId>org.springframework.ai</groupId>
    <artifactId>spring-ai-tool-search-advisor</artifactId>
</dependency>
```

**Gradle**

```gradle
dependencies {
    implementation 'org.springframework.ai:spring-ai-tool-search-advisor'
}
```

## 快速开始（Quick Start）

最快的路径是自动配置——见下文的[[#Spring Boot 自动配置（Spring Boot Auto-Configuration）|Spring Boot 自动配置]]。手动装配时：

> [!quote]- 英文原文
> The fastest path is the auto-configuration — see [[#Spring Boot 自动配置（Spring Boot Auto-Configuration）|Spring Boot Auto-Configuration]] below. For manual wiring:

```java
// 1. Configure a ToolIndex (semantic, keyword, or regex)
@Bean
ToolIndex toolIndex(VectorStore vectorStore) {
    return new VectorToolIndex(vectorStore);
}

// 2. Build the advisor
var toolSearchAdvisor = ToolSearchToolCallingAdvisor.builder()
    .toolIndex(toolIndex)
    .maxResults(5)
    .build();

// 3. Register with ChatClient — tools are indexed but NOT sent to the LLM up front
ChatClient chatClient = ChatClient.builder(chatModel)
    .defaultTools(new MyTools())
    .defaultAdvisors(toolSearchAdvisor)
    .build();

// 4. Make a request — supply a session ID via the advisor context
String answer = chatClient.prompt("Help me plan what to wear today in Amsterdam")
    .advisors(a -> a.param(MemoryAdvisor.CONVERSATION_ID, "user-42-session"))
    .call()
    .content();
```

## 会话作用域（Session Scoping）

`ToolSearchToolCallingAdvisor` **按会话**索引工具。会话 ID 决定一个请求能看到哪个工具索引——这带来了多租户与多对话的隔离。

> [!quote]- 英文原文
> `ToolSearchToolCallingAdvisor` indexes tools **per session**. The session ID determines which tool index a request sees — this enables multi-tenant and multi-conversation isolation.

调用方必须在每个请求中提供会话 ID。默认情况下，advisor 从 advisor 上下文中以 `MemoryAdvisor.CONVERSATION_ID` 为键读取会话 ID：

> [!quote]- 英文原文
> The caller must supply a session ID with every request. By default the advisor reads the session ID from the advisor context under the `MemoryAdvisor.CONVERSATION_ID` key:

```java
chatClient.prompt()
    .advisors(a -> a.param(MemoryAdvisor.CONVERSATION_ID, "user-42-session"))
    .user("...")
    .call()
    .content();
```

如果你的应用已经用另一个键传递会话标识——例如 `tenantId` 或 `userId`——可以通过 `sessionIdKeyName(…)`（或相应的属性）更改查找所用的键：

> [!quote]- 英文原文
> If your application already passes a session identifier under a different key — for example `tenantId` or `userId` — change the lookup key via `sessionIdKeyName(…)` (or the corresponding property):

```java
var advisor = ToolSearchToolCallingAdvisor.builder()
    .toolIndex(toolIndex)
    .sessionIdKeyName("tenantId")
    .build();
```

> [!note] 说明
> 如果 memory advisor 已经配置了会话 ID（配合 `SessionAdvisors` 的标准做法，或已废弃的 `MessageChatMemoryAdvisor`），同一个键已经在上下文中——得益于 memory 的配置，你“免费”获得了会话作用域。

> [!quote]- 英文原文
> If memory advisors are configured with conversation IDs (the standard pattern with `SessionAdvisors`, or the deprecated `MessageChatMemoryAdvisor`), the same key is already in the context — you get session scoping "for free" by virtue of the memory setup.

## 搜索策略（Search Strategies）

`ToolIndex` 接口抽象了搜索实现。开箱提供四种策略：

| 策略 | 实现 | 适用场景 |
| --- | --- | --- |
| **语义（Semantic）** | `VectorToolIndex` | 自然语言查询、模糊匹配、新颖措辞——适用于调用方描述自己的需求而非指名工具的场景 |
| **关键字（Keyword）** | `LuceneToolIndex` | 精确词项匹配、快速检索、已知词汇 |
| **正则（Regex）** | `RegexToolIndex` | 工具名模式（如 `get_*_data`）；轻量、无额外依赖的默认实现 |
| **决策（Decision）** | `DecisionToolIndex` | 从自然语言请求中挑出合适的工具，并在都不适用时什么都不返回；需要一个 `DecisionModel` |

> [!quote]- 英文原文
> The `ToolIndex` interface abstracts the search implementation. Four strategies are provided out of the box:
>
> | Strategy | Implementation | Best for |
> | --- | --- | --- |
> | **Semantic** | `VectorToolIndex` | Natural-language queries, fuzzy matching, novel phrasings — when callers describe what they need rather than naming the tool |
> | **Keyword** | `LuceneToolIndex` | Exact-term matching, fast retrieval, known vocabulary |
> | **Regex** | `RegexToolIndex` | Tool name patterns (e.g. `get_*_data`); lightweight default with no dependencies |
> | **Decision** | `DecisionToolIndex` | Picking the right tool from natural-language requests and declining when none applies; needs a `DecisionModel` |

### 语义索引（VectorToolIndex (Semantic)）

使用基于嵌入的相似度搜索。当调用方用自然语言描述自己的需求时最合适。

> [!quote]- 英文原文
> Uses embedding-based similarity search. Best when callers describe what they need in natural language.

```java
@Bean
ToolIndex vectorToolIndex(VectorStore vectorStore) {
    return new VectorToolIndex(vectorStore);
}
```

需要一个 `VectorStore` bean（例如通过 `spring-ai-starter-vector-store-pgvector`）。工具名与描述在索引时被嵌入；来自 `toolSearchTool` 的查询会被嵌入，并返回前 K 个匹配。

> [!quote]- 英文原文
> Requires a `VectorStore` bean (e.g. via `spring-ai-starter-vector-store-pgvector`). Tool name and description are embedded on indexing; queries from `toolSearchTool` are embedded and the top-K matches are returned.

### 关键字索引（LuceneToolIndex (Keyword)）

使用 Apache Lucene 进行基于关键字的搜索。速度快，不需要嵌入模型。

> [!quote]- 英文原文
> Uses Apache Lucene for keyword-based search. Fast, no embedding model required.

```java
@Bean
ToolIndex luceneToolIndex() {
    return new LuceneToolIndex();          // default minimum score 0.25
    // return new LuceneToolIndex(0.4f);   // custom minimum score threshold
}
```

低于最低分阈值的匹配会被静默丢弃。提高阈值可以更具选择性；降低阈值则更宽松。

> [!quote]- 英文原文
> Hits below the minimum score threshold are silently dropped. Raise the threshold to be more selective; lower it to be more permissive.

### 正则索引（RegexToolIndex (Pattern)）

用正则表达式对工具名做模式匹配。当工具名遵循严格的命名约定时很有用（例如 `get_*`、`**_database_**`）。不引入任何额外依赖。

> [!quote]- 英文原文
> Uses regex pattern matching against tool names. Useful when tool names follow a strict naming convention (e.g. `get_*`, `**_database_**`). Zero additional dependencies.

```java
@Bean
ToolIndex regexToolIndex() {
    return new RegexToolIndex();
}
```

在没有显式配置 `tool-index-type` 时，这是默认索引。

> [!quote]- 英文原文
> The default index when no explicit `tool-index-type` is configured.

### 决策索引（DecisionToolIndex (Decision)）

使用[决策模型](https://docs.spring.io/spring-ai/reference/api/decision.html)挑选符合请求的工具，而不是匹配关键字或嵌入。当请求与工具描述几乎没有共同词汇时，或者当“返回空”胜过“返回错误的工具”时，这是最佳选择。

> [!quote]- 英文原文
> Uses a [decision model](https://docs.spring.io/spring-ai/reference/api/decision.html) to pick the tool that fits the request, instead of matching keywords or embeddings. Best when requests share few words with the tool descriptions, or when returning no tool is better than returning the wrong one.

关键字索引与向量索引总是返回最接近的匹配，即使没有任何工具能处理该请求。`DecisionToolIndex` 可以什么都不返回。每次搜索中，它都在一次调用里向模型提两个问题：

- 哪个工具最符合请求？

- 到底有没有任何工具符合该请求？

> [!quote]- 英文原文
> Keyword and vector indexes always return their closest matches, even when none of the tools can handle the request. `DecisionToolIndex` can return nothing. For each search, it asks the model two questions in a single call:
>
> - Which tool best fits the request?
>
> - Does any of the tools fit the request at all?

如果模型对第二个答案的置信度低于适用性阈值，搜索就不返回任何工具。

> [!quote]- 英文原文
> If the model’s confidence in the second answer is below the applicability threshold, the search returns no tools.

```java
@Bean
ToolIndex decisionToolIndex(DecisionModel decisionModel) {
    return DecisionToolIndex.builder(decisionModel)
            .applicabilityThreshold(0.5)   // how confident the model must be that some tool fits
            .minimumRelevance(0.0)         // drop tools with a lower probability
            .build();
}
```

| 构建器方法 | 默认值 | 说明 |
| --- | --- | --- |
| `applicabilityThreshold(double)` | `0.5` | 模型必须有多确信至少有一个工具适用。低于该值时，不返回任何工具。当调用错误的工具比什么都不调用更糟时，提高该值。 |
| `minimumRelevance(double)` | `0.0` | 工具被返回所需的最低概率。为零时，模型给出大于零概率的每个工具都会被返回。 |
| `options(DecisionOptions)` | 模型的默认值 | 每次调用模型时随请求发送的选项，例如模型名。 |

> [!quote]- 英文原文
> | Builder method | Default | Description |
> | --- | --- | --- |
> | `applicabilityThreshold(double)` | `0.5` | How confident the model must be that at least one tool fits. Below this, no tools are returned. Raise it when calling the wrong tool is worse than calling none. |
> | `minimumRelevance(double)` | `0.0` | Lowest probability a tool needs to be returned. At zero, every tool the model gave a probability above zero is returned. |
> | `options(DecisionOptions)` | the model’s defaults | Options sent with every call to the model, such as the model name. |

每个返回的工具都带着模型给它的概率作为 `relevanceScore()`。模型选出的工具排在最前，除非其概率低于 `minimumRelevance` 否则总会返回。其余工具按概率排序，只返回概率大于零的那些。因此一个明确的请求常常返回少于 `maxResults`（默认为十）的工具。

> [!quote]- 英文原文
> Each returned tool has the probability the model gave it as its `relevanceScore()`. The tool the model picked comes first, and is returned unless its probability is below `minimumRelevance`. The other tools follow in order of probability, and only those with a probability above zero are returned. So a clear-cut request often returns fewer tools than `maxResults`, which defaults to ten.

例如，“bill Acme Corp for last month” 能找到 `createInvoice`，尽管它与该工具没有一个词相同；而 “what is the capital of Peru” 不返回任何工具。

> [!quote]- 英文原文
> For example, "bill Acme Corp for last month" finds `createInvoice` even though it shares no word with the tool, and "what is the capital of Peru" returns no tools.

还有几点需要了解：

- 请求上的 `categoryFilter` 会把搜索限制在名称或描述中包含它的工具上，当没有工具匹配时它会被忽略。

- 会话中只有一个工具时，只会询问模型这个工具是否适用，该概率即成为它的分数。

- 未知或空的会话不调用模型，直接返回空。

- 如果模型拒绝回答，则不返回任何工具。

> [!quote]- 英文原文
> A few more things to know:
>
> - A `categoryFilter` on the request limits the search to tools whose name or description contains it, and is ignored when no tool matches.
>
> - When the session has only one tool, the model is asked only whether that tool fits, and that probability becomes its score.
>
> - An unknown or empty session returns no tools without calling the model.
>
> - If the model refuses to answer, no tools are returned.

会话中的所有工具在每次搜索时都会发给模型。这对几十个工具是可行的，但每增加一个工具，提示词就会增长。对于数百个工具，先用更便宜的索引（例如 `VectorToolIndex`）缩小候选，再让 `DecisionToolIndex` 从中挑选。

> [!quote]- 英文原文
> All the tools in the session are sent to the model on every search. This works well for tens of tools, but the prompt grows with each tool you add. For hundreds of tools, shortlist them first with a cheaper index, such as `VectorToolIndex`, and let `DecisionToolIndex` choose from the shortlist.

## 配置（Configuration）

`ToolSearchToolCallingAdvisor.Builder` 扩展 `ToolCallingAdvisor.Builder`，并增加搜索专用的选项。继承来的设置见 [[ToolCallingAdvisor#构建器选项（Builder Options）|ToolCallingAdvisor 构建器选项]]。

> [!quote]- 英文原文
> `ToolSearchToolCallingAdvisor.Builder` extends `ToolCallingAdvisor.Builder` and adds search-specific options. See [[ToolCallingAdvisor#构建器选项（Builder Options）|ToolCallingAdvisor Builder Options]] for inherited settings.

| 选项 | 说明 | 默认值 |
| --- | --- | --- |
| `toolIndex(ToolIndex)` | 要使用的搜索实现。 | **必需** |
| `maxResults(Integer)` | 每次 `toolSearchTool` 调用返回的最大工具引用数。为 `null` 时由 LLM 决定（内置工具描述提示为 5）。 | `null` |
| `systemMessageSuffix(String)` | 追加到系统消息的自定义提示词后缀，用来指示模型如何使用 `toolSearchTool`。 | 内置模板（见 `DEFAULT_SYSTEM_PROMPT_SUFFIX.md`） |
| `referenceToolNameAccumulation(boolean)` | 为 `true` 时，此前所有 `toolSearchTool` 调用中发现的工具名会被累积并注入；为 `false` 时，只使用最近一个轮次的结果（含该轮次内所有并行的 `toolSearchTool` 调用）。 | `true` |
| `sessionIdKeyName(String)` | 用于查找对话/会话 ID 的 advisor 上下文键。 | `MemoryAdvisor.CONVERSATION_ID` |
| `evictionStrategy(ToolIndexEvictionStrategy)` | 决定何时释放会话的工具索引。见[[#索引淘汰（Index Eviction）]]。 | `LruEvictionStrategy(1000)` |

> [!quote]- 英文原文
> | Option | Description | Default |
> | --- | --- | --- |
> | `toolIndex(ToolIndex)` | The search implementation to use. | **Required** |
> | `maxResults(Integer)` | Maximum tool references returned per `toolSearchTool` call. When `null`, the LLM decides (the built-in tool description hints at 5). | `null` |
> | `systemMessageSuffix(String)` | Custom prompt suffix appended to the system message to instruct the model on how to use `toolSearchTool`. | Built-in template (see `DEFAULT_SYSTEM_PROMPT_SUFFIX.md`) |
> | `referenceToolNameAccumulation(boolean)` | When `true`, tool names discovered across all prior `toolSearchTool` calls are accumulated and injected. When `false`, only the results from the most recent turn are used (including all parallel `toolSearchTool` calls within that turn). | `true` |
> | `sessionIdKeyName(String)` | Advisor context key used to look up the conversation/session ID. | `MemoryAdvisor.CONVERSATION_ID` |
> | `evictionStrategy(ToolIndexEvictionStrategy)` | Determines when session tool indexes are freed. See [[#索引淘汰（Index Eviction）]]. | `LruEvictionStrategy(1000)` |

## ToolIndex API

`ToolIndex` 接口及其伴随类型（`ToolSearchRequest`、`ToolSearchResponse`、`ToolReference`）位于 `spring-ai-tool-search-tool` 模块的 `org.springframework.ai.tool.toolsearch` 包下。内置实现（`LuceneToolIndex`、`VectorToolIndex`、`RegexToolIndex`）也在该模块中。

> [!quote]- 英文原文
> The `ToolIndex` interface and its companion types (`ToolSearchRequest`, `ToolSearchResponse`, `ToolReference`) live in the `spring-ai-tool-search-tool` module under `org.springframework.ai.tool.toolsearch`. The built-in implementations (`LuceneToolIndex`, `VectorToolIndex`, `RegexToolIndex`) are also in this module.

```xml
<dependency>
    <groupId>org.springframework.ai</groupId>
    <artifactId>spring-ai-tool-search-tool</artifactId>
</dependency>
```

```java
public interface ToolIndex {

    void indexTool(String sessionId, ToolReference toolReference);

    /** Default implementation loops over indexTool. */
    void indexTools(String sessionId, List<ToolReference> toolReferences);

    ToolSearchResponse search(ToolSearchRequest request);

    void clearIndex(String sessionId);
}
```

每个操作都以 `sessionId` 为范围。当你需要自定义搜索策略时——例如带基于角色的过滤的数据库目录，或带缓存的远程工具注册表——直接实现 `ToolIndex`。

> [!quote]- 英文原文
> Every operation is scoped by `sessionId`. Implement `ToolIndex` directly when you need a custom search strategy — for example, a database-backed catalog with role-based filtering, or a cached remote tool registry.

## 索引淘汰（Index Eviction）

按会话的工具索引会占用内存。`ToolIndexEvictionStrategy` 决定何时释放它们。

> [!quote]- 英文原文
> Per-session tool indexes consume memory. The `ToolIndexEvictionStrategy` decides when to free them.

默认情况下（`LruEvictionStrategy(1000)`），最多保留 1,000 个活跃会话，超过上限后淘汰最近最少使用的会话。调用 `advisor.evictSession(sessionId)` 可以提前释放某个会话（例如在登出时）。

> [!quote]- 英文原文
> By default (`LruEvictionStrategy(1000)`), up to 1,000 active sessions are retained and the least-recently-used session is evicted once the cap is exceeded. Call `advisor.evictSession(sessionId)` to release a session eagerly (e.g. on logout).

淘汰在每次请求时惰性评估——不需要后台线程。

> [!quote]- 英文原文
> Eviction is evaluated lazily on each request — no background thread is required.

内置提供五种策略：

| 策略 | 行为 |
| --- | --- |
| `LruEvictionStrategy(maxSessions)`（**默认**） | 活跃会话数超过 `maxSessions` 后，淘汰最近最少使用的会话。 |
| `NeverEvictStrategy.INSTANCE` | 从不自动淘汰；索引会一直保留，直到显式调用 `evictSession()`。 |
| `AlwaysEvictStrategy.INSTANCE` | 在每次请求之前清空会话的索引，强制每个轮次都完整重建索引。适用于测试，或工具集每次请求都会变化的场景。 |
| `TtlEvictionStrategy(duration)` | 淘汰最后访问时间超过给定 TTL 的会话。 |
| `CompositeEvictionStrategy(strategies…)` | 委托给多个策略；只要**任一**策略要求淘汰，该会话就被淘汰。 |

> [!quote]- 英文原文
> Five built-in strategies are provided:
>
> | Strategy | Behavior |
> | --- | --- |
> | `LruEvictionStrategy(maxSessions)` (**default**) | Evicts the least-recently-used session once the number of active sessions exceeds `maxSessions`. |
> | `NeverEvictStrategy.INSTANCE` | Never evicts automatically; indexes persist until `evictSession()` is called explicitly. |
> | `AlwaysEvictStrategy.INSTANCE` | Clears a session’s index before every request, forcing a full re-index each turn. Useful for testing or when tool sets change every request. |
> | `TtlEvictionStrategy(duration)` | Evicts sessions whose last-access time exceeds the given TTL. |
> | `CompositeEvictionStrategy(strategies…)` | Delegates to multiple strategies; evicts a session if **any** delegate requests it. |

```java
// Default: LRU cap of 1000 sessions — no configuration needed
var advisor = ToolSearchToolCallingAdvisor.builder()
    .toolIndex(toolIndex)
    .build();

// Never evict — manage session lifetime yourself
var advisor = ToolSearchToolCallingAdvisor.builder()
    .toolIndex(toolIndex)
    .evictionStrategy(NeverEvictStrategy.INSTANCE)
    .build();

// Always evict — re-index every request (useful for testing)
var advisor = ToolSearchToolCallingAdvisor.builder()
    .toolIndex(toolIndex)
    .evictionStrategy(AlwaysEvictStrategy.INSTANCE)
    .build();

// LRU with custom cap
var advisor = ToolSearchToolCallingAdvisor.builder()
    .toolIndex(toolIndex)
    .evictionStrategy(new LruEvictionStrategy(200))
    .build();

// Evict sessions idle for more than 30 minutes
var advisor = ToolSearchToolCallingAdvisor.builder()
    .toolIndex(toolIndex)
    .evictionStrategy(new TtlEvictionStrategy(Duration.ofMinutes(30)))
    .build();

// Combine: TTL + LRU cap
var advisor = ToolSearchToolCallingAdvisor.builder()
    .toolIndex(toolIndex)
    .evictionStrategy(new CompositeEvictionStrategy(
        new TtlEvictionStrategy(Duration.ofMinutes(30)),
        new LruEvictionStrategy(200)))
    .build();
```

## Spring Boot 自动配置（Spring Boot Auto-Configuration）

`spring-ai-starter-tool-search-advisor` starter 提供零样板代码的配置。用一个属性即可启用：

> [!quote]- 英文原文
> The `spring-ai-starter-tool-search-advisor` starter provides zero-boilerplate setup. Enable it with a single property:

```properties
spring.ai.chat.client.tool-search-advisor.enabled=true
```

启用后，自动配置会：

- 注册一个 `ToolSearchToolCallingAdvisor.Builder` bean，其类型为 `ToolCallingAdvisor.Builder<?>`。得益于默认 builder 上的 `@ConditionalOnMissingBean` 保护，它会透明地替换默认的 `ToolCallingAdvisor`——你的 `ChatClient` 无需任何代码改动。底层机制见[[Tool Calling#自动配置集成（Auto-Configuration Integration）|自定义 ToolAdvisor：自动配置集成]]。

- 自动注册一个 `ToolIndex` bean，除非你的应用显式声明了一个。

> [!quote]- 英文原文
> When enabled, the auto-configuration:
>
> - Registers a `ToolSearchToolCallingAdvisor.Builder` bean typed as `ToolCallingAdvisor.Builder<?>`. This transparently replaces the default `ToolCallingAdvisor` thanks to the `@ConditionalOnMissingBean` guard on the default builder — no code changes to your `ChatClient` are needed. See [[Tool Calling#自动配置集成（Auto-Configuration Integration）|Custom ToolAdvisor: Auto-Configuration Integration]] for the underlying mechanism.
>
> - Auto-registers a `ToolIndex` bean unless your application declares one explicitly.

### ToolIndex 自动选择（ToolIndex Auto-Selection）

设置 `spring.ai.chat.client.tool-search-advisor.tool-index-type` 来选择实现：

| 值 | 实现 | 要求 |
| --- | --- | --- |
| `regex`（**默认**） | `RegexToolIndex` | 无额外依赖 |
| `lucene` | `LuceneToolIndex` | classpath 上有 `org.apache.lucene:lucene-core`（starter 已内置） |
| `vector` | `VectorToolIndex` | 应用上下文中有一个 `VectorStore` bean |
| `decision` | `DecisionToolIndex` | 应用上下文中有一个 `DecisionModel` bean |

> [!quote]- 英文原文
> Set `spring.ai.chat.client.tool-search-advisor.tool-index-type` to select the implementation:
>
> | Value | Implementation | Requirements |
> | --- | --- | --- |
> | `regex` (**default**) | `RegexToolIndex` | No additional dependencies |
> | `lucene` | `LuceneToolIndex` | `org.apache.lucene:lucene-core` on the classpath (bundled in the starter) |
> | `vector` | `VectorToolIndex` | A `VectorStore` bean in the application context |
> | `decision` | `DecisionToolIndex` | A `DecisionModel` bean in the application context |

应用声明的自定义 `ToolIndex` bean 始终优先——`@ConditionalOnMissingBean` 会跳过自动配置的那个。

> [!quote]- 英文原文
> A custom `ToolIndex` bean declared by the application always takes precedence — `@ConditionalOnMissingBean` skips the auto-configured one.

### 配置属性参考（Configuration Properties Reference）

| 属性 | 说明 | 默认值 |
| --- | --- | --- |
| `spring.ai.chat.client.tool-search-advisor.enabled` | 启用该 advisor。为 `true` 时替换默认的 `ToolCallingAdvisor`。 | `false` |
| `spring.ai.chat.client.tool-search-advisor.tool-index-type` | `ToolIndex` 实现：`regex`、`lucene`、`vector` 或 `decision`。 | `regex` |
| `spring.ai.chat.client.tool-search-advisor.max-results` | 每次搜索调用返回的最大工具引用数。`null` 使用内置默认值。 | `null` |
| `spring.ai.chat.client.tool-search-advisor.system-message-suffix` | 追加到系统消息的自定义提示词后缀。`null` 使用内置模板。 | `null` |
| `spring.ai.chat.client.tool-search-advisor.reference-tool-name-accumulation` | 为 `true` 时累积所有搜索轮次中的工具名；为 `false` 时只保留最近一个轮次（含该轮次内的所有并行调用）。 | `true` |
| `spring.ai.chat.client.tool-search-advisor.session-id-key-name` | 携带对话/会话 ID 的 advisor 上下文键。 | `chat_memory_conversation_id` |
| `spring.ai.chat.client.tool-search-advisor.advisor-order` | 该 advisor 在 advisor 链中的位置。 | `HIGHEST_PRECEDENCE + 300` |
| `spring.ai.chat.client.tool-search-advisor.eviction.lru-max-sessions` | LRU 淘汰策略保留的最大活跃会话数。 | `1000` |
| `spring.ai.chat.client.tool-search-advisor.eviction.ttl` | 空闲会话的 TTL。设置后使用 LRU+TTL 的组合策略。接受 `java.time.Duration` 字符串（如 `30m`、`1h`）。 | `null` |
| `spring.ai.chat.client.tool-search-advisor.lucene.min-score-threshold` | 匹配被纳入所需的最低 Lucene 分数。适用于 `tool-index-type=lucene`。 | `0.25` |
| `spring.ai.chat.client.tool-search-advisor.decision.applicability-threshold` | 在返回任何工具之前，决策模型必须有多确信至少有一个工具适用。适用于 `tool-index-type=decision`。 | `0.5` |
| `spring.ai.chat.client.tool-search-advisor.decision.minimum-relevance` | 工具被返回所需的最低概率。适用于 `tool-index-type=decision`。 | `0.0` |

> [!quote]- 英文原文
> | Property | Description | Default |
> | --- | --- | --- |
> | `spring.ai.chat.client.tool-search-advisor.enabled` | Enable the advisor. Replaces the default `ToolCallingAdvisor` when `true`. | `false` |
> | `spring.ai.chat.client.tool-search-advisor.tool-index-type` | `ToolIndex` implementation: `regex`, `lucene`, `vector`, or `decision`. | `regex` |
> | `spring.ai.chat.client.tool-search-advisor.max-results` | Maximum tool references returned per search call. `null` uses the built-in default. | `null` |
> | `spring.ai.chat.client.tool-search-advisor.system-message-suffix` | Custom prompt suffix appended to the system message. `null` uses the built-in template. | `null` |
> | `spring.ai.chat.client.tool-search-advisor.reference-tool-name-accumulation` | When `true`, accumulate tool names across all search turns; when `false`, keep only the most recent turn (all parallel calls within it included). | `true` |
> | `spring.ai.chat.client.tool-search-advisor.session-id-key-name` | Advisor context key that carries the conversation/session ID. | `chat_memory_conversation_id` |
> | `spring.ai.chat.client.tool-search-advisor.advisor-order` | Position of this advisor in the advisor chain. | `HIGHEST_PRECEDENCE + 300` |
> | `spring.ai.chat.client.tool-search-advisor.eviction.lru-max-sessions` | Maximum active sessions retained by the LRU eviction strategy. | `1000` |
> | `spring.ai.chat.client.tool-search-advisor.eviction.ttl` | TTL for idle sessions. When set, a composite LRU+TTL strategy is used. Accepts a `java.time.Duration` string (e.g. `30m`, `1h`). | `null` |
> | `spring.ai.chat.client.tool-search-advisor.lucene.min-score-threshold` | Minimum Lucene score for a hit to be included. Applies when `tool-index-type=lucene`. | `0.25` |
> | `spring.ai.chat.client.tool-search-advisor.decision.applicability-threshold` | How confident the decision model must be that at least one tool fits before any tool is returned. Applies when `tool-index-type=decision`. | `0.5` |
> | `spring.ai.chat.client.tool-search-advisor.decision.minimum-relevance` | Lowest probability a tool needs to be returned. Applies when `tool-index-type=decision`. | `0.0` |

### 示例配置（Example Configurations）

**带自定义阈值与 TTL 淘汰的 Lucene：**

> [!quote]- 英文原文
> **Lucene with custom threshold and TTL eviction:**

```properties
spring.ai.chat.client.tool-search-advisor.enabled=true
spring.ai.chat.client.tool-search-advisor.tool-index-type=lucene
spring.ai.chat.client.tool-search-advisor.lucene.min-score-threshold=0.4
spring.ai.chat.client.tool-search-advisor.eviction.ttl=30m
```

**向量搜索（需要一个 `VectorStore` bean）：**

> [!quote]- 英文原文
> **Vector search (requires a `VectorStore` bean):**

```properties
spring.ai.chat.client.tool-search-advisor.enabled=true
spring.ai.chat.client.tool-search-advisor.tool-index-type=vector
```

**只在模型确信有工具适用时才返回工具的决策索引（需要一个 `DecisionModel` bean）：**

> [!quote]- 英文原文
> **Decision index that returns tools only when the model is confident one fits (requires a `DecisionModel` bean):**

```properties
spring.ai.chat.client.tool-search-advisor.enabled=true
spring.ai.chat.client.tool-search-advisor.tool-index-type=decision
spring.ai.chat.client.tool-search-advisor.decision.applicability-threshold=0.7
```

**多租户部署的自定义会话 ID 键：**

> [!quote]- 英文原文
> **Custom session-ID key for a multi-tenant deployment:**

```properties
spring.ai.chat.client.tool-search-advisor.enabled=true
spring.ai.chat.client.tool-search-advisor.tool-index-type=vector
spring.ai.chat.client.tool-search-advisor.session-id-key-name=tenantId
```

## 另见（See Also）

- [[Tool Calling#扩展到数百个工具（Scaling to Hundreds of Tools）|工具调用：扩展到数百个工具]] —— 概念概览

- [[ToolCallingAdvisor]] —— 基类与继承来的构建器选项

- [[Tool Call Confirmation#工具搜索工具（Tool Search Tool）|工具调用确认：工具搜索工具]] —— 对需要人确认的被揭示工具暂停

- [Smart Tool Selection：34–64% 的 token 节省](https://spring.io/blog/2025/12/11/spring-ai-tool-search-tools-tzolov)（2025 年 12 月）—— 基准测试与方法

- [动态工具发现指南](https://docs.spring.io/spring-ai/reference/guides/dynamic-tool-search.html) —— 完整示例

> [!quote]- 英文原文
> - [[Tool Calling#扩展到数百个工具（Scaling to Hundreds of Tools）|Tool Calling: Scaling to Hundreds of Tools]] — conceptual overview
>
> - [[ToolCallingAdvisor]] — the base class and inherited builder options
>
> - [[Tool Call Confirmation#工具搜索工具（Tool Search Tool）|Tool Call Confirmation: Tool Search Tool]] — pausing on disclosed tools that need a person’s confirmation
>
> - [Smart Tool Selection: 34–64% Token Savings](https://spring.io/blog/2025/12/11/spring-ai-tool-search-tools-tzolov) (Dec 2025) — benchmarks and methodology
>
> - [Dynamic Tool Discovery guide](https://docs.spring.io/spring-ai/reference/guides/dynamic-tool-search.html) — worked example

---

**来源**：[Tool Search Tool](https://docs.spring.io/spring-ai/reference/api/tools/tool-search-tool.html) · Spring AI 2.1.0 · 译于 2026-12-14
