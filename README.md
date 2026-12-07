# Pixel Updater

Pixel Updater 是一个用于安装 Android A/B OTA 更新的应用。更新包取自 Google 的 OTA 服务器，
也可以使用自定义的 OTA 地址或本地 OTA 文件。

它以 root 管理器模块的形式安装（Magisk / KernelSU / APatch），以便作为系统应用运行。

## 功能

- 支持暂停、继续和取消更新
- 支持跳过 OTA 的可选安装后脚本，以缩短安装时间
- 支持从 Google OTA 服务器、自定义 OTA 地址或本地 OTA 文件安装
- 安装完成后默认对第二槽位应用 Magisk 补丁
- 可修补 verity 与验证启动标志，也可只禁用 Verity（默认关闭）
- 支持后台定期检查更新与通知提醒

## 要求

- 设备为 Google Pixel，且支持 A/B 更新
- Android 13 及以上系统
- 已安装 Magisk / KernelSU / APatch（KernelSU 与 APatch 不支持更新后自动修补）

## 使用

1. 从 [Releases](https://github.com/huoren-release/PixelUpdater/releases/latest) 下载最新的模块 zip，在 Magisk / KernelSU / APatch 中刷入
2. 重启后打开 Pixel Updater
3. 首页可手动检查更新；在设置中可将更新来源改为自定义 OTA 地址或本地 OTA 文件

## 限制

- 不支持增量（incremental）OTA
- 不支持预先下载更新包再择时安装：更新以流式方式下载并写入，两者同时进行
- vbmeta 相关选项会影响设备的验证启动状态，设置不当可能导致无法正常启动

## 上游与本仓库

本仓库 fork 自 [PixelUpdater/PixelUpdater](https://github.com/PixelUpdater/PixelUpdater)
（后者 fork 自 [chenxiaolong/Custota](https://github.com/chenxiaolong/Custota)），
沿用 **GPL-3.0** 协议，原 `LICENSE` 与各源文件版权头完整保留。

相对上游的改动：

- 支持本地 OTA 文件安装，并保留自定义 OTA 地址与官方来源
- Magisk 补丁改为在刷写后实际校验槽位镜像，不再仅依据脚本输出判定成功
- 日志写入失败不再中断更新流程
- 适配 Android 17 Q3 及之后不再包含 care map 的 OTA 包
- 工具链升级至 AGP 9 / compileSdk 37
- 界面改为标准 Material 3

逐条明细见 [CHANGES.md](CHANGES.md)。
