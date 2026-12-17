---
title: 递归 advisor
source: https://docs.spring.io/spring-ai/reference/api/advisors-recursive.html
source_title: Recursive Advisors
project: Spring AI
version: 2.1.0
layout: zh-fold
link_mode: auto
translated_at: 2026-12-17
---

# 递归 advisor（Recursive Advisors）

## 什么是递归 advisor？（What is a Recursive Advisor?）

![递归 advisor](<assets/Recursive Advisors 01.png>)

*图 1 — 递归 advisor（Advisors Recursive）*

递归 advisor（recursive advisor）是一类特殊的 advisor：它可以多次循环穿过下游 advisor 链。当你需要反复调用 LLM 直到某个条件满足时，这种模式很有用，例如：

> [!quote]- 英文原文
> Recursive advisors are a special type of advisor that can loop through the downstream advisor chain multiple times. This pattern is useful when you need to repeatedly call the LLM until a certain condition is met, such as:

- 循环执行工具调用，直到不再需要调用工具。

- 校验结构化输出，校验失败时重试。

- 实现对请求做修改的评估逻辑。

- 实现对请求做修改的重试逻辑。

> [!quote]- 英文原文
> - Executing tool calls in a loop until no more tools need to be called
>
> - Validating structured output and retrying if validation fails
>
> - Implementing evaluation logic with modifications to the request
>
> - Implementing retry logic with modifications to the request

`CallAdvisorChain.copy(CallAdvisor after)` 方法是支撑递归 advisor 模式的关键工具。它会新建一条 advisor 链，其中只包含原链里排在指定 advisor 之后的那些 advisor，并允许递归 advisor 按需调用这条子链。这种做法确保了：

> [!quote]- 英文原文
> The `CallAdvisorChain.copy(CallAdvisor after)` method is the key utility that enables recursive advisor patterns. It creates a new advisor chain that contains only the advisors that come after the specified advisor in the original chain and allows the recursive advisor to call this sub-chain as needed. This approach ensures that:

- 递归 advisor 可以循环穿过链中剩余的 advisor。

- 链中的其他 advisor 能够观察到并拦截每一次迭代。

- advisor 链维持正确的顺序与可观测性。

- 递归 advisor 不会重新执行排在它之前的 advisor。

> [!quote]- 英文原文
> - The recursive advisor can loop through the remaining advisors in the chain
>
> - Other advisors in the chain can observe and intercept each iteration
>
> - The advisor chain maintains proper ordering and observability
>
> - The recursive advisor doesn’t re-execute advisors that came before it

## 内置的递归 advisor（Built-in Recursive Advisors）

Spring AI 自带两个内置的递归 advisor，展示了这一模式。

> [!quote]- 英文原文
> Spring AI ships two built-in recursive advisors that demonstrate this pattern.

### ToolCallingAdvisor

`ToolCallingAdvisor` 把工具调用循环作为 advisor 链的一部分来实现，而不是依赖每个 `ChatModel` 的内部执行。只要存在工具，它就会被 `DefaultChatClient` 自动注册，也是 `ChatClient` 驱动带工具增强对话的默认机制。

> [!quote]- 英文原文
> `ToolCallingAdvisor` implements the tool calling loop as part of the advisor chain rather than relying on per-`ChatModel` internal execution. It is auto-registered by `DefaultChatClient` whenever tools are present and is the default mechanism through which `ChatClient` drives tool-augmented conversations.

要点：

- 循环穿过 advisor 链，直到 `ToolExecutionEligibilityChecker` 报告不再有工具调用。

- 使用 `callAdvisorChain.copy(this)` 为递归调用创建子链——其他 advisor 可以观察并拦截每一次迭代。

- 支持 return-direct：当某个工具的结果带 `returnDirect = true` 时，advisor 跳出循环，把工具结果直接返回给调用方，不再发回给 LLM。

- 实现 `ToolAdvisor` 标记接口，`DefaultChatClient` 用它强制单工具 advisor 不变式——自定义子类会作为替换品透明地注册。

