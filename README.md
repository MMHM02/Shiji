<p align="center">
  <img src="docs/images/shiji-intro.gif" alt="食记 ShiJi：记录每一餐，看见自己的饮食习惯" width="100%">
</p>

<p align="center"><sub>6 秒循环功能动效 · 非应用实录 · <a href="docs/images/readme-cover.svg">查看静态封面</a></sub></p>

<h1 align="center">食记 · ShiJi</h1>

<p align="center">
  <b>拍张照片、写一句话，或随手一填——把每一餐变成看得懂的健康日常。</b>
</p>

<p align="center">
  <a href="https://github.com/MMHM02/Shiji/releases/latest"><img src="https://img.shields.io/github/v/release/MMHM02/Shiji?style=flat-square&amp;label=Release&amp;color=42785B" alt="GitHub Release"></a>
  <a href="https://github.com/MMHM02/Shiji/actions"><img src="https://img.shields.io/github/actions/workflow/status/MMHM02/Shiji/ci.yml?branch=master&amp;style=flat-square&amp;label=CI" alt="CI Status"></a>
  <img src="https://img.shields.io/badge/Android-8.0%2B-42785B?style=flat-square" alt="Android 8.0+">
  <img src="https://img.shields.io/badge/Kotlin-2.1.0-7565AD?style=flat-square" alt="Kotlin 2.1.0">
  <img src="https://img.shields.io/badge/UI-Jetpack%20Compose-42785B?style=flat-square" alt="Jetpack Compose">
  <img src="https://img.shields.io/badge/i18n-6%20Languages-2D6A8E?style=flat-square" alt="6 Languages">
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-Apache%202.0-466881?style=flat-square" alt="Apache License 2.0"></a>
</p>

<p align="center">
  <a href="https://github.com/MMHM02/Shiji/releases/latest"><b>⬇️ 下载最新 APK</b></a> ·
  <a href="#核心亮点">核心亮点</a> ·
  <a href="#功能一览">功能一览</a> ·
  <a href="#快速开始">快速开始</a> ·
  <a href="#配置-ai-模型">配置 AI</a> ·
  <a href="#数据与隐私">数据与隐私</a> ·
  <a href="#从源码构建">从源码构建</a>
</p>

---

## 食记是什么

**食记（ShiJi）** 是一款本地优先的 Android 饮食与健康记录应用——**核心记录与 AI 功能免费可用，外观配色等个性定制支持 ¥4 一次赞助解锁**。它采用 **Jetpack Compose + Material 3 + 液态玻璃（Liquid Glass）** 设计语言，将拍照识食、自然语言记餐、手动录入、个人食物库、饮水与运动追踪、体重趋势、2×2 习惯打卡以及流式 AI 营养顾问融为一体。

- **零门槛离线可用**：不配置任何 API Key，也能完整免费使用手动记餐、个人食物库、饮水、运动、体重、习惯打卡与统计看板。
- **自带密钥（BYOK）多模型 AI**：支持接入你自己的大模型 API Key，**文本模型与视觉模型独立配置**，自由组合 DeepSeek、Kimi、通义千问、智谱 GLM 或任意 OpenAI 兼容端点。
- **核心免费 · 个性外观 ¥4 赞助解锁**：全部核心记录、统计、加密备份与 BYOK AI 功能免费无广告；预设主题色、自定义 HEX 色板、指标配色与专属桌面图标支持一次赞助 **¥4（请作者喝杯柠檬水）** 永久解锁，无订阅套路。
- **全球 6 语言免重启切换**：原生支持 **简体中文 / 繁體中文 / English / 日本語 / Español / Français** 与跟随系统，首次启动即可选择，切换后界面与 AI 回复语言即时生效。

> 本文档对应标准版 **v0.2.64**。AI 估算的份量与营养数值仅供参考，请在确认页核对后保存；健康建议不替代专业医疗诊断。

---

## 核心亮点

<p align="center">
  <img src="docs/images/feature-showcase.svg" alt="食记核心体验一览：液态玻璃首页、6语言切换与4步引导、BYOK多模型AI与主题定制" width="100%">
</p>

