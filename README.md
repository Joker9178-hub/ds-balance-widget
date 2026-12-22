# DS 余额

DeepSeek API 余额 2×2 安卓桌面小组件。

> **液态玻璃效果说明**
> 本项目的液态玻璃界面是基于开源 Liquid Glass（QWEA0/Liquid-Glass-Android，MIT）和公开玻璃视觉风格做的仿制实现，**不是官方方案，也不是百分百还原**。实际效果会因机型、Android 版本、系统设置和背景内容而不同；它不是 Apple、小米、澎湃 OS、DeepSeek 或任何其他产品的官方实现。

## 下载

- [最新版 APK](https://github.com/Joker9178-hub/ds-balance-widget/releases/latest)
- [v1.5 Release](https://github.com/Joker9178-hub/ds-balance-widget/releases/tag/v1.5)
- SHA-256：`9f4a98de9242ec0eee8b75a380920388fa1e9d46a95b427fa32c577b75662e28`
- 支持 Android 8.0+；不需要 root，也不需要解锁 BL。

## 功能

- 2×2 桌面小组件，显示总余额、充值余额、赠送余额和更新时间
- 亮屏时约每 3 分钟自动刷新一次；右上角 `↻` 可手动刷新
- 打开 App 自动读取剪贴板里的 API Key，也可点圆形按钮一键粘贴或清空
- **液态玻璃**：接入 Liquid Glass View，真实折射、模糊、边缘高光和色散
- **原生主题**：自绘的柔光外观，不是澎湃 OS 官方主题
- 白天 / 黑夜模式
- 底部导航：主界面、打赏、设置；设置内为二级菜单
- 打赏完全自愿，App 内提供微信 / 支付宝收款码
- Key 只保存在本机应用私有目录，已关闭系统备份
- 无广告
- 只请求 `https://api.deepseek.com/user/balance`，不调用模型，不消耗 token

说明：桌面小组件受 Android `RemoteViews` 限制，不能嵌入 `LiquidGlassView` 自定义 View，因此小组件仍使用自绘的玻璃背景；App 内界面使用 Liquid Glass。

## 安装与使用

1. 下载 APK，允许安装未知来源应用。
2. 到 DeepSeek 开放平台创建一个 API Key。
3. 打开 **DS 余额**，会自动读取剪贴板中的 `sk-` Key；也可以点输入框右侧的粘贴按钮。
4. 保存并刷新后，长按桌面空白 → 添加小部件 → 找到 **DS 余额** → 拖出 2×2。
5. 点小组件右上角 `↻` 可随时手动刷新。
6. 在 **设置 → 白天/黑夜模式** 可切换外观；在 **设置 → 玻璃风格** 选择液态玻璃或原生主题。

## 自动刷新说明

小组件在亮屏时约每 3 分钟刷新一次。息屏或系统省电模式下，Android 可能延后后台刷新；可在“应用信息”中开启自启动，并将省电策略设为“无限制”。

## 打赏

如果这个小工具对你有帮助，欢迎打赏支持作者持续更新维护。打赏完全自愿，不影响任何功能。

同一部手机可以截图后，在微信/支付宝“扫一扫”里从相册识别。

![微信打赏](docs/donate_wechat.webp)

![支付宝打赏](docs/donate_alipay.jpg)

## 更新日志

- **v1.5**：重做界面；接入 Liquid Glass View；新增原生主题、白天/黑夜模式、底部导航和二级设置菜单；更换 App 图标；液态玻璃效果声明为仿制
- **v1.2**：新增打赏支持页面；优化设置页说明
- **v1.1**：支持剪贴板自动填入/粘贴；自动刷新改为亮屏约 3 分钟
- **v1.0**：首个版本，2×2 余额小组件、手动刷新、缓存上次余额

## 源码与构建

源码在 [`app/`](app/) 目录，本应用代码按 [MIT License](LICENSE) 开源。

- 主要实现：`app/src/com/dsbalance/widget/*.java`、`app/res/`
- 第三方运行时：`app/libs/` 包含 Liquid Glass 运行时（MIT）、Kotlin stdlib 和 AndroidX Annotation
- 签名密钥不公开；`app/build.sh` 使用本机 Android SDK 与 R8 9.6.3
- 当前脚本默认 SDK 路径为 `/usr/lib/android-sdk`（Linux），构建前把 `r8-9.6.3.jar` 放到 `app/r8.jar`；路径不同时自行调整 `app/build.sh`

第三方组件与许可证见 [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md)。

## 免责声明

本项目是个人兴趣作品，与 DeepSeek 官方无关。API Key 仅用于向 DeepSeek 官方余额接口查询余额，请勿泄露给他人。使用本软件产生的任何问题由使用者自行承担。液态玻璃和原生主题均为自绘/开源组件的仿制效果，不是任何厂商的官方实现，也不保证与参考图完全一致。