- 在循环的每一次迭代中累积 token 用量，因此最终的 `ChatResponse` 报告所有模型调用的累计用量，而不仅仅是最后一次（参见[多步流程中的累计用量](https://docs.spring.io/spring-ai/reference/api/usage-handling.html#_cumulative_usage_across_multi_step_flows)）。

> [!quote]- 英文原文
> Highlights:
>
> - Loops through the advisor chain until the `ToolExecutionEligibilityChecker` reports no more tool calls.
>
> - Uses `callAdvisorChain.copy(this)` to create a sub-chain for recursive calls — other advisors can observe and intercept every iteration.
>
> - Supports return-direct: when a tool’s result has `returnDirect = true`, the advisor breaks the loop and returns the tool result to the caller without sending it back to the LLM.
>
> - Implements the `ToolAdvisor` marker interface, which `DefaultChatClient` uses to enforce the single-tool-advisor invariant — custom subclasses register transparently as replacements.
>
> - Accumulates token usage across every iteration of the loop, so the final `ChatResponse` reports the cumulative usage of all model calls rather than only the last one (see [Cumulative Usage Across Multi-Step Flows](https://docs.spring.io/spring-ai/reference/api/usage-handling.html#_cumulative_usage_across_multi_step_flows)).

简短示例：

> [!quote]- 英文原文
> Short example:

```java
var toolCallingAdvisor = ToolCallingAdvisor.builder()
    .toolCallingManager(toolCallingManager)
    .advisorOrder(BaseAdvisor.HIGHEST_PRECEDENCE + 300)
    .build();

var chatClient = ChatClient.builder(chatModel)
    .defaultAdvisors(toolCallingAdvisor)
    .build();
```

完整的 builder API、钩子方法、配置选项、与 memory-advisor 的排序交互、用户控制执行模式以及自定义子类的扩展模式，见 [[ToolCallingAdvisor|ToolCallingAdvisor]]。

> [!quote]- 英文原文
> For the full builder API, hook methods, configuration options, memory-advisor ordering interactions, user-controlled execution patterns, and the custom-subclass extension pattern, see [[ToolCallingAdvisor|ToolCallingAdvisor]].

关于工具循环如何融入更广的工具调用架构的概念性概览，见[[Tool Calling#工具调用循环（The Tool Calling Loop）|工具调用：工具调用循环]]。

> [!quote]- 英文原文
> For the conceptual overview of how the tool loop fits into the broader tool calling architecture, see [[Tool Calling#工具调用循环（The Tool Calling Loop）|Tool Calling: The Tool Calling Loop]].

关于一个使用 `ToolCallingAdvisor` 扩展钩子来实现渐进式工具揭示的具体子类，见 [[Tool Search Tool|工具搜索工具]]。

> [!quote]- 英文原文
> For a concrete subclass that uses `ToolCallingAdvisor`’s extension hooks to implement progressive tool disclosure, see [[Tool Search Tool|Tool Search Tool]].

### StructuredOutputValidationAdvisor

`StructuredOutputValidationAdvisor` 依据 JSON schema 校验结构化 JSON 输出，若校验失败则重试该调用，最多重试可配置的次数。

> [!quote]- 英文原文
> `StructuredOutputValidationAdvisor` validates the structured JSON output against a JSON schema and retries the call if validation fails, up to a configurable number of attempts.

主要特性：

- 从期望的输出类型推导出 JSON schema，或接受预先提供的 schema 字符串。

- 依据 schema 校验 LLM 的响应。

- 校验失败时重试调用（默认最多 3 次）。

- 重试时在提示词中附加校验错误信息，帮助模型自我修正。

- 使用 `callAdvisorChain.copy(this)` 为递归调用创建子链。

- 在每一次校验尝试中累积 token 用量，因此返回的 `ChatResponse` 报告所有重试的累计用量，而不仅仅是最后一次尝试（参见[多步流程中的累计用量](https://docs.spring.io/spring-ai/reference/api/usage-handling.html#_cumulative_usage_across_multi_step_flows)）。

- 可选支持自定义的 `JsonMapper`。

> [!quote]- 英文原文
> Key features:
>
> - Derives a JSON schema from the expected output type, or accepts a pre-supplied schema string.
>
> - Validates the LLM response against the schema.
>
> - Retries the call when validation fails (default: up to 3 attempts).
>
> - Augments the prompt with the validation error message on retry attempts to help the model self-correct.
>
> - Uses `callAdvisorChain.copy(this)` to create a sub-chain for recursive calls.
>
> - Accumulates token usage across every validation attempt, so the returned `ChatResponse` reports the cumulative usage of all retries rather than only the final attempt (see [Cumulative Usage Across Multi-Step Flows](https://docs.spring.io/spring-ai/reference/api/usage-handling.html#_cumulative_usage_across_multi_step_flows)).
>
> - Optionally supports a custom `JsonMapper`.

该 advisor 可以通过 `outputType`（自动推导 schema）或 `outputJsonSchema`（预先提供的 schema 字符串）配置；这两个选项互斥。

> [!quote]- 英文原文
> The advisor can be configured via `outputType` (schema derived automatically) or `outputJsonSchema` (pre-supplied schema string); the two options are mutually exclusive.

使用 `outputType` 的示例：

> [!quote]- 英文原文
> Example with `outputType`:

```java
var validationAdvisor = StructuredOutputValidationAdvisor.builder()
    .outputType(MyResponseType.class)
    .maxRepeatAttempts(3)
    .build();

var chatClient = ChatClient.builder(chatModel)
    .defaultAdvisors(validationAdvisor)
    .build();
```

使用预先提供的 JSON schema 的示例：

> [!quote]- 英文原文
> Example with a pre-supplied JSON schema:

```java
var validationAdvisor = StructuredOutputValidationAdvisor.builder()
    .outputJsonSchema(myConverter.getJsonSchema())
    .build();
```

或者，无需手动配置 advisor，直接在 `entity()` 调用上通过 `EntityParamSpec` consumer 启用 schema 校验：

> [!quote]- 英文原文
> Alternatively, enable schema validation directly on an `entity()` call without configuring the advisor manually, via the `EntityParamSpec` consumer:

```java
ActorFilms actorFilms = chatClient.prompt()
    .user("Generate the filmography for a random actor.")
    .call()
    .entity(ActorFilms.class, spec -> spec.validateSchema());
```

高层用法见 [Schema Validation & Self-Correction](https://docs.spring.io/spring-ai/reference/api/structured-output/validation.html)。

> [!quote]- 英文原文
> See [Schema Validation & Self-Correction](https://docs.spring.io/spring-ai/reference/api/structured-output/validation.html) for the high-level usage.

## 在自定义递归 advisor 中累积 token 用量（Accumulating Token Usage in Custom Recursive Advisors）

递归 advisor 每次调用会执行不止一次模型调用，因此它必须累积每一次调用的 token 用量，才能报告正确的累计总量；否则调用方只能看到最后一次调用的用量。Spring AI 提供了 `org.springframework.ai.chat.client.advisor.UsageAccumulator` 来让这件事变得简单。在每次 `adviseCall` 调用时创建一个实例（或者在流式订阅时，于 `Flux.defer` 内创建一个，以保持订阅局部性），用 `addRoundResponse(…)` 把每一轮的响应折入其中，再用 `applyAccumulatedUsage(…)` 把累计总量写到最终响应上：

> [!quote]- 英文原文
> A recursive advisor performs more than one model call per invocation, so it must accumulate the token usage of every call to report a correct cumulative total; otherwise only the last call’s usage is visible to the caller. Spring AI provides `org.springframework.ai.chat.client.advisor.UsageAccumulator` to make this straightforward. Create one instance per `adviseCall` invocation (or per stream subscription, inside a `Flux.defer`, to keep it subscription-local), fold each round’s response in with `addRoundResponse(…​)`, and stamp the cumulative total onto the final response with `applyAccumulatedUsage(…​)`:

```java
UsageAccumulator usage = new UsageAccumulator();
ChatClientResponse response;
do {
    response = callAdvisorChain.copy(this).nextCall(request);
    usage.addRoundResponse(response.chatResponse());
    // ... decide whether to loop again ...
}
while (loopAgain);
return usage.applyAccumulatedUsage(response);
```

底层的 token 计算位于 `org.springframework.ai.support.UsageCalculator`（`accumulateResponseUsage` 与 `withUsage`），`UsageAccumulator` 对它做了封装。

> [!quote]- 英文原文
> The underlying token math lives in `org.springframework.ai.support.UsageCalculator` (`accumulateResponseUsage` and `withUsage`), which `UsageAccumulator` wraps.

---

**来源**：[Recursive Advisors](https://docs.spring.io/spring-ai/reference/api/advisors-recursive.html) · Spring AI 2.1.0 · 译于 2026-12-17
