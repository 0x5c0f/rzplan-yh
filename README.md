# 一盒（rzplan-yh）— 安卓工具箱 App

归零计划（rzplan）· 工具箱，面向个人的轻量工具箱。一个 App 里装几件日常常用的小工具，目前上线两个模块：**天气** 和 **记账**。

定位是「少而准」：不做全家桶，每加一个模块都要先问一句「家里人一年会用几次」。

## 当前版本

**v0.8.5-beta**（versionCode 55）

## 已上线的模块

### 一、农村天气

个人用户可添加老家、亲戚家等任意农村地点，按点查看天气。填补现有天气 App「只能查大城市、查不到农村」的空白。

- **地点管理**：添加/删除/切换多个自定义地点，名称与地区分开填，支持别名
- **天气展示**：实时温度、天气现象、湿度/风向/风力 + 未来多日预报
- **双数据源降级链**：
  - 免费兜底：中国天气网，按「区县名」查询，标注「邻近县城参考」，开箱即用
  - 精确升级：和风天气，按经纬度查询，标注「精确农村点」，需填 API Key
- **每个地点独立选数据源**，互不影响
- **离线缓存**：断网时展示上次结果，标明缓存时间
- **关爱版字号**：天气模块独立开关，整体放大字体

### 二、AI 记账

本地记账，不联网、不上传、无需注册。

**记一笔**
- 两级分类：21 个支出大类 / 8 个收入大类 / 4 个其他，点大类就地展开子类
- 5 列分类网格，末行补位避免拉伸
- 系统数字键盘，金额校验到分
- 自研五列时间滚轮（年/月/日/时/分），一次选完，不再「先日期再时刻」两步走

**明细**
- 顶部概览卡 + 今天 / 近 7 天 / 本月三个筛选胶囊，默认「今天」
- 日历入口可查特定某一天，有记录的日期下方打点，条数越多颜色越深
- 列表按时间倒序，时间显示到分钟并带年份
- 点任意一条弹出编辑窗，可改可删

**编辑弹窗**
- 版式与记一笔一致：顶部收支切换 + 时间胶囊，中间可滚动金额卡 + 分类，底部固定删除/取消/保存
- 内容区高度上限约束，选分类不会把底部按钮顶出窗口

**报表**
- 时间范围：周 / 月 / 年 / 自定义区间；自定义支持在同一个日历里点两下选起止，另有近 7 天 / 近 30 天 / 本月 / 今年快捷范围
- 周期导航：`‹ 2026年11月 ›` 可回看历史，点击标题可直接跳选
- 汇总卡：本期总额 + 收入/支出/结余，周、月附带环比
- 四项指标：日均、笔数、单笔平均、最高一笔
- 趋势柱状图：纵轴刻度 + 网格线 + 平均虚线，点柱子看当期金额与占比，横轴刻度等距抽稀
- 分类构成：排行条形图，带排名、百分比、金额
- 本期小结：自然语言总结花费最多分类、最集中日期、空账天数

### 三、全局设置

不属于某个模块的通用设置，入口在工作台右上角的齿轮（首页长按卡片则进入首页编辑）。

**首页布局**
- 开关：某个模块是否在首页显示，关掉不删数据
- 排序：设置页里按住 ≡ 拖动，首页里长按卡片也能拖动
- 两条路径共用同一份布局数据，改完立即生效

**WebDAV 备份**
- 三种入口并列：网盘参数配置 / 立即备份 / 从备份恢复 / 备份文件管理
- 配置三项：服务器地址、授权账号、授权密码（不是登录密码），保存前先测连接
- 自动备份：正常退出应用时备份一次，可设每天最多 N 次，不做定时任务
- 本机备份：可导出 `.json` 到手机文件，断网或换机时恢复
- 恢复前先看摘要（时间、账单数、地点数、版本），整体覆盖，不做合并

备份文件是一份 JSON，包含账单、天气地点、天气数据源配置与首页布局；不含 WebDAV 账号密码。

文件统一放在网盘里的 `rzplan-yh/` 子目录（首次备份自动创建，不往根目录散文件），命名如 `rzplan-yh-20261212-111128.json`——精确到秒，同一分钟备份两次不会互相覆盖。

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

包名：`com.rzplan.yh`

## 体积与混淆

- debug 与 release 均开启 R8 收缩（`isMinifyEnabled` + `isShrinkResources`）
- 资源只保留 `zh` / `zh-rCN`
- 图标按需引入，未使用 material-icons-extended 全量
- `proguard-rules.pro` 只保留必要 attribute 与 `com.rzplan.yh.data.**`
- 结果：**release APK ≈ 1.5MB**，debug ≈ 3.9MB

