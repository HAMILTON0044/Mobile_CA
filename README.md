# DayWell · Android 健康记录与 AI 聊天助手

DayWell 用于记录睡眠和运动。第一阶段由四人按功能开发，目标是在同一个 Android 应用中完成登录、记录增删改查、退出和账号数据隔离。本分支新增 DayWell AI 聊天助手。Agentic AI 尚未实现。

## ChatBox 分支使用说明

登录后从首页睡眠和运动卡片下方进入 **DayWell AI**。再次进入会打开最近使用的会话。点击 **New chat** 开始独立对话，点击历史图标切换会话或删除当前会话。删除前会要求确认。

### 启动与配置

使用下文的 Android、.NET 10 和 MySQL 8 环境。在项目根目录打开 PowerShell 7.2 或更高版本，执行以下命令。若旧版后端仍在运行，先停止它。

```powershell
$env:OPENAI_API_KEY = Read-Host "OpenAI API Key" -MaskInput
.\backend\Start-Local.ps1
```

启动后运行 Android 应用。服务会自动创建 [chat_turns 表](backend/DayWell.Api/Database/chat.sql)。默认模型为 `gpt-5.4-mini`，可在启动前通过 `OPENAI_MODEL` 指定兼容 Responses API 的模型。未配置密钥时仍可启动其他功能并查看已保存的对话，新问答返回 503。密钥只在后端配置，不要写入 APK、源码或 Git。

### 数据与隐私

- Android 通过现有 JWT 请求 .NET。后端按登录用户和会话查询 MySQL，其他用户访问该会话返回 404。
- 每次成功问答保存为一条记录。发送或重试时，后端向 OpenAI 提交固定提示词、本次问题和该会话最近五轮完整问答。更早的记录仍可在历史中查看。不会自动附加账号、JWT、睡眠或运动记录。请使用虚构数据演示，避免输入敏感信息。
- 同一请求号重试不会重复保存。每位用户每分钟最多发送 10 次。真实模型调用可能产生费用。

| 方法 | 路径 | 用途 |
| --- | --- | --- |
| POST | `/api/v1/chat/messages` | 发送问题并保存成功问答 |
| GET | `/api/v1/chat/sessions` | 按最近活动列出当前用户的会话 |
| GET | `/api/v1/chat/sessions/{session}` | 读取会话历史 |
| DELETE | `/api/v1/chat/sessions/{session}` | 删除当前用户的指定会话 |

### 验证

在项目根目录运行以下测试。历史集成测试使用临时 MySQL 数据目录和模拟模型，运行前确保本地端口 5080 和 13306 空闲。

```powershell
dotnet run --project backend/ChatChecks
.\backend\ChatChecks\Test-History.ps1
.\android\gradlew.bat -p android :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest
```

已用模拟回复验证五轮上下文、重复提交、账号隔离及删除范围。真实 OpenAI 问答尚未在线验证。手动验收时可先告诉助手一个虚构的入睡时间，在同一会话追问，再新建会话确认上下文独立。

**A 模块已接通 Android → ASP.NET Core 10 → MySQL 8。** 登录后从底栏 **Profile** 编辑资料，从 **Goals** 管理每日目标。中央加号可录入运动或睡眠。首页和个人中心的 **Sign out** 都会撤销当前会话。

| 成员 | 从这里开始 | 主要交付 | 建议分支 |
| --- | --- | --- | --- |
| A | [LoginScreen](android/app/src/main/java/com/daywell/app/feature/auth/LoginScreen.kt) | 登录、退出、JWT 会话和认证请求对接 | `feature/auth` |
| B | [SleepScreen](android/app/src/main/java/com/daywell/app/feature/sleep/SleepScreen.kt) | 睡眠新增、详情、编辑、删除和睡眠规则 | `feature/sleep` |
| C | [ExerciseScreen](android/app/src/main/java/com/daywell/app/feature/exercise/ExerciseScreen.kt) | 运动新增、详情、编辑、删除和运动规则 | `feature/exercise` |
| D | [DashboardScreen](android/app/src/main/java/com/daywell/app/feature/dashboard/DashboardScreen.kt) · [HistoryScreen](android/app/src/main/java/com/daywell/app/feature/history/HistoryScreen.kt) | Android 公共框架、首页、历史查询、页面间刷新 | `feature/dashboard` |

