# 与上游的差异

本仓库 fork 自 [PixelUpdater/PixelUpdater](https://github.com/PixelUpdater/PixelUpdater)
（后者 fork 自 [chenxiaolong/Custota](https://github.com/chenxiaolong/Custota)），沿用 **GPL-3.0**，
原 `LICENSE` 与各源文件版权头保留。

基点：上游 `9304cb8`。规模：99 个文件，+8150 / −5583 行。改动全部在应用层与构建脚本，
**`app/module/` 的模块脚本与 `protobuf/` 定义未改动**，OTA 安装链路本身保持上游行为。

---

## 一、新增功能

### 1. 本地 OTA 文件安装

上游只支持从 OTA 服务器（URL）更新，本仓库增加了第三种来源：本地 zip。

- 通过系统文件选择器（SAF）选择本地 OTA zip，直接安装
- 优先零复制：把 content provider 返回的 fd 交给 `updateEngine.applyPayloadFd()`，不整包复制
- 不支持零复制时降级为整包复制，复制为原子操作（临时文件 + rename），中断不会留下半截包
- 修复了 `DirectFdSource` 未持有 `FileInputStream`、fd 被 GC 提前回收的问题
- 设置中提供管理入口：已选本地文件时点该项，可「重新选择」或「清除并恢复网络」
- 切换 OTA 来源（URL / 本地文件）时立即作废已缓存的检查结果
- 本地文件选择不跨进程保留：应用重启即清除并回落到设置的 URL（content uri 的持久读权限不保证存活）

检查更新的来源优先级：本地文件 → 自定义 OTA URL → 官方 Google OTA 页。

### 2. 界面语言选择

- 新增 `AppLocale`：用 `LocaleManager`（Android 13+ 的 per-app language）设置应用语言，
  默认简体中文，可选跟随系统
- 比较 locale 时做宽松匹配，避免每次进入设置都重复写入 `LocaleManager`
- 切换语言时用淡入淡出动画重建 Activity，不出现黑屏
- 语言条目显示当前取值的名称

（相关提交：`b9258c2`、`b94b800`、`8cf15bc`）

### 3. 「首页 / 日志 / 设置」三页结构

上游把所有内容塞在一个长偏好列表里；本仓库拆成三页，用底部导航（Material 3
`NavigationBar`）切换，每页各自保留滚动位置。

- **首页** `HomeFragment`（757 行）：状态卡、「模块状态 / Magisk 状态」卡片、检查更新、
  系统信息（Android 版本、build、指纹、启动槽、bootloader、vbmeta）、证书
- **日志** `LogsFragment`（494 行）：分类查看、详情页、导出与清空
- **设置** `SettingsFragment`：更新来源、Magisk/vbmeta 选项、后台检查、通知、语言、版本
- 三页共用同一个 `SettingsActivity`，切换时不重建 Activity，也没有「一层层展开」的过渡动画

### 4. 安装结果状态

- 新增 `UpdaterState` + `InstallOutcome`：把 `UpdateSucceeded` / `UpdateNeedReboot` /
  `UpdatePatchFailed` / `UpdateFailed` 归并成首页状态卡可渲染的结果
- `UpdaterService.recordInstallOutcome()` 负责写入；只有新的一次 `INSTALL` 才清空该结果，
  `CHECK` 不清空——否则启动时的自动检查会抹掉刚完成的安装结果
- 状态卡三态：待检查 / 正在检查 / 结果（已是最新、发现更新、安装完成、安装失败），
  完成后第二行给出具体说明（如「OTA 更新成功 / Magisk 已安装到第二槽位」）
- 默认显示「待检查」，只有本次进程真的检查过才显示结果

### 5. 日志页

- 四个栏位：检查 / Magisk / 安装 / 全部（「全部」在最右，列出目录下所有 `*.log`）
- 日志文本可长按选中、复制、分享；拖选时后台刷新不会覆盖选区
- 点开条目进入详情页：返回箭头与文件名固定在顶部，只有正文滚动
- 导出与清空放在顶栏右侧：单栏导出当前文件，全部栏导出合并文件；清空先弹确认框
- 导出走 SAF，无日志时只提示、不生成 0 字节文件

### 6. 设置页控件

- `StatusRowPreference`：两行式状态行（标题 + 主值 + 次值），用于模块状态、Magisk 状态
- `PreferenceDropdown`（336 行）：自定义下拉，点击哪个条目就在该条目附近弹出，
  宽度跟随选项，选中项高亮胶囊 + 对勾，带弹性动画与轻/重两级震动
- `GroupedPreferenceDecoration`（253 行）：分组卡片背景与间距绘制
- `CardShapePreferenceGroupAdapter`（54 行）：把 androidx 默认的矩形
  `selectableItemBackground` 换成卡片形 ripple；`preference is Preference &&
  !is PreferenceCategory && !isEnabled` 才压 `DISABLED_CONTENT_ALPHA`
  （`PreferenceCategory.isEnabled` 恒为 false，直接判断会把分组标题洗淡）
- `HeaderController`（94 行）：大标题 / 小标题交叉淡入的滚动联动
- `Haptics`（41 行）：统一的轻/重震动封装
- 每个条目配 Material Symbols 图标（新增 35 个 drawable），保留图标列使文字左对齐

### 7. root 状态与可用性

- 设置页顶部显示 root 管理器与版本：依次探测 `magisk -v`、`ksud -V`、`apd -V`，
  分别显示 Magisk / KernelSU / APatch
- root 探测（一次 su 往返）放在 `Dispatchers.IO`，不在主线程阻塞
- 抽出门控 `applyRootGating(granted)`，在创建页面与每次刷新时都执行，
  避免「先进过页面、再授权回来」时一直灰
- 可用性口径：
  - 缺 root → 三行置灰；**只有「Magisk 修补已安装更新」显示红字「请授予 root 权限」**
  - 有 root 但当前槽 vbmeta 仍是原厂（flags == 0）→ vbmeta 两行置灰，不显示红字
    （授权也解决不了，提示授权是误导）
  - 有 root 且 vbmeta 已改动 → 两个开关可用，「仅禁用 Verity」跟随父开关；
    `vbmetaBlocked = getVbmetaFlags(active = true) == 0`
  - vbmeta flags 探针读不到时保留上次结论，避免开关在灰/亮之间跳
- 缓存预渲染（`showCachedRootStatus`）与实时刷新走同一套规则，否则首帧会闪红字、
  开关先画成可点再变灰

### 8. 后台任务

- 新增 `BootReceiver`：`BOOT_COMPLETED` / `MY_PACKAGE_REPLACED` 后重新排定周期检查
- `MainApplication.onTrimMemory()` 改为空实现：内存压力不再取消正在进行的更新任务
- `UpdaterJob.onStartJob` 加 try/catch 并 `jobFinished(params, true)`，异常不再让任务悬空
- `startForegroundService` 失败交给系统退避重试，而不是直接崩
- 前台服务补 `PROPERTY_SPECIAL_USE_FGS_SUBTYPE`
- `scheduleIfUnchanged` 在判断「同一任务」时同时比较 action，避免 `ID_IMMEDIATE` 被复用
  后不同操作互相覆盖

---

## 二、缺陷修复

### 1. 安装本地 OTA 立即崩溃（NPE）

Android 17 Q3 及之后的 OTA 包不再包含 `care_map.pb`，上游在 `startInstallation()` 里
强制解构该文件，导致点击安装即 NPE。改为可空：为 null 时跳过下载并记日志。

### 2. 日志目录不可写导致更新线程崩溃

以特权系统应用（`/system/priv-app/PixelUpdater`）安装时，`getExternalFilesDir()` 返回的
`/storage/emulated/0/Android/data/…/files` 可能属于其他 UID，在其中创建文件会 `EACCES`，
`ProcessBuilder("logcat").redirectOutput(log)` 抛 `IOException` 把整个更新线程带崩。

- 新增 `LogLocation`：先探测外部目录可写（建探针文件再删），不可写退到内部 `filesDir/logs`；
  所有写入点（`check/install/revert/… .log`、`magisk.log`、`crash.log`、支持包 logcat）统一走它
- 日志只是诊断信息：logcat 启动失败改为警告并继续更新
- 崩溃处理器写 `crash.log` 失败不再影响原始异常上报
- 「打开日志目录」在退到内部存储时提示实际路径，不再 `getExternalFilesDir(null)!!`

### 3. OTA 后自动修补 Magisk「报告成功但没 root」

上游依据脚本退出码和输出字符串判断成功，实测会静默失败。修复：

- `shellInit()` 对齐官方 Magisk app 的环境：把 `$MAGISKBIN` 加进 `PATH`、导出
  `MAGISKTMP=$(magisk --path)`；缺 `MAGISKTMP` 时 `install_magisk` 末尾的
  `copy_preinit_files` 会假失败
- `install_magisk` 放进自给自足的子 shell 运行：`boot_patch.sh` 的 `abort()` 只终止子 shell，
  不再杀死 libsu 的常驻 root shell；目标槽位缺失时从 `ro.boot.slot_suffix` 重新推导，
  `BOOTIMAGE` 不是块设备时直接失败而不是写入空文件名
- 刷写后用 `magiskboot unpack` + `magiskboot cpio … test` 实际校验对侧槽位镜像，
  不再信任退出码或输出文案
- `checkSecondSlot()` 只信 `checkBoot()`，删掉 `dd` + `strings` 的兜底判据
  （它会误判「未打补丁」导致重复刷写）

### 4. 从 URL 更新

- 从 OTA metadata 的 postcondition fingerprint 解析友好版本号用于显示
- 修复版本号格式化串在 root shell 中被变量展开吃掉的问题

### 5. 其它

- 主线程执行 su 探测导致卡顿 → 移到 IO 线程
- `onDisplayPreferenceDialog` 中的 `host!!` 空断言改为局部判空
- 删除已无调用点的 `statusColor()` 等残留代码

---

## 三、界面（标准 Material 3）

- 主题回到 `Theme.Material3.DayNight.NoActionBar`，颜色全部取自 M3 token；
  Android 12+ 由 `DynamicColors` 套用壁纸取色。删除此前为规避日夜配色错位而硬编码的
  `pu_background` / `pu_text_*` 与 `ThemeOverlay.PixelUpdater.Text`
- 开关换成 `MaterialSwitch`
- 设置项按分类渲染为连续卡片：组内首末行外沿 16dp、相邻行接触处 4dp 圆角、行间留 2dp 背景缝隙，
  不画分隔线；分类标题在卡片之上、与卡片左边缘对齐，颜色 `?attr/colorPrimary`
- 每行的按压高亮也是卡片形状（见 `CardShapePreferenceGroupAdapter`），不再是矩形高亮
- 顶栏为 M3 大标题：`AppBarLayout` 是固定不透明 surface，滚动只做位移，不产生遮挡突变；
  大标题在收起过程前段渐隐，完全消失后小标题才渐显；展开/收起两态的标题到首卡间距一致
- 首页默认大标题，日志与设置默认小标题
- 应用内对话框改为 M3 样式
- 列表按 M3 间距重排，为 edge-to-edge 导航栏补底部内边距，最后一行不被遮挡
- 状态文本使用 `colorOnSurfaceVariant` / `colorError`，不再用固定色值和手工透明度
- 应用图标：矢量前景换为用户提供的位图（白底圆 + 渐变 P + 蓝色手机下载徽标），
  五档位图（108/162/216/324/432 px）、图样 64dp、WebP 无损；`monochrome` 与通知图标同形

---

## 四、构建与依赖

- 工具链：Gradle `9.2.1 → 9.9.3`、AGP `8.13.1 → 9.5.3`、Kotlin `2.2.21 → 2.5.0`、
  `compileSdk 36 → 37`、`buildTools 36.0.0 → 37.0.0`、`NDK 29 → 30`；
  `targetSdk` 保持 36，`minSdk` 保持 33
- AGP 9 移除了旧 variant API，原来基于 `android.applicationVariants` +
  `BaseVariantOutputImpl` 的打包逻辑改成独立任务 `modulePropRelease` /
  `permissionsXmlRelease` / `configXmlRelease` / `zipRelease`，读取固定的
  `build/outputs/apk/release` 产物；`android.adbExecutable` 换成
  `androidComponents.sdkComponents.adb`。任务名对 CI 保持不变
- Kotlin 改由 AGP 内置支持（去掉 `org.jetbrains.kotlin.android` 插件），
  parcelize / serialization 编译器插件保留
- 依赖升级：androidx core `1.17.0 → 1.19.1`、activity `1.12.0 → 1.13.0`、
  appcompat `1.7.1 → 1.8.0`、fragment `1.8.9 → 1.9.1`、material `1.13.0 → 1.14.0`、
  protobuf `4.33.1 → 4.36.2`（插件 `0.9.5 → 0.10.1`）、
  jsoup `1.16.1 → 1.24.1`（CVE-2026-75140 / CVE-2026-71497）、jgit `7.4.0 → 7.8.1`、
  json `20250517 → 20260814`、libsu `5.2.1 → 5.3.0`
- 删除无任何引用的依赖：bouncycastle、jsr305
- 按新工具链重新生成 `gradle/verification-metadata.xml`
- `gradle/update_verification.py` 跟随新任务名（`assembleRelease` / `zipRelease`）

---

## 五、CI

- `pr.yml` / `release.yml`：跟随 AGP 9，安装 `platforms;android-37.0`、
  `build-tools;37.0.0`、`ndk;30.0.16248370`；标签推送不再构建或发布
- `update-links.yml`：checkout 时取回 tag，使 `git describe` 能解析版本
- 新增 `upload-asset.yml`：用 Actions 上传 Release 资产（部署用的 SSH key 只能推拉，
  不能调用 API 上传资产）

---

## 六、与上游一致的约束（未改动）

- 只写非活动槽位，`update_engine` 的流式安装方式不变
- 模块脚本（`customize.sh`、`post-fs-data.sh`、`uninstall.sh`、`update-binary`）与
  SELinux 规则不变
- 增量（incremental）OTA 仍不支持
- 仍不支持预先下载整包再择时安装

## 七、已知限制

- OTA 后的自动 Magisk 补丁只支持 Magisk：修补与校验依赖
  `/data/adb/magisk` 下的 `install_magisk` 与 `magiskboot`，
  KernelSU / APatch 只能安装与更新，不能自动补 root
- 真机验证覆盖：Pixel 9 Pro（caiman）。其余机型未验证
