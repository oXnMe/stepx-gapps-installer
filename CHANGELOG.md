# 变更记录

发版时 `.github/workflows/build.yml` 按 tag 名读取对应 `## vX.Y` 小节作为 Release 正文（缺失时使用通用说明）。新版本追加在顶部。

## v0.38

**适配**

- 适配 StepOS build 43 固件：更新 `libc.so` / `libart.so` SHA-256 校验值，以及 `inject.py` / `inject-enable.py` 的 `getpid`（`0x790f0`）与 `mmap`（`0xd7740`）偏移。

## v0.37

**新增**

- 「认证」新增「刷新缓存与 Checkin」（清缓存、重启 GMS/Play、触发 Checkin）。
- 「修复」新增「完全卸载重装」档位（含二次确认）。

**改进**

- 重做明暗双主题材质与全部弹窗，不新增资源文件。
- 全应用图标改为自绘矢量（主题、检查更新、刷新、12 段健康带及操作栏）。
- 精简全应用及关于页文案。

**修正**

- `play-compat.py` 兼容 cache 无目标 flag 时的写入。
- 切换主题时重置活动区测高视图；更新 README 说明。

## v0.36

**修正**

- 「注入」跳过条件加入 GMS `versionCode` 校验：与 `stepx-fix.state` 不一致时走完整注入。
- GMS 换版或本轮补齐权限后自动重启 GMS，确保 `people` 等按需模块重新注册。
- 修正 README 中 `Not the approved domain verification agent` 限制说明的触发条件。

## v0.35

**新增**

- 版本号旁新增检查更新入口（启动自动查 + 点击手动查），三态提示：`↑` 有新版、`✓` 已最新、`!` 失败重试。
- 更新检查与下载支持 `api.github.com` 直连及 `gh-proxy.com` 回落，安装前校验包名与 `versionCode`。
- 未授「安装未知应用」权限时点 `↑` 直达设置页；下次启动清理 `cache/update`；诊断页新增「更新」行。

**修正**

- 认证修补兼容 `account_id=0` 全局覆盖，等待仅认本轮报告；失败时保留已改 cache 的输出。
- 补充已知限制：Play 账号管理 / Gemini「屏幕上的内容」缺 Settings 页闪退；第三方应用 Google 快捷登录不弹窗。

## v0.34

**改进**

- 开机注入收尾自动解禁三件套：新增独立载荷 `inject-enable.py`，在 `system_server`（uid 1000）以 `CHANGE_COMPONENT_ENABLED_STATE` 将 `enabled=2` 写回默认启用态（约 1 秒，不重装、不丢 GSF 数据、不影响 `READ_GSERVICES`）。
- 保持 `inject.py` 契约校验不变；解禁结果单独记入 `enable` 字段（幂等，probe 通道不执行）。

**保底**

- 注入硬超时时跳过解禁，回退为「恢复三件套」（同版本回装）。

## v0.33

**改进**

- 部署、注入、修复、认证修补等长动作在活动区每 0.5 秒原地刷新阶段名与耗时（如 `4.0s · 修补中`），完成后自动撤掉。
- 状态面板将 `GATEWAY` 移至第一行，优先暴露提权通道异常。

**修复**

- 修复活动区末行被半行裁断：改用离屏同规格 `TextView` 实测排版高度后裁剪旧行。
- 修复未执行注入或盘上为 `status=compat` 时误报「核对 没通过」，拆分为通过 / 跳过 / 没通过三态。

## v0.32

**新增**

- 底部新增「认证」入口，整合「修补认证拦截」（停 Play、重启容器清空本地拦截清单，约 20 秒）与「回滚到打补丁之前」（还原 cache 与 `phenotype.db`）；仅关本地拦截页，不影响服务端判定。

**改进**

- 状态面板 `PATCH` 格替换为 `GATEWAY`（容器网关 `127.0.0.1:18789`），不通时顶部提示「网关不通 · 只能装包」；修补态并入 `CERT` 注脚，准确时间进诊断。
- 「下载源」并入「选包」窗口，同屏查看验证版本与切换直连/加速。
- 任务运行中标题栏提供「停止等待」，立即放开界面（不撤销已发出的后台操作）。

**移除**

- 移除 `/sdcard/stepx-fix.sh` 兜底脚本及阶段 6。
- 移除安装包 `android:debuggable`。

## v0.31

**改进**

- 下载进度改为单行原地刷新（`GMS 62% · 4.8 MB/s`），分块降至 4 MB，完成后撤掉进度行。
- 在线获取支持选择「直连 GitHub」或「gh-proxy 加速」，均校验 sha256，不自动切换。
- 起手日志展示来源、总下载量（`133.2 MB`）与通道。

## v0.30

**修复**

- `stepx-fix.sh` 权限判据由 `INTERACT_ACROSS_USERS`（本 ROM 默认授予）改为 `MANAGE_USERS`。
- OTA 后按内容哈希更新原厂 `ubuntu_zygote` 备份，旧件归档为 `.stepx-stock-<sha12>`。