## D 模块更新日志

### 2026-12-28 · 第二阶段 UI 统一与全页面适配

分支 `feature/ui-design-system`。本次改动集中在 Android 界面和测试，保留 dyz 的玻璃底栏、快捷录入动画和原有山景插画。后端、数据库和 API 无需调整。

- **2.1 全局主题**　[DayWell 主题](android/app/src/main/java/com/daywell/app/ui/theme) 统一浅色与深色配色、字号、字重、圆角和间距。明暗模式跟随系统，品牌色不随壁纸变化。睡眠和运动卡片分别沿用深蓝夜景与薄荷绿日景。
- **2.2 公共组件**　[公共组件](android/app/src/main/java/com/daywell/app/ui/components) 统一顶部导航、按钮、输入框、日期选择、筛选标签、记录卡、确认弹窗、空状态和错误重试。主按钮最低 52 dp，次按钮和返回键最低 48 dp。历史筛选的快捷选项简写为 Today、7 days、30 days，日期范围计算保持不变。
- **2.3 页面适配**　窄屏或大字体下，首页概览卡可上下排列，记录时长可移到名称下方，目标图表可按天分行。目标页标题明确显示最近 7 天。个人资料与账户信息分组展示，睡眠和运动共用详情卡片。登录、注册、表单和聊天页调整了间距、文本换行及键盘展开时的布局。
- **验证**　Android Debug 构建成功，26 项单元测试和 14 项 Pixel 界面测试通过。新增[配色对比度测试](android/app/src/test/java/com/daywell/app/ui/theme/DayWellThemeTest.kt)、[公共组件测试](android/app/src/androidTest/java/com/daywell/app/DayWellComponentsTest.kt)和[首页窄屏回归测试](android/app/src/androidTest/java/com/daywell/app/DashboardHistoryTest.kt)。在 Pixel 10 Pro XL 上检查了深浅色显示、日期筛选、记录详情和软键盘展开时的睡眠备注及聊天输入框。

### 2026-12-28 · 修复运动进度卡重复请求

- **修复**　新增和详情页的运动进度卡按所选日期加载目标和当日记录。修改运动类型、时长或备注时在本地更新预览，切换日期或点击重试才重新查询。登录会话切换仍由导航层隔离。
- **验证**　在 Pixel 10 Pro XL 上使用 Demo 账号，进入运动详情页和新增页时，目标与当日记录查询各发起一次。两页分别静置 3 秒，额外查询从 200 次和 181 次均降至 0 次。[回归测试](android/app/src/androidTest/java/com/daywell/app/DashboardHistoryTest.kt) 覆盖修改草稿、日期切换和失败重试。

### 2026-12-28 · 统一团队演示账号和近 30 天健康记录

分支 `feature/demo-data`。组员可在各自电脑上使用同一套演示账号和虚构数据，互相不会影响。账号、密码和操作步骤见下方的「团队演示账号与 30 天记录」。

- **本地初始化**　[启动脚本](backend/Start-Local.ps1) 首次创建 Alex 的资料、每日目标以及 30 条睡眠和 30 条运动记录。重启保留手动修改，Bob 的随机密码和原有 JWT 登录流程不变。
- **重置范围**　[重置脚本](backend/Reset-DemoData.ps1) 只处理由[初始化程序](backend/DayWell.Api/LocalDemo.cs) 标记的演示账号。保持后端运行，执行 `.\backend\Reset-DemoData.ps1` 可按当天日期重建样例。已自行注册的同名账号不会被覆盖。
- **验证**　在 Pixel 10 Pro XL 上核对了首页、历史和目标页。当天睡眠为 7 小时 30 分钟，运动共 45 分钟。修改目标并删除一条记录后，重启保留了 59 条记录，重置后恢复到 60 条。其他账号的资料、目标和记录保持不变。

### 2026-12-22 · 统一运动和睡眠页面，调整玻璃底栏

