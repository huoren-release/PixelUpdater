### 2026-11-28 v0.210.22-release

新增：应用内语言选择。系统设置里的 per-app 语言入口在部分机型/系统上不出现，因此把语言选择做进应用内：设置 → 通用 → 语言，可选 跟随系统 / 简体中文 / English，默认简体中文（装完直接是中文）。实现走系统原生的 per-app locale API（`LocaleManager.setApplicationLocales`），选择结果跨重启保持，通知文案也随之切换。 修复：中英混合文案。此前本地 OTA 相关的 7 条文案被直接写成中文塞进 `values/strings.xml`，导致英文界面里冒出中文；现已改为英文原文并补进 `values-zh-rCN`，另补齐 `pref_disable_pinning_network_id_*` 两条中文翻译，以及 `values-zh-rCN/arrays.xml` 的语言选择数组。 说明：vbmeta 未做任何改动；此前「Magisk 设置与当前系统不同 / 需要 Root 才能检测 Vbmeta 状态」的提示源于 App 未拿到 root，与本次改动无关。

### 2026-11-28 v0.210.21-release

修复：日志目录不可写时更新线程崩溃 以特权系统应用（`/system/priv-app/PixelUpdater`）安装时，`getExternalFilesDir()` 返回的 `/storage/emulated/0/Android/data/…/files` 可能属于其他 UID，在其中打开文件会 `EACCES`。 此前 `ProcessBuilder("logcat").redirectOutput(check.log)` 直接抛 `IOException: Cannot run program "logcat": … open failed: EACCES (Permission denied)`， 整个更新线程随之崩溃，更新根本没开始。 日志只是诊断信息，不该中断更新： - 新增 `LogLocation`：先探测外部目录可写（创建/删除探针文件），不可写时退到内部 `filesDir/logs` - 所有写入点统一走它：动作日志（check/install/…）、`magisk.log`、`crash.log`、支持包的 `logcat.log` - `logcat` 启动失败改为记 warning 并继续更新；`logcatProcess` 改可空，`stopLogcat()` 安全 no-op - 崩溃处理器写 `crash.log` 失败不再影响原始异常上报 - 设置里「打开日志目录」去掉 `getExternalFilesDir(null)!!` 空断言，退到内部存储时提示真实路径 - `Failed to get magic` 日志补充 vbmeta 设备路径和 dd 输出 其他：`projectUrl` 改指本 fork，`module.prop` 的 updateJson 与 zipUrl 因此指向 huoren-release。

### 2026-10-29 v0.210.r20.g2242f91-release

修正发布产物：此前的 zip 里 `module.prop` 的 `updateJson` 指向上游
`PixelUpdater/PixelUpdater`，导致 Magisk 内检查更新会认为上游 v0.210 更新，
实际是降级。现已改为指向本 fork 的 `update-links` 分支。

- 修复从 URL 安装
- 新增从本地 zip 安装
- OTA 后自动修补 Magisk（已用 magiskboot 验证对侧槽位）
