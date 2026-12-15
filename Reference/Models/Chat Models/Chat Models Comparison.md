---
title: 聊天模型对比
source: https://docs.spring.io/spring-ai/reference/api/chat/comparison.html
source_title: Chat Models Comparison
project: Spring AI
version: 2.1.0
layout: zh-fold
link_mode: auto
translated_at: 2026-12-15
---

# 聊天模型对比（Chat Models Comparison）

下表比较了 Spring AI 支持的各个聊天模型，列出它们的能力：

> [!quote]- 英文原文
> This table compares various Chat Models supported by Spring AI, detailing their capabilities:

- **[多模态](https://docs.spring.io/spring-ai/reference/api/multimodality.html)**：模型能处理的输入类型（例如文本、图像、音频、视频）。

- **[[Tool Calling|工具/函数调用]]**：模型是否支持函数调用或工具使用。

- **流式**：模型是否提供流式响应。

- **重试**：是否支持重试机制。

- **[可观测性](https://docs.spring.io/spring-ai/reference/observability/index.html)**：用于监控与调试的特性。

- **[内置 JSON](https://docs.spring.io/spring-ai/reference/api/structured-output/native.html#_provider_built_in_json_mode)**：原生支持 JSON 输出。

- **本地部署**：模型能否在本地运行。

- **OpenAI API 兼容性**：模型是否兼容 OpenAI 的 API。

> [!quote]- 英文原文
> - [Multimodality](https://docs.spring.io/spring-ai/reference/api/multimodality.html): The types of input the model can process (e.g., text, image, audio, video).
>
> - [[Tool Calling|Tools/Function Calling]]: Whether the model supports function calling or tool use.
>
> - Streaming: If the model offers streaming responses.
>
> - Retry: Support for retry mechanisms.
>
> - [Observability](https://docs.spring.io/spring-ai/reference/observability/index.html): Features for monitoring and debugging.
>
> - [Built-in JSON](https://docs.spring.io/spring-ai/reference/api/structured-output/native.html#_provider_built_in_json_mode): Native support for JSON output.
>
> - Local deployment: Whether the model can be run locally.
>
> - OpenAI API Compatibility: If the model is compatible with OpenAI’s API.

| 提供商 | 多模态 | 工具/函数调用 | 流式 | 重试 | 可观测性 | 内置 JSON | 本地部署 | 兼容 OpenAI API |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| [Anthropic Claude](https://docs.spring.io/spring-ai/reference/api/chat/anthropic-chat.html) | 文本、pdf、图像 | ![yes](<assets/Chat Models Comparison 01.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) | ![no](<assets/Chat Models Comparison 02.svg>) | ![no](<assets/Chat Models Comparison 02.svg>) | ![no](<assets/Chat Models Comparison 02.svg>) |
| [DeepSeek（OpenAI 代理）](https://docs.spring.io/spring-ai/reference/api/chat/deepseek-chat.html) | 文本 | ![yes](<assets/Chat Models Comparison 01.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) |
| [Google GenAI](https://docs.spring.io/spring-ai/reference/api/chat/google-genai-chat.html) | 文本、pdf、图像、音频、视频 | ![yes](<assets/Chat Models Comparison 01.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) | ![no](<assets/Chat Models Comparison 02.svg>) | ![no](<assets/Chat Models Comparison 02.svg>) |
| [Groq（OpenAI 代理）](https://docs.spring.io/spring-ai/reference/api/chat/groq-chat.html) | 文本、图像 | ![yes](<assets/Chat Models Comparison 01.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) | ![no](<assets/Chat Models Comparison 02.svg>) | ![no](<assets/Chat Models Comparison 02.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) |
| [Mistral AI](https://docs.spring.io/spring-ai/reference/api/chat/mistralai-chat.html) | 文本、图像、音频 | ![yes](<assets/Chat Models Comparison 01.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) | ![no](<assets/Chat Models Comparison 02.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) |
| [MiniMax（Anthropic 代理）](https://docs.spring.io/spring-ai/reference/api/chat/minimax-chat.html) | 文本、图像 | ![yes](<assets/Chat Models Comparison 01.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) | ![no](<assets/Chat Models Comparison 02.svg>) | ![no](<assets/Chat Models Comparison 02.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) |
| [NVIDIA（OpenAI 代理）](https://docs.spring.io/spring-ai/reference/api/chat/nvidia-chat.html) | 文本、图像 | ![yes](<assets/Chat Models Comparison 01.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) | ![no](<assets/Chat Models Comparison 02.svg>) | ![no](<assets/Chat Models Comparison 02.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) |
| [Ollama](https://docs.spring.io/spring-ai/reference/api/chat/ollama-chat.html) | 文本、图像 | ![yes](<assets/Chat Models Comparison 01.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) |
| [OpenAI](https://docs.spring.io/spring-ai/reference/api/chat/openai-chat.html) | 输入：文本、图像、音频；输出：文本、音频 | ![yes](<assets/Chat Models Comparison 01.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) | ![no](<assets/Chat Models Comparison 02.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) |
| [OpenAI Responses API](https://docs.spring.io/spring-ai/reference/api/chat/openai-responses-chat.html) | 输入：文本、图像、pdf；输出：文本、图像 | ![yes](<assets/Chat Models Comparison 01.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) | ![no](<assets/Chat Models Comparison 02.svg>) | ![no](<assets/Chat Models Comparison 02.svg>) |
| [Perplexity（OpenAI 代理）](https://docs.spring.io/spring-ai/reference/api/chat/perplexity-chat.html) | 文本 | ![no](<assets/Chat Models Comparison 02.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) | ![no](<assets/Chat Models Comparison 02.svg>) | ![no](<assets/Chat Models Comparison 02.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) |
| [Qxotic jinfer](https://docs.spring.io/spring-ai/reference/api/chat/jinfer-chat.html) | 文本、图像、音频、视频（取决于模型） | ![yes](<assets/Chat Models Comparison 01.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) | ![no](<assets/Chat Models Comparison 02.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) | ![no](<assets/Chat Models Comparison 02.svg>) |
| [Amazon Bedrock Converse](https://docs.spring.io/spring-ai/reference/api/chat/bedrock-converse.html) | 文本、图像、视频、文档（pdf、html、md、docx…） | ![yes](<assets/Chat Models Comparison 01.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) | ![no](<assets/Chat Models Comparison 02.svg>) | ![no](<assets/Chat Models Comparison 02.svg>) | ![no](<assets/Chat Models Comparison 02.svg>) |

> [!quote]- 英文原文
> | Provider | Multimodality | Tools/Functions | Streaming | Retry | Observability | Built-in JSON | Local | OpenAI API Compatible |
> | --- | --- | --- | --- | --- | --- | --- | --- | --- |
> | [Anthropic Claude](https://docs.spring.io/spring-ai/reference/api/chat/anthropic-chat.html) | text, pdf, image | ![yes](<assets/Chat Models Comparison 01.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) | ![no](<assets/Chat Models Comparison 02.svg>) | ![no](<assets/Chat Models Comparison 02.svg>) | ![no](<assets/Chat Models Comparison 02.svg>) |
> | [DeepSeek (OpenAI-proxy)](https://docs.spring.io/spring-ai/reference/api/chat/deepseek-chat.html) | text | ![yes](<assets/Chat Models Comparison 01.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) |
> | [Google GenAI](https://docs.spring.io/spring-ai/reference/api/chat/google-genai-chat.html) | text, pdf, image, audio, video | ![yes](<assets/Chat Models Comparison 01.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) | ![no](<assets/Chat Models Comparison 02.svg>) | ![no](<assets/Chat Models Comparison 02.svg>) |
> | [Groq (OpenAI-proxy)](https://docs.spring.io/spring-ai/reference/api/chat/groq-chat.html) | text, image | ![yes](<assets/Chat Models Comparison 01.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) | ![no](<assets/Chat Models Comparison 02.svg>) | ![no](<assets/Chat Models Comparison 02.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) |
> | [Mistral AI](https://docs.spring.io/spring-ai/reference/api/chat/mistralai-chat.html) | text, image, audio | ![yes](<assets/Chat Models Comparison 01.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) | ![no](<assets/Chat Models Comparison 02.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) |
> | [MiniMax (Anthropic-proxy)](https://docs.spring.io/spring-ai/reference/api/chat/minimax-chat.html) | text, image | ![yes](<assets/Chat Models Comparison 01.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) | ![no](<assets/Chat Models Comparison 02.svg>) | ![no](<assets/Chat Models Comparison 02.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) |
> | [NVIDIA (OpenAI-proxy)](https://docs.spring.io/spring-ai/reference/api/chat/nvidia-chat.html) | text, image | ![yes](<assets/Chat Models Comparison 01.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) | ![no](<assets/Chat Models Comparison 02.svg>) | ![no](<assets/Chat Models Comparison 02.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) |
> | [Ollama](https://docs.spring.io/spring-ai/reference/api/chat/ollama-chat.html) | text, image | ![yes](<assets/Chat Models Comparison 01.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) |
> | [OpenAI](https://docs.spring.io/spring-ai/reference/api/chat/openai-chat.html) | In: text, image, audio Out: text, audio | ![yes](<assets/Chat Models Comparison 01.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) | ![no](<assets/Chat Models Comparison 02.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) |
> | [OpenAI Responses API](https://docs.spring.io/spring-ai/reference/api/chat/openai-responses-chat.html) | In: text, image, pdf Out: text, image | ![yes](<assets/Chat Models Comparison 01.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) | ![no](<assets/Chat Models Comparison 02.svg>) | ![no](<assets/Chat Models Comparison 02.svg>) |
> | [Perplexity (OpenAI-proxy)](https://docs.spring.io/spring-ai/reference/api/chat/perplexity-chat.html) | text | ![no](<assets/Chat Models Comparison 02.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) | ![no](<assets/Chat Models Comparison 02.svg>) | ![no](<assets/Chat Models Comparison 02.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) |
> | [Qxotic jinfer](https://docs.spring.io/spring-ai/reference/api/chat/jinfer-chat.html) | text, image, audio, video (model-dependent) | ![yes](<assets/Chat Models Comparison 01.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) | ![no](<assets/Chat Models Comparison 02.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) | ![no](<assets/Chat Models Comparison 02.svg>) |
> | [Amazon Bedrock Converse](https://docs.spring.io/spring-ai/reference/api/chat/bedrock-converse.html) | text, image, video, docs (pdf, html, md, docx …​) | ![yes](<assets/Chat Models Comparison 01.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) | ![yes](<assets/Chat Models Comparison 01.svg>) | ![no](<assets/Chat Models Comparison 02.svg>) | ![no](<assets/Chat Models Comparison 02.svg>) | ![no](<assets/Chat Models Comparison 02.svg>) |

---

**来源**：[Chat Models Comparison](https://docs.spring.io/spring-ai/reference/api/chat/comparison.html) · Spring AI 2.1.0 · 译于 2026-12-15
