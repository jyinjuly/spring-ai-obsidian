---
title: MCP 客户端启动器
source: https://docs.spring.io/spring-ai/reference/api/mcp/mcp-client-boot-starter-docs.html
source_title: MCP Client Boot Starter
project: Spring AI
version: 2.1.0
layout: zh-fold
link_mode: auto
translated_at: 2026-12-17
---

# MCP 客户端启动器（MCP Client Boot Starter）

> 阅读约定：正文以中文为主；每段之后的折叠块「英文原文」为对应英文原文，点击展开即可核对；表格、列表按整块折叠；代码保持原样。

Spring AI MCP（Model Context Protocol，模型上下文协议）客户端 Boot Starter 为 Spring Boot 应用中的 MCP 客户端功能提供自动配置。它支持同步与异步两种客户端实现，并提供多种传输选项。

> [!quote]- 英文原文
> The Spring AI MCP (Model Context Protocol) Client Boot Starter provides auto-configuration for MCP client functionality in Spring Boot applications. It supports both synchronous and asynchronous client implementations with various transport options.

MCP 客户端 Boot Starter 提供以下能力：

- 管理多个客户端实例

- 自动初始化客户端（如果已启用）

- 支持多种命名传输（STDIO、Http/SSE 和 Streamable HTTP）

- 与 Spring AI 的工具执行框架集成

- 工具过滤能力，可选择性地包含或排除工具

- 可自定义的工具名前缀生成，用于避免命名冲突

- 完善的生命周期管理：应用上下文关闭时自动清理资源

- 可通过 customizer 自定义客户端的创建

> [!quote]- 英文原文
> The MCP Client Boot Starter provides:
>
> - Management of multiple client instances
>
> - Automatic client initialization (if enabled)
>
> - Support for multiple named transports (STDIO, Http/SSE and Streamable HTTP)
>
> - Integration with Spring AI's tool execution framework
>
> - Tool filtering capabilities for selective tool inclusion/exclusion
>
> - Customizable tool name prefix generation for avoiding naming conflicts
>
> - Proper lifecycle management with automatic cleanup of resources when the application context is closed
>
> - Customizable client creation through customizers

## 启动器（Starters）

### 标准 MCP 客户端（Standard MCP Client）

```xml
<dependency>
    <groupId>org.springframework.ai</groupId>
    <artifactId>spring-ai-starter-mcp-client</artifactId>
</dependency>
```

标准 starter 可通过 `STDIO`（进程内）、`SSE`、`Streamable-HTTP` 和 `Stateless Streamable-HTTP` 传输同时连接一个或多个 MCP 服务器。SSE 和 Streamable-Http 传输使用基于 JDK `HttpClient` 的传输实现。每连接到一个 MCP 服务器，都会创建一个新的 MCP 客户端实例。你可以选择 `SYNC` 或 `ASYNC` MCP 客户端（注意：不能混用同步客户端和异步客户端）。对于生产部署，我们建议使用基于 WebFlux 的 SSE 与 StreamableHttp 连接，即 `spring-ai-starter-mcp-client-webflux`。

> [!quote]- 英文原文
> The standard starter connects simultaneously to one or more MCP servers over `STDIO` (in-process), `SSE`, `Streamable-HTTP` and `Stateless Streamable-HTTP` transports. The SSE and Streamable-Http transports use the JDK HttpClient-based transport implementation. Each connection to an MCP server creates a new MCP client instance. You can choose either `SYNC` or `ASYNC` MCP clients (note: you cannot mix sync and async clients). For production deployment, we recommend using the WebFlux-based SSE & StreamableHttp connection with the `spring-ai-starter-mcp-client-webflux`.

### WebFlux 客户端（WebFlux Client）

WebFlux starter 提供与标准 starter 类似的功能，但使用基于 WebFlux 的 Streamable-Http、Stateless Streamable-Http 和 SSE 传输实现。

> [!quote]- 英文原文
> The WebFlux starter provides similar functionality to the standard starter but uses a WebFlux-based Streamable-Http, Stateless Streamable-Http and SSE transport implementation.

```xml
<dependency>
    <groupId>org.springframework.ai</groupId>
    <artifactId>spring-ai-starter-mcp-client-webflux</artifactId>
</dependency>
```

## 配置属性（Configuration Properties）

### 通用属性（Common Properties）

通用属性的前缀为 `spring.ai.mcp.client`：

| 属性 | 说明 | 默认值 |
| --- | --- | --- |
| `enabled` | 启用/停用 MCP 客户端 | `true` |
| `name` | MCP 客户端实例的名称 | `spring-ai-mcp-client` |
| `version` | MCP 客户端实例的版本 | `1.0.0` |
| `initialized` | 是否在创建时初始化客户端 | `true` |
| `request-timeout` | MCP 客户端请求的超时时间 | `20s` |
| `type` | 客户端类型（SYNC 或 ASYNC）。所有客户端必须同为同步或同为异步；不支持混用 | `SYNC` |
| `root-change-notification` | 为所有客户端启用/停用根变更通知 | `true` |
| `toolcallback.enabled` | 启用/停用 MCP 工具回调与 Spring AI 工具执行框架的集成 | `true` |

> [!quote]- 英文原文
> The common properties are prefixed with `spring.ai.mcp.client`:
>
> | Property | Description | Default Value |
> | --- | --- | --- |
> | `enabled` | Enable/disable the MCP client | `true` |
> | `name` | Name of the MCP client instance | `spring-ai-mcp-client` |
> | `version` | Version of the MCP client instance | `1.0.0` |
> | `initialized` | Whether to initialize clients on creation | `true` |
> | `request-timeout` | Timeout duration for MCP client requests | `20s` |
> | `type` | Client type (SYNC or ASYNC). All clients must be either sync or async; mixing is not supported | `SYNC` |
> | `root-change-notification` | Enable/disable root change notifications for all clients | `true` |
> | `toolcallback.enabled` | Enable/disable the MCP tool callback integration with Spring AI's tool execution framework | `true` |

### MCP 注解属性（MCP Annotations Properties）

MCP 客户端注解提供了一种声明式的方式，使用 Java 注解实现 MCP 客户端处理器。客户端 mcp-annotations 属性的前缀为 `spring.ai.mcp.client.annotation-scanner`：

| 属性 | 说明 | 默认值 |
| --- | --- | --- |
| `enabled` | 启用/停用 MCP 客户端注解的自动扫描 | `true` |

> [!quote]- 英文原文
> MCP Client Annotations provide a declarative way to implement MCP client handlers using Java annotations. The client mcp-annotations properties are prefixed with `spring.ai.mcp.client.annotation-scanner`:
>
> | Property | Description | Default Value |
> | --- | --- | --- |
> | `enabled` | Enable/disable the MCP client annotations auto-scanning | `true` |

### Stdio 传输属性（Stdio Transport Properties）

标准输入/输出（Standard I/O）传输的属性前缀为 `spring.ai.mcp.client.stdio`：

| 属性 | 说明 | 默认值 |
| --- | --- | --- |
| `servers-configuration` | 包含 JSON 格式 MCP 服务器配置的资源 | - |
| `connections` | 命名 stdio 连接配置的映射 | - |
| `connections.[name].command` | 为 MCP 服务器执行的命令 | - |
| `connections.[name].args` | 命令参数列表 | - |
| `connections.[name].env` | 服务器进程的环境变量映射 | - |

> [!quote]- 英文原文
> Properties for Standard I/O transport are prefixed with `spring.ai.mcp.client.stdio`:
>
> | Property | Description | Default Value |
> | --- | --- | --- |
> | `servers-configuration` | Resource containing the MCP servers configuration in JSON format | - |
> | `connections` | Map of named stdio connection configurations | - |
> | `connections.[name].command` | The command to execute for the MCP server | - |
> | `connections.[name].args` | List of command arguments | - |
> | `connections.[name].env` | Map of environment variables for the server process | - |

配置示例：

> [!quote]- 英文原文
> Example configuration:

```yaml
spring:
  ai:
    mcp:
      client:
        stdio:
          root-change-notification: true
          connections:
            server1:
              command: /path/to/server
              args:
                - --port=8080
                - --mode=production
              env:
                API_KEY: your-api-key
                DEBUG: "true"
```

