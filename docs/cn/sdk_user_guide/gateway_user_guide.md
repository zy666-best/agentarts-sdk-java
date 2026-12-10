# Gateway SDK 使用指南

AgentArts Gateway SDK 提供 MCP 网关和目标的管理能力，始终使用 AK/SK 签名认证。

> 生产行为：客户端保留服务端 HTTP 状态和错误体，不把 401/403/5xx 转成空结果；创建默认 IAM agency 时仅将“已存在”的 409 视为幂等成功。

## 概述

Gateway 是 Model Context Protocol 的服务端网关，用于管理 MCP 工具的路由和调用。SDK 提供完整的网关和目标 CRUD 操作。

## 身份验证

Gateway 始终使用 AK/SK 签名认证：

```bash
export HUAWEICLOUD_SDK_AK="your-access-key"
export HUAWEICLOUD_SDK_SK="your-secret-key"
```

```powershell
$env:HUAWEICLOUD_SDK_AK = "your-access-key"
$env:HUAWEICLOUD_SDK_SK = "your-secret-key"
```

## 快速入门

```java
import com.fasterxml.jackson.databind.JsonNode;
import com.huaweicloud.agentarts.sdk.gateway.GatewayClient;
import com.huaweicloud.agentarts.sdk.service.http.RequestResult;
import java.util.Map;

try (GatewayClient client = new GatewayClient()) {
    // 创建网关
    RequestResult gw = client.createGateway("my-gateway", "测试网关");
    JsonNode gwData = (JsonNode) gw.getData();
    String gatewayId = gwData.has("id") ? gwData.get("id").asText()
            : gwData.get("gateway_id").asText();

    // 创建目标（targetConfiguration 必填）
    RequestResult target = client.createGatewayTarget(
            gatewayId, "my-target", "测试目标",
            Map.of("mcp_server", Map.of(
                    "endpoint", "https://example.com/mcp",
                    "server_type", "sse")),
            null);

    // 列出网关
    RequestResult list = client.listGateways();
}
```

## 管理面方法调用

> **须知**
>
> 为与华为云SDK保持同步更新，管理面方法的调用方式发生变更，需使用请求类构造参数，调用后返回对应的响应类。原有调用方式暂时保留，后续不再更新，计划下线，建议您尽快完成切换。

网关与网关目标的管理面方法通过`ControlPlaneClient`调用：使用华为云SDK提供的请求类构造参数，调用后返回对应的响应类。配置项与异常说明请参见[管理面API调用方式变更说明](management_plane_migration.md)。

**表1** 存量管理面方法对照

| 存量管理面方法（暂时保留） | 新方法 | 说明 |
| --- | --- | --- |
| `createGateway(name, description)` 等重载 | **createCoreGateway** | 创建网关 |
| `updateGateway(gatewayId, description)` 等重载 | **updateCoreGateway** | 更新网关 |
| `deleteGateway(gatewayId)` | **deleteCoreGateway** | 删除网关 |
| `getGateway(gatewayId)` | **showCoreGateway** | 获取网关详情 |
| `listGateways()` / `listGateways(name, limit, offset)` 等重载 | **listCoreGateways** | 查询网关列表 |
| `createGatewayTarget(gatewayId, name, description)` 等重载 | **createCoreGatewayTarget** | 创建网关目标 |
| `updateGatewayTarget(gatewayId, targetId, name, description, targetConfiguration, credentialProviderConfiguration)` | **updateCoreGatewayTarget** | 更新网关目标 |
| `deleteGatewayTarget(gatewayId, targetId)` | **deleteCoreGatewayTarget** | 删除网关目标 |
| `getGatewayTarget(gatewayId, targetId)` | **showCoreGatewayTarget** | 获取网关目标详情 |
| `listGatewayTargets(gatewayId)` / `listGatewayTargets(gatewayId, limit, offset)` | **listCoreGatewayTargets** | 查询网关目标列表 |

存量方法中的默认值填充（如默认 IAM agency、默认`credential_provider_configuration`）由 SDK 完成；新方法直接透传请求体，请按API参考构造参数。例如创建网关时如需指定 IAM 委托，请通过`withAgencyName(...)`显式设置，SDK 不再自动创建默认委托。

**表2** 管理面方法请求与响应类