- **录入、编辑与详情**　**Log exercise** 和 **Log sleep** 共用返回箭头、History 入口、日期选择器、备注框、操作按钮和确认弹窗。运动保留分钟输入和时分换算，睡眠保留小时与分钟分栏。运动表单有改动时，进入历史前仍会询问是否放弃修改。睡眠表单从历史返回后仍保留草稿。
- **时长与目标**　运动采用薄荷绿日景卡片，睡眠沿用深蓝夜景卡片。运动卡片分别显示本次时长和所选日期的预计目标进度。同日编辑时，预览会扣除原记录的时长再计入新值。预览只读取数据，点击保存后才会写入。
- **玻璃底栏**　在 dyz 原有设计上细化边缘高光和阴影，选中气泡使用淡蓝渐变，图标与文字同步变色。第二版进一步降低长条底色的遮罩不透明度，保留滑动手势、气泡动画和中央加号的快捷录入功能。
- **验证**　Android Debug 构建成功，24 项单元测试通过，涵盖运动新增、同日编辑和跨日期编辑的进度预览。已在 Pixel 10 Pro XL 上对比两版底栏。更新后的 Compose 界面测试已编译，尚未在设备上运行。

### 2026-12-22 · B 睡眠模块与首页、历史、目标联动

D 在 `feature/dashboard` 的基础上创建 `feature/sleep`，协助完成 B 模块。以下功能需要配套运行本分支的 Android 和后端代码。

- **录入与管理**　从首页 Sleep 卡片或底栏中央加号进入 **Log sleep**。按醒来日期填写小时、分钟和可选备注。点击已有睡眠记录可进入 **Sleep details**，支持编辑、放弃修改、取消删除和确认删除。
- **联动**　保存或删除后返回来源页。首页汇总当天记录，历史页支持睡眠与运动混合分页，睡眠表单上的 **History** 默认筛选睡眠。Goals 展示当天进度与最近七天的时长，平均值只计入已记录的夜晚。
- **数据库升级**　沿用 `wellness_records`。服务启动时为旧表补充 `uq_active_sleep` 唯一索引，同一用户每天只能有一条未删除的睡眠，删除后可以重新录入。旧库首次升级需要数据库账号有 `INDEX` 权限，本地脚本已配置。若外部旧库已有同一天的多条睡眠，需先人工核对，升级不会自动删除数据。
- **接口与兼容性**　`GET /records` 默认返回睡眠和运动，传 `kind=sleep` 或 `kind=exercise` 可单独筛选。网络重试复用原请求号。若用新请求号重复录入同一天的睡眠，后端返回 `409 duplicate_sleep`，表单保留输入并提供已有记录入口。同日多条运动仍可独立保存。
- **本地联调**　切换到本分支后重启后端，让旧库补齐索引。启动脚本支持通过 `ANDROID_HOME` 或 `ANDROID_SDK_ROOT` 定位安装在非默认目录的 Android SDK，自动为模拟器转发 5080 端口。
- **验证**　Android Debug 和 .NET 后端构建成功，23 项 Android 单元测试通过。独立 MySQL 8 测试库上的 83 次接口检查全部通过，其中 32 次涉及记录接口。[后端记录测试](backend/Test-Records.ps1) 覆盖重试、同日冲突、版本冲突、跨账号隔离、混合分页与运动回归。3 项[睡眠界面测试](android/app/src/androidTest/java/com/daywell/app/SleepScreenTest.kt) 已编译，尚未在 Pixel 上运行。
- **Pixel 手动验收**　设置 8 小时目标，新增 6 小时 30 分钟睡眠，在首页、History 和 Goals 核对结果。重复录入同一日期应提示已有记录。将原记录改为 7 小时，先取消删除，再确认删除，核对三页及同日运动记录。

### 2026-12-20 · 首页与历史记录接入运动数据

分支 `feature/dashboard`。本次更新覆盖 Android 前端和测试，沿用现有主题、日月山景和玻璃底栏。