或者，也可以使用外部 JSON 文件配置 stdio 连接，文件采用 [Claude Desktop 格式](https://modelcontextprotocol.io/quickstart/user)：

> [!quote]- 英文原文
> Alternatively, you can configure stdio connections using an external JSON file using the [Claude Desktop format](https://modelcontextprotocol.io/quickstart/user):

```yaml
spring:
  ai:
    mcp:
      client:
        stdio:
          servers-configuration: classpath:mcp-servers.json
```

Claude Desktop 格式如下所示：

> [!quote]- 英文原文
> The Claude Desktop format looks like this:

```json
{
  "mcpServers": {
    "filesystem": {
      "command": "npx",
      "args": [
        "-y",
        "@modelcontextprotocol/server-filesystem",
        "/Users/username/Desktop",
        "/Users/username/Downloads"
      ]
    }
  }
}
```

### Windows STDIO 配置（Windows STDIO Configuration）

> [!important] 重要
> 在 Windows 上，`npx`、`npm` 和 `node` 等命令实现为**批处理文件**（`.cmd`），而不是本机可执行文件。Java 的 `ProcessBuilder` 不能直接执行批处理文件，需要 `cmd.exe /c` 包装。

> [!quote]- 英文原文
> On Windows, commands like `npx`, `npm`, and `node` are implemented as **batch files** (`.cmd`), not native executables. Java's `ProcessBuilder` cannot execute batch files directly and requires the `cmd.exe /c` wrapper.

#### 为什么 Windows 需要特殊处理（Why Windows Needs Special Handling）

当 Java 的 `ProcessBuilder`（由 `StdioClientTransport` 在内部使用）尝试在 Windows 上启动进程时，它只能执行：

- 本机可执行文件（`.exe` 文件）

- `cmd.exe` 可用的系统命令

> [!quote]- 英文原文
> When Java's `ProcessBuilder` (used internally by `StdioClientTransport`) attempts to spawn a process on Windows, it can only execute:
>
> - Native executables (`.exe` files)
>
> - System commands available to `cmd.exe`

Windows 批处理文件（如 `npx.cmd`、`npm.cmd`，甚至 Microsoft Store 提供的 `python.cmd`）需要 `cmd.exe` shell 才能执行。

> [!quote]- 英文原文
> Windows batch files like `npx.cmd`, `npm.cmd`, and even `python.cmd` (from the Microsoft Store) require the `cmd.exe` shell to execute them.

#### 解决方案：cmd.exe 包装（Solution: cmd.exe Wrapper）

用 `cmd.exe /c` 包装批处理文件命令：

> [!quote]- 英文原文
> Wrap batch file commands with `cmd.exe /c`:

**Windows 配置：**

> [!quote]- 英文原文
> **Windows Configuration:**

```json
{
  "mcpServers": {
    "filesystem": {
      "command": "cmd.exe",
      "args": [
        "/c",
        "npx",
        "-y",
        "@modelcontextprotocol/server-filesystem",
        "C:\\Users\\username\\Desktop"
      ]
    }
  }
}
```

**Linux/macOS 配置：**

> [!quote]- 英文原文
> **Linux/macOS Configuration:**

```json
{
  "mcpServers": {
    "filesystem": {
      "command": "npx",
      "args": [
        "-y",
        "@modelcontextprotocol/server-filesystem",
        "/Users/username/Desktop"
      ]
    }
  }
}
```

#### 跨平台编程式配置（Cross-Platform Programmatic Configuration）

对于需要跨平台工作、又不希望维护多份配置文件的应用程序，可以在 Spring Boot 应用中使用操作系统检测：

> [!quote]- 英文原文
> For applications that need to work across platforms without separate configuration files, use OS detection in your Spring Boot application:

```java
@Bean(destroyMethod = "close")
@ConditionalOnMissingBean(McpSyncClient.class)
public McpSyncClient mcpClient() {
    ServerParameters stdioParams;

    if (isWindows()) {
        // Windows: cmd.exe /c npx approach
        var winArgs = new ArrayList<>(Arrays.asList(
            "/c", "npx", "-y", "@modelcontextprotocol/server-filesystem", "target"));
        stdioParams = ServerParameters.builder("cmd.exe")
                .args(winArgs)
                .build();
    } else {
        // Linux/Mac: direct npx approach
        stdioParams = ServerParameters.builder("npx")
                .args("-y", "@modelcontextprotocol/server-filesystem", "target")
                .build();
    }

    return McpClient.sync(new StdioClientTransport(stdioParams, McpJsonDefaults.getMapper()))
            .requestTimeout(Duration.ofSeconds(10))
            .build()
            .initialize();
}

private static boolean isWindows() {
    return System.getProperty("os.name").toLowerCase().contains("win");
}
```

> [!note] 说明
> 使用 `@Bean` 进行编程式配置时，请添加 `@ConditionalOnMissingBean(McpSyncClient.class)`，以避免与来自 JSON 文件的自动配置发生冲突。

> [!quote]- 英文原文
> When using programmatic configuration with `@Bean`, add `@ConditionalOnMissingBean(McpSyncClient.class)` to avoid conflicts with auto-configuration from JSON files.

#### 路径注意事项（Path Considerations）

**相对路径**（推荐，便于移植）：

> [!quote]- 英文原文
> **Relative paths** (recommended for portability):

```json
{
  "command": "cmd.exe",
  "args": ["/c", "npx", "-y", "@modelcontextprotocol/server-filesystem", "target"]
}
```

MCP 服务器根据应用程序的工作目录解析相对路径。

> [!quote]- 英文原文
> The MCP server resolves relative paths based on the application's working directory.

**绝对路径**（Windows 要求使用反斜杠或转义的正斜杠）：

> [!quote]- 英文原文
> **Absolute paths** (Windows requires backslashes or escaped forward slashes):

```json
{
  "command": "cmd.exe",
  "args": ["/c", "npx", "-y", "@modelcontextprotocol/server-filesystem", "C:\\Users\\username\\project\\target"]
}
```

#### 需要 cmd.exe 的常见 Windows 批处理文件（Common Windows Batch Files Requiring cmd.exe）

- `npx.cmd`、`npm.cmd`——Node 包管理器

- `python.cmd`——Python（Microsoft Store 安装版）

- `pip.cmd`——Python 包管理器

- `mvn.cmd`——Maven wrapper

- `gradle.cmd`——Gradle wrapper

- 自定义的 `.cmd` 或 `.bat` 脚本

> [!quote]- 英文原文
> - `npx.cmd`, `npm.cmd` - Node package managers
>
> - `python.cmd` - Python (Microsoft Store installation)
>
> - `pip.cmd` - Python package manager
>
> - `mvn.cmd` - Maven wrapper
>
> - `gradle.cmd` - Gradle wrapper
>
> - Custom `.cmd` or `.bat` scripts

#### 参考实现（Reference Implementation）

请参阅 [Spring AI 示例 — 文件系统](https://github.com/spring-projects/spring-ai-examples/tree/main/model-context-protocol/filesystem)，其中包含一个完整的跨平台 MCP 客户端实现，能够自动检测操作系统并相应地配置客户端。

> [!quote]- 英文原文
> See [Spring AI Examples - Filesystem](https://github.com/spring-projects/spring-ai-examples/tree/main/model-context-protocol/filesystem) for a complete cross-platform MCP client implementation that automatically detects the OS and configures the client appropriately.

### Streamable-HTTP 传输属性（Streamable-HTTP Transport Properties）

用于连接采用 Streamable-HTTP 和 Stateless Streamable-HTTP 的 MCP 服务器。连接还可以使用 2026-07-28 协议修订版，参见 [[MCP Client Boot Starters#MCP 2026-07-28（“Modern”）连接（MCP 2026-07-28 ("Modern") Connections）|MCP 2026-07-28（“Modern”）连接]]。

> [!quote]- 英文原文
> Used for connecting to Streamable-HTTP and Stateless Streamable-HTTP MCP servers. A connection can also speak the 2026-07-28 protocol revision, see [[MCP Client Boot Starters#MCP 2026-07-28（“Modern”）连接（MCP 2026-07-28 ("Modern") Connections）|MCP 2026-07-28 ("Modern") Connections]].

Streamable-HTTP 传输的属性前缀为 `spring.ai.mcp.client.streamable-http`：

| 属性 | 说明 | 默认值 |
| --- | --- | --- |
| `connections` | 命名 Streamable-HTTP 连接配置的映射 | - |
| `connections.[name].url` | 与 MCP 服务器进行 Streamable-Http 通信的基础 URL 端点 | - |
| `connections.[name].endpoint` | 连接所使用的 streamable-http 端点（作为 URL 后缀） | `/mcp` |

> [!quote]- 英文原文
> Properties for Streamable-HTTP transport are prefixed with `spring.ai.mcp.client.streamable-http`:
>
> | Property | Description | Default Value |
> | --- | --- | --- |
> | `connections` | Map of named Streamable-HTTP connection configurations | - |
> | `connections.[name].url` | Base URL endpoint for Streamable-Http communication with the MCP server | - |
> | `connections.[name].endpoint` | the streamable-http endpoint (as url suffix) to use for the connection | `/mcp` |

配置示例：

> [!quote]- 英文原文
> Example configuration:

```yaml
spring:
  ai:
    mcp:
      client:
        streamable-http:
          connections:
            server1:
              url: http://localhost:8080
            server2:
              url: http://otherserver:8081
              endpoint: /custom-sse
```

### SSE 传输属性（SSE Transport Properties）

Server-Sent Events（SSE）传输的属性前缀为 `spring.ai.mcp.client.sse`：

| 属性 | 说明 | 默认值 |
| --- | --- | --- |
| `connections` | 命名 SSE 连接配置的映射 | - |
| `connections.[name].url` | 与 MCP 服务器进行 SSE 通信的基础 URL 端点 | - |
| `connections.[name].sse-endpoint` | 连接所使用的 SSE 端点（作为 URL 后缀） | `/sse` |

> [!quote]- 英文原文
> Properties for Server-Sent Events (SSE) transport are prefixed with `spring.ai.mcp.client.sse`:
>
> | Property | Description | Default Value |
> | --- | --- | --- |
> | `connections` | Map of named SSE connection configurations | - |
> | `connections.[name].url` | Base URL endpoint for SSE communication with the MCP server | - |
> | `connections.[name].sse-endpoint` | the sse endpoint (as url suffix) to use for the connection | `/sse` |

配置示例：

> [!quote]- 英文原文
> Example configurations:

```yaml
spring:
  ai:
    mcp:
      client:
        sse:
          connections:
            # Simple configuration using default /sse endpoint
            server1:
              url: http://localhost:8080
            # Custom SSE endpoint
            server2:
              url: http://otherserver:8081
              sse-endpoint: /custom-sse
            # Complex URL with path and token (like MCP Hub)
            mcp-hub:
              url: http://localhost:3000
              sse-endpoint: /mcp-hub/sse/cf9ec4527e3c4a2cbb149a85ea45ab01
            # SSE endpoint with query parameters
            api-server:
              url: https://api.example.com
              sse-endpoint: /v1/mcp/events?token=abc123&format=json
```

#### URL 拆分指南（URL Splitting Guidelines）

拿到完整的 SSE URL 后，将其拆分为基础 URL 和端点路径：

| 完整 URL | 配置 |
| --- | --- |
| `http://localhost:3000/mcp-hub/sse/token123` | `url: http://localhost:3000`<br>`sse-endpoint: /mcp-hub/sse/token123` |
| `https://api.service.com/v2/events?key=secret` | `url: https://api.service.com`<br>`sse-endpoint: /v2/events?key=secret` |
| `http://localhost:8080/sse` | `url: http://localhost:8080`<br>`sse-endpoint: /sse`（或省略以使用默认值） |

> [!quote]- 英文原文
> When you have a full SSE URL, split it into base URL and endpoint path:
>
> | Full URL | Configuration |
> | --- | --- |
> | `http://localhost:3000/mcp-hub/sse/token123` | `url: http://localhost:3000`<br>`sse-endpoint: /mcp-hub/sse/token123` |
> | `https://api.service.com/v2/events?key=secret` | `url: https://api.service.com`<br>`sse-endpoint: /v2/events?key=secret` |
> | `http://localhost:8080/sse` | `url: http://localhost:8080`<br>`sse-endpoint: /sse` (or omit for default) |

#### SSE 连接故障排查（Troubleshooting SSE Connections）

**404 Not Found 错误：**

> [!quote]- 英文原文
> **404 Not Found Errors:**

- 验证 URL 拆分：确保基础 `url` 只包含协议、主机和端口

- 检查 `sse-endpoint` 是否以 `/` 开头，并包含完整路径和查询参数

- 直接在浏览器或 curl 中测试完整 URL，确认它可以访问

> [!quote]- 英文原文
> - Verify URL splitting: ensure the base `url` contains only the scheme, host, and port
>
> - Check the `sse-endpoint` starts with `/` and includes the full path and query parameters
>
> - Test the full URL directly in a browser or curl to confirm it's accessible

## 功能（Features）

### 同步/异步客户端类型（Sync/Async Client Types）

starter 支持两类客户端：

> [!quote]- 英文原文
> The starter supports two types of clients:

**同步**——默认客户端类型（`spring.ai.mcp.client.type=SYNC`），适用于采用阻塞操作的传统请求-响应模式。

> [!quote]- 英文原文
> **Synchronous** - default client type (`spring.ai.mcp.client.type=SYNC`), suitable for traditional request-response patterns with blocking operations

> [!note] 说明
> SYNC 客户端只会注册同步的 MCP 注解方法。异步方法将被忽略。

> [!quote]- 英文原文
> **NOTE:** The SYNC client will register only synchronous MCP annotated methods. Asynchronous methods will be ignored.

**异步**——适用于采用非阻塞操作的响应式应用，通过 `spring.ai.mcp.client.type=ASYNC` 配置。

> [!quote]- 英文原文
> **Asynchronous** - suitable for reactive applications with non-blocking operations, configured using `spring.ai.mcp.client.type=ASYNC`

> [!note] 说明
> ASYNC 客户端只会注册异步的 MCP 注解方法。同步方法将被忽略。

> [!quote]- 英文原文
> **NOTE:** The ASYNC client will register only asynchronous MCP annotated methods. Synchronous methods will be ignored.

两种类型的工具都通过阻塞的 `ToolCallback` 契约解析和调用；对于现代连接，参见[[MCP Client Boot Starters#阻塞调用（Blocking Calls）|阻塞调用]]。

> [!quote]- 英文原文
> The tools of both types are resolved and called through the blocking `ToolCallback` contract; for the modern connections see [[MCP Client Boot Starters#阻塞调用（Blocking Calls）|Blocking Calls]].

### 客户端作用域与会话边界（Client Scope and Session Boundaries）

自动配置的 `McpSyncClient` 和 `McpAsyncClient` bean 是应用级作用域的单例。每个已配置的 MCP 服务器连接会创建一个客户端 bean，应用处理的每个请求都共享该 bean。

> [!quote]- 英文原文
> The auto-configured `McpSyncClient` and `McpAsyncClient` beans are application-scoped singletons. One client bean is created per configured MCP server connection, and that bean is shared by every request the application serves.

每个客户端代表一个 MCP 协议会话。该会话在整个生命周期内都依附于该客户端 bean，仅在服务器终止它（HTTP 404）或客户端关闭时才被替换。

> [!quote]- 英文原文
> Each client represents a single MCP protocol session. The session stays attached to the client bean for its whole lifetime and is replaced only when the server terminates it (HTTP 404) or the client is closed.

> [!warning] 注意
> **MCP 会话不是按用户划分的边界。**
>
> 通过 `transportContextProvider(...)`、`McpSyncHttpClientRequestCustomizer` 或 `WebClient` 的 `ExchangeFilterFunction` 传递的按请求凭据，会按请求应用，并且确实会以调用用户的身份到达服务器。但这些凭据底层的 MCP 协议会话仍由该客户端 bean 的所有调用者共享。多用户应用应考虑以下情况：
>
> - `initialize` 和 `tools/list` 交换只发生一次，使用的是客户端连接时恰好可用的身份，而不是之后调用工具的用户身份。
> - 任何仅以 MCP 会话为键的服务端状态，都会被该客户端 bean 的所有用户共享。
> - 采样和 elicitation 等由服务器发起的交互会到达同一条共享流，并且不携带按用户区分的归属信息。
>
> 不要把 MCP 会话当作连接任一侧的用户或租户边界。

> [!quote]- 英文原文
> **The MCP session is not a per-user boundary.**
>
> Per-request credentials propagated through `transportContextProvider(...)`, a `McpSyncHttpClientRequestCustomizer`, or a `WebClient` `ExchangeFilterFunction` are applied per request and do reach the server with the calling user's identity. The MCP protocol session underneath them is still shared by every caller of that client bean. Multi-user applications should account for the following:
>
> - The `initialize` and `tools/list` exchanges happen once, under whatever identity is available when the client connects, not under the identity of the user who later invokes a tool.
> - Any server-side state keyed on the MCP session alone is shared by all users of the client bean.
> - Server-initiated interactions such as sampling and elicitation arrive on a shared stream and carry no per-user attribution.
>
> Do not treat the MCP session as a user or tenant boundary on either side of the connection.

这是否有影响取决于所连接的 MCP 服务器。对于无状态服务器，或者有状态但对每个请求都用提供的令牌授权、且不在会话中保存用户相关状态的服务器，共享客户端没有问题。在以下情况下，应考虑为每个用户或每个租户使用单独的会话：

- 服务器按身份过滤 `tools/list`、资源或提示词：因为发现只运行一次，此后每个用户看到的都是第一个调用者的视图。
- 服务器在会话中保存对用户有意义的状态，例如工作目录、订阅、分页游标或缓存的上下文。
- 你使用采样或 elicitation，并且需要将这些由服务器发起的请求归属到特定用户。
- 服务器按会话进行审计或限流，或者你的部署要求不同租户之间不共享协议会话。
- 你无法验证第三方服务器如何处理其会话。

> [!quote]- 英文原文
> Whether this matters depends on the MCP server you connect to. A shared client is fine against a stateless server, and against a stateful one that authorizes every request from the supplied token and keeps no user-meaningful state on the session. Consider a separate session per user or per tenant when:
>
> - The server filters `tools/list`, resources, or prompts by identity, since discovery runs once and every user then sees the first caller's view.
> - The server keeps user-meaningful state on the session, such as a working directory, subscriptions, pagination cursors, or cached context.
> - You use sampling or elicitation and need those server-initiated requests attributed to a specific user.
> - The server audits or rate-limits by session, or your deployment requires that tenants not share a protocol session.
> - You cannot verify how a third-party server treats its sessions.

需要为每个用户或每个租户使用独立 MCP 协议会话的应用，必须自行管理该生命周期：为每个主体创建一个传输和客户端，并在该主体的工作完成时将其关闭。自动配置的 bean 不适合这种场景，Spring AI 也不提供按用户划分的客户端池。有关编程式构造客户端，请参阅[绕过 Spring AI 自动配置](https://docs.spring.io/spring-ai/reference/api/mcp/mcp-security.html#_working_around_spring_ai_autoconfiguration)。这适用于旧协议：现代连接没有会话，可以通过 `client-scope=CUSTOM` 为每个用户保留一个客户端，参见[[MCP Client Boot Starters#客户端作用域与身份（Client Scope and Identity）|客户端作用域与身份]]。

> [!quote]- 英文原文
> Applications that need a separate MCP protocol session per user or per tenant must manage that lifecycle themselves, creating one transport and client per principal and closing it when that principal's work completes. The auto-configured beans are not suitable for this, and Spring AI does not provide per-user client pooling. See [Working Around Spring AI Autoconfiguration](https://docs.spring.io/spring-ai/reference/api/mcp/mcp-security.html#_working_around_spring_ai_autoconfiguration) for programmatic client construction. This applies to the legacy protocol: a modern connection has no session and can keep a client for each user with `client-scope=CUSTOM`, see [[MCP Client Boot Starters#客户端作用域与身份（Client Scope and Identity）|Client Scope and Identity]].

### 客户端自定义（Client Customization）

自动配置通过回调接口提供了丰富的客户端规范（spec）自定义能力。借助这些 customizer，你可以配置 MCP 客户端行为的诸多方面，从请求超时到事件处理和消息处理。

> [!quote]- 英文原文
> The auto-configuration provides extensive client spec customization capabilities through callback interfaces. These customizers allow you to configure various aspects of the MCP client behavior, from request timeouts to event handling and message processing.

#### 自定义类型（Customization Types）

可用的自定义选项如下：

- **请求配置**——设置自定义请求超时
- [**自定义采样处理器**](https://modelcontextprotocol.io/specification/2025-06-18/client/sampling)——服务器通过客户端向 LLM 请求采样（`completions` 或 `generations`）的标准化方式。这一流程让客户端可以继续控制模型访问、选择和权限，同时让服务器利用 AI 能力——服务器无需持有 API 密钥。
- [**文件系统（Roots）访问**](https://modelcontextprotocol.io/specification/2025-06-18/client/roots)——客户端向服务器公开文件系统 `roots` 的标准化方式。Roots 定义了服务器可在文件系统中操作的边界，使服务器了解自己可以访问哪些目录和文件。服务器可以向支持该能力的客户端请求 roots 列表，并在列表发生变化时接收通知。
- [**Elicitation 处理器**](https://modelcontextprotocol.io/specification/2025-06-18/client/elicitation)——服务器在交互期间通过客户端向用户请求额外信息的标准化方式。
- **事件处理器**——当特定服务器事件发生时接收通知的客户端处理器：
  - 工具变更通知——可用服务器工具列表发生变化时
  - 资源变更通知——可用服务器资源列表发生变化时
  - 提示词变更通知——可用服务器提示词列表发生变化时
  - [**日志处理器**](https://modelcontextprotocol.io/specification/2025-06-18/server/utilities/logging)——服务器向客户端发送结构化日志消息的标准化方式。
  - [**进度处理器**](https://modelcontextprotocol.io/specification/2025-06-18/basic/utilities/progress)——服务器向客户端发送结构化进度消息的标准化方式。

> [!quote]- 英文原文
> The following customization options are available:
>
> - **Request Configuration** - Set custom request timeouts
>
> - [**Custom Sampling Handlers**](https://modelcontextprotocol.io/specification/2025-06-18/client/sampling) - standardized way for servers to request LLM sampling (`completions` or `generations`) from LLMs via clients. This flow allows clients to maintain control over model access, selection, and permissions while enabling servers to leverage AI capabilities — with no server API keys necessary.
>
> - [**File system (Roots) Access**](https://modelcontextprotocol.io/specification/2025-06-18/client/roots) - standardized way for clients to expose filesystem `roots` to servers. Roots define the boundaries of where servers can operate within the filesystem, allowing them to understand which directories and files they have access to. Servers can request the list of roots from supporting clients and receive notifications when that list changes.
>
> - [**Elicitation Handlers**](https://modelcontextprotocol.io/specification/2025-06-18/client/elicitation) - standardized way for servers to request additional information from users through the client during interactions.
>
> - **Event Handlers** - client's handler to be notified when a certain server event occurs:
>
>   - Tools change notifications - when the list of available server tools changes
>   - Resources change notifications - when the list of available server resources changes.
>   - Prompts change notifications - when the list of available server prompts changes.
>   - [**Logging Handlers**](https://modelcontextprotocol.io/specification/2025-06-18/server/utilities/logging) - standardized way for servers to send structured log messages to clients.
>   - [**Progress Handlers**](https://modelcontextprotocol.io/specification/2025-06-18/basic/utilities/progress) - standardized way for servers to send structured progress messages to clients.

客户端可以通过设置最低日志级别来控制日志的详细程度。

> [!quote]- 英文原文
> Clients can control logging verbosity by setting minimum log levels

#### 客户端自定义示例（Client Customization Example）

根据应用需要，可以为同步客户端实现 `McpCustomizer<McpClient.SyncSpec>`，或为异步客户端实现 `McpCustomizer<McpClient.AsyncSpec>`。

> [!quote]- 英文原文
> You can implement `McpCustomizer<McpClient.SyncSpec>` for synchronous clients or `McpCustomizer<McpClient.AsyncSpec>` for asynchronous clients, depending on your application's needs.

**同步（Sync）**

```java
@Component
public class CustomMcpSyncClientCustomizer implements McpClientCustomizer<McpClient.SyncSpec> {
    @Override
    public void customize(String serverConfigurationName, McpClient.SyncSpec spec) {

        // Customize the request timeout configuration
        spec.requestTimeout(Duration.ofSeconds(30));

        // Sets the root URIs that this client can access.
        spec.roots(roots);

        // Sets a custom sampling handler for processing message creation requests.
        spec.sampling((CreateMessageRequest messageRequest) -> {
            // Handle sampling
            CreateMessageResult result = ...
            return result;
        });

        // Sets a custom elicitation handler for processing elicitation requests.
        spec.elicitation((ElicitRequest request) -> {
          // handle elicitation
          return new ElicitResult(ElicitResult.Action.ACCEPT, Map.of("message", request.message()));
        });

        // Adds a consumer to be notified when progress notifications are received.
        spec.progressConsumer((ProgressNotification progress) -> {
         // Handle progress notifications
        });

        // Adds a consumer to be notified when the available tools change, such as tools
        // being added or removed.
        spec.toolsChangeConsumer((List<McpSchema.Tool> tools) -> {
            // Handle tools change
        });

        // Adds a consumer to be notified when the available resources change, such as resources
        // being added or removed.
        spec.resourcesChangeConsumer((List<McpSchema.Resource> resources) -> {
            // Handle resources change
        });

        // Adds a consumer to be notified when the available prompts change, such as prompts
        // being added or removed.
        spec.promptsChangeConsumer((List<McpSchema.Prompt> prompts) -> {
            // Handle prompts change
        });

        // Adds a consumer to be notified when logging messages are received from the server.
        spec.loggingConsumer((McpSchema.LoggingMessageNotification log) -> {
            // Handle log messages
        });
    }
}
```

**异步（Async）**

```java
@Component
public class CustomMcpAsyncClientCustomizer implements McpClientCustomizer<McpClient.AsyncSpec> {
    @Override
    public void customize(String serverConfigurationName, McpClient.AsyncSpec spec) {
        // Customize the async client configuration
        spec.requestTimeout(Duration.ofSeconds(30));
    }
}
```

`serverConfigurationName` 参数是正在应用该 customizer 的服务器配置名称，MCP 客户端正是为该配置创建的。

> [!quote]- 英文原文
> The `serverConfigurationName` parameter is the name of the server configuration that the customizer is being applied to and the MCP Client is created for.

MCP 客户端自动配置会自动检测并应用应用程序上下文中找到的所有 customizer。

> [!quote]- 英文原文
> The MCP client auto-configuration automatically detects and applies any customizers found in the application context.

### 传输支持（Transport Support）

自动配置支持多种传输类型：

- 标准 I/O（Stdio）（由 `spring-ai-starter-mcp-client` 和 `spring-ai-starter-mcp-client-webflux` 激活）

- （HttpClient）HTTP/SSE 和 Streamable-HTTP（由 `spring-ai-starter-mcp-client` 激活）

- （WebFlux）HTTP/SSE 和 Streamable-HTTP（由 `spring-ai-starter-mcp-client-webflux` 激活）

> [!quote]- 英文原文
> The auto-configuration supports multiple transport types:
>
> - Standard I/O (Stdio) (activated by the `spring-ai-starter-mcp-client` and `spring-ai-starter-mcp-client-webflux`)
>
> - (HttpClient) HTTP/SSE and Streamable-HTTP (activated by the `spring-ai-starter-mcp-client`)
>
> - (WebFlux) HTTP/SSE and Streamable-HTTP (activated by the `spring-ai-starter-mcp-client-webflux`)

### 工具过滤（Tool Filtering）

MCP 客户端 Boot Starter 支持通过 `McpToolFilter` 接口过滤已发现的工具。这样可以根据自定义条件有选择地包含或排除工具，例如 MCP 连接信息或工具属性。

> [!quote]- 英文原文
> The MCP Client Boot Starter supports filtering of discovered tools through the `McpToolFilter` interface. This allows you to selectively include or exclude tools based on custom criteria such as the MCP connection information or tool properties.

要实现工具过滤，请创建一个实现 `McpToolFilter` 接口的 bean：

> [!quote]- 英文原文
> To implement tool filtering, create a bean that implements the `McpToolFilter` interface:

```java
@Component
public class CustomMcpToolFilter implements McpToolFilter {

    @Override
    public boolean test(McpConnectionInfo connectionInfo, McpSchema.Tool tool) {
        // Filter logic based on connection information and tool properties
        // Return true to include the tool, false to exclude it

        // Example: Exclude tools from a specific client
        if (connectionInfo.clientInfo().name().equals("restricted-client")) {
            return false;
        }

        // Example: Only include tools with specific names
        if (tool.name().startsWith("allowed_")) {
            return true;
        }

        // Example: Filter based on tool description or other properties
        if (tool.description() != null &&
            tool.description().contains("experimental")) {
            return false;
        }

        return true; // Include all other tools by default
    }
}
```

`McpConnectionInfo` 记录提供对以下内容的访问：

- `clientCapabilities`——MCP 客户端的能力
- `clientInfo`——MCP 客户端的信息（名称和版本）
- `initializeResult`——来自 MCP 服务器的初始化结果

> [!quote]- 英文原文
> The `McpConnectionInfo` record provides access to:
>
> - `clientCapabilities` - The capabilities of the MCP client
> - `clientInfo` - Information about the MCP client (name and version)
> - `initializeResult` - The initialization result from the MCP server

过滤器会被自动检测，并应用于同步和异步 MCP 工具回调提供者。如果没有提供自定义过滤器，默认会包含所有已发现的工具。

> [!quote]- 英文原文
> The filter is automatically detected and applied to both synchronous and asynchronous MCP tool callback providers. If no custom filter is provided, all discovered tools are included by default.

注意：应用程序上下文中只应定义一个 `McpToolFilter` bean。如果需要多个过滤器，请将它们合并为单个组合过滤器实现。

> [!quote]- 英文原文
> Note: Only one `McpToolFilter` bean should be defined in the application context. If multiple filters are needed, combine them into a single composite filter implementation.

### 工具名前缀生成（Tool Name Prefix Generation）

MCP 客户端 Boot Starter 支持通过 `McpToolNamePrefixGenerator` 接口自定义工具名前缀生成。当集成来自多个 MCP 服务器的工具时，该功能通过为工具名添加唯一前缀来帮助避免命名冲突。

> [!quote]- 英文原文
> The MCP Client Boot Starter supports customizable tool name prefix generation through the `McpToolNamePrefixGenerator` interface. This feature helps avoid naming conflicts when integrating tools from multiple MCP servers by adding unique prefixes to tool names.

默认情况下，如果没有提供自定义 `McpToolNamePrefixGenerator` bean，starter 使用 `DefaultMcpToolNamePrefixGenerator`，它确保所有 MCP 客户端连接中的工具名唯一。默认生成器会：

- 跟踪所有现有连接和工具名，确保名称唯一
- 通过将非字母数字字符替换为下划线来格式化工具名（例如 `my-tool` 变成 `my_tool`）
- 当检测到不同连接之间存在重复工具名时，添加计数器前缀（例如 `alt_1_toolName`、`alt_2_toolName`）
- 线程安全并保持幂等性——相同的（客户端、服务器、工具）组合始终获得相同的唯一名称
- 确保最终名称不超过 64 个字符（如有必要，从开头截断）

> [!quote]- 英文原文
> By default, if no custom `McpToolNamePrefixGenerator` bean is provided, the starter uses `DefaultMcpToolNamePrefixGenerator` which ensures unique tool names across all MCP client connections. The default generator:
>
> - Tracks all existing connections and tool names to ensure uniqueness
> - Formats tool names by replacing non-alphanumeric characters with underscores (e.g., `my-tool` becomes `my_tool`)
> - When duplicate tool names are detected across different connections, adds a counter prefix (e.g., `alt_1_toolName`, `alt_2_toolName`)
> - Is thread-safe and maintains idempotency - the same combination of (client, server, tool) always gets the same unique name
> - Ensures the final name doesn't exceed 64 characters (truncating from the beginning if necessary)

例如：

- 工具 `search` 第一次出现 → `search`
- 来自另一连接的工具 `search` 第二次出现 → `alt_1_search`
- 带特殊字符的工具 `my-special-tool` → `my_special_tool`

> [!quote]- 英文原文
> For example:
>
> - First occurrence of tool `search` → `search`
> - Second occurrence of tool `search` from a different connection → `alt_1_search`
> - Tool with special characters `my-special-tool` → `my_special_tool`

你可以通过提供自己的实现来自定义此行为：

> [!quote]- 英文原文
> You can customize this behavior by providing your own implementation:

```java
@Component
public class CustomToolNamePrefixGenerator implements McpToolNamePrefixGenerator {

    @Override
    public String prefixedToolName(McpConnectionInfo connectionInfo, Tool tool) {
        // Custom logic to generate prefixed tool names

        // Example: Use server name and version as prefix
        String serverName = connectionInfo.initializeResult().serverInfo().name();
        String serverVersion = connectionInfo.initializeResult().serverInfo().version();
        return serverName + "_v" + serverVersion.replace(".", "_") + "_" + tool.name();
    }
}
```

`McpConnectionInfo` 记录提供了 MCP 连接的综合信息：

- `clientCapabilities`——MCP 客户端的能力
- `clientInfo`——MCP 客户端的信息（名称、标题和版本）
- `initializeResult`——来自 MCP 服务器的初始化结果，包括服务器信息

> [!quote]- 英文原文
> The `McpConnectionInfo` record provides comprehensive information about the MCP connection:
>
> - `clientCapabilities` - The capabilities of the MCP client
> - `clientInfo` - Information about the MCP client (name, title, and version)
> - `initializeResult` - The initialization result from the MCP server, including server information

#### 内置前缀生成器（Built-in Prefix Generators）

框架提供多个内置前缀生成器：

- `DefaultMcpToolNamePrefixGenerator`——通过跟踪重复项并在需要时添加计数器前缀来确保工具名唯一（未提供自定义 bean 时默认使用）
- `McpToolNamePrefixGenerator.noPrefix()`——返回不带任何前缀的工具名（如果多个服务器提供同名工具，可能导致冲突）

> [!quote]- 英文原文
> The framework provides several built-in prefix generators:
>
> - `DefaultMcpToolNamePrefixGenerator` - Ensures unique tool names by tracking duplicates and adding counter prefixes when needed (used by default if no custom bean is provided)
> - `McpToolNamePrefixGenerator.noPrefix()` - Returns tool names without any prefix (may cause conflicts if multiple servers provide tools with the same name)

若要完全禁用前缀并直接使用原始工具名（使用多个 MCP 服务器时不推荐），请将 no-prefix 生成器注册为 bean：

> [!quote]- 英文原文
> To disable prefixing entirely and use raw tool names (not recommended if using multiple MCP servers), register the no-prefix generator as a bean:

```java
@Configuration
public class McpConfiguration {

    @Bean
    public McpToolNamePrefixGenerator mcpToolNamePrefixGenerator() {
        return McpToolNamePrefixGenerator.noPrefix();
    }
}
```

前缀生成器会通过 Spring 的 `ObjectProvider` 机制自动检测，并应用于同步和异步 MCP 工具回调提供者。如果没有提供自定义生成器 bean，会自动使用 `DefaultMcpToolNamePrefixGenerator`。

> [!quote]- 英文原文
> The prefix generator is automatically detected and applied to both synchronous and asynchronous MCP tool callback providers through Spring's `ObjectProvider` mechanism. If no custom generator bean is provided, the `DefaultMcpToolNamePrefixGenerator` is used automatically.

> [!warning] 注意
> 当对多个 MCP 服务器使用 `McpToolNamePrefixGenerator.noPrefix()` 时，重复的工具名会导致 `IllegalStateException`。默认的 `DefaultMcpToolNamePrefixGenerator` 会通过自动为重复工具名添加唯一前缀来防止此问题。

> [!quote]- 英文原文
> When using `McpToolNamePrefixGenerator.noPrefix()` with multiple MCP servers, duplicate tool names will cause an `IllegalStateException`. The default `DefaultMcpToolNamePrefixGenerator` prevents this by automatically adding unique prefixes to duplicate tool names.

> [!note] 说明
> 此生成器只会去重 MCP 连接之间的名称，无法看到本地 `@Tool` 方法。关于本地与远程工具的冲突场景，以及哪些调用路径确实对此有防护，参见[[Tool Calling#组合本地工具与 MCP 工具（Combining Local and MCP Tools）|组合本地工具与 MCP 工具]]。

> [!quote]- 英文原文
> This generator only de-duplicates names across MCP connections; it has no visibility into local `@Tool` methods. See [[Tool Calling#组合本地工具与 MCP 工具（Combining Local and MCP Tools）|Combining Local and MCP Tools]] for the local/remote collision case and which call paths actually guard against it.

### 工具上下文到 MCP 元数据的转换器（Tool Context to MCP Meta Converter）

MCP 客户端 Boot Starter 支持通过 `ToolContextToMcpMetaConverter` 接口，自定义将 Spring AI 的 [[Tool Calling#工具上下文（Tool Context）|ToolContext]] 转换为 MCP 工具调用元数据。此功能允许你在 LLM 生成的调用参数之外，将附加上下文信息（例如用户 ID、密钥令牌）作为元数据传递。

> [!quote]- 英文原文
> The MCP Client Boot Starter supports customizable conversion of Spring AI's [[Tool Calling#工具上下文（Tool Context）|ToolContext]] to MCP tool-call metadata through the `ToolContextToMcpMetaConverter` interface. This feature allows you to pass additional contextual information (e.g. user id, secrets token) as metadata along with the LLM's generated call arguments.

例如，你可以在工具上下文中将 MCP 的 `progressToken` 传给 [MCP 进度流](https://modelcontextprotocol.io/specification/2025-06-18/basic/utilities/progress#progress-flow)，以跟踪长时间运行的操作的进度：

> [!quote]- 英文原文
> For example you can pass the MCP `progressToken` to your [MCP Progress Flow](https://modelcontextprotocol.io/specification/2025-06-18/basic/utilities/progress#progress-flow) in the tool context to track the progress of long-running operations:

```java
ChatModel chatModel = ...

String response = ChatClient.create(chatModel)
        .prompt("Tell me more about the customer with ID 42")
        .toolContext(Map.of("progressToken", "my-progress-token"))
        .call()
        .content();
```

默认情况下，如果没有提供自定义转换器 bean，starter 使用 `ToolContextToMcpMetaConverter.defaultConverter()`，它会：

- 过滤掉 MCP exchange 键（`McpToolUtils.TOOL_CONTEXT_MCP_EXCHANGE_KEY`）
- 过滤掉值为 null 的条目
- 将所有其他上下文条目作为元数据传递

> [!quote]- 英文原文
> By default, if no custom converter bean is provided, the starter uses `ToolContextToMcpMetaConverter.defaultConverter()` which:
>
> - Filters out the MCP exchange key (`McpToolUtils.TOOL_CONTEXT_MCP_EXCHANGE_KEY`)
> - Filters out entries with null values
> - Passes through all other context entries as metadata

你可以通过提供自己的实现来自定义此行为：

> [!quote]- 英文原文
> You can customize this behavior by providing your own implementation:

```java
@Component
public class CustomToolContextToMcpMetaConverter implements ToolContextToMcpMetaConverter {

    @Override
    public Map<String, Object> convert(ToolContext toolContext) {
        if (toolContext == null || toolContext.getContext() == null) {
            return Map.of();
        }

        // Custom logic to convert tool context to MCP metadata
        Map<String, Object> metadata = new HashMap<>();

        // Example: Add custom prefix to all keys
        for (Map.Entry<String, Object> entry : toolContext.getContext().entrySet()) {
            if (entry.getValue() != null) {
                metadata.put("app_" + entry.getKey(), entry.getValue());
            }
        }

        // Example: Add additional metadata
        metadata.put("timestamp", System.currentTimeMillis());
        metadata.put("source", "spring-ai");

        return metadata;
    }
}
```

#### 内置转换器（Built-in Converters）

框架提供以下内置转换器：

- `ToolContextToMcpMetaConverter.defaultConverter()`——过滤掉 MCP exchange 键和 null 值（未提供自定义 bean 时默认使用）
- `ToolContextToMcpMetaConverter.noOp()`——返回空映射，实际上禁用从上下文到元数据的转换

> [!quote]- 英文原文
> The framework provides built-in converters:
>
> - `ToolContextToMcpMetaConverter.defaultConverter()` - Filters out MCP exchange key and null values (used by default if no custom bean is provided)
> - `ToolContextToMcpMetaConverter.noOp()` - Returns an empty map, effectively disabling context-to-metadata conversion

若要完全禁用从上下文到元数据的转换：

> [!quote]- 英文原文
> To disable context-to-metadata conversion entirely:

```java
@Configuration
public class McpConfiguration {

    @Bean
    public ToolContextToMcpMetaConverter toolContextToMcpMetaConverter() {
        return ToolContextToMcpMetaConverter.noOp();
    }
}
```

转换器会通过 Spring 的 `ObjectProvider` 机制自动检测，并应用于同步和异步 MCP 工具回调。如果没有提供自定义转换器 bean，会自动使用默认转换器。

> [!quote]- 英文原文
> The converter is automatically detected and applied to both synchronous and asynchronous MCP tool callbacks through Spring's `ObjectProvider` mechanism. If no custom converter bean is provided, the default converter is used automatically.

### 禁用 MCP ToolCallback 自动配置（Disable the MCP ToolCallback Auto-Configuration）

MCP ToolCallback 自动配置默认启用，但可以通过 `spring.ai.mcp.client.toolcallback.enabled=false` 属性禁用。

> [!quote]- 英文原文
> The MCP ToolCallback auto-configuration is enabled by default, but can be disabled with the `spring.ai.mcp.client.toolcallback.enabled=false` property.

禁用后，不会根据可用的 MCP 工具创建 `ToolCallbackProvider` bean。

> [!quote]- 英文原文
> When disabled, no `ToolCallbackProvider` bean is created from the available MCP tools.

## MCP 2026-07-28（“Modern”）连接（MCP 2026-07-28 ("Modern") Connections）

Streamable-HTTP 连接可以使用 [2026-07-28 MCP 规范修订版](https://modelcontextprotocol.io/specification/2026-07-28)（即“现代”协议）；该协议是无状态的，没有 `initialize` 握手。当连接的 `protocol` 属性为 `MODERN` 时，它就是现代连接；没有该属性的连接仍使用旧协议。旧式连接和现代连接可以在同一个应用中使用，自动配置的 `SyncMcpToolCallbackProvider` bean 会同时返回两者的工具。

> [!quote]- 英文原文
> A Streamable-HTTP connection can speak the [2026-07-28 MCP specification revision](https://modelcontextprotocol.io/specification/2026-07-28) (the "modern" protocol), which is stateless and has no `initialize` handshake. A connection is modern when its `protocol` property is `MODERN`, and a connection without that property stays on the legacy protocol. Legacy and modern connections can be used in the same application, and the auto-configured `SyncMcpToolCallbackProvider` bean returns the tools of both.

```yaml
spring:
  ai:
    mcp:
      client:
        streamable-http:
          connections:
            billing:
              url: http://localhost:8081
            tickets:
              url: http://localhost:8080
              protocol: MODERN
```

现代客户端在创建时不会联系服务器，因此 `spring.ai.mcp.client.initialized` 不适用；除非连接设置 `listen=true`，否则启动时不会向现代服务器发送任何内容，参见[[MCP Client Boot Starters#变更通知（Change Notifications）|变更通知]]。在两个客户端 starter 中，现代连接都使用 MCP Java SDK 的 JDK `HttpClient` 传输。本节提到的客户端和传输类型（例如 `McpClient`、`McpSyncClient`、`McpAsyncClient` 和 `McpHttpRequestCustomizer`）来自 `io.modelcontextprotocol.modern.client` 包及其 `transport` 子包，而不是同名的旧式类。服务器端参见 [MCP 2026-07-28（“Modern”）服务器](https://docs.spring.io/spring-ai/reference/api/mcp/mcp-modern-server-boot-starter-docs.html)。

> [!quote]- 英文原文
> A modern client is created without contacting the server, so `spring.ai.mcp.client.initialized` does not apply, and nothing is sent to a modern server at startup unless the connection sets `listen=true`, see [[MCP Client Boot Starters#变更通知（Change Notifications）|Change Notifications]]. Modern connections use the JDK `HttpClient` transport of the MCP Java SDK with both client starters. The client and transport types named in this section, such as `McpClient`, `McpSyncClient`, `McpAsyncClient` and `McpHttpRequestCustomizer`, are those of the `io.modelcontextprotocol.modern.client` package and its `transport` subpackage, not the legacy classes of the same name. For the server side, see [MCP 2026-07-28 ("Modern") Servers](https://docs.spring.io/spring-ai/reference/api/mcp/mcp-modern-server-boot-starter-docs.html).

> [!note] 说明
> 现代连接要求使用 MCP Java SDK `2.2.0` 或更高版本。它们适用于两种客户端类型。以下各节描述默认的同步类型；对于 `spring.ai.mcp.client.type=ASYNC`，参见[[MCP Client Boot Starters#异步客户端类型（Asynchronous Client Type）|异步客户端类型]]。

> [!quote]- 英文原文
> Modern connections require the MCP Java SDK `2.2.0` line or later. They work with both client types. The sections that follow describe the default, synchronous type; for `spring.ai.mcp.client.type=ASYNC` see [[MCP Client Boot Starters#异步客户端类型（Asynchronous Client Type）|Asynchronous Client Type]].

### 现代连接属性（Modern Connection Properties）

| 属性 | 说明 | 默认值 |
| --- | --- | --- |
| `spring.ai.mcp.client.streamable-http.connections.[name].protocol` | 连接使用的协议：`LEGACY` 或 `MODERN`。 | `LEGACY` |
| `spring.ai.mcp.client.streamable-http.connections.[name].client-scope` | 有多少个客户端为现代连接提供服务。`PER_REQUEST` 在每次解析工具时创建一个客户端，而 `ChatClient` 会为每个请求解析一次工具。`SHARED` 在启动时创建一个客户端，适用于始终以单一身份调用服务器的应用。`CUSTOM` 让应用的 `SyncModernMcpClientScope` bean（`type=ASYNC` 时为 `AsyncModernMcpClientScope`）为每个请求选择客户端，例如为每个用户选择一个。 | `PER_REQUEST` |
| `spring.ai.mcp.client.streamable-http.connections.[name].listen` | 是否保持一条指向该现代连接服务器的监听流打开，以便在服务器报告其工具发生变化时，立即丢弃已保留的工具列表。参见[[MCP Client Boot Starters#变更通知（Change Notifications）]]。 | `false` |
| `spring.ai.mcp.client.request-timeout` | 与服务器进行一次交换的超时时间，从发送请求到收到响应为止。旧式客户端也使用同一属性。 | `20s` |
| `spring.ai.mcp.client.modern.call-timeout` | 整个调用的超时时间，包括每一次交换以及每一次等待输入。 | - |
| `spring.ai.mcp.client.modern.unreachable-cool-down` | 无法访问的服务器在被再次查询工具之前，会被搁置多长时间。在此期间，它的工具会被排除，而其他连接的工具仍可用。当连接失败、请求超时、响应丢失，或者服务器返回 `5xx`、`408` 或 `429` 状态时，该服务器被视为不可达。任何其他失败，例如 `401`、`403` 或 `404` 状态，都会抛给调用者，以便应用请用户重新登录或修复配置。值为零时，每次请求都会询问服务器。它也是已结束的监听流重新打开前的最长暂停时间，但至少为一秒，参见[[MCP Client Boot Starters#变更通知（Change Notifications）]]。 | `30s` |

> [!quote]- 英文原文
> | Property | Description | Default Value |
> | --- | --- | --- |
> | `spring.ai.mcp.client.streamable-http.connections.[name].protocol` | The protocol the connection speaks: `LEGACY` or `MODERN`. | `LEGACY` |
> | `spring.ai.mcp.client.streamable-http.connections.[name].client-scope` | How many clients serve a modern connection. `PER_REQUEST` creates a client each time the tools are resolved, which a `ChatClient` does once for each request. `SHARED` creates one client at startup, for an application that calls the server under a single identity. `CUSTOM` lets a `SyncModernMcpClientScope` bean (`AsyncModernMcpClientScope` with `type=ASYNC`) of the application select the client of each request, for example one for each user. | `PER_REQUEST` |
> | `spring.ai.mcp.client.streamable-http.connections.[name].listen` | Whether a listen stream is kept open to the server of a modern connection, so that a kept tool listing is dropped as soon as the server reports that its tools changed. See [[MCP Client Boot Starters#变更通知（Change Notifications）]]. | `false` |
> | `spring.ai.mcp.client.request-timeout` | The timeout of one exchange with the server, from sending a request until its response arrives. The legacy clients use the same property. | `20s` |
> | `spring.ai.mcp.client.modern.call-timeout` | The timeout of a whole call, including every exchange and every wait for input. | - |
> | `spring.ai.mcp.client.modern.unreachable-cool-down` | How long a server that could not be reached is left alone before it is asked for its tools again. During that time its tools are left out, and the tools of the other connections stay usable. A server counts as not reachable when the connection fails, the request times out, the response is lost, or the server answers with a `5xx`, `408` or `429` status. Any other failure, such as a `401`, `403` or `404` status, is thrown to the caller, so that the application can ask the user to log in again or the configuration gets fixed. Zero asks the server on every request. It is also the longest pause before a listen stream that ended is opened again, but at least one second, see [[MCP Client Boot Starters#变更通知（Change Notifications）]]. | `30s` |

现代连接的 `endpoint` 会追加到其 `url` 后面，并保留 `url` 中的路径：`http://host/api` 加上 `/mcp` 得到 `http://host/api/mcp`。`url` 的查询字符串仍留在端点之后：`http://host/api?tenant=a` 得到 `http://host/api/mcp?tenant=a`。

> [!quote]- 英文原文
> The `endpoint` of a modern connection is appended to its `url`, and a path in the `url` is kept: `http://host/api` and `/mcp` give `http://host/api/mcp`. A query of the `url` stays behind the endpoint: `http://host/api?tenant=a` gives `http://host/api/mcp?tenant=a`.

> [!note] 说明
> 旧式的 JDK `HttpClient` 传输则相对于 `url` 解析端点，因此在那里完整地址可以直接作为 `url` 使用，例如不带 `endpoint` 的 `https://host/mcp`。若使用 `protocol=MODERN`，该连接会把请求发到 `https://host/mcp/mcp`，并在启动时记录一条警告。将此类连接改为现代协议时，请把 `url` 设置为 `https://host`。

> [!quote]- 英文原文
> The legacy JDK `HttpClient` transport resolves the endpoint against the `url` instead, so there the whole address works as the `url`, for example `https://host/mcp` without an `endpoint`. With `protocol=MODERN` that connection would send its requests to `https://host/mcp/mcp`, and a warning is logged at startup for it. Set `url` to `https://host` when you change such a connection to the modern protocol.

### 客户端作用域与身份（Client Scope and Identity）

一个现代客户端代表一个调用者。它的创建成本很低，因为它不持有会话，并且同一连接的所有客户端共享一个传输。连接的 `client-scope` 决定有多少个客户端为它服务：

- `PER_REQUEST`（默认值）在每次解析该连接的工具时创建一个客户端。`ChatClient` 为每个请求解析一次工具，因此每个请求都会获得自己的客户端，该请求的工具回调会通过它调用服务器。
- `SHARED` 在应用启动时创建一个客户端，并将其用于所有请求。当应用以单一身份调用服务器时使用它，例如服务账号。
- `CUSTOM` 让应用的 `SyncModernMcpClientScope` bean（`type=ASYNC` 时为 `AsyncModernMcpClientScope`）为每个请求选择客户端。可以用它按自己的方式保存客户端，例如为每个用户保存一个，参见[[MCP Client Boot Starters#自定义客户端作用域（Custom Client Scope）|自定义客户端作用域]]。

> [!quote]- 英文原文
> A modern client stands for one caller. It is cheap to create, because it holds no session and all clients of a connection share one transport. The `client-scope` of a connection decides how many clients serve it:
>
> - `PER_REQUEST` (the default) creates a client each time the tools of the connection are resolved. A `ChatClient` resolves them once for each request, so every request gets its own client, and the tool callbacks of that request call the server through it.
> - `SHARED` creates one client when the application starts and uses it for all requests. Use it when the application calls the server under a single identity, for example a service account.
> - `CUSTOM` asks a `SyncModernMcpClientScope` bean (`AsyncModernMcpClientScope` with `type=ASYNC`) of the application for the client of each request. Use it to keep clients in a way of your own, for example one for each user, see [[MCP Client Boot Starters#自定义客户端作用域（Custom Client Scope）|Custom Client Scope]].

旧式客户端始终是共享的，参见[[MCP Client Boot Starters#客户端作用域与会话边界（Client Scope and Session Boundaries）|客户端作用域与会话边界]]。

> [!quote]- 英文原文
> The legacy clients are always shared, see [[MCP Client Boot Starters#客户端作用域与会话边界（Client Scope and Session Boundaries）|Client Scope and Session Boundaries]].

> [!important] 重要
> 应把提供者注册到 `ChatClient`，而不是注册它返回的回调：`ChatClient.builder(chatModel).defaultToolCallbacks(toolCallbackProvider)`。只在某一时刻（例如创建 bean 时）从 `getToolCallbacks()` 取一次回调，这些回调会始终绑定到那一次调用的客户端。

> [!quote]- 英文原文
> Register the provider with the `ChatClient`, not the callbacks it returns: `ChatClient.builder(chatModel).defaultToolCallbacks(toolCallbackProvider)`. Callbacks taken from `getToolCallbacks()` once, for example when a bean is created, stay bound to the client of that one call.

调用者的身份通过两步到达服务器。一个 `McpClientCustomizer<McpClient.SyncBuilder>` bean 设置客户端的 `transportContextProvider`，由它提供每次调用的 `McpTransportContext`。`McpHttpRequestCustomizer` bean 会被添加到每个现代连接的传输中，并将该上下文转换为 HTTP 头：

> [!quote]- 英文原文
> The identity of a caller reaches the server in two steps. A `McpClientCustomizer<McpClient.SyncBuilder>` bean sets the `transportContextProvider` of the client, which supplies the `McpTransportContext` of each call. `McpHttpRequestCustomizer` beans are added to the transport of every modern connection and turn that context into HTTP headers:

```java
@Bean
McpClientCustomizer<McpClient.SyncBuilder> callerCustomizer() {
    return (connectionName, builder) -> {
        // Runs when a client is built: with PER_REQUEST once for each request,
        // on the thread that resolves the tools.
        McpTransportContext caller = McpTransportContext.create(Map.of("user", CurrentUser.name()));
        builder.transportContextProvider(() -> caller);
    };
}

@Bean
McpHttpRequestCustomizer accessTokenCustomizer(TokenService tokens) {
    return McpHttpRequestCustomizer.fromSync((request, headers, context) ->
            headers.set("Authorization", "Bearer " + tokens.accessToken((String) context.get("user"))));
}
```

`CurrentUser` 和 `TokenService` 代表应用程序获知调用者并获取令牌的方式，例如通过 Spring Security 上下文。

> [!quote]- 英文原文
> `CurrentUser` and `TokenService` stand for the way the application knows its caller and obtains a token, for example the Spring Security context.

如果定义了 `McpHttpAuthorizationErrorHandler` bean，它决定收到 `401` 或 `403` 响应的请求是否重新发送。如果没有这样的 bean，此类响应会使调用失败。如果它是工具列表请求的响应，则会使 `getToolCallbacks()` 失败，应用因此可以请用户重新登录。

> [!quote]- 英文原文
> A `McpHttpAuthorizationErrorHandler` bean, if defined, decides whether a request answered with `401` or `403` is sent again. Without one, such an answer fails the call. When it is the answer to the tool listing, it fails `getToolCallbacks()`, so that the application can ask the user to log in again.

> [!warning] 注意
> 不要在会对不同调用者作出不同响应的服务器上，让多个调用者共享同一个客户端。共享客户端可能保留第一个调用者收到的工具列表，并将其返回给之后的所有调用者。
>
> 使用 `client-scope=SHARED` 时，客户端 customizer 仅在启动时运行一次。因此，共享客户端的 `transportContextProvider` 必须在每次调用时读取当前调用者，不能像上面的示例那样把调用者捕获下来。

> [!quote]- 英文原文
> Do not share a client between callers of a server that answers them differently. A shared client may keep the tool listing that the first caller received and return it to every caller that follows.
>
> With `client-scope=SHARED` the client customizers run once, at startup. A `transportContextProvider` of a shared client must therefore read the caller on each call and cannot capture it as the example above does.

> [!warning] 注意
> 当 `spring.ai.mcp.server.expose-mcp-client-tools=true` 时，不要从同一应用的 MCP 服务器重新暴露现代连接的工具。服务器在启动时、任何请求之外获取工具回调一次。因此，这些工具是在没有任何调用者的情况下列出的，而这些回调会一直绑定到那一次解析时使用的客户端。
>
> 之后，服务器的每个调用者都会看见下游服务器向任何调用者都不展示的工具，而且调用这些工具时也不代表任何调用者。如果客户端 customizer 在没有调用者时提供应用自身的凭据（例如服务账号凭据），它就会把该凭据借给服务器的所有调用者。
>
> 若要为自己的服务器的调用者调用现代服务器的工具，请按上文所述，在自己的工具方法中针对每个请求的调用者解析工具。

> [!quote]- 英文原文
> Do not re-expose the tools of a modern connection from an MCP server of the same application with `spring.ai.mcp.server.expose-mcp-client-tools=true`. The server takes the tool callbacks once, when it starts, outside of any request. The tools are therefore listed for no caller, and the callbacks stay bound to the client of that one resolution.
>
> Every caller of the server then sees the tools that the downstream server shows to no caller, and the tools are called on behalf of no caller. A client customizer that supplies a credential of the application when there is no caller, such as that of a service account, lends that credential to every caller of the server.
>
> To call the tools of a modern server for the callers of your own server, resolve them in your own tool method, for the caller of each request, as described above.

#### 流式响应（Streaming Responses）

使用 `ChatClient.stream()` 时，工具会在调用 `stream()` 的线程上解析，而模型的工具调用稍后会在 Reactor 调度器线程上运行。绑定到调用线程的值（例如安全上下文）在该线程上不可见。

> [!quote]- 英文原文
> With `ChatClient.stream()` the tools are resolved on the thread that calls `stream()`, and the tool calls of the model run later, on a Reactor scheduler thread. A value bound to the calling thread, such as a security context, is not visible on that thread.

上面的 customizer 是安全的。它在调用线程上构建客户端时读取调用者，而工具回调会把该客户端带到执行工具的线程。

> [!quote]- 英文原文
> The customizer above is safe. It reads the caller when the client is built, on the calling thread, and the tool callbacks carry that client to the thread that executes the tool.

如果 `transportContextProvider` 在每次调用时读取绑定到线程的值，它在调度器线程上就看不到调用者。这适用于所有从线程中获取调用者的 `SHARED` 连接。此类应用必须自行将调用者传递到工具执行线程。

> [!quote]- 英文原文
> A `transportContextProvider` that reads a thread-bound value on each call does not see the caller on the scheduler thread. This applies to every `SHARED` connection that takes the caller from the thread. Such an application must carry the caller to the tool execution thread itself.

#### 自定义客户端作用域（Custom Client Scope）

两种内置作用域都不会为每个调用者保留一份 `private` 工具列表：`PER_REQUEST` 不保留任何内容，而 `SHARED` 对所有调用者只有一个客户端。设置 `client-scope=CUSTOM` 的连接将客户端的选择交给 `SyncModernMcpClientScope` bean。该 bean 会收到连接以及一个用于构建新客户端的工厂；新建客户端的配置与该连接的所有客户端相同，包括超时、注解处理器和客户端 customizer。以下作用域为每个用户保留一个客户端：

> [!quote]- 英文原文
> Neither built-in scope keeps a `private` tool listing for each caller: `PER_REQUEST` keeps nothing, and `SHARED` has one client for all callers. A connection with `client-scope=CUSTOM` leaves the choice of the client to a `SyncModernMcpClientScope` bean. The bean gets the connection and a factory that builds a new client, configured as every client of that connection is: with the timeouts, the annotated handlers and the client customizers. The following scope keeps one client for each user:

```java
@Bean
SyncModernMcpClientScope perUserClientScope() {
    Map<String, McpSyncClient> clients = new ConcurrentHashMap<>();
    return (connection, clientFactory) -> clients.computeIfAbsent(
            connection.name() + "/" + CurrentUser.name(), key -> clientFactory.get());
}
```

```yaml
spring:
  ai:
    mcp:
      client:
        streamable-http:
          connections:
            tickets:
              url: http://localhost:8080
              protocol: MODERN
              client-scope: CUSTOM
```

某个用户的客户端会在其 `ttlMs` 内保留该用户的 `private` 列表，因此工具是每个用户列出一次，而不是每个请求列出一次。每次解析连接的工具时，都会在解析工具的线程上调用该作用域，该请求的工具回调则通过它返回的客户端调用服务器。如果某个连接设置了 `client-scope=CUSTOM`，却没有定义 `SyncModernMcpClientScope` bean（`type=ASYNC` 时为 `AsyncModernMcpClientScope`），启动就会失败。作用域必须返回由该工厂构建的客户端，既可以是新客户端，也可以是它从先前调用中保留的客户端。

> [!quote]- 英文原文
> The client of a user keeps the `private` listing of that user for its `ttlMs`, so the tools are listed once for each user and not once for each request. The scope is called each time the tools of the connection are resolved, on the thread that resolves them, and the tool callbacks of that request call the server through the client it returns. The startup fails if a connection sets `client-scope=CUSTOM` and no `SyncModernMcpClientScope` bean (`AsyncModernMcpClientScope` with `type=ASYNC`) is defined. The scope must return a client that the factory built, either a new one or one that it kept from an earlier call.

编写作用域时，请记住以下几点：

- **连接：** 一个作用域 bean 为所有 `client-scope=CUSTOM` 的连接服务。要为每个连接分别保留客户端，正如示例中的键所做的那样。为另一个连接构建的客户端会把请求发送到那个连接的服务器，因此会被拒绝并抛出 `IllegalStateException`。
- **客户端数量：** 作用域自行决定保留多少个客户端以及保留多久。客户端不持有必须释放的资源，因此不再需要的客户端可以直接丢弃。要为会随用户增长而增长的注册表设置上限，例如使用会移除空闲条目的缓存。
- **凭据：** 保留的客户端会比构建它的请求存活更久。客户端 customizer 可以在构建客户端时捕获调用者是谁，例如上面的 `callerCustomizer`，但不能捕获会过期的凭据。应在每次调用时读取该调用者的当前令牌，正如上面的 `accessTokenCustomizer` 所做的那样。
- **工具变更：** 当监听流丢弃某个连接的列表时，该连接的所有客户端会在下次列出工具时询问服务器。工具回调提供者的 `invalidateCache()` 和 `McpToolsChangedEvent` 只适用于旧式客户端，不会丢弃现代连接的列表。
- **应用自身的工作：** 监听流以及 list-changed 方法之前的那次列示不会调用该作用域。它们使用各自通过同一工厂构建的客户端，在任何请求之外运行，所以即使没有调用者，也绝不会向作用域请求客户端。

> [!quote]- 英文原文
> Keep the following in mind when you write a scope:
>
> - **Connections:** one scope bean serves all connections with `client-scope=CUSTOM`. Keep the clients for each connection, as the key of the example does. A client that was built for another connection would send its requests to the server of that connection, so it is rejected with an `IllegalStateException`.
> - **Number of clients:** the scope decides how many clients it keeps and for how long. A client holds no resource that must be released, so a client that is no longer needed is simply dropped. Bound a registry that grows with the users, for example with a cache that removes idle entries.
> - **Credentials:** a kept client outlives the request it was built for. A client customizer may capture who the caller is when the client is built, as the `callerCustomizer` above does, but not a credential that expires. Read the current token of that caller on each call, as the `accessTokenCustomizer` above does.
> - **Changed tools:** when a listen stream drops the listing of a connection, every client of the connection asks the server the next time it lists the tools. `invalidateCache()` of the tool callback provider and a `McpToolsChangedEvent` apply to the legacy clients only and do not drop the listings of modern connections.
> - **Work of the application:** the scope is not called for a listen stream or for the listing that precedes a list-changed method. They use a client of their own, built with the same factory outside of any request, so the scope is never asked for a client when there is no caller.

### 工具列表（Tool Listings）

现代连接的工具会在请求解析工具时列出，并且会读取列表的所有页面。

> [!quote]- 英文原文
> The tools of a modern connection are listed when a request resolves its tools, and all pages of the listing are read.

服务器通过随列表发送的 `ttlMs` 和 `cacheScope` 决定该列表是否可以保留给后续请求：

| 来自服务器的列表 | `PER_REQUEST` 连接 | `SHARED` 连接 |
| --- | --- | --- |
| `ttlMs` 为零 | 每个请求都重新列出。 | 每个请求都重新列出。 |
| `ttlMs` 大于零，`cacheScope` 为 `public` | 保留 `ttlMs` 时长，并供所有请求使用。 | 保留 `ttlMs` 时长，并供所有请求使用。 |
| `ttlMs` 大于零，`cacheScope` 为 `private` | 每个请求都重新列出，因为不同调用者看到的列表可能不同。 | 由共享客户端保留 `ttlMs` 时长。 |

> [!quote]- 英文原文
> The server decides whether a listing may be kept for later requests, with the `ttlMs` and the `cacheScope` that it sends with the listing:
>
> | Listing from the server | `PER_REQUEST` connection | `SHARED` connection |
> | --- | --- | --- |
> | `ttlMs` of zero | Listed again for each request. | Listed again for each request. |
> | `ttlMs` above zero, `cacheScope` of `public` | Kept for the `ttlMs` and used for all requests. | Kept for the `ttlMs` and used for all requests. |
> | `ttlMs` above zero, `cacheScope` of `private` | Listed again for each request, because the listing may differ from caller to caller. | Kept by the shared client for the `ttlMs`. |

设置了 `client-scope=CUSTOM` 的连接，行为取决于其客户端类似哪种作用域：被保留的客户端（例如为某个用户保留的客户端）会像共享客户端一样，在 `ttlMs` 内保留 `private` 列表；而为单个请求构建的客户端不保留任何内容。

> [!quote]- 英文原文
> A connection with `client-scope=CUSTOM` behaves like the scope that its clients resemble: a client that is kept, for example for a user, keeps a `private` listing for the `ttlMs` as a shared client does, and a client that is built for one request keeps nothing.

保留列表只会省去 `tools/list` 请求。工具调用始终会通过发起该调用的请求所使用的客户端发往服务器。当保留列表的 `ttlMs` 过去后，服务器工具的变化就会可见；如果连接监听了其服务器的变更，则会立即可见，参见[[MCP Client Boot Starters#变更通知（Change Notifications）|变更通知]]。

> [!quote]- 英文原文
> A kept listing saves only the `tools/list` request. A tool call always goes to the server, through the client of the request that makes it. A change of the server's tools becomes visible when the `ttlMs` of a kept listing has passed, or at once if the connection listens for the changes of its server, see [[MCP Client Boot Starters#变更通知（Change Notifications）|Change Notifications]].

> [!tip] 提示
> 除非另行配置，Spring AI 现代服务器发送的 `ttlMs` 为零、`cacheScope` 为 `private`，因此默认情况下每个请求都会列出其工具。如果服务器向每个调用者提供相同的工具，请在服务器上同时设置 `spring.ai.mcp.server.modern.list-ttl` 和 `spring.ai.mcp.server.modern.list-cache-scope=PUBLIC`，参见[其配置属性](https://docs.spring.io/spring-ai/reference/api/mcp/mcp-modern-server-boot-starter-docs.html#_configuration_properties)。

> [!quote]- 英文原文
> A Spring AI modern server sends a `ttlMs` of zero and a `cacheScope` of `private` unless configured otherwise, so by default its tools are listed for each request. If the server offers the same tools to every caller, set both `spring.ai.mcp.server.modern.list-ttl` and `spring.ai.mcp.server.modern.list-cache-scope=PUBLIC` on the server, see [its configuration properties](https://docs.spring.io/spring-ai/reference/api/mcp/mcp-modern-server-boot-starter-docs.html#_configuration_properties).

> [!note] 说明
> `PER_REQUEST` 连接无法保留 `private` 列表，即使服务器通过大于零的 `ttlMs` 允许这样做。此类连接会记录一次 `INFO` 消息。如果应用以单一身份调用服务器，请为该连接设置 `client-scope=SHARED`。若要为每个用户保留列表，请设置 `client-scope=CUSTOM`，参见[[MCP Client Boot Starters#自定义客户端作用域（Custom Client Scope）|自定义客户端作用域]]。

> [!quote]- 英文原文
> A `PER_REQUEST` connection cannot keep a `private` listing, even when the server allows it with a `ttlMs` above zero. An `INFO` message is logged once for such a connection. If the application calls the server under a single identity, set `client-scope=SHARED` for the connection. To keep the listing for each user, set `client-scope=CUSTOM`, see [[MCP Client Boot Starters#自定义客户端作用域（Custom Client Scope）|Custom Client Scope]].

### 变更通知（Change Notifications）

现代服务器会在监听流上报告其工具的变化，监听流是客户端保持打开的长生命周期请求。设置 `listen=true` 的连接会有这样一条流；一旦服务器报告其工具发生变化，该连接保留的工具列表就会被丢弃：

> [!quote]- 英文原文
> A modern server reports the changes of its tools on a listen stream, a long-lived request that the client keeps open. A connection that sets `listen=true` has such a stream, and a kept tool listing of that connection is dropped as soon as the server reports that its tools changed:

```yaml
spring:
  ai:
    mcp:
      client:
        streamable-http:
          connections:
            tickets:
              url: http://localhost:8080
              protocol: MODERN
              listen: true
```

监听流会在应用启动后打开，不会等待服务器。无法访问的服务器，或者不提供监听流的服务器，不会导致启动失败。已结束或无法打开的流会在一秒后再次尝试打开。如果这次也失败，之后每次尝试的等待时间都是上一次的两倍，直到达到 `spring.ai.mcp.client.modern.unreachable-cool-down` 指定的时间。一旦某条流连续保持的时间达到该值，暂停时间就重新开始计算。因此，短暂的中断很快就会过去，而始终不可达或不提供监听流的服务器被询问的频率，不会高于询问其工具列表的频率。每当监听流建立，或已建立的流结束时，保留的列表都会被丢弃，因为有些变更可能尚未被报告。无法建立的流不会影响保留的列表。无论有没有监听流，列表的 `ttlMs` 仍是变更可能未被察觉的最长时间。

> [!quote]- 英文原文
> The stream is opened when the application has started, without waiting for the server. A server that cannot be reached, or that does not serve listen streams, does not fail the startup. A stream that ended or that could not be opened is opened again after one second. If that fails as well, each further attempt waits twice as long as the previous one, up to the `spring.ai.mcp.client.modern.unreachable-cool-down` time. The pauses start over once a stream has stayed up for that time. A short interruption is therefore over quickly, and a server that stays away, or that does not serve listen streams, is not asked more often than its tool listing would ask it. Whenever a stream is established, or an established stream ends, the kept listing is dropped, because changes may have gone unreported. A stream that cannot be established leaves the kept listing alone. The `ttlMs` of a listing remains the longest time a change can go unnoticed, with or without a stream.

未设置 `listen=true` 的连接不会打开流，启动时也不会向其服务器发送任何内容。只有当某个连接的工具列表会被保留时，监听才有意义：工具列表为 public 的连接、使用 `client-scope=SHARED` 的连接，或者使用会保留客户端的 `CUSTOM` 作用域的连接。该属性适用于通过属性配置的现代连接。旧式连接设置该属性时会记录一条警告，而应用以 `NamedModernClientMcpTransport` bean 提供的连接不会监听。

> [!quote]- 英文原文
> A connection without `listen=true` opens no stream, and nothing is sent to its server at startup. Listening only pays off for a connection whose tool listing is kept: one with a public listing, one with `client-scope=SHARED`, or one with a `CUSTOM` scope that keeps its clients. The property applies to the modern connections that are configured with properties. A warning is logged for a legacy connection that sets it, and a connection that the application contributes as a `NamedModernClientMcpTransport` bean does not listen.

应用可以通过 `SyncModernMcpChangeListener` bean 自行获知变更：

> [!quote]- 英文原文
> An application can hear about the changes itself with a `SyncModernMcpChangeListener` bean:

```java
@Bean
SyncModernMcpChangeListener toolChangeLogger() {
    return (connection, event) -> logger.info("The server of {} reported {}", connection.name(), event);
}
```

应用也可以自行定义 `SyncModernMcpChangeSubscriber` bean，以选择哪些连接拥有监听流。

> [!quote]- 英文原文
> It can also define the `SyncModernMcpChangeSubscriber` bean itself, to choose the connections that have a listen stream.

> [!important] 重要
> 监听流属于应用，而不是调用者。它在任何请求之外打开：要么由一个独立的客户端打开，要么在使用 `client-scope=SHARED` 时由共享客户端打开，因此 `transportContextProvider` 和 `McpHttpRequestCustomizer` bean 为它看不到任何调用者。服务器必须使用应用的凭据或不使用凭据来接受该流。读取调用者的客户端 customizer（例如从安全上下文中读取）必须能够处理没有调用者的情况。

> [!quote]- 英文原文
> A listen stream belongs to the application, not to a caller. It is opened outside of any request, by a client of its own or, with `client-scope=SHARED`, by the shared client, so a `transportContextProvider` and the `McpHttpRequestCustomizer` beans see no caller for it. The server must accept the stream with the credentials of the application, or with none. A client customizer that reads the caller, for example from the security context, must cope with there being none.

[[MCP Client Boot Starters#MCP 客户端注解（MCP Client Annotations）|MCP 客户端注解]]中描述的 `@McpToolListChanged`、`@McpPromptListChanged` 和 `@McpResourceListChanged` 方法会为设置了 `listen=true` 的现代连接调用。如果有方法希望接收这些通知，该流还会监听提示词和资源列表的变化。方法指定了一个未设置 `listen=true` 的现代连接时不会被调用，并在启动时记录一条警告。返回 `Mono` 的方法也同样不会被调用，因为同步客户端类型只调用同步方法。异步客户端类型则会调用响应式方法，参见[[MCP Client Boot Starters#响应式变更通知（Reactive Change Notifications）|响应式变更通知]]。

> [!quote]- 英文原文
> The `@McpToolListChanged`, `@McpPromptListChanged` and `@McpResourceListChanged` methods described in [[MCP Client Boot Starters#MCP 客户端注解（MCP Client Annotations）|MCP Client Annotations]] are called for a modern connection that sets `listen=true`. The stream then also listens for the changes of the prompts and of the list of resources, if a method wants to hear about them. A method that names a modern connection without `listen=true` is not called, and a warning is logged at startup. The same holds for a method that returns a `Mono`, as the synchronous client type calls synchronous methods only. The asynchronous client type calls the reactive methods instead, see [[MCP Client Boot Starters#响应式变更通知（Reactive Change Notifications）|Reactive Change Notifications]].

```java
@McpToolListChanged(clients = { "billing", "tickets" })
public void toolsChanged(List<McpSchema.Tool> tools) {
    logger.info("The server now has {} tools", tools.size());
}
```

同一个方法可以服务于两种协议的连接，并且可以采用任一协议的 schema 类型来接收列表。现代服务器报告的变更不携带列表，因此会先列出工具、提示词或资源。它们是为应用而列出的，正如监听流也是为应用而打开的：对于会根据调用者给出不同响应的服务器，查询时不带调用者。方法的 schema 类型不接受的工具、提示词或资源（例如旧式类型中没有名称的资源）会被排除在列表之外并记录日志。

> [!quote]- 英文原文
> One method serves the connections of both protocols, and it may take the list in the schema type of either one. The change that a modern server reports carries no list, so the tools, prompts or resources are listed first. They are listed for the application, as the listen stream is opened for it: a server that answers each caller differently is asked without a caller. A tool, prompt or resource that the schema type of the method does not accept, such as a resource without a name for the legacy type, is left out of the list and logged.

以下两种情况会调用这些方法：

- **报告了变更：** 服务器报告其工具、提示词或资源列表发生了变化。
- **流重新建立：** 某条流曾结束，现在建立了新的一条。期间服务器所做的变更没有被报告，例如它以不同的工具重启，因此会用当前列表调用这些方法。

> [!quote]- 英文原文
> The methods are called in two cases:
>
> - **Reported change:** the server reports that its tools, prompts or list of resources changed.
> - **Stream established again:** a stream had ended and a new one is established. What the server did in between was not reported, as when it is restarted with other tools, so the methods are called with the current lists.

首次为某连接建立流时不会调用这些方法，服务器不可访问时也不会调用。方法会在工具回调提供者丢弃其保留的列表之后调用，因此当它向提供者请求工具时，得到的就是新工具。

> [!quote]- 英文原文
> They are not called for the first stream of a connection, and not while the server cannot be reached. A method is called after the tool callback provider has dropped its kept listing, so it gets the new tools when it asks the provider for them.

> [!note] 说明
> 如果应用定义了 `SyncModernMcpChangeSubscriber` bean，则只会为该订阅者中的连接调用这些方法，并由订阅者决定流是否监听提示词和资源：参见它的 `connection(connection, promptsChanged, resourcesChanged)` builder 方法。

> [!quote]- 英文原文
> With a `SyncModernMcpChangeSubscriber` bean of the application the methods are called for the connections of that subscriber, and the subscriber decides whether a stream listens for prompts and resources: see its `connection(connection, promptsChanged, resourcesChanged)` builder method.

### 工具名与过滤（Tool Names and Filtering）

现代连接的工具命名为 `<connection>_<tool>`，例如 `tickets` 连接的 `search` 工具为 `tickets_search`。工具名中不允许的字符会被移除，连字符会变成下划线。超过 64 个字符的名称会保留开头（其中包含连接名），并以八个由连接名和工具名派生出的字符结尾，以此保证两个长名称仍然不同。定义 `McpModernToolNamePrefixGenerator` bean 可以以不同方式命名工具：

> [!quote]- 英文原文
> The tools of a modern connection are named `<connection>_<tool>`, for example `tickets_search` for the `search` tool of the `tickets` connection. Characters that are not allowed in a tool name are removed, and hyphens become underscores. A name longer than 64 characters keeps its beginning, with the connection name, and ends in eight characters that are derived from the connection name and the tool name, so that two long names stay different. Define a `McpModernToolNamePrefixGenerator` bean to name the tools differently:

```java
@Bean
McpModernToolNamePrefixGenerator modernToolNames() {
    return McpModernToolNamePrefixGenerator.noPrefix();
}
```

如果两个工具最终同名——无论它们分别属于旧式工具还是现代工具——工具解析就会失败并抛出 `IllegalStateException`。

> [!quote]- 英文原文
> Two tools that end up with the same name, among the legacy and the modern tools together, fail the resolution of the tools with an `IllegalStateException`.

`McpModernToolFilter` bean 决定现代连接中哪些工具会被暴露。它接收连接（其中包括连接名）和工具：

> [!quote]- 英文原文
> A `McpModernToolFilter` bean decides which tools of the modern connections are exposed. It receives the connection, with its name, and the tool:

```java
@Bean
McpModernToolFilter modernToolFilter() {
    return (connection, tool) -> !(connection.name().equals("tickets") && tool.name().startsWith("admin_"));
}
```

[[MCP Client Boot Starters#工具过滤（Tool Filtering）|工具过滤]]和[[MCP Client Boot Starters#工具名前缀生成（Tool Name Prefix Generation）|工具名前缀生成]]中描述的 `McpToolFilter` 和 `McpToolNamePrefixGenerator` bean 接收旧协议的类型，不适用于现代连接：

- 定义了 `McpToolFilter` bean 并且有现代连接的应用，也必须定义一个 `McpModernToolFilter` bean，否则启动会失败。`McpModernToolFilter.acceptAll()` 会暴露所有工具。
- 自定义的 `McpToolNamePrefixGenerator` bean 如果没有搭配 `McpModernToolNamePrefixGenerator` bean，会记录一条警告，现代工具仍保留其 `<connection>_<tool>` 名称。

> [!quote]- 英文原文
> The `McpToolFilter` and `McpToolNamePrefixGenerator` beans described in [[MCP Client Boot Starters#工具过滤（Tool Filtering）|Tool Filtering]] and [[MCP Client Boot Starters#工具名前缀生成（Tool Name Prefix Generation）|Tool Name Prefix Generation]] take the types of the legacy protocol and do not apply to modern connections:
>
> - An application that defines a `McpToolFilter` bean and has a modern connection must define a `McpModernToolFilter` bean as well, otherwise it fails to start. `McpModernToolFilter.acceptAll()` exposes all tools.
> - A custom `McpToolNamePrefixGenerator` bean without a `McpModernToolNamePrefixGenerator` bean logs a warning, and the modern tools keep their `<connection>_<tool>` names.

请定义一个 `McpModernToolFilter` bean 和一个 `McpModernToolNamePrefixGenerator` bean。这两种类型中若有一种出现多个 bean，启动就会失败，除非其中一个标记了 `@Primary`，从而确保过滤器绝不会在不知情的情况下被丢弃。

> [!quote]- 英文原文
> Define a single `McpModernToolFilter` bean and a single `McpModernToolNamePrefixGenerator` bean. Several beans of one of these types fail the startup unless one of them is marked as `@Primary`, so that a filter is never dropped without notice.

`ToolContextToMcpMetaConverter` bean 适用于两种协议。对于现代工具调用，`progressToken` 条目以及键以 `io.modelcontextprotocol/` 开头的条目会被排除，因为客户端会自行设置它们。

> [!quote]- 英文原文
> The `ToolContextToMcpMetaConverter` bean applies to both protocols. For a modern tool call, the `progressToken` entry and the entries whose key starts with `io.modelcontextprotocol/` are left out, because the client sets them itself.

### Elicitation 与进度处理器（Elicitation and Progress Handlers）

[[MCP Client Boot Starters#MCP 客户端注解（MCP Client Annotations）|MCP 客户端注解]]中描述的 `@McpElicitation` 和 `@McpProgress` 方法也服务于现代连接。一个方法服务于其 `clients` 属性指定的连接，无论它们使用哪种协议，因此同一个方法可以响应旧式服务器和现代服务器：

> [!quote]- 英文原文
> The `@McpElicitation` and `@McpProgress` methods described in [[MCP Client Boot Starters#MCP 客户端注解（MCP Client Annotations）|MCP Client Annotations]] serve modern connections as well. A method serves the connections that its `clients` attribute names, whichever protocol they speak, so one method can answer a legacy and a modern server:

```java
@McpElicitation(clients = { "billing", "tickets" })
public ElicitResult confirm(ElicitRequest request) {
    boolean confirmed = askUser(request.message());
    return new ElicitResult(confirmed ? Action.ACCEPT : Action.DECLINE, Map.of("confirmed", confirmed));
}

@McpProgress(clients = { "billing", "tickets" })
public void progress(ProgressNotification notification) {
    logger.info("{} of {}: {}", notification.progress(), notification.total(), notification.message());
}
```

处理方法的参数可以采用旧协议的 schema 类型（`io.modelcontextprotocol.spec.McpSchema`），如上所示；也可以采用现代修订版的类型（`io.modelcontextprotocol.modern.McpSchema`）。请求或通知会转换为该方法接收的类型，方法的返回值再转换回去，但有两个限制：

- 接受旧式类型的方法可以处理现代连接的表单 elicitation 请求，但不能处理其 URL elicitation 请求，因为旧式 `ElicitUrlRequest` 需要一个现代协议没有的 `elicitationId`。若要处理现代连接的 URL 请求，请使用现代的 `ElicitUrlRequest` 或现代的 `ElicitRequest`。
- 旧式 `ElicitResult` 的 `_meta` 不会发送给现代服务器，因为现代服务器的结果没有该字段。

> [!quote]- 英文原文
> A handler method may take the schema types of the legacy protocol (`io.modelcontextprotocol.spec.McpSchema`), as above, or those of the modern revision (`io.modelcontextprotocol.modern.McpSchema`). The request or notification is converted to the type that the method takes, and the answer of the method is converted back, with two limits:
>
> - A method that takes the legacy types answers the form elicitation requests of a modern connection but not its URL elicitation requests, because the legacy `ElicitUrlRequest` requires an `elicitationId` that the modern protocol does not have. To answer the URL requests of a modern connection, take the modern `ElicitUrlRequest` or the modern `ElicitRequest`.
> - The `_meta` of a legacy `ElicitResult` is not sent to a modern server, whose result has none.

一个连接可以为表单请求设置一个 `@McpElicitation` 方法，并为 URL 请求设置另一个，例如一个方法接收 `ElicitFormRequest`，另一个接收现代的 `ElicitUrlRequest`。接收通用 `ElicitRequest` 的方法同时代表两类请求，因此它必须是其指定连接上唯一的 elicitation 方法。旧式连接会声明其方法接收哪些请求类型：表单 elicitation，以及当某个方法只接收 URL 请求时，还包括 URL elicitation。

> [!quote]- 英文原文
> A connection can have one `@McpElicitation` method for form requests and one for URL requests, for example a method that takes `ElicitFormRequest` and a method that takes the modern `ElicitUrlRequest`. A method that takes the general `ElicitRequest` stands for both kinds of request, so it must be the only elicitation method of the connections that it names. A legacy connection declares the kinds of request that its methods take: form elicitation, and also URL elicitation when one of its methods takes URL requests only.

现代客户端会声明它已具备处理器的 elicitation 模式，并且只有在拥有进度处理器时才会向服务器请求进度。因此，如果某个连接没有表单 elicitation 处理器（由 `@McpElicitation` 方法或客户端 customizer 设置），则要求表单 elicitation 的服务器工具会被拒绝。

> [!quote]- 英文原文
> A modern client declares the elicitation modes that it has a handler for, and it asks the server for progress only when it has a progress handler. A server tool that requires form elicitation is therefore refused for a connection that has no form elicitation handler, set by an `@McpElicitation` method or by a client customizer.

在现代连接上，elicitation 不是服务器发来的请求。服务器先在工具调用响应中返回它需要的输入，客户端调用处理器，然后带着答案再次发送工具调用。elicitation 处理器在调用工具的线程上运行，而进度处理器在另一个线程上运行。

> [!quote]- 英文原文
> On a modern connection an elicitation is not a request from the server. The server answers the tool call with the input that it needs, the client calls the handler, and it sends the tool call again with the answer. The elicitation handler runs on the thread that calls the tool, and a progress handler runs on another thread.

处理方法可以额外接收它所服务的工具调用的 `ToolContext` 参数。对于现代连接，处理器会按每次工具调用设置，因此方法知道该请求属于哪一次调用，也就知道属于哪个用户：

> [!quote]- 英文原文
> A handler method can take the `ToolContext` of the tool call that it serves, as an additional parameter. For a modern connection the handlers are set for each tool call, so the method knows which call, and therefore which user, the request belongs to:

```java
@McpElicitation(clients = "tickets")
public ElicitResult confirm(ElicitFormRequest request, ToolContext toolContext) {
    String user = (String) toolContext.getContext().get("user");
    boolean confirmed = askUser(user, request.message());
    return confirmed ? ElicitResult.accept(Map.of("confirmed", true)) : ElicitResult.decline();
}
```

应用程序会随请求提供工具上下文，例如 `chatClient.prompt(...).toolContext(Map.of("user", userName))`。这对流式响应同样有效，此时处理器不在请求的线程上运行。如果请求不属于 Spring AI 发起的工具调用，`ToolContext` 为 `null`：例如旧式连接的 elicitation 请求和进度通知不与工具调用绑定，或者应用直接使用现代客户端时。

> [!quote]- 英文原文
> The application supplies the tool context with the request, for example `chatClient.prompt(...).toolContext(Map.of("user", userName))`. This also works for a streaming response, where the handler does not run on the thread of the request. The `ToolContext` is `null` when the request does not belong to a tool call that Spring AI makes: for a legacy connection, whose elicitation requests and progress notifications are not tied to a tool call, and for a modern client that the application uses directly.

> [!important] 重要
> `ToolContext` 中的条目也会随工具调用的 `_meta` 一起发送给服务器，除非 `ToolContextToMcpMetaConverter` bean 另有决定。如果工具上下文包含服务器不应看到的数据，请定义一个返回 `ToolContextToMcpMetaConverter.noOp()` 的 bean，参见[[MCP Client Boot Starters#工具上下文到 MCP 元数据的转换器（Tool Context to MCP Meta Converter）|工具上下文到 MCP 元数据的转换器]]。

> [!quote]- 英文原文
> The entries of the `ToolContext` are also sent to the server, in the `_meta` of the tool call, unless a `ToolContextToMcpMetaConverter` bean decides otherwise. Define a `ToolContextToMcpMetaConverter.noOp()` bean if the tool context holds data that the server must not see, see [[MCP Client Boot Starters#工具上下文到 MCP 元数据的转换器（Tool Context to MCP Meta Converter）|Tool Context to MCP Meta Converter]].

对于某个连接的工具调用，指定该连接的注解方法优先于由 `McpClientCustomizer<McpClient.SyncBuilder>` bean 设置的处理器。对于没有任何注解方法指定的连接，请在 customizer 中设置 `formElicitation(...)`、`urlElicitation(...)` 或 `progress(...)`。

> [!quote]- 英文原文
> For the tool calls of a connection, the annotated methods that name it take precedence over handlers set by a `McpClientCustomizer<McpClient.SyncBuilder>` bean. Set `formElicitation(...)`, `urlElicitation(...)` or `progress(...)` in a customizer for the connections that no annotated method names.

一个 `SyncModernMcpToolCallCustomizer` bean 可以定制现代连接的每次工具调用，并可获得该次调用的 `ToolContext`。此类 bean 会按顺序应用，且在注解处理器为该调用设置之后应用，因此它们可以为某一次调用替换处理器，也可以设置其他依赖该次调用的内容，例如超时：

> [!quote]- 英文原文
> A `SyncModernMcpToolCallCustomizer` bean customizes each tool call of the modern connections, with the `ToolContext` of that call. Such beans are applied in their order, after the annotated handlers are set for the call, so they can replace a handler for one call or set anything else that depends on the call, such as a timeout:

```java
@Bean
SyncModernMcpToolCallCustomizer reportTimeout() {
    return (connection, toolSpec, toolContext) -> connection.name().equals("reports")
            ? toolSpec.roundTimeout(Duration.ofMinutes(5)) : toolSpec;
}
```

如果处理方法指定了某个现代连接但无法为其服务，启动时会记录一条警告，例如某个 `@McpElicitation` 方法只接受旧式的 `ElicitUrlRequest`，或者某个处理方法不是同步的。

> [!quote]- 英文原文
> A handler method that names a modern connection but cannot serve it is reported with a warning at startup, for example an `@McpElicitation` method that takes only the legacy `ElicitUrlRequest`, or a handler method that is not synchronous.

> [!note] 说明
> `@McpSampling` 和 `@McpLogging` 方法不会为现代连接调用，启动时会为它们记录一条警告。现代客户端既不支持采样也不支持日志记录。关于 `@McpToolListChanged`、`@McpPromptListChanged` 和 `@McpResourceListChanged` 方法，参见[[MCP Client Boot Starters#变更通知（Change Notifications）|变更通知]]。

> [!quote]- 英文原文
> `@McpSampling` and `@McpLogging` methods are not called for a modern connection, and a warning is logged at startup for them. The modern client supports neither sampling nor logging. For the `@McpToolListChanged`, `@McpPromptListChanged` and `@McpResourceListChanged` methods see [[MCP Client Boot Starters#变更通知（Change Notifications）|Change Notifications]].

### 异步客户端类型（Asynchronous Client Type）

使用 `spring.ai.mcp.client.type=ASYNC` 时，现代连接使用 MCP Java SDK 的异步客户端，`AsyncMcpToolCallbackProvider` bean 会在旧式客户端的工具之外同时返回它们的工具。连接属性相同：`protocol`、`client-scope`、`listen`，以及全局的 `spring.ai.mcp.client.modern` 属性。

> [!quote]- 英文原文
> With `spring.ai.mcp.client.type=ASYNC` the modern connections use the asynchronous client of the MCP Java SDK, and the `AsyncMcpToolCallbackProvider` bean returns their tools next to those of the legacy clients. The connection properties are the same: `protocol`, `client-scope`, `listen` and the global `spring.ai.mcp.client.modern` properties.

工具仍然通过 `ToolCallback` 契约解析和调用，该契约会阻塞直到结果就绪，参见[[MCP Client Boot Starters#阻塞调用（Blocking Calls）|阻塞调用]]。

> [!quote]- 英文原文
> The tools are still resolved and called through the `ToolCallback` contract, which blocks until the result is there, see [[MCP Client Boot Starters#阻塞调用（Blocking Calls）|Blocking Calls]].

用于自定义连接的 bean 都有对应的异步版本：

| 同步类型 | 异步类型 | 用途 |
| --- | --- | --- |
| `McpClientCustomizer<McpClient.SyncBuilder>` | `McpClientCustomizer<McpClient.AsyncBuilder>` | 自定义每个客户端。 |
| `SyncModernMcpClientScope` | `AsyncModernMcpClientScope` | 为 `client-scope=CUSTOM` 的连接选择请求所用的客户端。 |
| `SyncModernMcpToolCallCustomizer` | `AsyncModernMcpToolCallCustomizer` | 自定义每次工具调用。 |
| 客户端的 `transportContextProvider` | `AsyncModernMcpTransportContextProvider` | 提供请求的调用者。 |
| `SyncModernMcpChangeListener` | `AsyncModernMcpChangeListener` | 获知服务器报告的变更。 |
| `SyncModernMcpChangeSubscriber` | `AsyncModernMcpChangeSubscriber` | 保持监听流打开。 |

> [!quote]- 英文原文
> The beans that customize a connection have asynchronous counterparts:
>
> | Synchronous type | Asynchronous type | Purpose |
> | --- | --- | --- |
> | `McpClientCustomizer<McpClient.SyncBuilder>` | `McpClientCustomizer<McpClient.AsyncBuilder>` | Customizes each client. |
> | `SyncModernMcpClientScope` | `AsyncModernMcpClientScope` | Selects the client of a request for a connection with `client-scope=CUSTOM`. |
> | `SyncModernMcpToolCallCustomizer` | `AsyncModernMcpToolCallCustomizer` | Customizes each tool call. |
> | `transportContextProvider` of the client | `AsyncModernMcpTransportContextProvider` | Supplies the caller of a request. |
> | `SyncModernMcpChangeListener` | `AsyncModernMcpChangeListener` | Hears about the changes that the servers report. |
> | `SyncModernMcpChangeSubscriber` | `AsyncModernMcpChangeSubscriber` | Keeps the listen streams open. |

`McpModernToolFilter`、`McpModernToolNamePrefixGenerator` 和 `McpHttpRequestCustomizer` bean 适用于两种类型。

> [!quote]- 英文原文
> `McpModernToolFilter`, `McpModernToolNamePrefixGenerator` and the `McpHttpRequestCustomizer` beans apply to both types.

#### 身份（Identity）

异步客户端不持有调用者。它从 Reactor 上下文中读取每个请求的调用者，而解析工具是一次不携带该上下文的阻塞调用。请定义一个 `AsyncModernMcpTransportContextProvider` bean 来提供调用者：

> [!quote]- 英文原文
> An asynchronous client holds no caller. It reads the caller of each request from the Reactor context, and resolving the tools is a blocking call without one. Define an `AsyncModernMcpTransportContextProvider` bean to supply the caller:

```java
@Bean
AsyncModernMcpTransportContextProvider callerProvider() {
    // Called when the tools are resolved, on the thread that resolves them.
    return connection -> McpTransportContext.create(Map.of("user", CurrentUser.name()));
}
```

该 bean 会在每次解析连接的工具时被询问，`ChatClient` 会为每个请求解析一次工具。它返回的上下文会随工具列表一起传递，该请求的工具回调会保留这份上下文，因此即使工具稍后运行或在另一个线程上运行，调用时仍代表该调用者。`McpHttpRequestCustomizer` bean 会将上下文转换为 HTTP 头，与同步类型的做法相同。

> [!quote]- 英文原文
> The bean is asked each time the tools of a connection are resolved, which a `ChatClient` does once for each request. The context that it returns goes with the tool listing, and the tool callbacks of that request keep it, so a tool that runs later, or on another thread, is still called for that caller. The `McpHttpRequestCustomizer` beans turn the context into HTTP headers, as they do for the synchronous type.

该 bean 是调用者的唯一来源，因此列示和工具调用始终以同一调用者发出。如果没有该 bean，或者它返回 `McpTransportContext.EMPTY`，两者都会在没有调用者的情况下发出。

> [!quote]- 英文原文
> The bean is the only source of the caller, so the listing and the tool calls always go out for the same caller. Without the bean, or when it returns `McpTransportContext.EMPTY`, both go out without a caller.

> [!note] 说明
> 聊天调用的 Reactor 上下文中的 `McpTransportContext` 不会被使用。它可能属于其他人，例如同一应用的某个 MCP 服务器正在服务的请求，因此绝不能传递到另一个服务器。

> [!quote]- 英文原文
> A `McpTransportContext` in the Reactor context of the chat call is not used. It may belong to someone else, such as the request that an MCP server of the same application is serving, and must not travel to another server.

> [!warning] 注意
> 对于会为不同调用者给出不同响应的服务器，不要把这个 bean 与 `client-scope=SHARED` 一起使用。共享客户端会将其 `private` 工具列表用于所有请求，无论调用者是谁，并且这种组合会在启动时记录一条警告。请使用 `PER_REQUEST`，或使用为每个调用者保留一个客户端的 `AsyncModernMcpClientScope` 配合 `CUSTOM`。

> [!quote]- 英文原文
> Do not combine the bean with `client-scope=SHARED` for a server that answers callers differently. A shared client keeps a `private` tool listing for all its requests, whoever the caller is, and a warning is logged at startup for this combination. Use `PER_REQUEST`, or `CUSTOM` with an `AsyncModernMcpClientScope` that keeps a client for each caller.

#### 响应式处理器（Reactive Handlers）

`@McpElicitation` 和 `@McpProgress` 方法也会服务于异步现代连接，如 [[MCP Client Boot Starters#Elicitation 与进度处理器（Elicitation and Progress Handlers）|Elicitation 与进度处理器]]所述。使用异步客户端类型时，它们是响应式方法：elicitation 方法返回其结果的 `Mono`，进度方法返回 `Mono<Void>`。

> [!quote]- 英文原文
> The `@McpElicitation` and `@McpProgress` methods serve an asynchronous modern connection as well, as described in [[MCP Client Boot Starters#Elicitation 与进度处理器（Elicitation and Progress Handlers）|Elicitation and Progress Handlers]]. With the asynchronous client type they are reactive methods: an elicitation method returns a `Mono` of its result, and a progress method returns `Mono<Void>`.

```java
@McpElicitation(clients = "tickets")
public Mono<StructuredElicitResult<Confirmation>> confirm(McpSchema.ElicitRequest request, ToolContext toolContext) {
    return askTheUser(toolContext, request.message())
        .map(confirmed -> new StructuredElicitResult<>(ElicitResult.Action.ACCEPT, new Confirmation(confirmed), null));
}

@McpProgress(clients = "tickets")
public Mono<Void> progress(ProgressParams progress) {
    return Mono.fromRunnable(() -> logger.info("{} {}", progress.progress(), progress.message()));
}
```

示例采用旧 schema 类型（`io.modelcontextprotocol.spec.McpSchema`），`StructuredElicitResult` 使用的正是这种类型，因此它只应答表单请求。方法可以采用任一协议的 schema 类型，并可像同步方法一样，选择性地接收它所服务的工具调用的 `ToolContext`。使用异步类型时，一个连接只有一个 elicitation 方法；接收现代 `ElicitRequest` 的方法会同时应答表单请求和 URL 请求。如果方法指定了异步现代连接但无法为其服务，例如它是同步方法，启动时会记录一条警告。

> [!quote]- 英文原文
> The example takes the legacy schema types (`io.modelcontextprotocol.spec.McpSchema`), which `StructuredElicitResult` uses, so it answers form requests only. A method may take the schema types of either protocol and, optionally, the `ToolContext` of the tool call that it serves, as a synchronous method may. A connection has one elicitation method with the asynchronous type; a method that takes the modern `ElicitRequest` answers form and URL requests. A method that names an asynchronous modern connection but cannot serve it, such as a synchronous one, is reported with a warning at startup.

#### 响应式变更通知（Reactive Change Notifications）

设置 `listen=true` 的连接在使用异步类型时也会保持监听流打开，如[[MCP Client Boot Starters#变更通知（Change Notifications）|变更通知]]所述。当服务器报告变更时，工具回调提供者会丢弃保留的工具列表，并以服务器返回的项目调用响应式的 `@McpToolListChanged`、`@McpPromptListChanged` 和 `@McpResourceListChanged` 方法：

> [!quote]- 英文原文
> A connection that sets `listen=true` keeps a listen stream open with the asynchronous type as well, as described in [[MCP Client Boot Starters#变更通知（Change Notifications）|Change Notifications]]. The tool callback provider drops a kept tool listing when the server reports a change, and the reactive `@McpToolListChanged`, `@McpPromptListChanged` and `@McpResourceListChanged` methods are called with the items of the server:

```java
@McpToolListChanged(clients = "tickets")
public Mono<Void> toolsChanged(List<McpSchema.Tool> tools) {
    return Mono.fromRunnable(() -> logger.info("The tickets server now has {} tools", tools.size()));
}
```

list-changed 方法返回 `Mono<Void>`，并且可以采用任一协议的 schema 类型来接收列表。

> [!quote]- 英文原文
> A list-changed method returns `Mono<Void>` and may take the list in the schema type of either protocol.

应用可以通过 `AsyncModernMcpChangeListener` bean 自行获知变更，它的方法会返回一个在监听器完成时结束的 `Mono`：

> [!quote]- 英文原文
> An application can hear about the changes itself with an `AsyncModernMcpChangeListener` bean, whose methods return a `Mono` that completes when the listener is done:

```java
@Bean
AsyncModernMcpChangeListener toolChangeLogger() {
    return (connection, event) -> Mono.fromRunnable(() -> logger.info("{} reported {}", connection.name(), event));
}
```

监听器和注解方法会依次收到通知，同一个连接的报告则按到达顺序通知：只有当所有监听器都处理完上一条报告后，才会通知下一条报告。监听器不能阻塞。永不完成的 `Mono` 会阻塞该连接后续的报告，包括丢弃其保留的工具列表，因此请为可能挂起的调用设置超时。

> [!quote]- 英文原文
> The listeners and the methods are told one after the other, and the reports of a connection are told in the order they arrive: the next report is told when all listeners are done with the previous one. A listener must not block. A `Mono` that never completes holds up the later reports of its connection, the dropping of its kept tool listing included, so give a call that may hang a timeout.

这里的监听流也属于应用：`AsyncModernMcpTransportContextProvider` bean 不会为它而被询问，为 list-changed 方法准备的项目则是在没有调用者的情况下列出的。指定了异步现代连接的同步 list-changed 方法不会被调用，并在启动时记录一条警告。

> [!quote]- 英文原文
> The listen stream belongs to the application here as well: the `AsyncModernMcpTransportContextProvider` bean is not asked for it, and the items for the list-changed methods are listed without a caller. A synchronous list-changed method that names an asynchronous modern connection is not called, and a warning is logged at startup.

### 阻塞调用（Blocking Calls）

解析现代连接的工具时，需要从服务器列出工具，而 `ToolCallbackProvider` 契约使这一过程成为阻塞调用，两种客户端类型都是如此。因此，它必须发生在可以阻塞的线程上。在非阻塞线程上（例如 WebFlux 应用的事件循环），它会失败并抛出 `IllegalStateException`，其中包含连接名和线程名。

> [!quote]- 英文原文
> Resolving the tools of a modern connection lists them from the server, and the `ToolCallbackProvider` contract makes that a blocking call, with both client types. It must therefore happen on a thread that may block. On a non-blocking thread, such as the event loop of a WebFlux application, it fails with an `IllegalStateException` that names the connection and the thread.

`ChatClient` 在调用开始时会解析工具，因此请在可以阻塞的线程上启动调用：

> [!quote]- 英文原文
> A `ChatClient` resolves the tools when the call is started, so start it on a thread that may block:

```java
Flux<String> answer = Flux.defer(() -> chatClient.prompt(question).stream().content())
    .subscribeOn(Schedulers.boundedElastic());
```

提供者保留的列表（`ttlMs` 配合 `cacheScope=PUBLIC`）不需要请求，也不需要阻塞调用。对于同步客户端类型，如果列表由存活时间超过请求的客户端保留，即 `client-scope=SHARED` 或会保留客户端的 `CUSTOM` 作用域，情况同样如此。工具调用本身在 Spring AI 执行工具的线程上运行，这些线程可以阻塞。

> [!quote]- 英文原文
> A listing that the provider keeps, for a `ttlMs` with `cacheScope=PUBLIC`, needs no request and no blocking call. With the synchronous client type the same holds for a listing that a client that outlives the request keeps, with `client-scope=SHARED` or a `CUSTOM` scope that keeps its clients. The tool calls themselves run on the threads that Spring AI executes tools on, which may block.

自行执行工具的应用也必须在可以阻塞的线程上执行。使用异步客户端类型时，非阻塞线程上的工具调用会在向服务器发送任何内容之前抛出 `IllegalStateException`。该失败不是工具错误，因此不会要求模型重试。

> [!quote]- 英文原文
> An application that executes the tools itself must do so on a thread that may block as well. With the asynchronous client type a tool call on a non-blocking thread fails with an `IllegalStateException` before anything is sent to the server. The failure is not a tool error, so the model is not asked to try again.

### 连接超时（Connect Timeout）

建立连接的时间受传输层的连接超时限制，而不是由 `spring.ai.mcp.client.request-timeout` 限制。在 MCP Java SDK 中，它默认是 10 秒。没有对应的属性。请通过 `McpClientCustomizer<HttpClientMcpTransport.Builder>` bean 设置它，该 bean 会接收连接名称：

> [!quote]- 英文原文
> The time to establish a connection is limited by the connect timeout of the transport, not by `spring.ai.mcp.client.request-timeout`. It defaults to 10 seconds in the MCP Java SDK. There is no property for it. Set it with a `McpClientCustomizer<HttpClientMcpTransport.Builder>` bean, which receives the name of the connection:

```java
@Bean
McpClientCustomizer<HttpClientMcpTransport.Builder> connectTimeoutCustomizer() {
    return (name, builder) -> builder.connectTimeout(Duration.ofSeconds(2));
}
```

连接超时决定请求在主机不响应的服务器上等待多久。第一个解析工具的请求会等待连接超时，之后该服务器会在 `unreachable-cool-down` 时间内被搁置。较低的连接超时可以缩短这第一次等待。

> [!quote]- 英文原文
> The connect timeout decides how long a request waits for a server whose host does not answer. The first request that resolves the tools waits for the connect timeout, and the server is then left alone for the `unreachable-cool-down` time. A lower connect timeout shortens that first wait.

> [!note] 说明
> 请在传输层 builder 上设置连接超时。通过 `customizeClient(...)` 或 `clientBuilder(...)` 在 JDK `HttpClient` builder 上设置的连接超时，会被传输层的值替换。

> [!quote]- 英文原文
> Set the connect timeout on the transport builder. A connect timeout set on the JDK `HttpClient` builder through `customizeClient(...)` or `clientBuilder(...)` is replaced by the value of the transport.

### STDIO 与其他传输（STDIO and Other Transports）

`spring.ai.mcp.client.stdio` 属性只会创建旧式客户端。若要通过其他传输访问现代服务器，请定义一个 `List<NamedModernClientMcpTransport>` bean。列表中的每个传输都会成为一个现代连接，同一个 `SyncMcpToolCallbackProvider` bean（`type=ASYNC` 时为 `AsyncMcpToolCallbackProvider`）会返回其工具。连接会为每个请求创建一个客户端，除非有一个通过属性配置且同名的连接：此时该传输会沿用那个连接的 `client-scope`。

> [!quote]- 英文原文
> The `spring.ai.mcp.client.stdio` properties create legacy clients only. To reach a modern server over another transport, define a `List<NamedModernClientMcpTransport>` bean. Each transport in the list becomes a modern connection, and the same `SyncMcpToolCallbackProvider` bean (`AsyncMcpToolCallbackProvider` with `type=ASYNC`) returns its tools. The connection has a client for each request, unless a connection configured with properties has the same name: then the transport takes the `client-scope` of that connection.

以下示例使用 MCP Java SDK 的 `StdioMcpClientTransport` 将现代服务器作为进程运行：

> [!quote]- 英文原文
> The following example runs a modern server as a process, with the `StdioMcpClientTransport` of the MCP Java SDK:

```java
@Bean
StdioMcpClientTransport filesTransport() {
    ServerParameters parameters = ServerParameters.builder("java")
        .args("-jar", "files-mcp-server.jar")
        .build();
    return StdioMcpClientTransport.builder(parameters).start();
}

@Bean
List<NamedModernClientMcpTransport> modernStdioTransports(StdioMcpClientTransport filesTransport) {
    return List.of(new NamedModernClientMcpTransport("files", filesTransport));
}
```

`start()` 会在创建 bean 时启动服务器进程。客户端并不拥有其传输，因此该传输是一个独立的 bean。应用上下文关闭时，Spring 会关闭它，从而终止服务器进程。

> [!quote]- 英文原文
> `start()` spawns the server process when the bean is created. A client does not own its transport, so the transport is a bean of its own. Spring closes it when the application context is closed, which ends the server process.

## MCP 客户端注解（MCP Client Annotations）

MCP 客户端 Boot Starter 会自动检测并注册注解方法，以处理各种 MCP 客户端操作：

- **@McpLogging**——处理来自 MCP 服务器的日志消息通知
- **@McpSampling**——处理来自 MCP 服务器的、用于 LLM 补全的采样请求
- **@McpElicitation**——处理用于收集用户额外信息的 elicitation 请求
- **@McpProgress**——处理长时间运行操作的进度通知
- **@McpToolListChanged**——处理服务器工具列表变化时的通知
- **@McpResourceListChanged**——处理服务器资源列表变化时的通知
- **@McpPromptListChanged**——处理服务器提示词列表变化时的通知

> [!quote]- 英文原文
> The MCP Client Boot Starter automatically detects and registers annotated methods for handling various MCP client operations:
>
> - **@McpLogging** - Handles logging message notifications from MCP servers
> - **@McpSampling** - Handles sampling requests from MCP servers for LLM completions
> - **@McpElicitation** - Handles elicitation requests to gather additional information from users
> - **@McpProgress** - Handles progress notifications for long-running operations
> - **@McpToolListChanged** - Handles notifications when the server's tool list changes
> - **@McpResourceListChanged** - Handles notifications when the server's resource list changes
> - **@McpPromptListChanged** - Handles notifications when the server's prompt list changes

用法示例：

> [!quote]- 英文原文
> Example usage:

```java
@Component
public class McpClientHandlers {

    @McpLogging(clients = "server1")
    public void handleLoggingMessage(LoggingMessageNotification notification) {
        System.out.println("Received log: " + notification.level() +
                          " - " + notification.data());
    }

    @McpSampling(clients = "server1")
    public CreateMessageResult handleSamplingRequest(CreateMessageRequest request) {
        // Process the request and generate a response
        String response = generateLLMResponse(request);

        return CreateMessageResult.builder(Role.ASSISTANT, response, "gpt-4")
            .build();
    }

    @McpProgress(clients = "server1")
    public void handleProgressNotification(ProgressNotification notification) {
        double percentage = notification.progress() * 100;
        System.out.println(String.format("Progress: %.2f%% - %s",
            percentage, notification.message()));
    }

    @McpToolListChanged(clients = "server1")
    public void handleToolListChanged(List<McpSchema.Tool> updatedTools) {
        System.out.println("Tool list updated: " + updatedTools.size() + " tools available");
        // Update local tool registry
        toolRegistry.updateTools(updatedTools);
    }
}
```

这些注解同时支持同步和异步实现，并可以使用 `clients` 参数针对特定客户端进行配置：

> [!quote]- 英文原文
> The annotations support both synchronous and asynchronous implementations, and can be configured for specific clients using the `clients` parameter:

```java
@McpLogging(clients = "server1")
public void handleServer1Logs(LoggingMessageNotification notification) {
    // Handle logs from specific server
    logToFile("server1.log", notification);
}

@McpSampling(clients = "server1")
public Mono<CreateMessageResult> handleAsyncSampling(CreateMessageRequest request) {
    return Mono.fromCallable(() -> {
        String response = generateLLMResponse(request);
        return CreateMessageResult.builder(Role.ASSISTANT, response, "gpt-4")
            .build();
    }).subscribeOn(Schedulers.boundedElastic());
}
```

有关所有可用注解及其使用模式的详细信息，请参阅 [MCP 客户端注解](https://docs.spring.io/spring-ai/reference/api/mcp/mcp-annotations-client.html)文档。

> [!quote]- 英文原文
> For detailed information about all available annotations and their usage patterns, see the [MCP Client Annotations](https://docs.spring.io/spring-ai/reference/api/mcp/mcp-annotations-client.html) documentation.

## 用法示例（Usage Example）

将相应的 starter 依赖添加到项目，并在 `application.properties` 或 `application.yml` 中配置客户端：

> [!quote]- 英文原文
> Add the appropriate starter dependency to your project and configure the client in `application.properties` or `application.yml`:

```yaml
spring:
  ai:
    mcp:
      client:
        enabled: true
        name: my-mcp-client
        version: 1.0.0
        request-timeout: 30s
        type: SYNC  # or ASYNC for reactive applications
        sse:
          connections:
            server1:
              url: http://localhost:8080
            server2:
              url: http://otherserver:8081
        streamable-http:
          connections:
            server3:
              url: http://localhost:8083
              endpoint: /mcp
        stdio:
          root-change-notification: false
          connections:
            server1:
              command: /path/to/server
              args:
                - --port=8080
                - --mode=production
              env:
                API_KEY: your-api-key
                DEBUG: "true"
```

MCP 客户端 bean 会自动配置并可供注入：

> [!quote]- 英文原文
> The MCP client beans will be automatically configured and available for injection:

```java
@Autowired
private List<McpSyncClient> mcpSyncClients;  // For sync client

// OR

@Autowired
private List<McpAsyncClient> mcpAsyncClients;  // For async client
```

启用工具回调时（默认行为），所有 MCP 客户端注册的 MCP 工具会以 `ToolCallbackProvider` 实例的形式提供：

> [!quote]- 英文原文
> When tool callbacks are enabled (the default behavior), the registered MCP Tools with all MCP clients are provided as a `ToolCallbackProvider` instance:

```java
@Autowired
private SyncMcpToolCallbackProvider toolCallbackProvider;
ToolCallback[] toolCallbacks = toolCallbackProvider.getToolCallbacks();
```

## 示例应用（Example Applications）

- [Brave 网页搜索聊天机器人](https://github.com/spring-projects/spring-ai-examples/tree/main/model-context-protocol/web-search/brave-chatbot)——使用 Model Context Protocol 与网页搜索服务器交互的聊天机器人。

- [默认 MCP 客户端 Starter](https://github.com/spring-projects/spring-ai-examples/tree/main/model-context-protocol/client-starter/starter-default-client)——使用默认 `spring-ai-starter-mcp-client` MCP 客户端 Boot Starter 的简单示例。

- [WebFlux MCP 客户端 Starter](https://github.com/spring-projects/spring-ai-examples/tree/main/model-context-protocol/client-starter/starter-webflux-client)——使用 `spring-ai-starter-mcp-client-webflux` MCP 客户端 Boot Starter 的简单示例。

- [现代 MCP 客户端](https://github.com/spring-projects/spring-ai-examples/tree/main/model-context-protocol/modern-migration/modern-client-from-legacy)——使用现代连接的同步客户端：包括客户端作用域、接收 `ToolContext` 的注解式 elicitation 与进度处理器、list-changed 处理器，以及与现代连接并列的旧式连接。

- [异步现代 MCP 客户端](https://github.com/spring-projects/spring-ai-examples/tree/main/model-context-protocol/modern-migration/modern-client-async)——设置为 `spring.ai.mcp.client.type=ASYNC` 的同一个客户端：响应式处理器、调用者身份以及响应式变更通知。

- [迁移到现代协议](https://github.com/spring-projects/spring-ai-examples/tree/main/model-context-protocol/modern-migration)——同一个工单应用在旧协议和现代协议下分别作为服务器与客户端的实现，以及每次迁移中的变化。

> [!quote]- 英文原文
> - [Brave Web Search Chatbot](https://github.com/spring-projects/spring-ai-examples/tree/main/model-context-protocol/web-search/brave-chatbot) - A chatbot that uses the Model Context Protocol to interact with a web search server.
>
> - [Default MCP Client Starter](https://github.com/spring-projects/spring-ai-examples/tree/main/model-context-protocol/client-starter/starter-default-client) - A simple example of using the default `spring-ai-starter-mcp-client` MCP Client Boot Starter.
>
> - [WebFlux MCP Client Starter](https://github.com/spring-projects/spring-ai-examples/tree/main/model-context-protocol/client-starter/starter-webflux-client) - A simple example of using the `spring-ai-starter-mcp-client-webflux` MCP Client Boot Starter.
>
> - [Modern MCP Client](https://github.com/spring-projects/spring-ai-examples/tree/main/model-context-protocol/modern-migration/modern-client-from-legacy) - A synchronous client with modern connections: client scopes, annotated elicitation and progress handlers that take the `ToolContext`, list-changed handlers, and a legacy connection next to a modern one.
>
> - [Asynchronous Modern MCP Client](https://github.com/spring-projects/spring-ai-examples/tree/main/model-context-protocol/modern-migration/modern-client-async) - The same client with `spring.ai.mcp.client.type=ASYNC`: reactive handlers, the caller identity and reactive change notifications.
>
> - [Migrating to the Modern Protocol](https://github.com/spring-projects/spring-ai-examples/tree/main/model-context-protocol/modern-migration) - The same ticket application on the legacy and the modern protocol, as servers and clients, with what changes in each migration.

## 更多资源（Additional Resources）

- [Spring AI 文档](https://docs.spring.io/spring-ai/reference/)

- [Model Context Protocol 规范](https://modelcontextprotocol.github.io/specification/)

- [Spring Boot 自动配置](https://docs.spring.io/spring-boot/docs/current/reference/html/features.html#features.developing-auto-configuration)

> [!quote]- 英文原文
> - [Spring AI Documentation](https://docs.spring.io/spring-ai/reference/)
>
> - [Model Context Protocol Specification](https://modelcontextprotocol.github.io/specification/)
>
> - [Spring Boot Auto-configuration](https://docs.spring.io/spring-boot/docs/current/reference/html/features.html#features.developing-auto-configuration)

---

**来源**：[MCP Client Boot Starter](https://docs.spring.io/spring-ai/reference/api/mcp/mcp-client-boot-starter-docs.html) · Spring AI 2.1.0 · 译于 2026-12-17
