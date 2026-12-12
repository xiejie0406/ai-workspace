# 代码沙箱执行产物

若依中心保存正式 Run、固定代码、可信输入、幂等操作与结果。普通 Python Worker 只保留原 CodeNode 的参数注入、返回值解析和类型校验，通过中心 `sandbox.execute` 请求执行。`runner_gateway.py` 仅跟踪 Docker 容器物理状态，不持有账号、业务库或另一套正式运行记录。

`runner-image.Dockerfile` 需要显式指定已经核验的 Python 基础镜像 digest。镜像只增加 `container_entry.py`，网关创建 Job 时固定无网络、只读根目录、非特权 UID、无 capabilities、禁止提权以及 CPU、内存、PID、文件和输出限制。容器内监督入口另行限制执行墙钟，网关退出后仍会停止容器内 Python。源码导入和测试不会启动 Docker、下载镜像或执行宿主用户代码。

示例配置中的全零 digest 和 `registry.invalid` 是不可直接使用的占位，必须替换为运维已经存在的镜像。网关始终使用 `--pull=never`。访问 token 从配置指向的私有文件读取，不能放进镜像、画布或 API 返回。显式启动入口为 `paiflow-sandbox-gateway --config <实际配置文件>`；部署、Docker 权限、真实隔离和停止效果需要另外准备环境验证。

执行协议为 `/v1/jobs` 提交，以及固定 `sandbox-op:<UUID>` 下的 `/status`、`/cancel`、`/release`。请求与回执绑定相同代码摘要和网关配置摘要；相同 Job 不重派。网关重启不把容器日志恢复成业务成功，只返回未知及物理停止证据。中心先持久化真实结果，再释放已停止的容器证据。