- **首页**　显示问候语、头像、今日概览和最近 5 条记录。按新加坡日期汇总当天所有分页，跨页重复的记录只计算一次。设置每日目标后，卡片会显示对应进度。
- **历史记录**　按日期倒序分组，支持按类型和自定义日期范围筛选，也可快速选择今天、近 7 天或近 30 天。支持加载更多、下拉刷新、空状态和失败重试。
- **页面联动**　点击运动记录进入 C 的详情页，返回后自动刷新。底栏切换保留历史筛选，首页的 **View all** 打开未筛选的列表。
- **当时的待办（已于 12 月 22 日接入）**　此版本的后端只返回运动记录。睡眠入口仍为预览，睡眠筛选会提示暂不可用。待 B 接入睡眠查询与编辑后，再用真实数据验证混合列表和睡眠增删改后的刷新。

**验证记录**　Debug 构建成功，17 项单元测试全部通过，其中 [记录查询测试](android/app/src/test/java/com/daywell/app/RecordRepositoryTest.kt) 新增 6 项。Pixel 10 Pro XL 上的 [界面测试](android/app/src/androidTest/java/com/daywell/app/DashboardHistoryTest.kt) 使用隔离数据，验证了 30 + 45 分钟的汇总、翻页去重和详情返回刷新。真实后端已验证登录、空列表和筛选，未向演示账号写入测试记录。

## 第一次运行

1. 确认当前分支包含最新的公共代码。新成员可参考下方的分支命令，示例以 B 为例。
2. 在 Android Studio 选择 **File → Open**，打开仓库中的 **`android/`**，等待 Gradle Sync 完成。
3. 使用 SDK Manager 安装项目所需的 Android SDK Platform 37。最低运行版本为 API 26。使用项目自带的 Gradle Wrapper，首次同步需要联网。Gradle 守护进程配置指定 JDK 25，若自动下载失败，请先检查 Gradle 的 JDK 和网络配置。
4. 启动一台模拟器或连接一台开启 USB 调试的测试设备。按下文启动后端并转发端口，然后对 `app` 点击 **Run**，使用本地测试账号登录。

### Windows 本地运行 DayWell

在仓库根目录运行。使用 **PowerShell 7.2+**、.NET 10 SDK 和 MySQL 8.0.13+，确保 `mysqld.exe`、`mysqladmin.exe` 在 PATH 中。若存在项目本地的 `.tools/dotnet/dotnet.exe`，脚本会优先使用它。首次构建需要下载 NuGet 包。SDK 安装在非默认位置时，在启动脚本前将 `ANDROID_HOME` 设为 Android Studio 中的 SDK 目录。脚本会为已连接的模拟器自动转发 5080 端口。

```powershell
# 窗口 1，等到出现 DayWell ready，保持窗口开启
pwsh -NoProfile -File .\backend\Start-Local.ps1
```

```powershell
# 窗口 2，模拟器或 USB 调试设备连接后执行。设备重连后需重新转发
& "$HOME\AppData\Local\Android\Sdk\platform-tools\adb.exe" reverse tcp:5080 tcp:5080
pwsh -NoProfile -File .\backend\Start-Local.ps1 -ShowAccounts
```

普通启动会保留 `bob@example.com` 的本机随机密码，并初始化下方的团队演示账号。`-Test` 和 `-TestData` 继续使用独立的 Alice、Bob 测试库。`-ShowAccounts` 会显示本机账号信息，请勿录屏或分享 Bob 的密码。多设备时在 `reverse` 前加 `-s 设备序列号`。用 Ctrl+C 结束窗口 1，或从窗口 2 运行 `pwsh -NoProfile -File .\backend\Start-Local.ps1 -Stop`。

脚本在 `127.0.0.1:13306` 启动独立的 MySQL 实例，在 `127.0.0.1:5080` 启动 API。数据、当前 Windows 用户加密的密钥文件和日志保存在被 Git 忽略的 `.tools/daywell-local/`。重启保留数据，原有 MySQL 服务保持不变。**不要把 .tools、构建产物或密钥打入提交 ZIP。**

### 团队演示账号与 30 天记录（仅限本地）

