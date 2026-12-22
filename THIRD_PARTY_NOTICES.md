# 第三方组件与许可证

本仓库的 app/libs/ 包含以下第三方运行时组件：

## Liquid Glass

- 版本：v2.0.11
- 作者/版权：QWEA0 / pandadog
- 许可：MIT License
- 仓库：https://github.com/QWEA0/Liquid-Glass-Android
- 说明：`app/libs/liquidglass.jar` 是从该项目的 AAR 中裁剪出的 LiquidGlassView 最小运行时（并生成了本地 R 占位类），`app/libs/jni/` 为随 AAR 提供的预编译原生库。原始 AAR 在 JitPack 发布。
- 许可证全文：`licenses/LIQUID_GLASS_MIT.txt`

## Kotlin standard library

- 版本：2.0.21
- 许可：Apache License 2.0
- 项目：https://github.com/JetBrains/kotlin

## AndroidX Annotation

- 版本：1.11.0
- 许可：Apache License 2.0
- 项目：https://developer.android.com/jetpack/androidx

Apache License 2.0 全文：`licenses/Apache-2.0.txt`

本项目的应用代码（app/src、app/res、app/build.sh 等）按 MIT License 开源，见 [LICENSE](LICENSE)。第三方组件保留各自许可证。
