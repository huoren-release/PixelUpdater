### 2026-12-18 v0.210.31-release

修复更新检查与取消相关的几处问题，并改进首页进度显示。

- 修复更新引擎处于重启后快照合并等收尾状态时，检查更新卡在初始化、并把合并完成误判为本次安装成功的问题；该类状态不再被当作更新正在运行，安装操作会先等待引擎就绪（最长 2 分钟）。
- 取消现在会真正中断检查与下载：等待和重试可立即响应，正在进行的连接会被断开，被取消的检查不再弹出失败通知。
- 引擎拒绝取消收尾动作（CleanupPreviousUpdateAction）时不再报「检查更新失败」。
- 任务运行期间首页「检查更新」行置灰，不再点了没反应。
- 首页安装按钮与失败通知的重试按钮现在都会带上目标版本，修复安装时提示「OTA is missing」。
- 开始新的检查时会清除上一次的安装失败状态，不再与刚找到的新版本同时显示。
- 进度条去掉末端的小黑点；已知总量的下载与安装进度改为 Material 3 波浪样式。


### 2026-12-09 v0.210.26-release

修复后台自动检查的一处崩溃与两处误报。

- 后台定时检查不再因为拿不到 root shell 而抛空指针异常中断任务：libsu 的 exec() 在这种情况返回 null 而不是抛异常，读取 vbmeta 的几处调用改为捕获异常并按读取失败处理。
- 检查失败的通知不再一律显示「OTA 更新安装失败」，手动检查与自动检查分别使用「检查更新失败」和「自动检查更新失败」。
- 自动检查失败会先自动重试一次，仍然失败才发出通知。
- 检查前重新核对 root 授权状态，授权被撤销时直接提示 root 不可用，不再误报为配置不匹配。
- vbmeta 标志改为按十六进制解析，遇到无法解析的取值不再崩溃。


### 2026-12-09 v0.210.25-release

相比 v0.210.24：

界面
- 改为标准 Material 3：首页 / 日志 / 设置三页，跟随系统深浅色与壁纸取色
- 新的应用图标

功能
- 支持选择本地 OTA 文件安装
- 新增应用内语言选择，默认简体中文
- 日志页可按类型查看，支持导出与清空
- 安装结果在首页状态卡显示

修复
- 修复部分 OTA 包点击安装即崩溃
- 修复日志目录不可写导致更新中断
- Magisk 补丁改为刷写后实际校验，失败不再显示成功

其它
- 构建工具链与依赖升级

### 2026-12-05 v0.210.24-release

修复浅色模式下文字和分组标题几乎看不见的问题。Material You 是在窗口背景已经生成之后才把配色叠加到 Activity 上的，一旦它选的日夜配色和窗口的对不上，就会出现白底配浅灰字。现在窗口背景和文字颜色固定到同一套日夜资源，并在叠加之后再强制刷新一次文字颜色，两种模式下都保证可读。 顺带修掉 VBMeta 状态行在浅色模式下用「错误容器上的白色」当文字色导致看不见的问题，并对齐分组标题的取色（跟随主题主色，不再固定墨绿）。

### 2026-11-28 v0.210.23-release

修复：语言设置不生效。v0.210.22 里语言是通过系统 per-app locale API（`LocaleManager.setApplicationLocales`）切换的，而本应用是以 Magisk 模块装进 `/system/priv-app` 的特权系统应用，这个调用在这种安装形态下会被系统静默忽略，导致「设置里选了简体中文、界面仍是英文」。0.210.23 改为直接覆盖资源上下文：在 Application 与设置 Activity 的 `attachBaseContext` 里用所选语言重建 Configuration，不再依赖系统服务；切换语言后立即 `recreate()` 让新资源当场生效，后台服务构建的通知也走同一套上下文。 新增：`AppLocale` 会在日志里输出 `Overriding the context locale with '...'`，便于日后用「创建设置→调试→支持文件」定位。 其他：`pref_*` 语言项持久化到 SharedPreferences，默认 `zh-CN`，可选 跟随系统 / 简体中文 / English；跟随系统即清空覆盖、回到系统语言。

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