## 工程结构

```
rzplan-yh/
├── app/
│   ├── build.gradle.kts              # 版本号、签名、R8、资源裁剪
│   ├── proguard-rules.pro
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── java/com/rzplan/yh/
│       │   ├── MainActivity.kt        # 入口 + 一盒工作台 + 二级导航
│       │   ├── data/
│       │   │   ├── AppDatabase.kt     # Room，version 5
│       │   │   ├── LocationEntity.kt / LocationDao.kt
│       │   │   ├── WeatherCacheEntity.kt / WeatherCacheDao.kt
│       │   │   ├── EntryEntity.kt / EntryDao.kt        # 收支记录
│       │   │   ├── AccountCategories.kt                # 两级分类字典
│       │   │   ├── SettingsStore.kt                    # 数据源/Key/字号
│       │   │   └── weather/                            # 天气双数据源
│       │   ├── ui/
│       │   │   ├── WeatherViewModel.kt
│       │   │   ├── AccountViewModel.kt
│       │   │   ├── components/CommonUi.kt              # 金额卡/胶囊等公共组件
│       │   │   ├── util/DateFmt.kt                     # 统一日期格式化
│       │   │   ├── theme/
│       │   │   └── screen/
│       │   │       ├── WorkspaceScreen.kt    # 工作台
│       │   │       ├── WeatherScreen.kt
│       │   │       ├── LocationScreen.kt
│       │   │       ├── SettingsScreen.kt
│       │   │       ├── AccountHomeScreen.kt  # 明细
│       │   │       ├── AddEntryScreen.kt     # 记一笔
│       │   │       ├── EditEntryDialog.kt    # 编辑弹窗
│       │   │       ├── ReportScreen.kt       # 报表
│       │   │       ├── DateTimeWheelDialog.kt
│       │   │       └── DayPickerDialog.kt    # 单日/时间段选择
│       │   └── res/
├── gradle/libs.versions.toml
├── build.gradle.kts
└── settings.gradle.kts
```

## 构建

```bash
./gradlew assembleDebug     # 产物 app/build/outputs/apk/debug/app-debug.apk
./gradlew assembleRelease   # 需配置签名，产物约 1.5MB
```

首次构建需在根目录放 `local.properties`，写入 `sdk.dir=/你的/Android/sdk`；Android Studio 打开时会自动生成。

## 数据表

| 表 | 说明 |
|---|---|
| `locations` | 地点，含别名、地区、经纬度、数据源标记 |
| `weather_cache` | 各地点天气缓存 |
| `entries` | 收支记录：type / amountFen(分) / category / subCategory / note / dateTime / createdAt |

迁移链：1→2 加天气缓存、2→3 加地点数据源、3→4 建 entries、4→5 加 entries.subCategory。

## 版本记录

| 版本 | 内容 |
|---|---|
| 0.6.0 | 天气模块完整可用（双数据源、别名、关爱版字体、离线缓存、未来预报） |
| 0.7.0 | 记账模块首个版本：记录、分类、自绘键盘、报表 KPI |
| 0.7.1–0.7.3 | 报表收入切换、记录编辑删除、记一笔布局与键盘修复 |
| 0.7.4 | 编辑改回弹窗、改用系统数字键盘 |
| 0.7.5 | 两级分类展开、键盘与底栏空白修复 |
| 0.7.6 | 键盘弹出卡顿修复、五列时间滚轮 |
| 0.7.7 | 分类展开区底部渐隐、面板过渡动画 |
| 0.7.8 | 明细改 LazyColumn、记录补年份、时间范围胶囊 |
| 0.7.9 | 去掉「全部」、加单日日历入口、胶囊涟漪修复 |
| 0.8.0 | 自绘月历打点、编辑弹窗按记一笔版式重排 |
| 0.8.1 | 性能审计：开 R8、去全量图标、抽公共组件，APK 18MB → 1.5MB |
| 0.8.2 | 报表周期改胶囊、明细默认「今天」 |
| 0.8.3 | 趋势图从占位改真柱状图 |
| 0.8.4 | 报表页重构：自定义区间、环比、柱子可点、分类排行、本期小结 |
| 0.8.5 | 区间条与圆点等粗、周月年可点选、横轴刻度修复 |

## 后续路线

暂定「只修细节、不加功能」。可能的方向（均未排期）：

- [ ] 识图记账（入口已预留，需先定 OCR 方案与隐私处理）
- [ ] 账单长图分享
- [ ] 常用分类置顶
- [ ] 花销日历整屏
- [ ] 地图选点定位
- [ ] 彩云天气数据源