第一次使用本分支时重启 `Start-Local.ps1`，等到出现 `DayWell ready`。在手机上退出原账号，用 **`demo@daywell.com`** 和 **`DayWell@2026`** 登录。此密码公开，仅用于本地虚构数据。每个人的数据都保存在自己的电脑上。

- Alex 的每日目标为睡眠 8 小时、运动 60 分钟。以新加坡日期为准，首次创建时生成当天和前 29 天的 30 条睡眠、30 条运动记录，包含 4 个休息日和 4 个双运动日。当天睡眠 7 小时 30 分，跑步 30 分钟、散步 15 分钟。
- 普通重启保留手动修改，不会滚动补数据。若该邮箱已由用户自行注册，脚本会跳过，重置也会拒绝操作。
- 需要重新演示时，保持本地后端运行，在仓库根目录另开 PowerShell 7 执行下方命令。可加 `-WhatIf` 预览。**重置会替换 Demo 的个人资料、目标及全部睡眠和运动记录**，以执行日重新生成 30 天数据。账号、登录会话和其他用户保持不变。完成后回到首页刷新。

```powershell
.\backend\Reset-DemoData.ps1
```

### 团队分支与自动检查

```bash
git clone https://github.com/HAMILTON0044/Mobile_CA.git
cd Mobile_CA
git switch develop
git pull --ff-only origin develop
git switch -c feature/sleep
```

已有仓库的成员可从 `git fetch origin` 开始，随后切换到 `develop`。在 `android/` 下检查构建和本地单元测试。

```powershell
# Windows PowerShell
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest
```

```bash
# macOS / Linux
./gradlew :app:assembleDebug :app:testDebugUnitTest
```

Android 的 [AuthTest](android/app/src/test/java/com/daywell/app/AuthTest.kt) 检查会话过期、请求头和 401 处理。关闭本地服务后，从仓库根目录运行 `pwsh -NoProfile -File .\backend\Start-Local.ps1 -Test`，脚本会自动启动服务、检查输入校验、口令错误、双账号登录及同账号多会话撤销隔离，完成后停止。

## 已经有的公共代码

| 位置 | 如何使用 |
| --- | --- |
| [MainActivity](android/app/src/main/java/com/daywell/app/MainActivity.kt) · [AppNavigation](android/app/src/main/java/com/daywell/app/navigation/AppNavigation.kt) · [Routes](android/app/src/main/java/com/daywell/app/navigation/Routes.kt) | 单 Activity、Compose 导航。功能页通过回调通知外层跳转，路由集中在这里维护。 |
| [主题](android/app/src/main/java/com/daywell/app/ui/theme) · [占位组件](android/app/src/main/java/com/daywell/app/ui/components/PlaceholderScreen.kt) · [字符串资源](android/app/src/main/res/values/strings.xml) | 每个人替换自己页面中的占位内容，沿用统一主题。界面文字用英文，优先放到各自的资源文件，例如 `values/strings_sleep.xml`。 |
| [数据模型](android/app/src/main/java/com/daywell/app/core/model) | 复用登录、请求、记录、分页及错误模型。字段名称与 JSON 对应。 |
| [AuthApi](android/app/src/main/java/com/daywell/app/core/network/AuthApi.kt) · [RecordApi](android/app/src/main/java/com/daywell/app/core/network/RecordApi.kt) | [ApiClient](android/app/src/main/java/com/daywell/app/core/network/ApiClient.kt) 创建 Retrofit 实例并处理认证。 |
| [版本目录](android/gradle/libs.versions.toml) · [应用依赖](android/app/build.gradle.kts) | 已引入 Navigation Compose、ViewModel、Lifecycle、Retrofit、Gson、OkHttp 和 DataStore。新增依赖前先查这里。 |
| [RecordDate.kt](android/app/src/main/java/com/daywell/app/core/RecordDate.kt) | 用 `recordToday()` 取得新加坡日期，供睡眠、运动、目标、个人资料和首页统计共用。 |
| [Program.cs](backend/DayWell.Api/Program.cs) | 集中注册服务和 `/api/v1`。各模块的 `*Endpoints.cs` 负责路由和校验，`*Store.cs` 负责读写数据。[ApiResults.cs](backend/DayWell.Api/ApiResults.cs) 统一错误响应格式。 |
| [Database](backend/DayWell.Api/Database) | 建表脚本随构建和发布复制。初始化时创建账号、资料和目标表，服务启动时检查共享记录表和睡眠唯一索引。 |

