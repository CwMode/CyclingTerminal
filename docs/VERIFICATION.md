# 构建与验证记录 · 2.1 固定横屏版

日期：2026-12-03（北京时间）

上游基线：`7b154795601e4abaa970ad87cc4c36b229f83d14`。

## 安装包

- 文件名：CyclingTerminal-2.1-fixed-landscape.apk
- 应用名：骑行终端·新版
- applicationId：`com.example.cyclingterminal.redesign`
- versionName：`2.1-redesign`；versionCode：14
- minSdk：26（Android 8.0）；targetSdk / compileSdk：36
- 架构：arm64-v8a、armeabi-v7a、x86、x86_64
- 大小：9,779,681 字节
- SHA-256：`d56075e18c652c868692e2eeb83573efbce9f51e0df50ff39e88f4d9d7264344`
- 签名：开发测试签名，APK 签名验证通过；签名证书与已交付 2.0 一致，可覆盖更新并保留设置。
- APK ZIP 16 KB 对齐验证通过。

## 本次修正

- 启动默认横屏，Manifest 与 Activity 均使用 `sensorLandscape`，支持两个横屏方向。
- 编译后的 Manifest 已确认横屏设置及 Android 16 大屏方向兼容属性。
- 主仪表固定顶栏和三个有界区域，没有上下/左右滚动、分页或大字体下退回滚动的分支。
- 左侧速度、计时、时间和日期；中间罗盘、朝向、行进方向、卫星/北斗和精度；右侧城市、天气、风雨提醒及状态。
- 每个文字格按自己的可用宽度与高度适配，风雨提醒预留固定行，长城市与天气现象支持两行。
- 保留设置页表单和长篇气象预警的必要滚动。急刹车弹窗保持固定。
- 原有功能、设置项及天气 Host/API Key 配置保留。

## 最终命令与结果

```bash
./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
```

JDK 17、Gradle 8.11.1、Android SDK 36；结果 **BUILD SUCCESSFUL**。
Android Lint：**0 错误，6 警告**。包括依赖更新建议、固定横屏通用建议、最低 SDK 冗余条件/目录与启动图标 monochrome 支持；固定横屏符合本次明确要求，未屏蔽该提示。

## 自动化测试

| 测试类 | 数量 | 失败 | 错误 |
|---|---:|---:|---:|
| com.example.cyclingterminal.MainActivitySmokeTest | 1 | 0 | 0 |
| com.example.cyclingterminal.ScreenRotationTest | 2 | 0 | 0 |
| com.example.cyclingterminal.WeatherClientTest | 10 | 0 | 0 |
| com.example.cyclingterminal.ui.CyclingScreenInteractionTest | 4 | 0 | 0 |
| com.example.cyclingterminal.ui.CyclingScreenRenderTest | 19 | 0 | 0 |
| 合计 | 36 | 0 | 0 |

- 固定仪表测试：遍历主界面子树，确认没有滚动语义；四向滑动不会改变卡片位置。
- 每项关键读数使用完整的未裁切边界检查，均位于屏幕内；不是仅检查部分可见。
- 横屏尺寸：592×320、640×360、800×360、915×412dp；每种覆盖 100%、150%、200% 字体。
- 额外覆盖反向横屏、深色、未配置天气、未获得定位、实验模式、大风与降雨同时出现、长城市和长天气描述。
- 交互测试覆盖天气草稿输入、测试连接、保存、未保存返回、计时归零、急刹车与天气告警优先级。
- 启动测试创建 MainActivity + CyclingViewModel，检查横屏配置，并验证空天气配置、未授予定位权限时仍可进入设置。
- 天气测试使用假 HTTPS 连接，不包含真实 API Key，不会访问真实天气服务。
- 旋转测试使用 Android SensorManager 坐标重映射与方向函数，覆盖四种显示方向。

## 原生界面渲染

使用 Robolectric API 35、Native Graphics / Skia 绘制实际 Android/Jetpack Compose View 树。
`docs/screenshots/` 含本次生成的 **20 张截图**；已移除旧版竖屏/可滚动布局截图。
所有数值、城市和凭据均为固定测试数据，不是实时记录。
测试使用 mdpi，因此截图像素数与逻辑 dp 对应；实际手机像素密度由 Android 换算。

## 验证范围

已通过编译、静态检查、模拟 Android 运行时测试及实际 Compose 布局渲染。
未使用实体手机测试各品牌的 GPS/北斗接收、罗盘校准、加速度计、振动、软键盘或权限管理。
未提供真实和风天气凭据；真实账号联网、配额及接口权限可在应用内“测试连接”确认。
