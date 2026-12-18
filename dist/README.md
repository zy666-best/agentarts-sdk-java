# AgentArts SDK for Java 转测包

| 项目 | 内容 |
| --- | --- |
| 版本 | 0.1.0 |
| 分支 | `feature/management-plane-union-sdk`（PR #35） |
| 提交 | `f3f7e2c` |
| 上游 SDK | `huaweicloud-sdk-agentarts` 3.1.227 |
| 构建时间 | 2026-12-18 |
| 安装包 | `agentarts-distribution-0.1.0-dist.zip` |
| SHA-256 | `9fb211c9564d8899e6c7ea1f76cb41baeed8417b7dd34d0cef20815a6a0e9b3d`（见 `SHA256SUMS.txt`） |

## 包内容

解压后得到目录 `agentarts-sdk-java-0.1.0/`：

- `bin/agentarts`、`bin/agentarts.cmd`：CLI 启动脚本（Linux/macOS、Windows）。
- `lib/agentarts-toolkit-cli-0.1.0-standalone.jar`：CLI 独立运行包，包含全部依赖。
- `lib/agentarts-sdk-*-0.1.0.jar`、`lib/agentarts-spring-boot-starter-0.1.0.jar`：SDK 各模块的 jar。
  本次新增 `agentarts-sdk-controlplane-0.1.0.jar`（`ControlPlaneClient`）。

## 环境要求

- JDK 17 或更高版本，并且 `java` 在 PATH 中（启动脚本直接调用 `java`）。
- 执行 `agentarts deploy` 构建镜像时需要 Docker；`--skip-build` 不需要。
- 华为云凭据通过环境变量提供：`HUAWEICLOUD_SDK_AK`、`HUAWEICLOUD_SDK_SK`。
  可选：`HUAWEICLOUD_SDK_PROJECT_ID`、`HUAWEICLOUD_SDK_REGION`（区域默认 `cn-southwest-2`）。
- 创建、更新、删除运行时等操作需要凭据具有对应的写权限。只读凭据执行 `deploy` 会在创建运行时时返回 403（`AgentArts.03005403`）。

## 使用方式

```bat
:: Windows
bin\agentarts.cmd --help
bin\agentarts.cmd init -n demo -t basic
bin\agentarts.cmd deploy
bin\agentarts.cmd destroy -y
```

```bash
# Linux / macOS
./bin/agentarts --help
```

也可以不使用启动脚本，直接运行独立包：

```bash
java -jar lib/agentarts-toolkit-cli-0.1.0-standalone.jar --help
```

## 本次转测范围

管理面（控制面）接口的调用方式改为复用上游生成的华为云 SDK，通过新增的 `ControlPlaneClient` 开放；数据面接口不变，存量高层客户端保留为兼容层。主要变化：

- **CLI**：`deploy`、`destroy`、`invoke`、`runtime`、`gateway`、`memory` 等命令的管理面调用改走生成的 SDK。
- **默认架构**：`init` 生成的配置中，`runtime.arch` 和 `base.platform` 由部署机器的架构决定，不再固定为 arm64。已有运行时重新部署时，镜像按该运行时的架构构建；配置里的 `arch` 或 `--platform` 与之不一致时会打印提示。
- **SDK 使用**：`ControlPlaneClient` 的用法以及与存量方法的差异，见分支下的 `docs/cn/sdk_user_guide/management_plane_migration.md`、`management_plane_api_extension.md` 和各服务使用指导；CLI 用法见 `docs/cn/toolkit_user_guide/`。

## 已验证与未验证

- 已验证：全量单元测试通过（17 个模块构建成功，共 1018 个测试）；解压后 CLI 能正常启动。
- 已验证（真实环境，只读，基于上游 3.1.227）：列出运行时、查询单个运行时（含顶层 `access_endpoint`）、列出记忆空间，均正常返回。
- 输出变化：网关、网关目标的创建/查询/更新，以及记忆空间的创建/查询/更新，JSON 输出改为直接输出生成模型的序列化结果，不再保留服务端返回的未声明字段、原始键顺序和显式空值。
- 未验证（真实环境）：创建、更新、销毁运行时，以及构建镜像时的架构对齐。打包机器没有 Docker，凭据也没有写权限。建议转测重点覆盖 `deploy` 的创建和更新两条路径，以及已有运行时与部署机器架构不一致的场景。

## 待服务端确认的已知事项

更新已有运行时时，请求只包含上游更新接口声明的字段，不再发送 `network_config`、`agent_gateway_id`、`arch`，以及 `invoke_config` 中的文件传输配置和 `url_match_type`。如果服务端按整对象覆盖 `invoke_config`，已开启文件传输的运行时在重新部署后会被关闭。这一点在服务端确认覆盖语义之前保持现状。

测试报告：`AgentArts-Java-SDK转测测试报告-20261218.md`（同目录）。