**共享接口**　认证、个人资料、每日目标、睡眠和运动记录已接通。

- Android 在已登录的 Composable 中读取 `com.daywell.app.navigation.LocalRecordApi.current`，传给当前会话的 Repository 或页面 ViewModel。不要跨账号缓存客户端或记录。每个会话自动携带自己的 Bearer Token。
- [ExerciseEndpoints.cs](backend/DayWell.Api/Exercise/ExerciseEndpoints.cs) 统一处理 `/records`。省略 `kind` 返回两类记录，传 `sleep` 或 `exercise` 返回单类。修改时不能切换记录类型。
- [记录表](backend/DayWell.Api/Database/records.sql) 通过 `user_id` 关联 [users.id](backend/DayWell.Api/Database/auth.sql)。复用 `MySqlDataSource` 和 `ClaimsPrincipal.UserId()`，所有记录读写都按当前用户限定范围。

## 各模块的实现与验收

### A · 认证与会话

- [AuthViewModel](android/app/src/main/java/com/daywell/app/feature/auth/AuthViewModel.kt) 管理登录、启动恢复、失效和退出。Android Keystore 保护加密密钥，会话文件放在备份范围之外。受保护请求的 401 清除对应会话并返回登录页。
- 本地脚本仅在回环地址启用 `Auth__DetailedErrors`，登录时区分邮箱未注册和密码错误。共享部署默认统一提示邮箱或密码错误，避免通过登录接口查询账号是否存在。
- 登录和注册接受 `name+tag@example.com` 等常见格式。邮箱总长不超过 254 个字符，@ 前最多 64 个字符，域名至少含一个点。仅检查格式，不发送验证邮件。注册密码为 8–256 个字符，已有账号仍可用原密码登录。
- 后端使用 ASP.NET Core Identity 的密码哈希器验证密码，签发有效期 2 小时的 JWT。每次受保护请求都校验签名、有效期及 MySQL 会话。退出只撤销当前会话。断网退出时清除本机状态，无法确认的远端会话可能持续到过期。
- **连接团队服务器**　在用户目录的 `.gradle/gradle.properties` 中设置 `daywellApiBaseUrl=https://你的域名/api/v1/` 后重建。Debug 默认只允许回环地址的 HTTP 联调，Release 必须配置 HTTPS 地址才能登录。
- **使用已有数据库**　为 API 进程设置 `ConnectionStrings__DayWell` 和 `Jwt__Key`（至少 32 个随机字节的 Base64）。在已创建的空数据库上运行 `dotnet run --project backend/DayWell.Api -- --init` 建表。需要本地测试用户时，仅初始化时提供 `Demo__alice`、`Demo__bob`（12–256 字符，已有账号不会被覆盖）。然后运行 `dotnet run --project backend/DayWell.Api`。共享环境需配置 HTTPS 入口，禁止上传密钥。
- **验收**　错误密码留在登录页。正确密码进入首页。退出后系统返回键不能重新打开受保护页面，旧 Token 再查记录应返回 401。

### A · 个人中心与健康目标

