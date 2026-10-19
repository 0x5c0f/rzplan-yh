# 一盒（rzplan-yh）— 安卓工具箱 App · 农村天气模块

归零计划（rzplan）旗下分支项目。首个模块为「农村天气查询」：个人用户可添加老家、亲戚家等任意农村地点，按点查看天气。填补现有天气 App「只能查大城市、查不到农村」的空白。

## 当前版本

v0.2.0-mvp

## MVP 功能

- **地点管理**：添加/删除/切换多个自定义地点（老家、亲戚家等农村点）
- **天气展示**：实时温度、天气现象、湿度/风向/风力 + 未来多日预报
- **数据源降级链**：
  - 免费兜底：中国天气网，按「城市/区县」查询，标注「邻近县城参考」（开箱即用）
  - 精确升级：和风天气，按精确经纬度查询，标注「精确农村点」（需填 API Key）
- **数据源/Key 设置**：设置页选择数据源、填写和风 Key，附获取指引

## 技术栈

| 项 | 版本 |
|---|---|
| 语言 | Kotlin 2.0.21 |
| UI | Jetpack Compose (BOM 2024.10.01) + Material 3 |
| 构建 | AGP 8.7.2 + Gradle 8.9 |
| compileSdk / minSdk / targetSdk | 35 / 26 / 35 |
| 数据库 | Room 2.6.1 (KSP) |
| 键值存储 | DataStore Preferences 1.1.1 |
| 网络 | OkHttp 4.12.0 |
| 导航 | Navigation Compose 2.8.3 |

## 包名

`com.rzplan.yh`

## 数据源降级链

```
用户自选农村点（经纬度）
        │
        ▼
是否配置天气 API Key？
   ├─ 未配置 → 中国天气网（按最近县城）→ 「邻近县城参考」· 县级 · 免费兜底
   └─ 已配置 → 和风天气（按精确经纬度）→ 「精确农村点」· 村级 · 核心价值
```

## 工程结构

```
rzplan-yh/
├── app/
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── java/com/rzplan/yh/
│       │   ├── MainActivity.kt              # 入口 + 底部导航（天气/地点/设置）
│       │   ├── data/
│       │   │   ├── AppDatabase.kt           # Room 数据库
│       │   │   ├── LocationEntity.kt        # 地点实体
│       │   │   ├── LocationDao.kt           # 地点 DAO
│       │   │   ├── SettingsStore.kt         # 数据源/Key 设置（DataStore）
│       │   │   └── weather/
│       │   │       ├── WeatherModels.kt     # 通用天气模型
│       │   │       ├── WeatherProvider.kt   # 数据源抽象接口
│       │   │       ├── FreeWeatherProvider.kt # 中国天气网（免费兜底）
│       │   │       ├── HeWeatherProvider.kt # 和风天气（精确）
│       │   │       ├── WeatherProviderFactory.kt
│       │   │       └── HttpClient.kt        # OkHttp 封装
│       │   ├── ui/
│       │   │   ├── WeatherViewModel.kt      # 共享 ViewModel
│       │   │   ├── theme/                   # 颜色/主题/字体
│       │   │   └── screen/
│       │   │       ├── WeatherScreen.kt     # 天气主页
│       │   │       ├── LocationScreen.kt    # 地点管理
│       │   │       └── SettingsScreen.kt    # 数据源/Key 设置
│       │   └── res/                         # 资源文件
│       │       └── xml/network_security_config.xml # 放行天气明文域名
├── gradle/
│   ├── libs.versions.toml
│   └── wrapper/gradle-wrapper.properties
├── build.gradle.kts
├── settings.gradle.kts
└── gradle.properties
```

## 构建方法

### 方式一：Android Studio（推荐）

1. 用 Android Studio（Hedgehog 或更新版本）打开 `rzplan-yh/` 目录
2. 等待 Gradle Sync 自动完成
3. 连接 Redmi K70 Ultra（开启 USB 调试）
4. 点击 Run ▶ 或 `Build > Build Bundle(s) / APK(s) > Build APK(s)`

### 方式二：命令行

```bash
cd rzplan-yh
./gradlew assembleDebug
# 产物：app/build/outputs/apk/debug/app-debug.apk
```

## 使用说明

1. **添加地点**：地点页 → 添加 → 填「名称」+「城市/区县」（免费数据源用）；如需精确农村点，同时填经纬度
2. **查看天气**：天气页显示当前地点实时 + 多日预报，标注数据源与精度
3. **升级精确**：设置页 → 选「和风天气」→ 填入和风 API Key（前往 qweather.com 注册个人开发者获取，免费额度够用）→ 保存；地点需有经纬度

## 首选适配机型

- **Redmi K70 Ultra**：天玑 9300+，6.67" 2712×1220，HyperOS 3.0，Android 16
- 天气为纯网络 + 地图无关（MVP 用行政区/经纬度定位），全机型一致可用，无 AR/传感器依赖

## 后续路线

- [ ] 地图选点定位（接入地图 SDK，需地图 Key）
- [ ] 彩云天气数据源
- [ ] 按行政区划/地名搜索定位
- [ ] 农事专项指标（降水、积温等）与个性化预警
- [ ] 测量工具等其他「一盒」模块
