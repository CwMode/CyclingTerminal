# 骑行终端 2.1 · 固定横屏仪表版

基于 [CwMode/CyclingTerminal](https://github.com/CwMode/CyclingTerminal) 的界面与交互重设计。
上游基线：`7b154795601e4abaa970ad87cc4c36b229f83d14`。

保留 Kotlin + Jetpack Compose / Material 3、原生定位和传感器架构；原有骑行能力和设置均保留。
天气 API 可以在应用设置中填写。2.1 按使用要求改为启动默认横屏，主仪表固定一屏，无上下或左右滚动。

## 运行与安装

- 最低 Android 8.0（API 26）；编译和目标 SDK 为 API 36。
- `assembleDebug` 生成的安装包名称显示为 **骑行终端·新版**，包名为
  `com.example.cyclingterminal.redesign`，使用开发签名，能够与原版并存。
- 首次运行允许定位后显示 GPS 速度与当地天气。拒绝定位时仍可使用时钟、计时、罗盘和手动城市天气。
- 启动默认进入横屏（`sensorLandscape`），支持左右两个横屏方向；不会随着手机竖起来而切成竖屏仪表。
- 主界面按真实可用宽高分配三个固定区域；速度、时钟、计时、罗盘、定位和天气同时可见。
- 2.1 使用与已交付 2.0 相同的包名及开发签名，版本码从 13 升为 14，可以覆盖更新 2.0；设置保留。
- 应用仍使用沉浸全屏与屏幕常亮；从边缘滑动可临时唤出系统导航栏。
- 并存安装的设置相互独立，不自动读取原版私有数据。发布版仍保留上游 applicationId；如需覆盖原版，必须使用原签名私钥。

## 界面设计

- Material 3 原生控件、青绿色主题、浅色和深色配色、统一线条图标与新启动图标。
- 主仪表突出实时速度，集成当前时间、中文日期/星期与本次骑行计时。
- 方位卡片集中显示旋转罗盘、车头朝向、GPS 行进方向、卫星/北斗数量与定位精度。
- 天气卡片显示城市、温度、天气、风向、风力、风速、湿度与雨量；未配置/等待定位/加载/失败状态可辨识。
- 固定三列：左侧速度、骑行时长、当前时间和日期；中间罗盘、方向、卫星和精度；右侧天气。
- 主仪表没有滚动容器，也没有翻页。每个区域在可用高度内独立排版，数字和标签按自己的宽高适配字号；不会因系统大字体退回滚动列表。
- 风雨提示拥有固定预留区域，出现提醒不会将其他数据挤到屏幕外。未配置、定位等待、天气失败也只替换已有状态区。
- 字体缩放没有全局关闭；设置页正常遵循系统字号。固定仪表中的文字在各自读数格的边界内适配，无法同时无限放大全部文字。
- 尊重真实刘海、挖孔和系统安全区，不再把安全区强制限制为 12dp。
- 设置采用固定返回工具栏、可滚动表单、键盘避让、至少 48dp 的图标操作区。
- 天气凭据未保存时返回会提示；普通开关和滑块仍即时保存。
- 急刹车提醒为固定弹窗，不可滚动，优先于天气预警和设置。
- 只有设置表单与长篇天气预警保留必要滚动；主仪表始终固定。天气预警仍须手动确认。

## 天气 API 配置

打开 **右上角设置 → 天气服务**：

1. **API Host**：填写和风天气控制台提供的专属域名，例如 `abcxyz.qweatherapi.com`。
   支持纯域名或 `https://域名/`；不要填写具体天气接口路径和查询参数。
2. **API Key**：填写配套的 API KEY 凭据。默认遮挡，可切换显示。
3. **天气城市（可选）**：填写城市名；留空时使用定位。点击“使用自动定位”可清空城市。
4. 可先点击 **测试连接**；测试草稿不会保存或覆盖仪表数据。
   未指定城市且没有定位时，明确使用北京天气作为测试。
5. 点击 **保存并刷新**，一次提交 Host、Key 和城市，并立即请求天气。
6. 同时清空 Host/Key 后保存可移除天气凭据；只填一项时会给出校验提示。

这是**和风天气协议适配器**，不承诺兼容任意天气厂商的 URL/JSON，也无需填写 JWT 私钥。
未配置时不发送天气请求，其余功能可独立使用。

### 天气实现

- HTTPS；凭据通过 `X-QW-Api-Key` 请求头传递，不出现在 URL；不跟随重定向转发密钥。
- 支持 gzip、超时、响应大小上限、中文错误提示与请求去重。
- 配置变更取消旧请求，避免旧结果覆盖新城市/新凭据。
- 请求失败保留上一次天气并显示更新时间与错误；预警接口失败单独说明，不视为“没有预警”。
- API Key 使用 Android Keystore + AES/GCM 加密，备份与设备迁移均排除密钥密文文件。
- 实况与预警每分钟按原有间隔刷新；支持手动刷新。
- 预警确认 ID 在当前进程内去重，最多保留 100 条；重启后仍可能重新展示有效预警。

官方参考：

- [构建 API 请求与 Host](https://dev.qweather.com/docs/configuration/api-config/)
- [身份认证](https://dev.qweather.com/docs/configuration/authentication/)
- [实况天气](https://dev.qweather.com/en/docs/api/weather/weather-current/)
- [城市查询](https://dev.qweather.com/en/docs/api/geoapi/city-lookup/)
- [天气预警](https://dev.qweather.com/en/docs/api/warning/weather-alert/)

## 原有功能保留对照

| 功能 | 保留行为 |
|---|---|
| 时间与计时 | 时:分:秒、日期、星期；自动累计本次骑行时长；一键归零 |
| GPS 测速 | km/h 一位小数、速度平滑、静止漂移修正；无定位显示占位 |
| 定位融合 | GPS + 网络位置择优，速度和航向取 GPS |
| 指南针 | 罗盘旋转、箭头固定、中文四方位、跨 0° 最短路径动画 |
| 行进方向 | 只有有效 GPS 航向且速度达到阈值时才显示 |
| 卫星与精度 | 卫星总数、北斗数量、米制精度 |
| 天气与降水 | 城市、温度、天气、风向、风力、湿度、风速、雨量 |
| 大风提醒 | 达到设置阈值时黄色提示 |
| 降雨提醒 | 蓝色提示及可用雨量 |
| 天气预警 | 官方标题、级别、发布单位、原文、防御指引、手动确认 |
| 急刹车提醒 | 原采样/速度约束/冷却条件、红色弹窗、震动、3 秒关闭 |
| 网络状态 | 无网络、Wi-Fi、蜂窝及 0–4 级信号 |
| 实验测速 | 加速度积分估算速度、X/Y/Z/模长；暂停定位与信号监听 |
| 主题与设置 | 深色/浅色；普通设置持久化；保留全部阈值范围 |

保留的阈值：急刹车 `2–8 m/s²`（默认 `4`）、大风 `5–50 km/h`（默认 `16`）、罗盘偏移 `−180°…180°`（默认 `0°`）。

屏幕旋转由 `Display.rotation` 驱动，罗盘通过 `SensorManager.remapCoordinateSystem()` 变换；实验模式的前进轴同步映射。
原有实验模式只暂停定位和信号监听，不能关闭系统移动数据；新文案据此说明真实行为。

## 构建

需要 JDK 17、Android SDK platform 36 / build-tools 36.0.0。
仓库包含 Gradle 8.11.1 wrapper，首次构建需要联网下载 Gradle 和 Maven 依赖。

1. 用 Android Studio 打开项目并设置 SDK；或复制 `local.properties.example` 为 `local.properties`，只填写 `sdk.dir`。
2. 使用 JDK 17 执行：

```bash
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
./gradlew :app:lintDebug
```

Windows 使用 `gradlew.bat`。

输出：`app/build/outputs/apk/debug/app-debug.apk`。
不需要在源码中填真实天气凭据；构建配置的兼容字段建议保持空白。

`assembleRelease` 使用原发布包名，须自行提供 `release.keystore`（alias `cyclingterminal`）及 `local.properties` 中的 `KEYSTORE_PASSWORD`。
源码包不包含签名私钥、真实 API 凭据、机器专用 SDK 路径或工具链下载内容。

## 验证与限制

- JVM/Robolectric 测试覆盖 Host/Key 校验、天气/预警 JSON、HTTPS 请求约定、旋转矩阵与前进轴，以及 Compose 关键操作。
- Compose 使用 Android native Skia 渲染实际布局；横屏多尺寸截图位于 `app/build/reports/screenshots/`，交付源码包也含 `docs/screenshots/`。截图使用固定测试数据。
- 固定布局验收检查主仪表子树没有任何滚动语义、滑动不会改变卡片位置，并检查每项关键读数的完整边界均在屏幕内，不只检查部分可见。
- 覆盖 592×320、640×360、800×360、915×412dp 横屏窗口，以及 1.0/1.5/2.0 字体缩放；包含风雨同时出现、长地名、未配置、无定位和实验模式。
- 本次未接入用户的真实 API 凭据；真实账户配额、权限及网络连通性可在应用里“测试连接”验证。
- 自动化渲染不能替代不同品牌手机的 GNSS、磁力计、加速度计、振动、厂商权限管理与实际道路测试。
- 纯加速度计测速仍是原项目的实验功能，存在漂移；没有将其包装成可靠的 GPS 替代方案。

## 主要文件

```text
app/src/main/java/com/example/cyclingterminal/
├── MainActivity.kt                 # 权限、沉浸全屏、显示方向
├── CyclingViewModel.kt             # 原有数据流与天气状态协调
├── AppSettings.kt                  # 原有设置 + 天气 Host/Key
├── WeatherConfiguration.kt         # 输入规范化与校验
├── WeatherCredentialStore.kt       # Keystore 加密凭据
├── QWeatherClient.kt               # 天气接口与错误处理
├── ScreenRotation.kt               # 四方向传感器坐标映射
└── ui/
    ├── CyclingScreen.kt            # 仪表/设置路由与告警
    ├── FixedDashboard.kt           # 固定一屏仪表与宽高适配文字
    ├── DashboardComponents.kt      # 设置页共用展示组件和格式化
    ├── SettingsScreen.kt           # 全屏设置与天气配置
    ├── RideIcon.kt                 # 原生矢量线条图标
    ├── Theme.kt                    # Material 3 明暗主题
    └── CompassRose.kt              # 保留旋转罗盘
```

## 许可

保留上游 [MIT License](LICENSE) 与作者声明。