<table>
  <tr>
    <td width="50%" valign="top">
      <h3>🪟 液态玻璃桌面与自由小组件</h3>
      <ul>
        <li>顶部与底部导航采用透出背景的液态玻璃质感与细腻触感反馈。</li>
        <li>首页内置 <b>4 格可拖拽组件桌面</b>，长按轻震自由排列热量圆环、饮水进度、运动消耗（支持运动抵扣热量动效）、体重平滑趋势与 <b>2×2 习惯打卡</b>。</li>
      </ul>
    </td>
    <td width="50%" valign="top">
      <h3>🌍 6 语言实时切换 &amp; 4 步新引导</h3>
      <ul>
        <li>支持 <b>跟随系统</b> 及 <b>简中 / 繁中 / EN / 日本語 / ES / FR</b> 六大常用语言。</li>
        <li>首次启动 4 步引导（语言 → 身体数据 → 目标 → 习惯）；在「我的」中随时切换，无需重启应用，AI 提示词与回复同步切换。</li>
      </ul>
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <h3>🤖 文本 / 视觉分离的 BYOK AI</h3>
      <ul>
        <li><b>拍照识食</b>（视觉模型）：拍摄或选图自动拆解多道菜品、份量与三大营养素。</li>
        <li><b>文字记餐 &amp; AI 顾问</b>（文本模型）：一句自然语言完成记录，并结合你的近期饮食、体重与目标进行流式对话复盘。</li>
      </ul>
    </td>
    <td width="50%" valign="top">
      <h3>🎨 深度外观定制与完整迁移</h3>
      <ul>
        <li>支持明暗主题、预设色板、<b>HEX 自定义主题色</b>、组件进度色及 <b>5 款自适应桌面图标</b>。</li>
        <li>支持一键导出/导入标准 <code>.fitness</code> 备份文件，换机无损迁移历史记录与偏好设置。</li>
      </ul>
    </td>
  </tr>
</table>

---

## 记录流程

<p align="center">
  <img src="docs/images/recording-flow.svg" alt="食记使用流程：拍照、文字或手动录入，核对食物和份量，保存后查看统计" width="100%">
</p>

---

## 功能一览

| 模块 | 核心能力 | 离线可用 |
| :--- | :--- | :---: |
| **拍照识食** | 相机拍摄或相册选图，AI 拆解菜品、份量、热量与宏量营养素，核对后入库 | 需视觉模型 |
| **文字记餐** | 输入「午餐一碗牛肉面加一个卤蛋」等自然语言，自动结构化解析 | 需文本模型 |
| **手动记录 &amp; 食物库** | 自由录入份量与营养，支持多语言关键词检索、保存常吃食物至个人食物库 | ✅ |
| **首页组件桌面** | 热量圆环、营养详情、饮水条、运动消耗与抵扣动效、4 格长按拖拽布局 | ✅ |
| **习惯打卡** | 2×2 桌面卡片快速勾销今日待办，支持起止日期/永久习惯与完成天数统计 | ✅ |
| **饮食日志与看板** | 日历回溯历史任意一天补录/删除、近 7 天热量趋势与营养结构分析 | ✅ |
| **体重与饮水** | 底部滑轮快速记录体重与饮水量，实时渲染平滑体重变化曲线 | ✅ |
| **AI 营养顾问** | 结合近期饮食、目标与体重进行多轮流式对话，支持 Markdown 富文本排版 | 需文本模型 |
| **多语言系统** | 简体中文 / 繁體中文 / English / 日本語 / Español / Français 即时切换 | ✅ |
| **外观与图标** | 深浅模式、预设与自定义 HEX 配色、5 款自适应桌面图标、桌面热量小组件 | ✅ |
| **备份与迁移** | 导出/导入 `.fitness` 备份文件，兼容数据库升级与跨设备恢复 | ✅ |

---

## 快速开始

