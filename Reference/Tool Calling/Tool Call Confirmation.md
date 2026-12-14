---
title: 工具调用确认
source: https://docs.spring.io/spring-ai/reference/api/tools/tool-call-confirmation.html
source_title: Tool Call Confirmation
project: Spring AI
version: 2.1.0
layout: zh-fold
link_mode: auto
translated_at: 2026-12-14
---

# 工具调用确认（Tool Call Confirmation）

> 阅读约定：正文以中文为主；每段之后的折叠块「英文原文」为对应英文原文，点击展开即可核对；表格、列表按整块折叠；代码保持原样。跨文档链接在目标笔记尚未翻译时指向原站对应小节；目标笔记翻译完成时，链接维护会自动把它回填成 vault 内深链。

有些工具不该仅仅因为模型要求就运行。订机票、删除文件、发送邮件，都是人可能希望先批准再执行的动作。Spring AI 允许你把这类工具标记为需要确认。当模型调用这样的工具时，工具调用循环会**暂停**：该回复中的任何工具调用都不会运行，回复会连同那些等待人做决定的调用一起回到你的应用。应用把它们展示给人，按人的决定运行回复中的调用，然后带着结果继续对话。

> [!quote]- 英文原文
> Some tools should not run just because the model asked for them. Booking a flight, deleting a file or sending an email are actions a person may want to approve first. Spring AI lets you mark such tools as needing confirmation. When the model calls one, the tool-calling loop _pauses_: no tool call of that reply runs, and the reply goes back to your application with the calls that wait for a decision. Your application shows them to a person, runs the reply’s calls as the person decided, and continues the conversation with the results.

循环在等待期间不保留任何东西：暂停就是一次普通的响应，恢复就是一次普通的请求。这让该特性在框架一侧保持无状态，只要你的应用自己保存着对话，它就能跨越重启。

> [!quote]- 英文原文
> The loop keeps nothing while it waits. The pause is an ordinary response, and the resumption is an ordinary request. This keeps the feature stateless on the framework side and lets it survive restarts, as long as your application keeps the conversation.

> [!note] 说明
> 工具调用确认自 Spring AI 2.1.0 起可用。

> [!quote]- 英文原文
> Tool call confirmation is available since Spring AI 2.1.0.

## 工作原理（How It Works）