- 在 Home 或 History 的底栏点击 **Profile**。**Edit profile** 支持四款头像、昵称和选填的出生年份、身高、体重。邮箱由登录账号决定。**Other active sessions** 统计当前会话以外的有效登录，确认后可一次退出其他会话。
- **Goals → Set daily goals / Edit goals** 支持分别设置睡眠和运动目标。点击 **Clear** 再保存即可清除对应目标。各目标的有效范围为 1–1440 分钟，未设置时为 `null`。Goals 按新加坡日期汇总最近七天的睡眠和运动记录。睡眠未记录的日期显示为横线。
- 复用现有库时重启本地脚本或运行一次 `--init`，补建 [user_profiles 与 wellness_goals](backend/DayWell.Api/Database/profile.sql)。本地 `-Test` 现在使用独立的 `.tools/daywell-tests/`，避免影响手动录入的资料。可在服务停止后使用 `-TestData` 运行隔离环境，查看测试账号和停止时也带上该开关。
- **导航交接**　[DayWellDock.kt](android/app/src/main/java/com/daywell/app/navigation/DayWellDock.kt) 管理 Home、History、Goals、Profile 四个标签和加号弹窗。加号复用原有 Sleep、Exercise 路由，返回时保留来源标签。D 可继续使用原来的 DashboardScreen 和 HistoryScreen 入口。目标组件在 [feature/goals](android/app/src/main/java/com/daywell/app/feature/goals) 中，首页可通过 `GoalsApi.read()` 获取目标。未设置的目标不计算百分比。

### B · 睡眠

- `SleepScreen` 共用录入、编辑和详情界面。支持新增、查看、编辑、取消删除和确认删除。睡眠日期按醒来当天计算，`kind = RecordKind.SLEEP`，`activity = null`。
- 使用 `RecordApi` 的四个单条记录方法。每个账号每天最多一条睡眠，重复日期提示用户查看或修改已有记录。同一天新建或修改冲突返回 `409 duplicate_sleep`。同一次请求重试复用 UUID。
- **验收**　新增 390 分钟后首页显示 6 小时 30 分钟。修改为 420 分钟后显示 7 小时。重复保存不增加第二条记录。取消删除保留记录，确认删除后首页与历史同步更新。

### C · 运动

- 将 `ExerciseScreen(onBack)` 替换为运动表单和详情。支持新增、查看、编辑、取消删除和确认删除。使用运动当天的日期，`kind = RecordKind.EXERCISE`，`activity` 去除首尾空格后不能为空，最多 60 个字符。
- 与 B 复用通用读写方法。同日允许多条运动，每次独立新增都用新请求号。编辑和删除按 `id` 定位，不能按日期覆盖其他运动。与 D 约定详情入口和保存成功回调。
- **验收**　同一天添加 Running 30 分钟和 Swimming 45 分钟，首页合计 75 分钟。只删除 Running 后，Swimming 仍在，首页合计 45 分钟。

### D · Android 框架、首页和历史

- 维护公共导航、主题与共享模型。首页保留 `onSleep`、`onExercise` 两个新增入口和已接入退出逻辑的 `onReturnToLogin`。
- 调用 `RecordApi.listRecords`。首页展示今日睡眠、运动合计和最近 5 条记录。按新加坡日期查询当天数据并取完分页后再计算总量，最近 5 条单独查询。
- 历史页按日期倒序分组，提供全部、睡眠、运动筛选和日期范围、加载更多、空状态、失败重试。切换条件时清空旧游标。切换账号时清空旧数据。
- **页面联动**　首页和历史页在返回前台时重新查询，也支持下拉刷新。从底栏切回 History 会保留原筛选，从首页的 View all 进入则显示全部记录。点击已有运动记录会将 `recordId` 传给 C 的 `ExerciseScreen`，保存或删除后返回来源页。
- **睡眠接入**　[SleepNavigation.kt](android/app/src/main/java/com/daywell/app/feature/sleep/SleepNavigation.kt) 注册新增、详情及睡眠历史路由。点击已有睡眠记录会按 ID 获取最新版本，返回后刷新来源页。
- **验收**　两类入口、底部导航和系统返回键正常。跨页数据无重复或漏算。保存或删除后不必重启应用即可看到变化。

## 前后端接口约定

Retrofit 的 Base URL 以 `/api/v1/` 结尾，下表路径均相对于该前缀。联调时使用团队提供的、设备可达的 HTTPS 地址。Android 模拟器里的 `localhost` 指向模拟器自身。不要在源码中写死个人 IP 或凭据。