| 新方法 | 请求类 | 响应类 | 参数说明 |
| --- | --- | --- | --- |
| createCoreGateway | CreateCoreGatewayRequest | CreateCoreGatewayResponse | [创建网关](https://support.huaweicloud.com/api-agentarts/CreateCoreGateway.html) |
| updateCoreGateway | UpdateCoreGatewayRequest | UpdateCoreGatewayResponse | [网关](https://support.huaweicloud.com/api-agentarts/agentarts_07_0028.html) |
| deleteCoreGateway | DeleteCoreGatewayRequest | DeleteCoreGatewayResponse | 同上 |
| showCoreGateway | ShowCoreGatewayRequest | ShowCoreGatewayResponse | 同上 |
| listCoreGateways | ListCoreGatewaysRequest | ListCoreGatewaysResponse | 同上 |
| createCoreGatewayTarget | CreateCoreGatewayTargetRequest | CreateCoreGatewayTargetResponse | [创建网关目标](https://support.huaweicloud.com/api-agentarts/CreateCoreGatewayTarget.html) |
| updateCoreGatewayTarget | UpdateCoreGatewayTargetRequest | UpdateCoreGatewayTargetResponse | [网关](https://support.huaweicloud.com/api-agentarts/agentarts_07_0028.html) |
| deleteCoreGatewayTarget | DeleteCoreGatewayTargetRequest | DeleteCoreGatewayTargetResponse | 同上 |
| showCoreGatewayTarget | ShowCoreGatewayTargetRequest | ShowCoreGatewayTargetResponse | 同上 |
| listCoreGatewayTargets | ListCoreGatewayTargetsRequest | ListCoreGatewayTargetsResponse | 同上 |

字段说明、是否必选、取值范围请参见[API参考](https://support.huaweicloud.com/api-agentarts/agentarts_07_0028.html)中对应接口页。请求类通过`withXxx(...)`链式设置参数，响应类通过`getXxx()`读取字段。

> 请求类中的`gatewayId`、`targetId`类型为`java.util.UUID`，响应类的`getGatewayId()`、`getTargetId()`同样返回`UUID`。若手上是字符串 ID，请用`UUID.fromString(id)`转换。

**创建网关**

```java
import com.huaweicloud.agentarts.sdk.controlplane.ControlPlaneClient;
import com.huaweicloud.sdk.agentarts.v1.model.CreateCoreGatewayRequest;
import com.huaweicloud.sdk.agentarts.v1.model.CreateCoreGatewayRequestBody;
import com.huaweicloud.sdk.agentarts.v1.model.CreateCoreGatewayResponse;

import java.util.UUID;

ControlPlaneClient cp = new ControlPlaneClient("cn-southwest-2");
CreateCoreGatewayResponse resp = cp.getSyncClient().createCoreGateway(
        new CreateCoreGatewayRequest().withBody(new CreateCoreGatewayRequestBody()
                .withName("your_gateway_name")));
UUID gatewayId = resp.getGatewayId();
System.out.println(gatewayId);
```

**查询网关列表**

```java
import com.huaweicloud.sdk.agentarts.v1.model.CoreGatewaySummary;
import com.huaweicloud.sdk.agentarts.v1.model.ListCoreGatewaysRequest;
import com.huaweicloud.sdk.agentarts.v1.model.ListCoreGatewaysResponse;

ListCoreGatewaysResponse resp = cp.getSyncClient().listCoreGateways(
        new ListCoreGatewaysRequest().withLimit(10));
System.out.println(resp.getTotal());
if (resp.getGateways() != null) {
    for (CoreGatewaySummary item : resp.getGateways()) {
        System.out.println(item.getGatewayId() + " " + item.getName());
    }
}
```

**创建网关目标**

```java
import com.huaweicloud.sdk.agentarts.v1.model.CoreGatewayMcpServerTargetConfiguration;
import com.huaweicloud.sdk.agentarts.v1.model.CoreGatewayTargetConfiguration;
import com.huaweicloud.sdk.agentarts.v1.model.CreateCoreGatewayTargetRequest;
import com.huaweicloud.sdk.agentarts.v1.model.CreateCoreGatewayTargetRequestBody;
import com.huaweicloud.sdk.agentarts.v1.model.CreateCoreGatewayTargetResponse;

CreateCoreGatewayTargetResponse resp = cp.getSyncClient().createCoreGatewayTarget(
        new CreateCoreGatewayTargetRequest()
                .withGatewayId(gatewayId)
                .withBody(new CreateCoreGatewayTargetRequestBody()
                        .withName("your_target_name")
                        .withTargetConfiguration(new CoreGatewayTargetConfiguration()
                                .withMcpServer(new CoreGatewayMcpServerTargetConfiguration()
                                        .withEndpoint("https://example.com/mcp")
                                        .withServerType(CoreGatewayMcpServerTargetConfiguration.ServerTypeEnum.SSE)))));
UUID targetId = resp.getTarget().getTargetId();
```

**删除网关**

```java
import com.huaweicloud.sdk.agentarts.v1.model.DeleteCoreGatewayRequest;

cp.getSyncClient().deleteCoreGateway(
        new DeleteCoreGatewayRequest().withGatewayId(gatewayId));
```

**异步调用**

异步调用使用`cp.getAsyncClient()`，方法名以`Async`结尾，返回`CompletableFuture`：

```java
import java.util.concurrent.CompletableFuture;

CompletableFuture<ListCoreGatewaysResponse> future = cp.getAsyncClient()
        .listCoreGatewaysAsync(new ListCoreGatewaysRequest().withLimit(10));
ListCoreGatewaysResponse resp = future.join();
```

网关会话、工具调用等数据面方法的调用方式不变，无需修改。

## API 参考

### 构造函数

```java
// 默认 SSL 验证
GatewayClient client = new GatewayClient();

// 禁用 SSL 验证
GatewayClient client = new GatewayClient(false);
```

### 存量管理面方法：网关管理

> 存量方法，后续不再更新，计划下线。建议改用新方法，请参见[管理面方法调用](#管理面方法调用)。

#### createGateway — 创建网关

```java
RequestResult result = client.createGateway(
    "my-gateway",     // name: 网关名称
    "描述文本",        // description: 可选描述
    "mcp",            // protocolType: 协议类型（默认 "mcp"）
    "iam",            // authorizerType: 认证类型（默认 "iam"）
    null              // agencyName: IAM 代理名称（可选）
);
```

**返回**：`RequestResult`（success, data, error, statusCode）

#### updateGateway — 更新网关

```java
RequestResult result = client.updateGateway("gateway-id", "新描述");
```

#### deleteGateway — 删除网关

```java
RequestResult result = client.deleteGateway("gateway-id");
```

#### getGateway — 获取网关

```java
RequestResult result = client.getGateway("gateway-id");
if (result.isSuccess()) {
    JsonNode data = result.getDataAsJson();
}
```

#### listGateways — 列出网关

```java
RequestResult result = client.listGateways(
    null,  // name: 按名称过滤（可选）
    10,    // limit: 分页大小
    0      // offset: 偏移量
);
```

### 存量管理面方法：目标管理

> 存量方法，后续不再更新，计划下线。建议改用新方法，请参见[管理面方法调用](#管理面方法调用)。

#### createGatewayTarget — 创建目标

```java
RequestResult result = client.createGatewayTarget(
    "gateway-id",          // gatewayId
    "my-target",           // name
    "目标描述",             // description
    null,                  // targetConfiguration（可选）
    null                   // credentialProviderConfiguration（可选）
);
```

#### updateGatewayTarget — 更新目标

```java
RequestResult result = client.updateGatewayTarget(
    "gateway-id", "target-id",
    "new-name", "new-description",
    null, null
);
```

#### deleteGatewayTarget — 删除目标

```java
RequestResult result = client.deleteGatewayTarget("gateway-id", "target-id");
```

#### getGatewayTarget — 获取目标

```java
RequestResult result = client.getGatewayTarget("gateway-id", "target-id");
```

#### listGatewayTargets — 列出目标

```java
RequestResult result = client.listGatewayTargets("gateway-id", 10, 0);
// gatewayId, limit, offset
```

## RequestResult 返回类型

存量`GatewayClient`的所有方法返回`RequestResult`；新方法返回对应的响应类，请参见[管理面方法调用](#管理面方法调用)：

| 属性 | 类型 | 说明 |
|------|------|------|
| `isSuccess()` | boolean | 请求是否成功（2xx 状态码） |
| `getStatusCode()` | int | HTTP 状态码 |
| `getData()` | Object | JSON 响应为 `JsonNode`，文本为 `String`，二进制为 `byte[]` |
| `getError()` | String | 错误信息（失败时） |
| `getHeaders()` | Map | 响应头 |

## 错误处理

```java
RequestResult result = client.createGateway("my-gw", "desc");
if (!result.isSuccess()) {
    System.err.println("Error " + result.getStatusCode() + ": " + result.getError());
} else {
    JsonNode data = result.getDataAsJson();
    String gatewayId = data.path("id").asText();
}
```

调用方应把非 2xx 当作失败，并记录状态码、request ID 和脱敏后的错误摘要。不要记录签名头、AK/SK、credential provider 返回值或完整响应头。

新方法调用失败时直接抛出华为云SDK的异常（如`ServiceResponseException`），不做转换，详见[管理面API调用方式变更说明](management_plane_migration.md)。

## IAM agency 与分页

以下 agency 自动创建与幂等处理逻辑仅在存量方法中生效；新方法`createCoreGateway`不会自动创建委托，请通过`withAgencyName(...)`显式指定。

未显式传入 `agencyName` 时，SDK 会确保默认 agency 和系统策略存在：创建成功后读取嵌套的 agency ID；遇到 409 时按名称分页查找并复用；策略已绑定的 409 同样按幂等成功处理。401、403、429 和 5xx 会继续向上抛出。

IAM marker 分页会检测重复 marker，避免后端异常导致无限循环。业务列表 API 仍由调用方根据 `limit`/`offset` 分页，不应假定单页包含全部网关或目标。

## 最佳实践

1. **使用 try-with-resources** 确保客户端资源正确释放
2. **检查 `isSuccess()`** 在访问 `getData()` 之前
3. **处理 403 错误** — 可能表示租户未开通 Gateway 服务
4. **复用客户端** — 每个进程复用少量客户端，并在关闭时调用 `close()`
5. **设置唯一名称和清理策略** — 自动化创建的网关/目标应携带运行标识，并在失败路径清理