确认检查位于 `ToolCallingManager` 中，也就是执行工具调用的那个组件。该管理器的每个调用方都会得到它，包括 `ToolCallingAdvisor` 的循环、自定义循环，以及[用户控制的执行](https://docs.spring.io/spring-ai/reference/api/tools.html#user-controlled-tool-execution)。

> [!quote]- 英文原文
> The confirmation check lives in the `ToolCallingManager`, the component that executes tool calls. Every caller of the manager gets it, including the `ToolCallingAdvisor` loop, custom loops and [user-controlled execution](https://docs.spring.io/spring-ai/reference/api/tools.html#user-controlled-tool-execution).

1. 模型回复一个或多个工具调用。

2. 在该回复的任何调用运行之前，管理器会询问它的 `ToolCallConfirmationPolicy`：哪些调用需要确认。

3. 若有调用需要确认，管理器抛出 `ToolCallConfirmationRequiredException`，该回复中的任何东西都不会运行。

4. `ToolCallingAdvisor` 捕获该异常，把回复返回给调用方，并在响应元数据中列出那些等待决定的调用的键。键通常就是调用的 id。

5. 你的应用为回复中的每个工具调用收集一个 `ToolCallDecision`：允许它，或用一条消息拒绝它。

6. 你的应用通过 `ToolCallingManager.executeToolCalls(prompt, reply, decisions)` 带着这些决定运行回复中的调用。被允许的调用会运行，被拒绝的调用则把该决定的消息作为结果回答给模型，而不是运行。

7. 你的应用把工具结果作为下一次请求发给模型，对话继续。

> [!quote]- 英文原文
> 1. The model replies with one or more tool calls.
>
> 2. Before any call of the reply runs, the manager asks its `ToolCallConfirmationPolicy` which calls need confirmation.
>
> 3. If any does, the manager throws `ToolCallConfirmationRequiredException`, and nothing of the reply runs.
>
> 4. `ToolCallingAdvisor` catches the exception and returns the reply to the caller, listing the keys of the calls that wait for a decision in the response metadata. A key is usually the call’s id.
>
> 5. Your application collects one `ToolCallDecision` per tool call of the reply: allow it, or deny it with a message.
>
> 6. Your application runs the reply’s calls with those decisions through `ToolCallingManager.executeToolCalls(prompt, reply, decisions)`. Allowed calls run, and a denied call answers the model with the decision’s message instead of running.
>
> 7. Your application sends the tool results to the model as its next request, and the conversation continues.

## 标记需要确认的工具（Marking Tools That Need Confirmation）

在默认策略下，一个工具是否要确认由它的元数据决定。对于 `@Tool` 方法，设置 `requiresConfirmation`：

> [!quote]- 英文原文
> With the default policy, a tool needs confirmation when its metadata says so. For a `@Tool` method, set `requiresConfirmation`:

```java
class BookingTools {

    @Tool(description = "Book a flight", requiresConfirmation = true)
    String bookFlight(String flightNumber) {
        return bookingService.book(flightNumber);
    }

    @Tool(description = "Get the status of a flight")
    String flightStatus(String flightNumber) {
        return bookingService.status(flightNumber);
    }

}
```

对于以编程方式构建的工具，在 `ToolMetadata` 上设置它：

> [!quote]- 英文原文
> For a programmatic tool, set it on the `ToolMetadata`:

```java
ToolCallback bookFlight = FunctionToolCallback.builder("bookFlight", bookingService::book)
    .description("Book a flight")
    .inputType(BookingRequest.class)
    .toolMetadata(ToolMetadata.builder().requiresConfirmation(true).build())
    .build();
```

`flightStatus` 的调用照常运行。一个同时请求 `flightStatus` 和 `bookFlight` 的回复会整体暂停，好让人在它的任何部分运行之前对整个回复作出决定。

> [!quote]- 英文原文
> Calls of `flightStatus` run as usual. A reply that asks for both `flightStatus` and `bookFlight` pauses as a whole, so that the person decides on the reply before any of it runs.

## 确认策略（Confirmation Policy）

`ToolCallConfirmationPolicy` 决定哪些调用需要确认。它会看到工具调用（含名称与参数），以及该调用将要使用的工具的元数据。

> [!quote]- 英文原文
> The `ToolCallConfirmationPolicy` decides which calls need confirmation. It sees the tool call, with its name and arguments, and the metadata of the tool the call would run with.

| 策略 | 需要确认的调用 |
| --- | --- |
| `ToolCallConfirmationPolicy.fromToolMetadata()` | 标记了 `requiresConfirmation` 的工具的调用。这是默认值。 |
| `ToolCallConfirmationPolicy.forTools("bookFlight", "cancelBooking")` | 指名工具的调用，无论它们的元数据怎么写。适用于你不拥有的工具，例如 MCP 工具。 |
| `ToolCallConfirmationPolicy.none()` | 没有调用。 |
| `policy.or(other)` | 两个策略中任一所指名的调用。 |

> [!quote]- 英文原文
> | Policy | Calls that need confirmation |
> | --- | --- |
> | `ToolCallConfirmationPolicy.fromToolMetadata()` | Calls of tools marked `requiresConfirmation`. This is the default. |
> | `ToolCallConfirmationPolicy.forTools("bookFlight", "cancelBooking")` | Calls of the named tools, whatever their metadata says. Useful for tools you do not own, such as MCP tools. |
> | `ToolCallConfirmationPolicy.none()` | No calls. |
> | `policy.or(other)` | Calls that either policy names. |

由于策略是函数式接口，它也可以查看参数：

> [!quote]- 英文原文
> Since the policy is a functional interface, it can also look at the arguments:

```java
ToolCallConfirmationPolicy expensiveTransfers = (toolCall, toolMetadata) ->
        toolCall.name().equals("transferMoney") && amountOf(toolCall.arguments()) > 1_000;
```

在 `ToolCallingManager` 上配置该策略，并把这个管理器传给工具调用 advisor：

> [!quote]- 英文原文
> Configure the policy on the `ToolCallingManager`, and pass that manager to the tool-calling advisor:

```java
ToolCallingManager toolCallingManager = ToolCallingManager.builder()
    .toolCallConfirmationPolicy(ToolCallConfirmationPolicy.fromToolMetadata()
        .or(ToolCallConfirmationPolicy.forTools("deleteFile")))
    .build();

ChatClient chatClient = ChatClient.builder(chatModel)
    .defaultAdvisors(ToolCallingAdvisor.builder().toolCallingManager(toolCallingManager).build())
    .defaultTools(new BookingTools())
    .build();
```

恢复时，用同一个管理器来执行这些决定。

> [!quote]- 英文原文
> Use the same manager to run the decisions when you resume.

### 在 Spring Boot 中（Spring Boot）

自动配置的 `ToolCallingManager` 默认遵循 `requiresConfirmation` 标志。`ChatClient` 与 Tool Search Tool 的自动配置都使用这个管理器，你的应用在恢复时也可以注入它来使用。

> [!quote]- 英文原文
> The auto-configured `ToolCallingManager` honors the `requiresConfirmation` flag by default. The `ChatClient` and the Tool Search Tool auto-configurations use that manager, and so can your application when it resumes, by injecting it.

用属性再指名一些工具，例如你无法加注解的工具，比如 MCP 工具：

> [!quote]- 英文原文
> Name further tools with a property, for example tools you cannot annotate, such as MCP tools:

```properties
spring.ai.tools.confirmation.tools=deleteFile,transferMoney
```

请使用模型看到的名称（含任何前缀），因为匹配不到任何工具的名称不会起作用。

> [!quote]- 英文原文
> Use the names the model sees, including any prefix, since a name that matches no tool has no effect.

对于要查看调用本身的规则，声明 `ToolCallConfirmationPolicy` bean：

> [!quote]- 英文原文
> For rules that look at the call itself, declare `ToolCallConfirmationPolicy` beans:

```java
@Bean
ToolCallConfirmationPolicy largeTransfers() {
    return (toolCall, toolMetadata) -> toolCall.name().equals("transferMoney")
            && amountOf(toolCall.arguments()) > 1_000;
}
```

自动配置会用 `or` 把该标志、该属性以及每个策略 bean 合并起来：只要其中任何一个认为需要确认，这个调用就需要确认。因此，一个属性或一个 bean 只能增加需要确认的调用，永远不能减少。唯一不再遵循 `requiresConfirmation` 标志的办法是显式禁用它，这会在启动时打印一条警告：

> [!quote]- 英文原文
> The auto-configuration combines the flag, the property and every policy bean with `or`: a call needs confirmation when any of them says so. A property or a bean can therefore only add calls that need confirmation, never remove them. The one way to stop honoring the `requiresConfirmation` flag is to disable it explicitly, which logs a warning at startup:

```properties
spring.ai.tools.confirmation.enabled=false
```

只应该在没人能做确认的场合这么做，例如测试或批处理任务。列出的工具与策略 bean 依然生效。

> [!quote]- 英文原文
> Do that only where nobody can confirm, such as tests or batch jobs. The listed tools and the policy beans still apply.

| 属性 | 说明 | 默认值 |
| --- | --- | --- |
| `spring.ai.tools.confirmation.enabled` | 标记了 `requiresConfirmation` 的工具，其调用是否需要人来确认。 | `true` |
| `spring.ai.tools.confirmation.tools` | 需要确认其调用的工具名，无论它们的元数据怎么写。 | — |

> [!quote]- 英文原文
> | Property | Description | Default |
> | --- | --- | --- |
> | `spring.ai.tools.confirmation.enabled` | Whether calls of tools marked `requiresConfirmation` need a person’s confirmation. | `true` |
> | `spring.ai.tools.confirmation.tools` | Names of tools whose calls need confirmation, whatever their metadata says. | — |

若要完全掌控策略，声明你自己的 `ToolCallingManager` bean，它会替换自动配置的那个。

> [!quote]- 英文原文
> To take full control of the policy, declare your own `ToolCallingManager` bean, which replaces the auto-configured one.

## 识别暂停的回复（Recognizing a Paused Reply）

暂停的回复是一个普通的 `ChatResponse`，其 assistant 消息里带着那些工具调用。`ToolCallDecisions.awaitingDecision(response)` 返回那些等待决定的调用的键；对其他任何响应则返回空列表。键通常就是调用的 id，见 [[#工具调用键（Tool Call Keys）|工具调用键]]。

> [!quote]- 英文原文
> A paused reply is a regular `ChatResponse` whose assistant message holds the tool calls. `ToolCallDecisions.awaitingDecision(response)` returns the keys of the calls that wait for a decision, and an empty list for any other response. A key is usually the call’s id, see [[#工具调用键（Tool Call Keys）|Tool Call Keys]].

```java
ChatResponse reply = chatClient.prompt()
    .user("Book flight VX205 for tomorrow")
    .call()
    .chatResponse();

List<String> awaiting = ToolCallDecisions.awaitingDecision(reply);
if (!awaiting.isEmpty()) {
    List<AssistantMessage.ToolCall> toolCalls = reply.getResult().getOutput().getToolCalls();
    // Show the calls, with their names and arguments, to the person
}
```

> [!note] 说明
> 用 `chatResponse()` 或 `chatClientResponse()` 读取回复。`content()` 返回的是暂停回复的文本（通常为空），不会给出循环已暂停的任何迹象。流式的 `content()` 则只是简单地结束。

> [!quote]- 英文原文
> Read the reply with `chatResponse()` or `chatClientResponse()`. `content()` returns the paused reply’s text, which is often empty, and gives no sign that the loop paused. A streamed `content()` simply ends.

这些键指名了需要确认的调用。但决定仍必须覆盖该回复的*每一个*调用，见 [[#决策（Decisions）|决策]]。

> [!quote]- 英文原文
> The keys name the calls that need confirmation. The decisions must still cover _every_ call of the reply, see [[#决策（Decisions）|Decisions]].

流式输出时，回复的文本照常流式发送，最后一个数据块（chunk）会带上那些工具调用与等待中的键。请检查最后一个数据块，因为聚合后的响应不携带这些键：

> [!quote]- 英文原文
> When streaming, the reply’s text streams as usual, and a last chunk carries the tool calls and the awaiting keys. Check the last chunk, since an aggregated response does not carry the keys:

```java
List<ChatResponse> chunks = chatClient.prompt()
    .user("Book flight VX205 for tomorrow")
    .stream()
    .chatResponse()
    .collectList()
    .block();

ChatResponse last = chunks.get(chunks.size() - 1);
List<String> awaiting = ToolCallDecisions.awaitingDecision(last);
```

最后一个数据块保留了回复的结束原因（finish reason），因此循环之外的 advisor 像往常一样能看到轮次的结束。

> [!quote]- 英文原文
> The last chunk keeps the reply’s finish reason, so advisors outside the loop see the end of the turn as usual.

### 工具调用键（Tool Call Keys）

决定通过键来指名回复中的调用。一个调用的键就是它的 id。有些模型提供商会返回不带 id 的工具调用，而一个回复也可能给两个调用相同的 id。这样的调用改用它在回复中的位置来指名：第一个调用是 `#0`，第二个是 `#1`，依此类推。

> [!quote]- 英文原文
> Decisions name the calls of a reply by key. A call’s key is its id. Some model providers return tool calls without ids, and a reply can give two calls the same id. Such a call is named by its position in the reply instead: `#0` for the first call, `#1` for the second, and so on.

`ToolCallDecisions.toolCallKeys(message)` 按 `message.getToolCalls()` 的顺序返回一个回复中各调用的键，因此你可以把每个调用与它的键一起展示：

> [!quote]- 英文原文
> `ToolCallDecisions.toolCallKeys(message)` returns the keys of a reply’s calls, in the order of `message.getToolCalls()`, so you can show each call next to its key:

```java
AssistantMessage message = reply.getResult().getOutput();
List<String> keys = ToolCallDecisions.toolCallKeys(message);
for (int i = 0; i < keys.size(); i++) {
    AssistantMessage.ToolCall toolCall = message.getToolCalls().get(i);
    // Show toolCall.name() and toolCall.arguments() for keys.get(i)
}
```

回复本身永远不会被改动：暂停的回复与工具结果都保留模型给出的 id。位置键取决于回复中工具调用的顺序，因此恢复时请使用当初存储的那个回复，让它的调用保持原有顺序。

> [!quote]- 英文原文
> The reply itself is never changed: the paused reply and the tool results carry the ids as the model gave them. A position key depends on the order of the reply’s tool calls, so resume with the reply as it was stored, with its calls in their original order.

## 决策（Decisions）

`ToolCallDecisions` 为暂停回复中的每个工具调用持有一个 `ToolCallDecision`：

> [!quote]- 英文原文
> `ToolCallDecisions` holds one `ToolCallDecision` per tool call of the paused reply:

```java
ToolCallDecisions decisions = ToolCallDecisions.of(
        ToolCallDecision.allow("call_1"),
        ToolCallDecision.deny("call_2"),
        ToolCallDecision.deny("call_3", "The user wants an aisle seat, ask again."));
```

- `allow(key)` 让该调用运行。

- `deny(key)` 用 `ToolCallDecision.DEFAULT_DENY_MESSAGE` 作为该调用的结果回答模型。

- `deny(key, message)` 用你的消息回答模型，好让它能作出反应，例如向用户提一个问题。

> [!quote]- 英文原文
> - `allow(key)` lets the call run.
>
> - `deny(key)` answers the model with `ToolCallDecision.DEFAULT_DENY_MESSAGE` as the call’s result.
>
> - `deny(key, message)` answers the model with your message, so it can react, for example by asking the user a question.

在任何东西运行之前，管理器会强制执行三条规则，违反其一就抛出 `IllegalArgumentException`：

> [!quote]- 英文原文
> The manager enforces three rules before anything runs, and throws `IllegalArgumentException` when one is broken:

- **回复中的每个调用都需要一个决定**，包括策略没有标记过的调用。恢复时不会再次询问策略，因此调用不会因为期间工具或策略发生变化而蒙混过关。

- **一个决定必须指名该回复中的某个调用。**

- **被允许的调用只会用提示词中携带的工具来运行。** 恢复过程绝不会退回去按名称解析工具。

> [!quote]- 英文原文
> - **Every call of the reply needs a decision**, including calls the policy did not flag. The policy is not consulted again on resumption, so a call cannot slip through because the tools or the policy changed in between.
>
> - **A decision must name a call of the reply.**
>
> - **An allowed call runs only with a tool the prompt carries.** The resumption never falls back to resolving a tool by name.

## 恢复对话（Resuming the Conversation）

带着模型当初回答所用的提示词（它携带工具）以及那个暂停的回复，把决定交给管理器执行。结果的对话历史以该回复结尾，并带有一个 `ToolResponseMessage`，其中每个调用对应一个结果，顺序与模型请求的顺序一致。

> [!quote]- 英文原文
> Run the decisions through the manager with the prompt the model answered, carrying the tools, and the paused reply. The result’s conversation history ends with the reply and a `ToolResponseMessage` holding one result per call, in the order the model asked for them.

如何继续，取决于由谁保存对话。

> [!quote]- 英文原文
> How you continue depends on who keeps the conversation.

### 由你的应用保存对话（Your Application Keeps the Conversation）

把对话作为提示词传入，并把整段历史发出去：

> [!quote]- 英文原文
> Pass the conversation as the prompt and send the whole history on:

```java
ToolCallingChatOptions options = ToolCallingChatOptions.builder()
    .toolCallbacks(ToolCallbacks.from(new BookingTools()))
    .build();

// The conversation the model answered with the paused reply
Prompt prompt = new Prompt(conversation, options);

ToolExecutionResult result = toolCallingManager.executeToolCalls(prompt, reply, decisions);

String answer = chatClient.prompt()
    .messages(result.conversationHistory())
    .call()
    .content();
```

提示词可以以暂停的回复本身结尾，那样历史中只保存它一次。

> [!quote]- 英文原文
> The prompt may end with the paused reply itself, the history then holds it once.

### 由聊天记忆 advisor 保存对话（A Chat Memory Advisor Keeps the Conversation）

> [!note] 说明
> `MessageChatMemoryAdvisor` 与 `ChatMemory` API 自 2.1.0 起已废弃，将在 3.0.0 移除，改用[会话记忆](https://docs.spring.io/spring-ai/reference/api/session.html)；参见[迁移到会话记忆](https://docs.spring.io/spring-ai/reference/api/chat-memory.html#chat-memory-migration)。

> [!quote]- 英文原文
> `MessageChatMemoryAdvisor` and the `ChatMemory` API are deprecated since 2.1.0, for removal in 3.0.0, in favor of [session memory](https://docs.spring.io/spring-ai/reference/api/session.html); see [Migrating to Session Memory](https://docs.spring.io/spring-ai/reference/api/chat-memory.html#chat-memory-migration).

记忆里已经持有用户消息与那个暂停的回复。只发送工具结果，也就是历史中的最后一条消息：

> [!quote]- 英文原文
> The memory already holds the user message and the paused reply. Send only the tool results, which are the last message of the history:

```java
ToolExecutionResult result = toolCallingManager.executeToolCalls(
        new Prompt(List.of(), options), reply, decisions);

List<Message> history = result.conversationHistory();

String answer = chatClient.prompt()
    .messages(history.get(history.size() - 1))
    .advisors(a -> a.param(MemoryAdvisor.CONVERSATION_ID, conversationId))
    .call()
    .content();
```

这在记忆 advisor 位于[循环之外](https://docs.spring.io/spring-ai/reference/api/tools.html#outside-the-loop)（默认）与[循环之内](https://docs.spring.io/spring-ai/reference/api/tools.html#inside-the-loop)两种情况下都成立。两种情况中，记忆最终都依次持有用户消息、带工具调用的回复、工具结果与最终答案，这正是模型提供商所期望的顺序。

> [!quote]- 英文原文
> This works with the memory advisor [outside the loop](https://docs.spring.io/spring-ai/reference/api/tools.html#outside-the-loop) (the default) and [inside the loop](https://docs.spring.io/spring-ai/reference/api/tools.html#inside-the-loop). In both cases the memory ends up with the user message, the reply with the tool calls, the tool results and the final answer, which is the order model providers expect.

### 包含多个回合的轮次（Turns With Several Rounds）

一个轮次可以在暂停之前先运行工具。例如模型先用一个不需要确认的工具查询航班，再用一个需要确认的工具请求预订。暂停的响应只携带那个暂停了的回复，不携带该轮次更早的回合：那些回合的工具调用与工具结果留在循环内部。

> [!quote]- 英文原文
> A turn can run tools before it pauses. For example, the model looks up a flight with an ungated tool, then asks to book it with a gated one. The paused response carries only the reply that paused, not the earlier rounds of the turn: their tool calls and tool results stay inside the loop.

这些回合最终落在哪里，取决于记忆 advisor 的放置位置：

> [!quote]- 英文原文
> Where those rounds end up depends on the memory advisor placement:

- **循环之外**（默认）时，记忆永远看不到它们。恢复后的请求在缺少更早结果的情况下到达模型，因此模型可能缺少它做出被暂停的那个调用所依据的信息。自己保存对话的应用也有同样的缺口，因为它只收到那个暂停的回复。

- **循环之内**时，记忆会在每个回合发生时把它存下来。恢复后的请求携带整个轮次，包括更早的工具调用与结果。

> [!quote]- 英文原文
> - **Outside the loop** (the default), the memory never sees them. The resumed request reaches the model without the earlier results, so the model may lack information it based the paused call on. An application that keeps the conversation itself has the same gap, since it receives only the paused reply.
>
> - **Inside the loop**, the memory stores every round as it happens. The resumed request carries the whole turn, including the earlier tool calls and results.

如果你的应用的轮次可能在某个需要确认的工具之前先运行工具，请把记忆 advisor 放在循环之内：

> [!quote]- 英文原文
> If the turns of your application can run tools before a gated one, place the memory advisor inside the loop:

```java
ChatClient chatClient = ChatClient.builder(chatModel)
    .defaultAdvisors(MessageChatMemoryAdvisor.builder(chatMemory)
        .order(ToolCallingAdvisor.DEFAULT_ORDER + 100)
        .build())
    .defaultTools(new BookingTools())
    .build();
```

这样自动注册的 `ToolCallingAdvisor` 就只转发每个回合的最新消息，把历史留给记忆。若你自行注册 `ToolCallingAdvisor`，请在其 builder 上调用 `disableInternalConversationHistory()`。恢复方式见 [[#由聊天记忆 advisor 保存对话（A Chat Memory Advisor Keeps the Conversation）|由聊天记忆 advisor 保存对话]]。在循环之内，记忆会保存工具调用与工具结果，因此请确认你的 `ChatMemoryRepository` 支持它们。参见[工具调用：循环之内](https://docs.spring.io/spring-ai/reference/api/tools.html#inside-the-loop)。

> [!quote]- 英文原文
> The auto-registered `ToolCallingAdvisor` then forwards only the newest message of each round and leaves the history to the memory. If you register the `ToolCallingAdvisor` yourself, call `disableInternalConversationHistory()` on its builder. Resume as shown in [[#由聊天记忆 advisor 保存对话（A Chat Memory Advisor Keeps the Conversation）|A Chat Memory Advisor Keeps the Conversation]]. Inside the loop, the memory stores tool calls and tool results, so check that your `ChatMemoryRepository` supports them. See [Tool Calling: Inside the Loop](https://docs.spring.io/spring-ai/reference/api/tools.html#inside-the-loop).

### 直接返回（Return Direct）

当回复中的每个调用都被允许，且每个被调用的工具都设置了 `returnDirect = true` 时，`result.returnDirect()` 为 `true`。此时工具结果就是答案，模型不需要看到它们。用 `ToolExecutionResult.buildGenerations(result)` 把它们转成供调用方使用的 generation。被拒绝的调用则总是把结果发回给模型。

> [!quote]- 英文原文
> When every call of the reply was allowed and every called tool has `returnDirect = true`, `result.returnDirect()` is `true`. The tool results are then the answer, and the model does not need to see them. Use `ToolExecutionResult.buildGenerations(result)` to turn them into generations for the caller. A denied call always sends the results back to the model.

### 工具调用上限（Tool Call Limits）

[工具调用上限](https://docs.spring.io/spring-ai/reference/api/tools.html#tool-call-limits)作用于被允许的调用。恢复时，管理器统计它在提示词中找到的当前轮次的调用数，因此不含该轮次更早回合的提示词会数到更少的调用。上限被突破时，管理器把 `ToolCallLimitExceededException` 抛给你的应用，因为此时没有循环可以把它变成一条回复。

> [!quote]- 英文原文
> [Tool call limits](https://docs.spring.io/spring-ai/reference/api/tools.html#tool-call-limits) apply to the allowed calls. On resumption the manager counts the calls of the current turn that it finds in the prompt, so a prompt without the turn’s earlier rounds counts fewer calls. When a limit is exceeded, the manager throws `ToolCallLimitExceededException` to your application, since there is no loop to turn it into a reply.

## 安全注意事项（Security Considerations）

管理器会用它拿到的参数运行你所给回复中的工具调用。**请从最终用户无法改动的存储中读取暂停的回复**：你自己的对话存储、聊天记忆，或会话日志。绝不要从客户端请求中取它。能编辑该回复的客户端可以用任意参数运行任意工具，并自行批准该调用。

> [!quote]- 英文原文
> The manager runs the tool calls of the reply you give it, with their arguments. **Read the paused reply from storage the end user cannot change**: your own conversation store, a chat memory, or a session log. Never take it from a client request. A client that can edit the reply can run any tool with any arguments, and approve the call itself.

框架不做这些事：

> [!quote]- 英文原文
> The framework does not:

- **认证批准者。** 检查做决定的人是否有权批准该调用，是你应用的职责。

- **防止重放。** 把同一组决定运行两次就会把工具运行两次。请让恢复过程幂等，或记录某个暂停已被处理过。

- **清洗拒绝消息。** 拒绝消息会作为工具结果发给模型。请把它当作来自决定提供者的模型输入来对待。

> [!quote]- 英文原文
> - **Authenticate the approver.** Checking that the person who decides may approve the call is your application’s job.
>
> - **Prevent replays.** Running the same decisions twice runs the tools twice. Make the resumption idempotent, or record that a pause was resolved.
>
> - **Sanitize deny messages.** A deny message goes to the model as a tool result. Treat it as model input from whoever provides the decision.

## 被放弃的暂停（Abandoned Pauses）

如果人始终没有做决定，聊天记忆里就会留下一个带工具调用、却没有工具结果的回复。多数模型提供商在下一次请求时会拒绝这样的对话。在为一个存在未决暂停的对话接受新输入之前，请先处理该暂停，例如用 "The user moved on." 这样的消息拒绝它的全部调用。

> [!quote]- 英文原文
> If the person never decides, a chat memory holds a reply with tool calls but no tool results. Most model providers reject such a conversation on the next request. Before you accept new input for a conversation with a pending pause, resolve the pause, for example by denying all its calls with a message such as "The user moved on.".

使用[[ChatClient Integration#工具调用完整性（Tool-call integrity）|会话记忆]]时，`SessionTurnAdvisor` 会在下一轮开始时用一个中性的 "No result was recorded for this tool call." 应答未决暂停的那些调用，因此即使你不处理该暂停，对话也仍然有效。当模型应当得知人已经拒绝时，请自行拒绝那些调用。一旦接受了新输入，就不要再恢复那个暂停。

> [!quote]- 英文原文
> With [[ChatClient Integration#工具调用完整性（Tool-call integrity）|session memory]], the `SessionTurnAdvisor` answers the calls of a pending pause when the next turn starts, with a neutral "No result was recorded for this tool call.", so the conversation stays valid if you do not resolve the pause. Deny the calls yourself when the model should learn that the person declined. After new input was accepted, do not resume that pause.

## 工具搜索工具（Tool Search Tool）

工具调用确认可与 [Tool Search Tool](https://docs.spring.io/spring-ai/reference/api/tools/tool-search-tool.html) 一起工作。搜索所揭示的工具会带上它们的元数据，因此一个被揭示出来、标记了 `requiresConfirmation` 的工具会像其他工具一样让循环暂停。恢复时使用的提示词要携带你完整的工具集，也就是你在 `ChatClient` 上配置的同一套。

> [!quote]- 英文原文
> Tool call confirmation works with the [Tool Search Tool](https://docs.spring.io/spring-ai/reference/api/tools/tool-search-tool.html). Tools the search discloses carry their metadata, so a disclosed tool marked `requiresConfirmation` pauses the loop like any other. Resume with a prompt that carries your full tool set, the same one you configured on the `ChatClient`.

与任何[[#包含多个回合的轮次（Turns With Several Rounds）|包含多个回合的轮次]]一样，循环只返回那个暂停的回复，不返回它之前的搜索回合。当记忆 advisor 位于[循环之内](https://docs.spring.io/spring-ai/reference/api/tools.html#inside-the-loop)时，记忆会保留这些回合，被揭示的工具在恢复之后也会再次提供。否则模型只会再次看到搜索工具，并在需要另一个工具时重新搜索。

> [!quote]- 英文原文
> The loop returns only the paused reply, not the search rounds before it, as for any [[#包含多个回合的轮次（Turns With Several Rounds）|turn with several rounds]]. With the memory advisor [inside the loop](https://docs.spring.io/spring-ai/reference/api/tools.html#inside-the-loop), the memory keeps those rounds, and the disclosed tools are offered again after the resumption. Otherwise the model sees only the search tool again and searches anew if it needs another tool.

## 自定义工具调用管理器（Custom Tool Calling Managers）

`ToolCallingManager.executeToolCalls(Prompt, ChatResponse, ToolCallDecisions)` 是一个默认方法，会抛出 `UnsupportedOperationException`。委托给 `DefaultToolCallingManager` 的自定义管理器也应委托这个方法，正如 `GoogleGenAiToolCallingManager` 所做的那样。

> [!quote]- 英文原文
> `ToolCallingManager.executeToolCalls(Prompt, ChatResponse, ToolCallDecisions)` is a default method that throws `UnsupportedOperationException`. A custom manager that delegates to `DefaultToolCallingManager` should delegate this method too, as `GoogleGenAiToolCallingManager` does.

## 另见（See Also）

- [工具调用：用户控制的执行](https://docs.spring.io/spring-ai/reference/api/tools.html#user-controlled-tool-execution) —— 由你自己驱动整个循环

- [ToolCallingAdvisor](https://docs.spring.io/spring-ai/reference/api/tools/tool-calling-advisor.html) —— 会暂停的那个循环

- [工具调用：记忆与工具循环](https://docs.spring.io/spring-ai/reference/api/tools.html#memory-and-the-tool-loop) —— 记忆 advisor 的放置位置

- [Tool Search Tool](https://docs.spring.io/spring-ai/reference/api/tools/tool-search-tool.html) —— 渐进式工具揭示

> [!quote]- 英文原文
> - [Tool Calling: User-Controlled Tool Execution](https://docs.spring.io/spring-ai/reference/api/tools.html#user-controlled-tool-execution) — driving the whole loop yourself
>
> - [ToolCallingAdvisor](https://docs.spring.io/spring-ai/reference/api/tools/tool-calling-advisor.html) — the loop that pauses
>
> - [Tool Calling: Memory and the Tool Loop](https://docs.spring.io/spring-ai/reference/api/tools.html#memory-and-the-tool-loop) — memory advisor placement
>
> - [Tool Search Tool](https://docs.spring.io/spring-ai/reference/api/tools/tool-search-tool.html) — progressive tool disclosure

---

**来源**：[Tool Call Confirmation](https://docs.spring.io/spring-ai/reference/api/tools/tool-call-confirmation.html) · Spring AI 2.1.0 · 译于 2026-12-14
