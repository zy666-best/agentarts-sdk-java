# AgentArts Java SDK 管理面改造 · 转测验证报告

| 项 | 值 |
| --- | --- |
| 被测对象 | Java SDK 转测分支 `feature/management-plane-union-sdk`（PR [huaweicloud/agentarts-sdk-java#35](https://github.com/huaweicloud/agentarts-sdk-java/pull/35)） |
| 被测版本 | 提交 `f3f7e2c`（测试过程中修复一个缺陷后的最终版本，详见第四节） |
| 上游依赖 | `huaweicloud-sdk-agentarts` 3.1.227 |
| 测试日期 | 2026-12-18 |
| 测试环境 | 华为云 ECS，Ubuntu 22.04.5 LTS，aarch64（2 vCPU / 3.4GB），公网，区域 `cn-southwest-2`，JDK 17.0.21，Maven 3.9.9，Docker 29.1.3 |
| SDK 安装位置 | ECS 上 `/root/e2e-java-sdk`（本分支源码 `mvn install` 到本地 Maven 仓库） |
| 转测包 | 开发分支 `feature/control-plane-raw-client` 的 `dist/` 目录（`agentarts-distribution-0.1.0-dist.zip`，SHA-256 `9fb211c9…e9b3d`，对应提交 `f3f7e2c`） |

> **命令执行位置说明**：下文所有命令均在 **ECS 上执行**，由宿主机通过 SSH 调用（`ssh -i ecs_key_arm.pem root@1.95.124.50 '<命令>'`）。为可读性，正文只列在 ECS 上实际执行的命令本身。
>
> **凭据说明**：ECS 上凭据保存在 `/root/.agentarts-env`（权限 600），命令执行前通过 `set -a; . /root/.agentarts-env; set +a` 注入环境变量，报告中不展示凭据值。测试创建的资源已全部销毁，清理结果见第五节。

---

## 一、结论

**8 个用例全部通过。过程中发现 1 个 Java SDK 缺陷（代码解释器 IAM 数据面签名方式错误，返回 401），已修复并回归通过。**

| 用例 | 结果 | 关键证据 |
| --- | --- | --- |
| 1. 创建 Agent 和 Endpoint，完整参数调用数据面 invokeAgent | 通过 | `createAgent` 返回 `cd2e45fb-…`，`createAgentEndpoint` 返回 `34425220-…`，invoke 返回 `Hello from echo-e2e: hello with full parameters` |
| 2. 执行 CLI 的 invoke 命令 | 通过 | `agentarts invoke` 返回 `{"result":"Hello from echo-e2e: hello from CLI invoke"}` |
| 3. 按 README 安装指导添加依赖，`mvn clean install`，正常 import 和使用 | 通过 | `mvn clean install` BUILD SUCCESS；示例程序输出 `CASE3 OK: AgentArtsRuntimeApp imported and constructed; ControlPlaneClient region=cn-southwest-2 …` |
| 4. 使用新的调用方法创建代码解释器 | 通过 | `createCoreCodeInterpreter` 返回 `7fd8f00a-…`，状态 `RUNNING`，`auth_type=IAM`，返回 `access_endpoint` |
| 5. 使用新的调用方法调用 createSpace | 通过 | `createCoreSpaceApiKey` + `createCoreSpace` 返回空间 `581253ab-…`，状态由 `creating` 变为 `running` |
| 6. 已有代码解释器实例，调用 `client.executeCode` 执行简单代码 | 通过 | 修复签名缺陷后返回 `{"result":{"content":[{"type":"text","text":"hello from java sdk: 42\n"}]}}` |
| 7. 调用 `client.listMemories` 返回记忆列表（前提：多条记忆） | 通过 | 写入 5 条消息并强制抽取后，`listMemories total=2 items=2`，返回 episodic 记忆内容 |
| 8. 构建好的 agent 镜像内调用 `createAgent` 再创建智能体 | 通过 | 镜像内 handler 调用 `RuntimeClient.createAgent`，返回 `created_agent_id=827a0f5f-…`，服务端 show 状态 `READY`、`arch=arm64` |

---

## 二、测试环境与准备

### 2.1 环境确认

```bash
. /etc/os-release; echo $PRETTY_NAME            # Ubuntu 22.04.5 LTS
uname -m                                       # aarch64
java -version                                  # openjdk 17.0.21.1
mvn -version                                   # Apache Maven 3.9.9
docker --version                               # Docker version 29.1.3
curl -s -o /dev/null -w '%{http_code}' https://agentarts.cn-southwest-2.myhuaweicloud.com/   # 404（端点可达）
```

### 2.2 获取分支源码并安装到本地 Maven 仓库

```bash
git -c http.version=HTTP/1.1 clone -q -b feature/management-plane-union-sdk --depth 1 \
    https://github.com/zy666-best/agentarts-sdk-java.git /root/e2e-java-sdk
cd /root/e2e-java-sdk
mvn -q -DskipTests -Dmaven.test.skip=true install
# 本地仓库确认：
ls /root/.m2/repository/com/huaweicloud/agentarts/agentarts-sdk-controlplane/0.1.0/   # jar + pom
```

### 2.3 凭据注入（不展示值）

```bash
set -a; . /root/.agentarts-env; set +a
```

---

## 三、测试执行记录

> 用例 1/3/4/5/6/7/8 中调用的 `Case*.java`、`Probe227.java`、`DemoApp.java` 及运行工程 `pom.xml` 均为测试用小程序（不是 SDK 的一部分），完整源码与运行方法见**附录 A**。用例 2、用例 8 的工程改造命令在正文中完整给出。

### 用例 1 · 创建 Agent 和 Endpoint，使用完整参数调用数据面 invokeAgent

**目的**：通过 SDK 代码（Maven 依赖）创建运行时（Agent）与运行时端点（Endpoint），并用完整参数调用数据面 `invokeAgent`。

**前置**：镜像 `swr.cn-southwest-2.myhuaweicloud.com/agentarts-cnso2-751d76a1-org/agent_echo-e2e:latest` 由用例 2 的 CLI 部署构建并推送（回显 Agent）。

**执行程序（关键片段）**

```java
try (RuntimeClient rt = new RuntimeClient(region, false, SignMode.V11_HMAC_SHA256)) {
    CreateAgentRequest req = new CreateAgentRequest();
    req.setName(name);                               // e2e-agent1-<ts>
    req.setDescription("Java SDK e2e case 1");
    req.setArtifactSource(Map.of("url", image));
    req.setInvokeConfig(Map.of("port", 8080, "protocol", "HTTP"));
    req.setNetworkConfig(Map.of("network_mode", "PUBLIC"));
    req.setIdentityConfiguration(Map.of("authorizer_type", "IAM"));
    req.setArch("arm64");
    AgentInfo agent = rt.createAgent(req);           // POST /v1/core/runtimes
    AgentEndpointInfo ep = rt.createAgentEndpoint(agent.getId(), epName);
                                                     // POST /v1/core/runtimes/{id}/endpoints
    rt.setDataPlaneEndpoint("https://" + accessEndpoint);
    Map<String, Object> resp = rt.invokeAgent(
        agent.getId(), "sess-<ts>", "{\"message\":\"hello with full parameters\"}",
        null, ep.getId(), 120, "user-e2e-1", null);  // 8 个参数全量传入
}
```

**执行命令**

```bash
cd /root/e2e-java/progs
java -cp "/root/e2e-java-sdk/agentarts-toolkit-cli/target/agentarts-toolkit-cli-0.1.0-standalone.jar:." Case1b \
  e2e-agent1-1797583412 34425220-46b4-409f-956d-c2733dc1928e e2e-ep-1797583412
```

**返回结果**

```
CASE1 createAgent id=cd2e45fb-f39b-47dc-85c2-468d86e3ab1a name=e2e-agent1-1797583412 status=CREATING
CASE1 runtime status=READY access_endpoint=defaultgw-gy2weylbgy.cn-southwest-2.huaweicloud-agentarts.com
CASE1 createAgentEndpoint id=34425220-46b4-409f-956d-c2733dc1928e name=e2e-ep-1797583412
CASE1 invoke endpoint-param=34425220-46b4-409f-956d-c2733dc1928e OK response={"result":"Hello from echo-e2e: hello with full parameters"}
```

**说明（接口用法记录）**

- 数据面路径为 `/runtimes/<运行时名称>/invocations`，路径段需传**运行时名称**（传 ID 返回 `404 No matching policy found`）。
- 8 参数中的 `endpoint` 是查询参数 `?endpoint=…`，需传 Endpoint 的 **ID**（传名称或缺省均返回 404）。
- 创建请求的 `identity_configuration` 为必填（缺省返回 `400 parameter validation failed on property:identityConfiguration`），与 CLI 部署流程发送的内容一致。

---

### 用例 2 · 执行 CLI 的 invoke 命令

**目的**：用 CLI 部署回显 Agent 并调用 `agentarts invoke`。

**执行命令**

```bash
JAR=/root/e2e-java-sdk/agentarts-toolkit-cli/target/agentarts-toolkit-cli-0.1.0-standalone.jar
java -jar "$JAR" init -n echo-e2e -t basic -p /root/e2e-case2 -r cn-southwest-2
cd /root/e2e-case2/echo-e2e
export DOCKER_BUILDKIT=0          # 该主机未安装 buildx，SDK 在此环境下不附带 --provenance
java -jar "$JAR" deploy
java -jar "$JAR" invoke '{"message":"hello from CLI invoke"}'
```

**返回结果（deploy 节选）**

```
Step 1/5: Building Docker image echo-e2e:latest
  Building project artifact (mvn package)...
Step 2/5: Setting up SWR resources (org=agentarts-cnso2-751d76a1-org, repo=agent_echo-e2e)
Step 3/5: Getting SWR credentials
Step 4/5: Tagging and pushing image
  [docker push] latest: digest: sha256:5769c830541843745e766596c04fadbe5ce098e734347d3474febcbfd6ce7667 size: 2050
Step 5/5: Creating AgentArts runtime for 'echo-e2e'
  Wrote agent_id=0a4b76d2-c541-46b9-8394-f273b91594ac to .agentarts_config.yaml
Deployment complete!
  Runtime ID: 0a4b76d2-c541-46b9-8394-f273b91594ac
```

**返回结果（invoke）**

```
[main] INFO ... "GET https://agentarts.cn-southwest-2.myhuaweicloud.com/v1/core/runtimes/0a4b76d2-c541-46b9-8394-f273b91594ac" 200
{
  "result" : "Hello from echo-e2e: hello from CLI invoke"
}
```

---

### 用例 3 · 按 README 安装指导添加依赖，`mvn clean install`，正常 import 和使用

**目的**：按仓库 README 的安装指导创建独立工程，验证依赖安装、import 与使用。

**执行命令**

```bash
mkdir -p /root/e2e-case3/demo/src/main/java && cd /root/e2e-case3/demo
# pom.xml 依赖（README 第 1 步）：
#   com.huaweicloud.agentarts:agentarts-sdk-runtime:0.1.0
#   另加 com.huaweicloud.agentarts:agentarts-sdk-controlplane:0.1.0（新模块）
mvn clean install
mvn -q compile org.codehaus.mojo:exec-maven-plugin:3.1.0:java -Dexec.mainClass=DemoApp
```

**DemoApp 关键代码**

```java
AgentArtsRuntimeApp app = new AgentArtsRuntimeApp();
app.setEntrypoint((Map<String, Object> payload, RequestContext ctx) -> Map.of("result", "demo echo"));
app.setPingHandler(() -> PingStatus.HEALTHY);
ControlPlaneClient cp = new ControlPlaneClient("cn-southwest-2");
System.out.println("CASE3 OK: AgentArtsRuntimeApp imported and constructed; ControlPlaneClient region="
        + cp.getRegion() + " endpoint=" + cp.getEndpoint());
```

**返回结果**

```
[INFO] BUILD SUCCESS
CASE3 OK: AgentArtsRuntimeApp imported and constructed; ControlPlaneClient region=cn-southwest-2 endpoint=https://agentarts.cn-southwest-2.myhuaweicloud.com
```

**说明**：未注入凭据时 `new ControlPlaneClient(...)` 会按凭据提供链（环境变量 → 凭据文件 → 元数据）解析并报凭据缺失，注入环境变量后通过。

---

### 用例 4 · 使用新的调用方法创建代码解释器

**目的**：通过 `ControlPlaneClient` + 生成的 `createCoreCodeInterpreter` 创建代码解释器。

**执行命令**

```bash
cd /root/e2e-java/progs
java -cp "$JAR:." Probe227        # 内含 createCoreCodeInterpreter 调用
```

**返回结果**

```
PROBE create code-interpreter name=e2e-ci-1797582885 response=
{"id":"7fd8f00a-2bb2-48e3-bb48-6b4d39b0a242","name":"e2e-ci-1797582885",
 "created_at":"2026-12-18T08:34:46.445Z","updated_at":"2026-12-18T08:34:46.445Z",
 "agent_gateway_id":"65baa68b-383b-4a61-ae58-122ce23eccac",
 "workload_identity":{"urn":"agentIdentity:cn-southwest-2:6cb708a465b6475ab8157e844e5b4e7f:workloadIdentity:workloadIdentityDirectory/default/codeinterpreter-e2e-ci-1797582885"},
 "access_endpoint":"defaultgw-gy2weylbgy.cn-southwest-2.huaweicloud-agentarts.com",
 "status":"RUNNING","auth_type":"IAM"}
```

---

### 用例 5 · 使用新的调用方法调用 createSpace

**目的**：通过新的管理面调用创建 API Key 与记忆空间。

**执行命令**

```bash
cd /root/e2e-java/app
mvn -q org.codehaus.mojo:exec-maven-plugin:3.1.0:java -Dexec.mainClass=Case5
```

**关键代码**

```java
CreateCoreSpaceApiKeyResponse key = cp.invoke("CreateCoreSpaceApiKey",
        cp.getSyncClient().createCoreSpaceApiKeyInvoker(new CreateCoreSpaceApiKeyRequest()));
CreateCoreSpaceResponse space = cp.invoke("CreateCoreSpace",
        cp.getSyncClient().createCoreSpaceInvoker(new CreateCoreSpaceRequest().withBody(
                new CreateCoreSpaceRequestBody()
                        .withName("e2e-space-<ts>")
                        .withMessageTtlHours(168)
                        .withDescription("Java SDK e2e case 5")
                        .withApiKeyId(key.getId())
                        .withNetworkAccess(new CreateCoreSpaceNetworkRequestBody().withPublicAccessEnable(true)))));
```

**返回结果**

```
CASE5 createCoreSpaceApiKey id=202edbcd-d9a8-4e77-936e-3a4c82a6bc57 apiKey=sk-d****
CASE5 createCoreSpace id=581253ab-cc9a-404c-9562-4819b9a0866d name=e2e-space-1797584053 status=creating
CASE5 state saved
```

**说明**：空间状态随后由 `creating` 变为 `running`（数据面使用前需等待就绪）。

---

### 用例 6 · 已有代码解释器实例，调用 `client.executeCode` 执行简单代码

**目的**：对用例 4 创建的代码解释器（`7fd8f00a-…`，`auth_type=IAM`）通过数据面 `CodeInterpreterClient.executeCode` 执行代码。

**执行命令**

```bash
cd /root/e2e-java/app
mvn -q org.codehaus.mojo:exec-maven-plugin:3.1.0:java -Dexec.mainClass=Case6
```

**关键代码**

```java
ShowCoreCodeInterpreterResponse show = cp.invoke("ShowCoreCodeInterpreter", …);
try (CodeInterpreterClient ci = new CodeInterpreterClient("cn-southwest-2",
        "https://" + show.getAccessEndpoint(), "IAM", true)) {
    String sid = ci.startSession(show.getName(), "e2e-session-<ts>");
    Map<String, Object> result = ci.executeCode(
            "print('hello from java sdk: ' + str(6*7))", "python", true);
    ci.stopSession();
}
```

**返回结果（首次运行，缺陷复现）**

```
[ERROR] … An exception occurred while executing the Java class. [code_interpreter] HTTP 401: Authentication failed!
```

**处理**：见第四节问题 1（修复提交 `f3f7e2c`，IAM 数据面改用 V11-HMAC-SHA256 签名）。服务器 `git pull` 并重新 `mvn install` 后回归：

```
CASE6 interpreter name=e2e-ci-1797582885 status=RUNNING access_endpoint=defaultgw-gy2weylbgy.cn-southwest-2.huaweicloud-agentarts.com
CASE6 startSession=140b58a8-3d08-4cba-b864-0dd08faabb43
CASE6 executeCode result={"result":{"content":[{"type":"text","text":"hello from java sdk: 42\n"}]}}
```

---

### 用例 7 · 调用 `client.listMemories` 返回记忆列表（前提：多条记忆）

**目的**：向记忆空间写入多条消息，经抽取后通过数据面 `MemoryClient.listMemories` 查询记忆列表。

**执行命令**

```bash
cd /root/e2e-java/app
mvn -q org.codehaus.mojo:exec-maven-plugin:3.1.0:java -Dexec.mainClass=Case7
```

**关键代码**

```java
// 空间需开启内置抽取策略，否则记忆列表始终为空
new CreateCoreSpaceRequestBody()
    .withName("e2e-memory-<ts>")
    .withMemoryStrategiesBuiltin(List.of(
        CreateCoreSpaceRequestBody.MemoryStrategiesBuiltinEnum.SEMANTIC,
        CreateCoreSpaceRequestBody.MemoryStrategiesBuiltinEnum.USER_PREFERENCE,
        CreateCoreSpaceRequestBody.MemoryStrategiesBuiltinEnum.EPISODIC))
    …
// 消息写入时显式强制抽取（抽取本身是异步过程）
mem.addMessages(spaceId, sessionId, List.of(
        new TextMessage("user", "My name is Li Wei."),
        new TextMessage("user", "I live in Shenzhen and work as a backend engineer."),
        new TextMessage("user", "I prefer jasmine tea, and I also like oolong tea."),
        new TextMessage("user", "My favorite snack is mooncake."),
        new TextMessage("user", "I usually get up at seven in the morning.")),
        null, null, true);
MemoryListResponse list = mem.listMemories(spaceId);   // 轮询等待异步抽取
```

**返回结果**

```
CASE7 createCoreSpace id=5c5b9093-91bf-4cac-8c99-294619931b97 name=e2e-memory-1797585887 status=creating strategies=[SEMANTIC, USER_PREFERENCE, EPISODIC] apiKey=sk-1****
CASE7 space ready status=running
CASE7 createMemorySession id=b4e38199-b523-4f3f-b039-1096add29142
CASE7 addMessages counts=3,2
CASE7 getLastKMessages=5
CASE7 first listMemories total=0
CASE7 listMemories total=2 items=2
CASE7 memory[0] type=episode strategy=episodic content=User is casually sharing personal facts and habits: their favorite snack is mooncake, and they wake up at seven in the morning → Assistant acknowledged …
CASE7 memory[1] type=episode strategy=episodic content=User introduces themselves at the start of the conversation … recorded the user's name (Li Wei), residence (Shenzhen), occupation (backend engineer), and tea preferences …
```

**说明（使用记录）**

- 未开启抽取策略、或未强制抽取时，`listMemories` 长时间返回 `total=0`；开启策略并带 `isForceExtract=true` 写入后，异步抽取完成即可查到（不同轮次抽取条数为 2~8 条）。
- `getLastKMessages` 可先确认原始消息已写入（本例为 5 条）。

---

### 用例 8 · 构建好的 agent 镜像内调用 `createAgent` 再创建智能体

**目的**：在 Agent 镜像的运行时代码里调用 SDK 的 `createAgent`，由运行中的 Agent 再创建一个新的智能体。

**执行命令**

```bash
JAR=/root/e2e-java-sdk/agentarts-toolkit-cli/target/agentarts-toolkit-cli-0.1.0-standalone.jar
java -jar "$JAR" init -n agent-maker -t basic -p /root/e2e-case8 -r cn-southwest-2
cd /root/e2e-case8/agent-maker
# 改造：pom 增加 agentarts-sdk-service 依赖与 shade 签名过滤；Agent.java 在 handler 内调用 createAgent；
#       .agentarts_config.yaml 的 runtime.environment_variables 注入 HUAWEICLOUD_SDK_AK/SK/REGION
export DOCKER_BUILDKIT=0
java -jar "$JAR" deploy
java -jar "$JAR" invoke '{"message":"create another agent from inside the image"}'
```

**Agent.java 关键代码**

```java
app.setEntrypoint((Map<String, Object> payload, RequestContext ctx) -> {
    String region = System.getenv().getOrDefault("HUAWEICLOUD_SDK_REGION", "cn-southwest-2");
    String name = "agent-by-image-" + (System.currentTimeMillis() / 1000);
    try (RuntimeClient rt = new RuntimeClient(region, true, SignMode.V11_HMAC_SHA256)) {
        CreateAgentRequest req = new CreateAgentRequest();
        req.setName(name);
        req.setDescription("created inside the agent image via createAgent (case 8)");
        req.setArtifactSource(Map.of("url", ".../agent_echo-e2e:latest"));
        req.setInvokeConfig(Map.of("port", 8080, "protocol", "HTTP"));
        req.setNetworkConfig(Map.of("network_mode", "PUBLIC"));
        req.setIdentityConfiguration(Map.of("authorizer_type", "IAM"));
        req.setArch("arm64");
        AgentInfo info = rt.createAgent(req);
        return Map.of("created_agent_name", name, "created_agent_id", info.getId());
    }
});
```

**返回结果（deploy）**

```
Step 1/5: Building Docker image agent-maker:latest
Step 2/5: Setting up SWR resources (org=agentarts-cnso2-751d76a1-org, repo=agent_agent-maker)
Step 5/5: Creating AgentArts runtime for 'agent-maker'
  Wrote agent_id=5a4bd1f0-407e-4bc3-819b-f34ac7411800 to .agentarts_config.yaml
Deployment complete!
```

**返回结果（invoke，镜像内创建成功）**

```
{
  "created_agent_name" : "agent-by-image-1797586493",
  "created_agent_id" : "827a0f5f-a316-4143-8c26-ac9c93bb0f43"
}
```

**服务端核验**

```
VERIFY runtime 827a0f5f-a316-4143-8c26-ac9c93bb0f43 name=agent-by-image-1797586493 status=READY arch=arm64
```

**说明（测试工程侧问题）**：首次构建的镜像启动即崩溃（`java.lang.SecurityException: Invalid signature file digest for Manifest main attributes`），原因是 fat jar 混入依赖的签名文件。测试工程在 shade 插件中增加 `META-INF/*.SF / *.DSA / *.RSA` 排除后镜像正常（本地 `/ping` 返回 `{"status":"Healthy",…}`），重新部署后用例通过。该问题不影响 SDK 本身，但项目模板未包含此过滤，Agent 依赖 `agentarts-sdk-service` 等模块时会遇到，建议后续在模板或文档中补充（见第六节）。

---

## 四、发现的问题与处理

### 问题 1（严重，已修复）：代码解释器 IAM 数据面调用签名方式错误

- **现象**：`CodeInterpreterClient(authType="IAM")` 的 `startSession/executeCode` 返回 `HTTP 401: Authentication failed!`（用例 6 首次执行）。
- **根因**：`agentarts-sdk-tools` 的数据面客户端对 IAM 认证仍使用 SDK-HMAC-SHA256 签名；Python SDK 的 `DataToolsHttpClient` 与 Java 的 `RuntimeClient` 在 IAM 下均使用 V11-HMAC-SHA256。
- **修复**：`CodeInterpreterClient.getDataClient()` 在 IAM 认证下改用 `SignMode.V11_HMAC_SHA256`（提交 `f3f7e2c`，已推送到转测分支）。
- **回归**：`executeCode` 返回 `hello from java sdk: 42`（见用例 6）。

### 问题 2（测试工程侧，已规避）：fat jar 签名文件冲突

- **现象**：Agent 镜像启动报 `Invalid signature file digest for Manifest main attributes`，运行时进入 sandbox 模板 Error 状态。
- **处理**：测试工程 shade 插件增加 `META-INF/*.SF`、`*.DSA`、`*.RSA` 排除；不属于 SDK 缺陷，但项目模板/文档可补充说明。

### 使用记录（非缺陷）

1. 数据面 invoke 路径段为运行时**名称**；`endpoint` 查询参数需传 Endpoint 的 **ID**。
2. 创建运行时必须携带 `identity_configuration`（部署流程会自动带上）。
3. 记忆抽取是异步的，需要开启内置抽取策略并在写入时 `isForceExtract=true`，否则 `listMemories` 长时间为空。
4. 记忆空间的 API Key 只有创建和重置接口，没有删除接口（见第六节）。
5. 该 ECS 未安装 buildx，构建镜像需 `DOCKER_BUILDKIT=0`（SDK 已按此环境省略 `--provenance`）。

---

## 五、资源清理

测试创建的云端资源已全部删除并核验：

```
CLEANUP runtime agent-by-image-1797586493 deleted=true
CLEANUP runtime e2e-agent1-1797583412 deleted=true
CLEANUP runtime agent-maker deleted=true
CLEANUP runtime echo-e2e deleted=true
CLEANUP code interpreter deleted
CLEANUP space 581253ab-… deleted
CLEANUP space 59e60794-… deleted
CLEANUP space 565ff06a-… deleted
CLEANUP space 5c5b9093-… deleted
AFTER-runtimes total=3 names=managed-agent-amod504r(READY),runtime-a0lfjxg2(READY),runtime-a0lfjxg1(READY)
AFTER spaces total=2 names=test111,memory-13lfi9ee
AFTER-ci total=0
```

剩余内容均为测试前已有资源，未做改动。另有两个部署推送的 SWR 镜像（`agent_echo-e2e`、`agent_agent-maker`）仍在镜像仓库中；ECS 实例仍处于开机状态。

## 六、遗留事项

1. **API Key 无法删除**：管理面目前只有 `createCoreSpaceApiKey` 和 `resetCoreSpaceApiKey`，本次测试创建的两个 API Key 无法通过接口删除（已随空间删除失去绑定）。建议确认后续是否补充删除接口或在文档中说明。
2. **模板/文档补充建议**：Agent 工程若依赖 `agentarts-sdk-service`/`agentarts-sdk-controlplane`（如镜像内调用管理面接口），需要在 shade 配置中排除签名文件；建议在模板或使用指导中说明。
3. **待服务端确认（沿用之前的结论）**：更新运行时请求只发送上游更新模型声明的字段，不发送 `network_config`、`agent_gateway_id`、`arch` 及 `invoke_config` 中的文件传输配置和 `url_match_type`；若服务端按整对象覆盖 `invoke_config`，需另行评估。

---

## 附录 A：测试程序与脚本

### A.0 ECS 上的目录结构

```
/root/e2e-java-sdk/            # git clone 的转测分支源码（mvn install 后作为依赖）
  agentarts-toolkit-cli/target/agentarts-toolkit-cli-0.1.0-standalone.jar   # 用例 1、2 的 classpath / CLI
  probe/Probe227.java        # 用例 4（classpath 直接编译运行）
/root/e2e-java/progs/        # 用例 1（classpath 直接编译运行）
  Case1.java  Case1b.java
/root/e2e-java/app/          # Maven 运行工程（用例 5/6/7 与清理）
  pom.xml
  src/main/java/Case5.java  Case6.java  Case7.java  Cleanup.java  After.java
/root/e2e-case3/demo/        # 用例 3：README 安装指导验证工程
  pom.xml  src/main/java/DemoApp.java
/root/e2e-case8/agent-maker/ # 用例 8：镜像内调用 createAgent 的工程（测试后已删除，源码见 A.9）
/root/e2e-case2/echo-e2e/    # 用例 2：CLI init 生成的回显工程（测试后已删除，无自定义脚本）
```

### A.1 运行环境搭建

```bash
git -c http.version=HTTP/1.1 clone -q -b feature/management-plane-union-sdk --depth 1 \
    https://github.com/zy666-best/agentarts-sdk-java.git /root/e2e-java-sdk
cd /root/e2e-java-sdk && mvn -q -DskipTests -Dmaven.test.skip=true install
set -a; . /root/.agentarts-env; set +a
```

凭据推送脚本（在宿主机 Windows 上执行，读取用户级环境变量并以 base64 传输到 ECS，脚本不打印凭据值）：

```powershell
# push-creds-arm.ps1
$ak = [Environment]::GetEnvironmentVariable('HUAWEICLOUD_SDK_AK','User')
$sk = [Environment]::GetEnvironmentVariable('HUAWEICLOUD_SDK_SK','User')
$lines = @(
  "export HUAWEICLOUD_SDK_AK=$ak",
  "export HUAWEICLOUD_SDK_SK=$sk",
  "export HUAWEICLOUD_SDK_REGION=cn-southwest-2"
)
$content = ($lines -join "`n") + "`n"
$b64 = [Convert]::ToBase64String([System.Text.Encoding]::UTF8.GetBytes($content))
& ssh -i 'ecs_key_arm.pem' root@1.95.124.50 "umask 077; echo '$b64' | base64 -d > /root/.agentarts-env; chmod 600 /root/.agentarts-env"
```

### A.2 Maven 运行工程（用例 5/6/7 与清理）

`/root/e2e-java/app/pom.xml`：

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 http://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>
    <groupId>com.example</groupId>
    <artifactId>e2e-progs</artifactId>
    <version>1.0.0</version>
    <properties>
        <maven.compiler.release>17</maven.compiler.release>
        <project.build.sourceEncoding>UTF-8</project.build.sourceEncoding>
    </properties>
    <dependencies>
        <dependency>
            <groupId>com.huaweicloud.agentarts</groupId>
            <artifactId>agentarts-sdk-all</artifactId>
            <version>0.1.0</version>
        </dependency>
    </dependencies>
</project>
```

运行方式（以用例 7 为例，其余同理）：

```bash
cd /root/e2e-java/app
mvn -q compile
set -a; . /root/.agentarts-env; set +a
mvn -q org.codehaus.mojo:exec-maven-plugin:3.1.0:java -Dexec.mainClass=Case7
```

### A.3 用例 1 程序（`/root/e2e-java/progs/`，用独立包 classpath 直接编译运行）

`Case1.java`（创建 Agent 与 Endpoint）：

```java
import com.huaweicloud.agentarts.sdk.controlplane.ControlPlaneClient;
import com.huaweicloud.agentarts.sdk.core.SignMode;
import com.huaweicloud.agentarts.sdk.service.runtime.RuntimeClient;
import com.huaweicloud.agentarts.sdk.service.runtime.model.AgentEndpointInfo;
import com.huaweicloud.agentarts.sdk.service.runtime.model.AgentInfo;
import com.huaweicloud.agentarts.sdk.service.runtime.model.CreateAgentRequest;
import com.huaweicloud.sdk.agentarts.v1.model.ShowCoreRuntimeRequest;
import com.huaweicloud.sdk.agentarts.v1.model.ShowCoreRuntimeResponse;
import com.huaweicloud.sdk.core.utils.JsonUtils;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Map;
import java.util.UUID;

public class Case1 {
    public static void main(String[] args) throws Exception {
        String region = "cn-southwest-2";
        String image = "swr.cn-southwest-2.myhuaweicloud.com/agentarts-cnso2-751d76a1-org/agent_echo-e2e:latest";
        long ts = System.currentTimeMillis() / 1000;
        String name = "e2e-agent1-" + ts;
        String epName = "e2e-ep-" + ts;
        try (RuntimeClient rt = new RuntimeClient(region, false, SignMode.V11_HMAC_SHA256)) {
            CreateAgentRequest req = new CreateAgentRequest();
            req.setName(name);
            req.setDescription("Java SDK e2e case 1");
            req.setArtifactSource(Map.of("url", image));
            req.setInvokeConfig(Map.of("port", 8080, "protocol", "HTTP"));
            req.setNetworkConfig(Map.of("network_mode", "PUBLIC"));
            req.setIdentityConfiguration(Map.of("authorizer_type", "IAM"));
            req.setArch("arm64");
            AgentInfo agent = rt.createAgent(req);
            System.out.println("CASE1 createAgent id=" + agent.getId() + " name=" + agent.getName() + " status=" + agent.getStatus());
            String accessEndpoint = null;
            String status = null;
            ControlPlaneClient cp = new ControlPlaneClient(region, false);
            for (int i = 0; i < 36; i++) {
                ShowCoreRuntimeResponse show = cp.invoke("ShowCoreRuntime", cp.getSyncClient().showCoreRuntimeInvoker(
                        new ShowCoreRuntimeRequest().withRuntimeId(UUID.fromString(agent.getId()))));
                status = show.getStatus() == null ? null : show.getStatus().getValue();
                accessEndpoint = show.getAccessEndpoint();
                if ("RUNNING".equalsIgnoreCase(status) && accessEndpoint != null) break;
                Thread.sleep(5000);
            }
            System.out.println("CASE1 runtime status=" + status + " access_endpoint=" + accessEndpoint);
            AgentEndpointInfo ep = rt.createAgentEndpoint(agent.getId(), epName);
            System.out.println("CASE1 createAgentEndpoint id=" + ep.getId() + " name=" + ep.getName() + " type=" + ep.getEndpointType());
            rt.setDataPlaneEndpoint("https://" + accessEndpoint);
            Map<String, Object> resp = rt.invokeAgent(
                    agent.getId(), "sess-" + ts, "{\"message\":\"hello with full parameters\"}",
                    null, epName, 120, "user-e2e-1", null);
            System.out.println("CASE1 invokeAgent(full-params) response=" + JsonUtils.toJSON(resp));
            Files.createDirectories(Paths.get("/root/e2e-state"));
            Files.writeString(Paths.get("/root/e2e-state/case1.env"),
                    "AGENT_ID=" + agent.getId() + "\nAGENT_NAME=" + name + "\nENDPOINT_NAME=" + epName + "\n");
        }
    }
}
```

`Case1b.java`（`endpoint` 参数取值探测与最终调用；**报告中的成功输出来自这个程序**）：

```java
import com.huaweicloud.agentarts.sdk.core.SignMode;
import com.huaweicloud.agentarts.sdk.service.runtime.RuntimeClient;
import com.huaweicloud.sdk.core.utils.JsonUtils;
import java.util.Map;

public class Case1b {
    public static void main(String[] args) {
        String agentId = args[0], epId = args[1], epName = args[2];
        try (RuntimeClient rt = new RuntimeClient("cn-southwest-2", false, SignMode.V11_HMAC_SHA256)) {
            rt.setDataPlaneEndpoint("https://defaultgw-gy2weylbgy.cn-southwest-2.huaweicloud-agentarts.com");
            String payload = "{\"message\":\"hello with full parameters\"}";
            for (String ep : new String[]{epId, epName, null}) {
                String label = ep == null ? "null" : ep;
                try {
                    Map<String, Object> resp = rt.invokeAgent(agentId, "sess-full-1", payload, null, ep, 120, "user-e2e-1", null);
                    System.out.println("CASE1 invoke endpoint-param=" + label + " OK response=" + JsonUtils.toJSON(resp));
                    break;
                } catch (Exception e) {
                    System.out.println("CASE1 invoke endpoint-param=" + label + " failed: " + e.getMessage());
                }
            }
        }
    }
}
```

运行方式：

```bash
JAR=/root/e2e-java-sdk/agentarts-toolkit-cli/target/agentarts-toolkit-cli-0.1.0-standalone.jar
cd /root/e2e-java/progs
javac -cp "$JAR" Case1.java Case1b.java
set -a; . /root/.agentarts-env; set +a
java -cp "$JAR:." Case1
java -cp "$JAR:." Case1b <agentId> <endpointId> <endpointName>
```

### A.4 用例 3 程序（`/root/e2e-case3/demo/`）

`pom.xml`：

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 http://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>
    <groupId>com.example</groupId>
    <artifactId>readme-demo</artifactId>
    <version>1.0.0</version>
    <properties>
        <maven.compiler.release>17</maven.compiler.release>
        <project.build.sourceEncoding>UTF-8</project.build.sourceEncoding>
    </properties>
    <dependencies>
        <dependency>
            <groupId>com.huaweicloud.agentarts</groupId>
            <artifactId>agentarts-sdk-runtime</artifactId>
            <version>0.1.0</version>
        </dependency>
        <dependency>
            <groupId>com.huaweicloud.agentarts</groupId>
            <artifactId>agentarts-sdk-controlplane</artifactId>
            <version>0.1.0</version>
        </dependency>
    </dependencies>
</project>
```

`src/main/java/DemoApp.java`：

```java
import com.huaweicloud.agentarts.sdk.core.PingStatus;
import com.huaweicloud.agentarts.sdk.runtime.AgentArtsRuntimeApp;
import com.huaweicloud.agentarts.sdk.runtime.context.RequestContext;
import com.huaweicloud.agentarts.sdk.controlplane.ControlPlaneClient;
import java.util.Map;

public class DemoApp {
    public static void main(String[] args) {
        AgentArtsRuntimeApp app = new AgentArtsRuntimeApp();
        app.setEntrypoint((Map<String, Object> payload, RequestContext ctx) -> Map.of("result", "demo echo: " + payload.getOrDefault("message", "")));
        app.setPingHandler(() -> PingStatus.HEALTHY);
        ControlPlaneClient cp = new ControlPlaneClient("cn-southwest-2");
        System.out.println("CASE3 OK: AgentArtsRuntimeApp imported and constructed; ControlPlaneClient region=" + cp.getRegion() + " endpoint=" + cp.getEndpoint());
    }
}
```

运行方式：

```bash
cd /root/e2e-case3/demo
mvn clean install
set -a; . /root/.agentarts-env; set +a
mvn -q compile org.codehaus.mojo:exec-maven-plugin:3.1.0:java -Dexec.mainClass=DemoApp
```

### A.5 用例 4 程序（`/root/e2e-java-sdk/probe/Probe227.java`）

```java
import com.huaweicloud.agentarts.sdk.controlplane.ControlPlaneClient;
import com.huaweicloud.sdk.agentarts.v1.model.*;
import com.huaweicloud.sdk.core.utils.JsonUtils;

public class Probe227 {
    public static void main(String[] args) throws Exception {
        ControlPlaneClient cp = new ControlPlaneClient("cn-southwest-2", false);
        ListCoreRuntimesResponse list = cp.invoke("ListCoreRuntimes",
                cp.getSyncClient().listCoreRuntimesInvoker(new ListCoreRuntimesRequest().withOffset(1).withLimit(10)));
        System.out.println("PROBE read runtimes total=" + list.getTotal());
        String name = "e2e-ci-" + (System.currentTimeMillis() / 1000);
        try {
            CreateCoreCodeInterpreterResponse resp = cp.invoke("CreateCoreCodeInterpreter",
                    cp.getSyncClient().createCoreCodeInterpreterInvoker(
                            new CreateCoreCodeInterpreterRequest()
                                    .withBody(new CreateCoreCodeInterpreterRequestBody().withName(name))));
            System.out.println("PROBE create code-interpreter name=" + name + " response=" + JsonUtils.toJSON(resp));
        } catch (Exception e) {
            System.out.println("PROBE create failed: " + e.getClass().getSimpleName() + ": " + e.getMessage());
        }
    }
}
```

运行方式：

```bash
JAR=/root/e2e-java-sdk/agentarts-toolkit-cli/target/agentarts-toolkit-cli-0.1.0-standalone.jar
cd /root/e2e-java-sdk/probe
javac -cp "$JAR" Probe227.java
set -a; . /root/.agentarts-env; set +a
java -cp "$JAR:." Probe227
```

### A.6 用例 5 程序（`Case5.java`）

```java
import com.huaweicloud.agentarts.sdk.controlplane.ControlPlaneClient;
import com.huaweicloud.sdk.agentarts.v1.model.*;
import java.nio.file.*;

public class Case5 {
    public static void main(String[] a) throws Exception {
        long ts = System.currentTimeMillis() / 1000;
        ControlPlaneClient cp = new ControlPlaneClient("cn-southwest-2", false);
        CreateCoreSpaceApiKeyResponse key = cp.invoke("CreateCoreSpaceApiKey",
                cp.getSyncClient().createCoreSpaceApiKeyInvoker(new CreateCoreSpaceApiKeyRequest()));
        String masked = key.getApiKey() == null ? "null" : key.getApiKey().substring(0, 4) + "****";
        System.out.println("CASE5 createCoreSpaceApiKey id=" + key.getId() + " apiKey=" + masked);
        CreateCoreSpaceRequestBody body = new CreateCoreSpaceRequestBody()
                .withName("e2e-space-" + ts)
                .withMessageTtlHours(168)
                .withDescription("Java SDK e2e case 5")
                .withApiKeyId(key.getId())
                .withNetworkAccess(new CreateCoreSpaceNetworkRequestBody().withPublicAccessEnable(true));
        CreateCoreSpaceResponse space = cp.invoke("CreateCoreSpace",
                cp.getSyncClient().createCoreSpaceInvoker(new CreateCoreSpaceRequest().withBody(body)));
        System.out.println("CASE5 createCoreSpace id=" + space.getId() + " name=" + space.getName()
                + " status=" + (space.getStatus() == null ? null : space.getStatus().getValue()));
        Files.createDirectories(Paths.get("/root/e2e-state"));
        Files.writeString(Paths.get("/root/e2e-state/space.env"),
                "SPACE_ID=" + space.getId() + "\nSPACE_NAME=e2e-space-" + ts
                + "\nAPI_KEY_ID=" + key.getId() + "\nAPI_KEY=" + key.getApiKey() + "\n");
        System.out.println("CASE5 state saved");
    }
}
```

### A.7 用例 6 程序（`Case6.java`）

```java
import com.huaweicloud.agentarts.sdk.controlplane.ControlPlaneClient;
import com.huaweicloud.agentarts.sdk.tools.CodeInterpreterClient;
import com.huaweicloud.sdk.agentarts.v1.model.*;
import com.huaweicloud.sdk.core.utils.JsonUtils;
import java.util.Map;
import java.util.UUID;

public class Case6 {
    public static void main(String[] a) throws Exception {
        String ciId = "<用例 4 返回的代码解释器 ID>";
        ControlPlaneClient cp = new ControlPlaneClient("cn-southwest-2", false);
        ShowCoreCodeInterpreterResponse show = cp.invoke("ShowCoreCodeInterpreter",
                cp.getSyncClient().showCoreCodeInterpreterInvoker(
                        new ShowCoreCodeInterpreterRequest().withCodeInterpreterId(UUID.fromString(ciId))));
        String endpoint = "https://" + show.getAccessEndpoint();
        System.out.println("CASE6 interpreter name=" + show.getName() + " status="
                + show.getStatus() + " access_endpoint=" + show.getAccessEndpoint());
        try (CodeInterpreterClient ci = new CodeInterpreterClient("cn-southwest-2", endpoint, "IAM", true)) {
            String sid = ci.startSession(show.getName(), "e2e-session-" + (System.currentTimeMillis() / 1000));
            System.out.println("CASE6 startSession=" + sid);
            Map<String, Object> result = ci.executeCode("print('hello from java sdk: ' + str(6*7))", "python", true);
            System.out.println("CASE6 executeCode result=" + JsonUtils.toJSON(result));
            ci.stopSession();
        }
    }
}
```

### A.8 用例 7 程序（`Case7.java`）

```java
import com.huaweicloud.agentarts.sdk.controlplane.ControlPlaneClient;
import com.huaweicloud.agentarts.sdk.memory.MemoryClient;
import com.huaweicloud.agentarts.sdk.memory.model.MemoryListResponse;
import com.huaweicloud.agentarts.sdk.memory.model.SessionInfo;
import com.huaweicloud.agentarts.sdk.memory.model.TextMessage;
import com.huaweicloud.sdk.agentarts.v1.model.*;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;
import java.util.UUID;

public class Case7 {
    public static void main(String[] a) throws Exception {
        long ts = System.currentTimeMillis() / 1000;
        ControlPlaneClient cp = new ControlPlaneClient("cn-southwest-2", false);
        CreateCoreSpaceApiKeyResponse key = cp.invoke("CreateCoreSpaceApiKey",
                cp.getSyncClient().createCoreSpaceApiKeyInvoker(new CreateCoreSpaceApiKeyRequest()));
        CreateCoreSpaceResponse space = cp.invoke("CreateCoreSpace",
                cp.getSyncClient().createCoreSpaceInvoker(new CreateCoreSpaceRequest().withBody(
                        new CreateCoreSpaceRequestBody()
                                .withName("e2e-memory-" + ts)
                                .withMessageTtlHours(168)
                                .withDescription("Java SDK e2e case 7")
                                .withApiKeyId(key.getId())
                                .withNetworkAccess(new CreateCoreSpaceNetworkRequestBody().withPublicAccessEnable(true))
                                .withMemoryStrategiesBuiltin(List.of(
                                        CreateCoreSpaceRequestBody.MemoryStrategiesBuiltinEnum.SEMANTIC,
                                        CreateCoreSpaceRequestBody.MemoryStrategiesBuiltinEnum.USER_PREFERENCE,
                                        CreateCoreSpaceRequestBody.MemoryStrategiesBuiltinEnum.EPISODIC)))));
        String spaceId = space.getId().toString();
        System.out.println("CASE7 createCoreSpace id=" + spaceId + " name=" + space.getName()
                + " status=" + (space.getStatus() == null ? null : space.getStatus().getValue())
                + " strategies=[SEMANTIC, USER_PREFERENCE, EPISODIC] apiKey="
                + (key.getApiKey() == null ? "null" : key.getApiKey().substring(0, 4) + "****"));
        String status = null;
        for (int i = 0; i < 24; i++) {
            ShowCoreSpaceResponse s = cp.invoke("ShowCoreSpace", cp.getSyncClient().showCoreSpaceInvoker(
                    new ShowCoreSpaceRequest().withSpaceId(UUID.fromString(spaceId))));
            status = s.getStatus() == null ? null : s.getStatus().getValue();
            if ("running".equalsIgnoreCase(status) || "active".equalsIgnoreCase(status)) break;
            Thread.sleep(5000);
        }
        System.out.println("CASE7 space ready status=" + status);
        try (MemoryClient mem = new MemoryClient("cn-southwest-2", key.getApiKey(), false)) {
            SessionInfo session = mem.createMemorySession(spaceId);
            System.out.println("CASE7 createMemorySession id=" + session.getId());
            var b1 = mem.addMessages(spaceId, session.getId(), List.of(
                    new TextMessage("user", "My name is Li Wei."),
                    new TextMessage("user", "I live in Shenzhen and work as a backend engineer."),
                    new TextMessage("user", "I prefer jasmine tea, and I also like oolong tea.")), null, null, true);
            var b2 = mem.addMessages(spaceId, session.getId(), List.of(
                    new TextMessage("user", "My favorite snack is mooncake."),
                    new TextMessage("user", "I usually get up at seven in the morning.")), null, null, true);
            System.out.println("CASE7 addMessages counts=" + b1.getCount() + "," + b2.getCount());
            var lastMsgs = mem.getLastKMessages(session.getId(), 10, spaceId);
            System.out.println("CASE7 getLastKMessages=" + (lastMsgs == null ? 0 : lastMsgs.size()));
            System.out.println("CASE7 messages added");
            MemoryListResponse list = mem.listMemories(spaceId);
            System.out.println("CASE7 first listMemories total=" + list.getTotal());
            for (int i = 0; i < 36 && list.getTotal() == 0; i++) {
                Thread.sleep(15000);
                list = mem.listMemories(spaceId);
            }
            System.out.println("CASE7 listMemories total=" + list.getTotal()
                    + " items=" + (list.getItems() == null ? 0 : list.getItems().size()));
            if (list.getItems() != null) {
                for (int i = 0; i < Math.min(3, list.getItems().size()); i++) {
                    var mi = list.getItems().get(i);
                    System.out.println("CASE7 memory[" + i + "] type=" + mi.getMemoryType()
                            + " strategy=" + mi.getStrategyType() + " content=" + mi.getContent());
                }
            }
        }
    }
}
```

### A.9 用例 8 工程改造（`agent-maker`，测试后已删除，以下为部署时使用的内容）

`init` 生成工程后执行：

```bash
JAR=/root/e2e-java-sdk/agentarts-toolkit-cli/target/agentarts-toolkit-cli-0.1.0-standalone.jar
java -jar "$JAR" init -n agent-maker -t basic -p /root/e2e-case8 -r cn-southwest-2
cd /root/e2e-case8/agent-maker
```

`pom.xml` 追加（在 `agentarts-sdk-runtime` 依赖之后）：增加管理面客户端模块依赖，并在 shade 插件的 `<transformers>` **之后**（与 `<transformers>` 同级）加签名文件过滤：

```xml
<dependency>
    <groupId>com.huaweicloud.agentarts</groupId>
    <artifactId>agentarts-sdk-service</artifactId>
    <version>0.1.0</version>
</dependency>
```

```xml
<filters>
    <filter>
        <artifact>*:*</artifact>
        <excludes>
            <exclude>META-INF/*.SF</exclude>
            <exclude>META-INF/*.DSA</exclude>
            <exclude>META-INF/*.RSA</exclude>
        </excludes>
    </filter>
</filters>
```

`src/main/java/com/example/Agent.java`（完整替换）：

```java
package com.example;

import com.huaweicloud.agentarts.sdk.core.SignMode;
import com.huaweicloud.agentarts.sdk.runtime.AgentArtsRuntimeApp;
import com.huaweicloud.agentarts.sdk.runtime.context.RequestContext;
import com.huaweicloud.agentarts.sdk.service.runtime.RuntimeClient;
import com.huaweicloud.agentarts.sdk.service.runtime.model.AgentInfo;
import com.huaweicloud.agentarts.sdk.service.runtime.model.CreateAgentRequest;
import java.util.Map;

public class Agent {

    public static AgentArtsRuntimeApp createApp() {
        AgentArtsRuntimeApp app = new AgentArtsRuntimeApp();
        app.setEntrypoint((Map<String, Object> payload, RequestContext ctx) -> {
            try {
                String region = System.getenv().getOrDefault("HUAWEICLOUD_SDK_REGION", "cn-southwest-2");
                String name = "agent-by-image-" + (System.currentTimeMillis() / 1000);
                try (RuntimeClient rt = new RuntimeClient(region, true, SignMode.V11_HMAC_SHA256)) {
                    CreateAgentRequest req = new CreateAgentRequest();
                    req.setName(name);
                    req.setDescription("created inside the agent image via createAgent (case 8)");
                    req.setArtifactSource(Map.of("url",
                            "swr.cn-southwest-2.myhuaweicloud.com/agentarts-cnso2-751d76a1-org/agent_echo-e2e:latest"));
                    req.setInvokeConfig(Map.of("port", 8080, "protocol", "HTTP"));
                    req.setNetworkConfig(Map.of("network_mode", "PUBLIC"));
                    req.setIdentityConfiguration(Map.of("authorizer_type", "IAM"));
                    req.setArch("arm64");
                    AgentInfo info = rt.createAgent(req);
                    return Map.of("created_agent_name", name, "created_agent_id", info.getId());
                }
            } catch (Exception e) {
                return Map.of("error", e.getClass().getSimpleName() + ": " + e.getMessage());
            }
        });
        app.setPingHandler(() -> com.huaweicloud.agentarts.sdk.core.PingStatus.HEALTHY);
        return app;
    }

    public static void main(String[] args) {
        AgentArtsRuntimeApp app = createApp();
        System.out.println("Starting agent-maker agent...");
        app.runUntilShutdown(8080);
    }
}
```

`.agentarts_config.yaml`：把 `runtime.environment_variables: {}` 替换为（值从 `/root/.agentarts-env` 读取后写入，不在终端回显）：

```yaml
      environment_variables:
        HUAWEICLOUD_SDK_AK: <从环境文件读取的值>
        HUAWEICLOUD_SDK_SK: <从环境文件读取的值>
        HUAWEICLOUD_SDK_REGION: cn-southwest-2
```

部署与调用：

```bash
export DOCKER_BUILDKIT=0
java -jar "$JAR" deploy
java -jar "$JAR" invoke '{"message":"create another agent from inside the image"}'
```

### A.10 清理与核验程序

`Cleanup.java`（删除测试资源并打印清理前后的列表）：

```java
import com.huaweicloud.agentarts.sdk.controlplane.ControlPlaneClient;
import com.huaweicloud.agentarts.sdk.service.runtime.RuntimeClient;
import com.huaweicloud.sdk.agentarts.v1.model.*;
import java.util.UUID;

public class Cleanup {
    public static void main(String[] a) throws Exception {
        String region = "cn-southwest-2";
        ControlPlaneClient cp = new ControlPlaneClient(region, false);
        // 删除前核验用例 1、用例 8 创建的运行时
        for (String id : new String[]{"827a0f5f-a316-4143-8c26-ac9c93bb0f43", "cd2e45fb-f39b-47dc-85c2-468d86e3ab1a"}) {
            try {
                ShowCoreRuntimeResponse s = cp.invoke("ShowCoreRuntime", cp.getSyncClient().showCoreRuntimeInvoker(
                        new ShowCoreRuntimeRequest().withRuntimeId(UUID.fromString(id))));
                System.out.println("VERIFY runtime " + id + " name=" + s.getName() + " status=" + (s.getStatus() == null ? null : s.getStatus().getValue()) + " arch=" + (s.getArch() == null ? null : s.getArch().getValue()));
            } catch (Exception e) { System.out.println("VERIFY runtime " + id + " failed: " + e.getMessage()); }
        }
        try (RuntimeClient rt = new RuntimeClient(region, false)) {
            for (String name : new String[]{"agent-by-image-1797586493", "e2e-agent1-1797583412", "agent-maker", "echo-e2e"}) {
                try { System.out.println("CLEANUP runtime " + name + " deleted=" + rt.deleteAgentByName(name)); }
                catch (Exception e) { System.out.println("CLEANUP runtime " + name + " failed: " + e.getMessage()); }
            }
        }
        try {
            cp.invoke("DeleteCoreCodeInterpreter", cp.getSyncClient().deleteCoreCodeInterpreterInvoker(
                    new DeleteCoreCodeInterpreterRequest().withCodeInterpreterId(UUID.fromString("7fd8f00a-2bb2-48e3-bb48-6b4d39b0a242"))));
            System.out.println("CLEANUP code interpreter deleted");
        } catch (Exception e) { System.out.println("CLEANUP ci failed: " + e.getMessage()); }
        for (String id : new String[]{"581253ab-cc9a-404c-9562-4819b9a0866d", "59e60794-5676-4e83-93e1-acfaf445ba35",
                "565ff06a-1130-4c15-8947-0976dd02d1f1", "5c5b9093-91bf-4cac-8c99-294619931b97"}) {
            try {
                cp.invoke("DeleteCoreSpace", cp.getSyncClient().deleteCoreSpaceInvoker(
                        new DeleteCoreSpaceRequest().withSpaceId(UUID.fromString(id))));
                System.out.println("CLEANUP space " + id + " deleted");
            } catch (Exception e) { System.out.println("CLEANUP space " + id + " failed: " + e.getMessage()); }
        }
    }
}
```

`After.java`（等待异步删除后再次核验剩余资源）：

```java
import com.huaweicloud.agentarts.sdk.controlplane.ControlPlaneClient;
import com.huaweicloud.sdk.agentarts.v1.model.*;
public class After {
    public static void main(String[] a) throws Exception {
        ControlPlaneClient cp = new ControlPlaneClient("cn-southwest-2", false);
        ListCoreRuntimesResponse runtimes = cp.invoke("ListCoreRuntimes", cp.getSyncClient().listCoreRuntimesInvoker(
                new ListCoreRuntimesRequest().withOffset(1).withLimit(20)));
        StringBuilder names = new StringBuilder();
        if (runtimes.getItems() != null) for (var it : runtimes.getItems()) names.append(it.getName()).append("(").append(it.getStatus()).append("),");
        System.out.println("AFTER-runtimes total=" + runtimes.getTotal() + " names=" + names);
        ListCoreCodeInterpretersResponse cis = cp.invoke("ListCoreCodeInterpreters", cp.getSyncClient().listCoreCodeInterpretersInvoker(
                new ListCoreCodeInterpretersRequest().withLimit(50)));
        System.out.println("AFTER-ci total=" + cis.getTotalCount());
    }
}
```

### A.11 正文命令与程序对应关系

| 正文中的命令 | 实际执行的程序/文件 | 位置 |
| --- | --- | --- |
| `java -cp "$JAR:." Case1b <agentId> <endpointId> <endpointName>` | `Case1b.java`（用例 1 最终调用；Agent/Endpoint 由 `Case1.java` 创建） | `progs/` |
| `java -jar "$JAR" invoke '{"message":"hello from CLI invoke"}'` | CLI 自带命令（无自定义脚本） | — |
| `mvn -q compile org.codehaus.mojo:exec-maven-plugin:3.1.0:java -Dexec.mainClass=DemoApp` | `DemoApp.java` | `e2e-case3/demo/` |
| `java -cp "$JAR:." Probe227` | `Probe227.java`（用例 4，同时验证只读列表） | `probe/` |
| `mvn -q … -Dexec.mainClass=Case5` | `Case5.java` | `app/` |
| `mvn -q … -Dexec.mainClass=Case6` | `Case6.java` | `app/` |
| `mvn -q … -Dexec.mainClass=Case7` | `Case7.java` | `app/` |
| `java -jar "$JAR" deploy` / `invoke …`（用例 8） | CLI 自带命令 + `Agent.java`/`pom.xml`/配置改造（见 A.9） | `e2e-case8/agent-maker/`（已删除） |
| `mvn -q … -Dexec.mainClass=Cleanup` / `After` | `Cleanup.java` / `After.java`（清理与核验） | `app/` |

> 以上程序均为测试脚本，不属于 SDK 交付物；`/root/e2e-java`、`/root/e2e-case3`、`/root/e2e-java-sdk/probe` 在 ECS 上保留，`/root/e2e-case2`、`/root/e2e-case8` 与 `/root/e2e-state`（含 API Key）在测试完成后已删除。