### 1. 下载安装
前往 [GitHub Releases](https://github.com/MMHM02/Shiji/releases/latest) 下载最新的标准版 APK（如 `ShiJi-v0.2.22-release.apk`），传输到 Android 设备安装即可。
- **系统要求**：Android 8.0（API 26）及以上。
- **独立签名**：正式版包名为 `com.shiji.app`，调试版包名为 `com.shiji.app.debug`，可共存互不干扰。

### 2. 完成 4 步首次引导
首次打开食记后：
1. **选择界面语言**（支持实时预览切换）；
2. **填写基础身体信息**（身高、体重等）；
3. **设定每日热量、三大营养素与饮水目标**；
4. **开启首页记录**，随时可在「我的」中修改任何设置。

### 3. 记下第一餐
- **想立刻体验**：直接点首页「手动记录」或从食物库选择，完全无需联网。
- **想体验拍照/文字 AI 记餐**：进入 **我的 → AI 模型配置**，按下方指南填入自己的 API Key 即可。

---

## 配置 AI 模型

食记将 **文本模型** 与 **视觉模型** 独立管理，你可以只用同一家提供商，也可以按性价比自由混搭（例如：DeepSeek 做文字与顾问 + 通义千问 VL 做拍照识食）。

| 提供商 | 文本模型 | 视觉模型 | 默认 Base URL |
| :--- | :---: | :---: | :--- |
| **DeepSeek** | ✅ | — | `https://api.deepseek.com/v1` |
| **Kimi / Moonshot** | ✅ | — | `https://api.moonshot.cn/v1` |
| **通义千问 / Qwen** | ✅ | ✅ | `https://dashscope.aliyuncs.com/compatible-mode/v1` |
| **智谱 GLM** | ✅ | ✅ | `https://open.bigmodel.cn/api/paas/v4` |
| **自定义端点** | ✅ | ✅ | 任意 OpenAI 兼容地址（填至 `/v1` 即可） |

<details>
<summary><b>展开查看详细配置步骤</b></summary>

1. 在所选模型平台申请 API Key，并确认账户余额与对应模型权限。
2. 打开 **我的 → AI 模型配置 → 添加提供商**，选择预设厂商或「自定义端点」。
3. 填入 API Key 与模型名称（自定义端点需填写基础地址，如 `https://api.example.com/v1`，应用会自动拼接 `/chat/completions`，请勿重复填写）。
4. 点击 **测试连接** 验证连通性并保存。
5. 分别在 **文本模型** 与 **视觉模型** 标签页选中当前生效的模型，即可开始使用拍照识食、文字记餐与 AI 顾问。

</details>

---

## 数据与隐私

<p align="center">
  <img src="docs/images/architecture-privacy.svg" alt="食记数据流与隐私边界：本机存储与按需直连自配AI" width="100%">
</p>

- **本地优先**：你的每一餐明细、营养数据、体重、饮水、运动与习惯记录均保存在手机本地 Room 数据库中。
- **密钥零上传**：API Key 使用 Android Keystore + `EncryptedSharedPreferences` 加密保存，**绝不会**写入 `.fitness` 备份文件、日志或任何第三方服务器。
- **按需直连**：仅在你主动点击拍照识食、文字解析或 AI 顾问时，应用才会直接向你配置的 AI 服务商发送当次请求内容。

---

## 从源码构建

### 环境要求
- **JDK 17**（推荐使用 Temurin / JetBrains Runtime 17）
- **Android SDK 35**（`compileSdk = 35`，`minSdk = 26`）
- **Android Studio Ladybug** 或更新版本

### 常用命令

```bash
# 克隆仓库
git clone https://github.com/MMHM02/Shiji.git
cd Shiji

# 构建标准版 Debug APK
./gradlew :app:assembleStandardDebug

# 运行全部 JVM 单元测试
./gradlew test

# 运行 Android Lint 检查
./gradlew :app:lintStandardDebug

# 构建标准版 Release APK（无 shiji-release.jks 时自动回退 Debug 签名）
./gradlew :app:assembleStandardRelease
```

> Windows PowerShell 请将 `./gradlew` 替换为 `.\gradlew.bat`。

<details>
<summary><b>签名配置说明（Release 正式分发）</b></summary>

Release 构建默认查找项目根目录的 `shiji-release.jks`，并读取以下 Gradle 属性（建议写在 `~/.gradle/gradle.properties`，切勿提交至 Git）：

```properties
RELEASE_STORE_PASSWORD=your_store_password
RELEASE_KEY_ALIAS=shiji
RELEASE_KEY_PASSWORD=your_key_password
```

</details>

---

## 技术栈与项目结构

| 层次 | 技术选型 |
| :--- | :--- |
| **语言与界面** | Kotlin 2.1.0 · Jetpack Compose · Material 3 · AGSL 液态玻璃效果 |
| **架构与状态** | MVVM · ViewModel · StateFlow · Kotlin Coroutines · Navigation Compose |
| **依赖注入** | Hilt (KSP) |
| **持久化与安全** | Room 2.7.0 · DataStore Preferences · Android Keystore (`EncryptedSharedPreferences`) |
| **网络与多模态** | OkHttp · Kotlinx Serialization · OpenAI 兼容协议 · SSE 流式响应 · CameraX · Coil 3 |
| **国际化** | 自研轻量实时 `AppLocale` 引擎 + Android 13+ `LocaleManager` 同步（6 语言） |
| **质量保障** | JUnit · Compose UI Test · Android Lint · GitHub Actions CI |

```text
Shiji/
├── app/
│   ├── src/main/           # 通用核心 UI、导航、液态玻璃组件、多语言、外观主题与桌面小组件
│   ├── src/standard/       # 标准版专属入口与页面配置
│   ├── src/test/           # JVM 单元测试（多语言、份量换算、Markdown 等）
│   └── src/androidTest/    # Compose UI 与设备端集成测试
├── core/
│   ├── ai/                 # 多模型提供商管理、OpenAI 兼容适配、流式解析与多语言提示词
│   ├── camera/             # 食物图片压缩与预处理
│   ├── common/             # 国际化引擎、硬件加密密钥存储、权限与通用工具
│   ├── data/               # Room 数据库、Migration Schema、DAO、DataStore 与 .fitness 备份
│   └── voice/              # 预留语音模块
├── feature/                # diet / health / settings 模块化骨架
├── docs/                   # 架构文档、设计规范与 README 配图
└── .github/workflows/      # GitHub Actions 持续集成（Lint / Test / Build）
```

---

## 常见问题

<details>
<summary><b>Q：没有 API Key 可以正常使用食记吗？</b></summary>

可以。手动记餐、个人食物库、饮水、运动、体重趋势、习惯打卡、数据看板和 `.fitness` 备份迁移全部不依赖联网或 AI，开箱即用。

</details>

<details>
<summary><b>Q：为什么文字对话正常，但拍照识食失败？</b></summary>

文本与视觉模型是分开配置的。请进入 **我的 → AI 模型配置 → 视觉模型**，确认已选择支持图片输入的模型（如 Qwen-VL、GLM-4V 等），并确保账号有对应模型权限与额度。

</details>

<details>
<summary><b>Q：换手机如何迁移记录？</b></summary>

在旧手机进入 **我的 → 数据导出与备份** 导出 `.fitness` 文件，发送到新手机后导入即可完整恢复饮食、体重、饮水、习惯、目标与语言偏好。出于安全考虑，API Key 不会包含在备份中，换机后需重新填写。

</details>

<details>
<summary><b>Q：如何切换应用语言？</b></summary>

首次启动引导页第 1 步即可选择语言；平时可在 **我的 → 语言** 中随时在「跟随系统 / 简体中文 / 繁體中文 / English / 日本語 / Español / Français」之间即时切换，无需重启应用。

</details>

---

## 参与贡献与许可说明

欢迎通过 [GitHub Issues](https://github.com/MMHM02/Shiji/issues) 反馈 Bug 或提出功能建议，也欢迎提交 Pull Request 一起完善食记。反馈问题时请尽量附带应用版本、Android 版本与复现步骤，截图前请注意遮挡个人 API Key。

标准版源码基于 [Apache License 2.0](LICENSE) 发布；官方发行版中全部核心饮食与健康记录功能免费开放，外观主题配色等个性化扩展采用一次性赞助（¥4）解锁机制用于支持项目持续维护。