| 使用方 | 方法和路径 | 请求要点 | 成功结果 |
| --- | --- | --- | --- |
| A | `POST auth/login` · `login` | `LoginRequest(email, password)` | 200 · `LoginResponse(accessToken, expiresAt)` |
| A | `GET auth/me` · `checkSession` | 当前会话 | 200 · `{ "userId": 1 }`，Android 仅检查状态 |
| A | `POST auth/logout` · `logout` | 当前会话，无请求体 | 204 · 空响应 |
| A | `GET profile` / `PUT profile` | 写入完整的 `{displayName, avatar, birthYear, heightCm, weightKg}`，可选项显式传 `null` 清空 | 200 · `{email, details, otherSessions}` / 204 |
| A | `DELETE profile/other-sessions` | 仅撤销本账号的其他有效会话 | 204 |
| A、D | `GET goals` / `PUT goals` | 写入完整的 `{sleepMin, exerciseMin}`，两项均可为 `null` | 200 · 同结构 / 204 |
| D | `GET records` · `listRecords` | 可选 `from`、`to`、`kind`、`limit`、`cursor` | 200 · `RecordPage(items, nextCursor)` |
| B、C | `GET records/{id}` · `getRecord` | 记录 ID 为 `Long` | 200 · `WellnessRecord` |
| B、C | `POST records` · `addRecord` | `CreateRecordRequest`，含 `requestId` | 201 · 新记录，重复请求可返回 200 |
| B、C | `PUT records/{id}` · `editRecord` | `UpdateRecordRequest`，含全部可编辑字段和当前 `version` | 200 · 使用返回的新版本 |
| B、C | `DELETE records/{id}?version=…` · `deleteRecord` | 确认后传记录 ID 和当前版本 | 204 · 空响应 |

- 日期按 `Asia/Singapore` 解释，`recordDay` 格式为 `yyyy-MM-dd`。时长 `durationMin` 使用整数分钟，范围为 1 到 1440。备注 `note` 可为空，最多 300 个字符。服务端从会话识别用户，客户端不提交 `userId`。
- `CreateRecordRequest` 默认生成 UUID。同一次保存遇到超时重试时复用原请求对象。修改时传服务端最近一次返回的 `version`，不要在客户端自行递增。
- 查询包含起止日期，按日期及 ID 倒序。省略 `kind` 查询全部，传 `sleep` 或 `exercise` 查询单类。每页默认 20 条，范围 1 到 100。下一页沿用原条件并原样传回 `nextCursor`，直到其为 `null`。
- Retrofit 方法返回 `Response<T>`。先判断状态再读数据，204 无需解析正文。失败时按 [ApiError](android/app/src/main/java/com/daywell/app/core/model/ApiError.kt) 读取 `code`、`detail` 和 `traceId`，网络断开和无法解析的响应应显示可重试提示。

| 状态 | 页面处理 |
| --- | --- |
| 400 | 标出需要修正的输入 |
| 401 | 登录时提示凭据错误，其他请求通知 A 处理会话失效 |
| 404 | 记录不存在或不属于当前用户，返回并刷新列表 |
| 409 | 区分同日睡眠重复和版本冲突，提示查看已有记录或重新加载 |
| 429 / 503 | 提示稍后重试，保留未提交的输入 |

## 四人联调验收

1. A 与后端同学准备两个测试账号。账号甲登录后，B 新增 390 分钟睡眠，C 同日添加 30 和 45 分钟两条运动。
2. D 检查今日概览显示 6 小时 30 分钟睡眠、75 分钟运动。历史页当天应有三条记录，筛选运动后剩两条。将分页大小设为 1 验证翻页和合计。
3. B 将睡眠改为 420 分钟。C 先取消删除，再确认删除 30 分钟的运动。回到首页应显示 7 小时和 45 分钟，重新登录后结果一致。
4. 甲退出后验证旧会话失效。乙登录不能看到甲的数据，直接读写甲的记录也应失败。断网后恢复连接，重试一次新增不会产生重复记录。

四人平级协作。功能分支从 `develop` 创建并合入 `develop`，联调通过后再合入 `main`。修改共享模型、路由或依赖前与相关成员对齐。按 CA 要求在类或方法上注明实际作者，多人协作时保留各自署名。请勿提交 `local.properties`、IDE 配置、密钥、真实健康数据或构建产物。
