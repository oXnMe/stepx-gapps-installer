# StepX GApps 安装器

在 **StepX Neo（PZ261A / Android 16 / StepOS）** 上免电脑安装 GSF、GMS 与 Google Play 商店，并向 `system_server` 注入特权权限，使 Play 可正常登录、下载与更新。

> 自用工具，与 STEPX、Google 无隶属关系。三件套版权归 Google；本应用仅按原厂签名取用，不改包、不重签。

<img src="screenshot.jpg" width="320" alt="状态面板">

## 原理

普通 `/data/app` 安装的 GMS 与 Play 缺少 `priv-app` 特权权限（如 `MANAGE_USERS`、`OBSERVE_GRANT_REVOKE_PERMISSIONS`），启动十几秒即因 `SecurityException` 崩溃。本工具在装包后通过容器通道向 `system_server` 内存态写入所需特权权限。

## 前提

| 项 | 要求 |
|---|---|
| 设备 | StepX Neo（PZ261A），Android 16 / StepOS |
| 提权通道 | [Shizuku](https://shizuku.rikka.app/)（无线调试自行激活，无需电脑） |
| 网络 | 在线取包与检查更新需联网；本地选包离线安装不需要 |

## 用法

启动并授权 Shizuku 后：

1. **选包**：点「选包 → 在线获取」自动下载三件套（装完即清），或「去选包」一次选齐本地文件（支持 `.apk` / `.apkm`）。
2. **部署**：首次点 **「一键全流程」**（自检 → 装包 → 部署 → 注入 → 核对）。
3. **完成**：12 格全绿后即可打开 Play 登录；此后若 GMS 被 Play 更新，重新点「注入」。

### 按钮说明

| 按钮 | 用途 |
|---|---|
| **一键全流程** | 首次部署或完整重跑；三件套被系统禁用时自动切换为 **「恢复三件套」**（回装并重注入，约 2 分钟） |
| **选包** | 在线获取三件套、切换下载通道或选择本地安装包 |
| **安装** | 已选好包时，仅安装不注入 |
| **注入** | 装包或权限丢失后补齐特权权限 |
| **修复** | 两档：**一键修复**（常规自愈，不丢数据）/ **完全卸载重装**（签名冲突兜底，清数据需重登） |
| **认证** | 三项：**修补认证拦截**（清本地拦截清单）/ **刷新缓存与 Checkin**（清缓存、重启 GMS/Play 并触发 Checkin）/ **回滚补丁** |

面板右上角直接给出状态结论（`12/12 正常` / `需修复` / `需重新注入`）。若第一行右侧 `GATEWAY` 标红，说明容器网关不通，此时右上角显示 `网关不通 · 只能装包`（部署、注入、认证修补均不可用，装包与缓存刷新不受影响）。

### 开机被系统禁用

StepOS 每次开机将三件套置为 `enabled=2`，shell 无法改回。现在开机注入收尾时，由 `system_server`（uid 1000）直接写回默认启用态（约 1 秒，不重装、不丢 GSF 数据）。若遇注入硬超时或载荷缺失，主按钮会切为「恢复三件套」走同版本回装（因 GSF 定义 `READ_GSERVICES`，三包一并处理）。

### 认证拦截页

Play 弹出「此设备未获得 Play 保护机制认证」全屏拦截页时，点「认证 → 修补认证拦截」清空本地拦截清单（停 Play 并重启容器，约 20–40 秒）；如需还原，点同页「回滚到打补丁之前」。`CERT` 格反映此刻是否拦截（注脚标 `已补` / `未补`），上次修补时间见诊断报告。

## 三件套来源

- **在线获取**：通过 HTTP Range 仅从 MindTheGapps release zip 拉取所需三段（`523.9 MB → 133.2 MB`）。在「选包」页可选 GitHub 直连或 `gh-proxy` 加速，均校验 sha256。
- **手动下载**：「选包」页提供以下已验证版本的直达链接（APKMirror 含 Cloudflare 校验，需浏览器人工下载），另附 MindTheGapps 整套入口：

| 包 | 已验证版本 |
|---|---|
| Google Services Framework | `16-15304122` |
| Google Play services | `26.44.63`（`260400`） |
| Google Play Store | `54.1.11`（`34-0 PR`） |

## 构建

不依赖 Gradle，仅需 **JDK 17** 与 **Android SDK**（`build-tools` + 任一 `android.jar`）：

```bash
export ANDROID_HOME=$HOME/Android/Sdk
./build.sh                                # 输出 out/stepx-gapps-installer.apk
./build.sh --install                      # 构建并安装到已连接设备
VERSION_CODE=37 VERSION_NAME=0.37 ./build.sh
```

- **依赖**：Shizuku 的 `api` / `provider` aar 首次构建自动下载至 `.deps/`。
- **解禁载荷**：修改 `payload-src/stepx/EnableProbe.java` 后运行 `./payload-src/build.sh` 重新生成 `inject-enable.py`。
- **签名**：未提供 keystore 时自动生成临时密钥（可安装，但无法覆盖已装版本）。
- **CI**：`.github/workflows/build.yml` 在 push / tag / 手动触发时构建上传 artifact；推送 `v*` tag 时自动按 tag 生成版本号并截取 `CHANGELOG.md` 对应小节发 Release。

## 诊断

点击活动区右上角 **「诊断」** 可复制或导出完整报告（设备指纹、Shizuku 与网关状态、12 格读数、已选包签名及全量日志），反馈问题时请附带此报告。

## 已知限制

- **机型绑定**：仅支持 StepX Neo（PZ261A）；系统 OTA 后原生库哈希与偏移会变，自检将拦截，需重新适配与部署。
- **内存态权限**：注入不持久化，重启后由开机脚本自动重注与解禁；注入硬超时或载荷缺失时需手动点「恢复三件套」。
- **冷启动偶发掉线**：补齐权限后立刻冷启动 GMS，偶发 `Not the approved domain verification agent` 掉进程，约 30 秒自动恢复（单独冷启动不复现）。
- **服务端认证限制**：认证修补仅移除 Play 本地整页拦截；**搜索、游戏、Play Pass、结账**由服务端按设备指纹判定，本地无法更改。Play 清数据或服务端刷新后需重补整页拦截。
- **无法注册认证库**：本机 `ro.build.fingerprint`（`StepX/pandora`）不在 Google 认证库，`google.com/android/uncertified` 会拒收本机 Android ID；无 root 且 Bootloader 锁定，无法改指纹。
- **系统设置页缺失**：打开 Play 账号管理页或 Gemini「屏幕上的内容」会因 StepOS 缺少 `SYNC_SETTINGS` / `VOICE_INPUT_SETTINGS` 闪退（`ActivityNotFoundException`）。
- **第三方快捷登录**：Credential Manager 仅信任系统分区 GMS，第三方应用的 Google 账号快捷登录弹窗不会弹出。

## 许可

采用 **AGPL-3.0-only** 许可。注入链路源自 [xydzf520/stepx](https://github.com/xydzf520/stepx)（AGPL-3.0-only），文件级来源见 [NOTICE](NOTICE)。
