# 食记普通版 · Gemini 交接

更新于 2026-12-06。这个分支是食记 Android 普通版的接手基线，可单独检出和构建。完整的本地开发交接由项目维护者另行保存。

## 先读这里

- 仓库 [MMHM02/Shiji](https://github.com/MMHM02/Shiji)，交接分支 `codex/gemini-standard-handoff`。先在此分支运行 `git status --short`，读 `README.md`、`app/build.gradle.kts`、`.github/workflows/ci.yml`。较早的设计稿见 `design/` 和 `docs/`；行为以当前源码为准。
- 版本 0.2.5，Android 8.0+。包名 `com.shiji.app`，Debug 后缀 `.debug`。Kotlin、Jetpack Compose、Room、Hilt、OkHttp、Coil。使用 JDK 17、Android SDK 35 和项目的 Gradle Wrapper。
- `app/src/main` 放共用功能，`app/src/standard` 放普通版入口。`app/src/androidTest` 为设备端测试。`core/data` 管数据库、仓库和备份，`core/ai` 管模型请求，`core/camera` 和 `core/voice` 管各自输入。

## 协作方式

用中文汇报实际改动和验证结果。用户通常在 VS Code 右侧操作停靠的 Android 模拟器。「打开」通常指启动当前版本或切到指定界面。先用 `adb devices -l` 找在线设备，多设备时用 `-s` 明确选择。有时用户只发截图并说「这个」，先根据当前可见标题和控件定位页面；只按用户明确要求改动。用户说「先给方案」时先讨论可行性，「继续」「下一步」则沿用最近一次确认的任务。

每次看一张卡片、一个交互，保留相邻区域的布局。能跑就尽量在模拟器验证，改发布包时用覆盖安装确认签名和数据保留。若只是测试，用标明的演示数据。若有不能验证的结果，在交付里说具体。主分支合并、公开 Release、签名变更和线上部署按维护者给的范围执行。

## 设计与交互

- **质感优先，交互第二，性能一起验收。** 顶部和底部导航用透出背景的液态玻璃，保留高光边缘与轻微折射，避免大块浑浊底色。切换时关注重绘和过渡。按钮要有完整、可见的按压反馈及适度触感；在浅色和深色主题下都检查。
- 每张卡片独立设计。桌面式组件页面宽 4 格，留列距、边距，长按轻震后可拖动，达到阈值再让其他卡片补位。移位和删除时观察边界是否有黑白残影。`2×2` 指 2 行 2 列，`2×4` 指 2 行 4 列。首页固定热量圆环和快速记录区，仓库不要重复放固定入口。看 `ui/widgets/WidgetDesktop.kt`、`ui/home/HomeScreen.kt` 和 `HomeFoodWidgets.kt`。
- 热量圆环和饮水条回首页时要能看到进度动画，更新后也有反馈。圆环保留圆头，彗星微光在头部边缘和拖尾逐渐减弱，避免亮点和水条中心过亮。运动用偏橙色、轮廓对齐，和饮水在圆环两边。运动抵扣属展示模式，运动条和热量环同步缩减约 3 秒，圆环轻抖并有粉碎反馈，再按一次恢复。运动目标可设；现行是手录其他应用提供的消耗。
- 日期、体重和记录优先用圆角底部弹框。首页及饮食日志可回到历史日期补录，日历标记随主题。体重滑动选，初始 50，组件内实时显示平滑趋势。营养目标卡进入蛋白质、碳水、脂肪详情，相关目标另设入口。
- 习惯卡固定 `2×2`，可命名、设起止日期及永久；首页展示前三项待办，点圆圈完成后其余上移，全部完成显示浅灰。详情有可展开的已完成和完成天数，编辑截止日期保留历史。头像支持相册/文件和拖动缩放裁剪，保存前预览圆形结果。
- 外观支持预设、自定义 HEX、组件进度色及桌面图标。图标系统 alias 可能因主题变化而更换；系统应用列表图标和已固定快捷方式分别检查。自定义快捷方式依赖手机启动器。发行版按账户权限解锁；开发版可以直接验证。

## 功能、隐私与备份

- 首页饮食支持相机、相册、文字、手动。核对份量、营养、日期、餐次再保存。食物库支持按份量保存，日志与趋势读本地。AI 文本和视觉服务分别配置；在线 AI 请求由用户配置的供应商处理。**用户 AI Key 禁止进入食记服务端、备份、示例和日志。**
- 账号注册与登录使用图形验证码，账号资料支持性别。忘记密码走「联系我们」工单，密码验证在服务端用哈希。管理端关注账号、使用概况和记录天数；热量、饮食明细保留本地。年报在指定日期打开 App 后生成卡片。入口在 `ui/profile/`；更新管理在 `ui/softops/`。修改服务侧前先验证真实 API 和管理端，源码分支不等于服务已部署。
- 赞助走支付宝人工核对，页面说明 1–3 个工作日，按 App 账号和交易凭据确认。此公开源码不内置私人收款码，可本地配置 `app/src/main/res/raw/lemonade_alipay.png`；没有图片时仍有交易单号入口。添加私人图片的正式构建需要维护者另行配置，别提交图片或凭据。
- `我的 → 数据管理` 可把 `.fitness` 导出到「下载」并直接选文件恢复。无需进入 `Android/data`。恢复会事务替换备份涵盖的饮食记录、健康指标、食物库及目标。迁移前先另存当前数据；AI 密钥和图片未包含在备份。数据库目前 v3，保留 v1→v2→v3 迁移及 Room schema。重点看 `core/data` 的 `ShiJiDatabase.kt`、`DataExportManager.kt`、`BackupRepository.kt` 和对应测试。

## 构建和交付

```powershell
.\gradlew.bat :app:assembleStandardDebug :app:testStandardDebugUnitTest
.\gradlew.bat :app:lintStandardDebug
.\gradlew.bat :app:assembleStandardRelease
adb devices -l
adb install -r app/build/outputs/apk/standard/debug/app-standard-debug.apk
```

- Windows 用 `gradlew.bat`，macOS/Linux 用 `./gradlew`。Android SDK 安装位置写本机的 `local.properties`。测试需要同时刷新被测 Debug APK 与 AndroidTest APK。
- APK 产物在 `app/build/outputs/apk/standard/`。发行前核对包名、versionCode 和签名。未配置发行密钥时现行 Release 构建回退开发签名，换签的包不能直接覆盖旧包。项目密钥、Gradle 密码、设备数据及本机配置只在维护者环境组装。
- 建议按需要用 Android Lint、ADB、Compose AndroidTest，以及视觉设计、诊断类技能。README 的循环动效源项目在 `docs/readme-animation`。

## 接手指令

> 请检出 codex/gemini-standard-handoff，先读这份文档和 README，再按我随后指出的功能改。先看现有组件和数据结构，尽量自己构建、安装并验证。卡片一张一张做，注意液态玻璃、触感、流畅，以及历史数据迁移。需要上主分支或发布 APK 时，等我说明发布范围。
