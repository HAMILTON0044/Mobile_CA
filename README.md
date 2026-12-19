# DayWell · Android 第一阶段

DayWell 用于记录睡眠和运动。第一阶段由四人按功能开发，目标是在同一个 Android 应用中完成登录、记录增删改查、退出和账号数据隔离。Chatbot 和 Agentic AI 留到后续阶段。

**当前可以直接运行页面预览。** 启动后点击 **Preview home**，从首页进入 Sleep、Exercise，或用底部导航切换 Home 和 History。**Back to login** 只切换页面。预览不验证密码、不请求后端，也不会保存数据。

| 成员 | 从这里开始 | 主要交付 | 建议分支 |
| --- | --- | --- | --- |
| A | [LoginScreen](android/app/src/main/java/com/daywell/app/feature/auth/LoginScreen.kt) | 登录、退出、JWT 会话和认证请求对接 | `feature/auth` |
| B | [SleepScreen](android/app/src/main/java/com/daywell/app/feature/sleep/SleepScreen.kt) | 睡眠新增、详情、编辑、删除和睡眠规则 | `feature/sleep` |
| C | [ExerciseScreen](android/app/src/main/java/com/daywell/app/feature/exercise/ExerciseScreen.kt) | 运动新增、详情、编辑、删除和运动规则 | `feature/exercise` |
| D | [DashboardScreen](android/app/src/main/java/com/daywell/app/feature/dashboard/DashboardScreen.kt) · [HistoryScreen](android/app/src/main/java/com/daywell/app/feature/history/HistoryScreen.kt) | Android 公共框架、首页、历史查询、页面间刷新 | `feature/dashboard` |

## 第一次运行

1. 按下方命令克隆仓库并创建功能分支。命令以 B 为例，其他成员替换最后一行的分支名。
2. 在 Android Studio 选择 **File → Open**，打开仓库中的 **`android/`**，等待 Gradle Sync 完成。
3. 使用 SDK Manager 安装项目所需的 Android SDK Platform 37。最低运行版本为 API 26。使用项目自带的 Gradle Wrapper，首次同步需要联网。Gradle 守护进程配置指定 JDK 25，若自动下载失败，请先检查 Gradle 的 JDK 和网络配置。
4. 选择 `app` 和模拟器或真机，点击 **Run**。能从登录预览走到五个页面即可开始。预览无需数据库、服务器地址或测试账号。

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

现有单元测试是工程模板示例。构建通过后仍需在设备上验证自己的功能。

## 已经有的公共代码

| 位置 | 如何使用 |
| --- | --- |
| [MainActivity](android/app/src/main/java/com/daywell/app/MainActivity.kt) · [AppNavigation](android/app/src/main/java/com/daywell/app/navigation/AppNavigation.kt) · [Routes](android/app/src/main/java/com/daywell/app/navigation/Routes.kt) | 单 Activity、Compose 导航。功能页通过回调通知外层跳转，路由集中在这里维护。 |
| [主题](android/app/src/main/java/com/daywell/app/ui/theme) · [占位组件](android/app/src/main/java/com/daywell/app/ui/components/PlaceholderScreen.kt) · [字符串资源](android/app/src/main/res/values/strings.xml) | 每个人替换自己页面中的占位内容，沿用统一主题。界面文字用英文，优先放到各自的资源文件，例如 `values/strings_sleep.xml`。 |
| [数据模型](android/app/src/main/java/com/daywell/app/core/model) | 复用登录、请求、记录、分页及错误模型。字段名称与 JSON 对应。 |
| [AuthApi](android/app/src/main/java/com/daywell/app/core/network/AuthApi.kt) · [RecordApi](android/app/src/main/java/com/daywell/app/core/network/RecordApi.kt) | 已声明 7 个 Retrofit 方法，已配置网络权限。实际调用需要创建 Retrofit 实例。 |
| [版本目录](android/gradle/libs.versions.toml) · [应用依赖](android/app/build.gradle.kts) | 已引入 Navigation Compose、ViewModel、Lifecycle、Retrofit、Gson、OkHttp 和 DataStore。新增依赖前先查这里。 |

**开工前的交接。** 仓库当前只有 Android 工程。Retrofit 客户端、Token 存取、Repository、真实业务页面、.NET 服务和 MySQL 初始化都还需要实现。Git 不跟踪空目录，新增类时可在 `com.daywell.app` 下自行创建所需的 Package。

- A 与 B、C、D 先约定共用客户端的创建方式。建议由 A 提供带会话处理的 OkHttp 客户端和共用的 `AuthApi`、`RecordApi` 实例，团队只维护一处服务器地址。
- B、C 自行商定通用记录读写方法及测试的分工。两类记录走同一套接口，按 `kind` 区分。新增、详情、修改、删除各实现一次，业务规则按类型分别校验。
- 团队需另定 .NET 工程、MySQL 建表和列表查询服务的维护人，并提供可访问的 HTTPS 地址及两个独立测试账号。D 负责 Android 侧查询与显示。后端就绪前可以先传入本地样例数据开发页面。

## 各模块的实现与验收

### A · 认证与会话

- 将 `LoginScreen(onContinue)` 的预览按钮替换为邮箱、密码输入和提交。登录成功后保存 `LoginResponse` 的会话信息，再调用 `onContinue()`。正式联调时移除预览入口。
- 对接 `AuthApi.login` 和 `logout`。登录请求不带 Token，其他请求带当前会话的 `Authorization: Bearer <accessToken>`。不要把密码或 Token 写进日志和仓库。
- 与 D 约定登录状态的读取和失效通知。退出时调用服务端撤销会话，清除本地会话与该账号的缓存，回到登录页。受保护接口返回 401 时统一处理。登录接口的 401 应显示凭据错误。
- **验收**　错误密码留在登录页。正确密码进入首页。退出后系统返回键不能重新打开受保护页面，旧 Token 再查记录应返回 401。

### B · 睡眠

- 将 `SleepScreen(onBack)` 替换为睡眠表单和详情。支持新增、查看、编辑、取消删除和确认删除。睡眠日期按醒来当天计算，`kind = RecordKind.SLEEP`，`activity = null`。
- 使用 `RecordApi` 的四个单条记录方法。每个账号每天最多一条睡眠，重复日期提示用户查看或修改已有记录。与 D 约定详情入口和保存成功回调。
- **验收**　新增 390 分钟后首页显示 6 小时 30 分钟。修改为 420 分钟后显示 7 小时。重复保存不增加第二条记录。取消删除保留记录，确认删除后首页与历史同步更新。

### C · 运动

- 将 `ExerciseScreen(onBack)` 替换为运动表单和详情。支持新增、查看、编辑、取消删除和确认删除。使用运动当天的日期，`kind = RecordKind.EXERCISE`，`activity` 去除首尾空格后不能为空，最多 60 个字符。
- 与 B 复用通用读写方法。同日允许多条运动，每次独立新增都用新请求号。编辑和删除按 `id` 定位，不能按日期覆盖其他运动。与 D 约定详情入口和保存成功回调。
- **验收**　同一天添加 Running 30 分钟和 Swimming 45 分钟，首页合计 75 分钟。只删除 Running 后，Swimming 仍在，首页合计 45 分钟。

### D · Android 框架、首页和历史

- 维护公共导航、主题与共享模型。首页保留 `onSleep`、`onExercise` 两个新增入口，与 A 接通退出逻辑。当前 `onReturnToLogin` 只执行导航。
- 调用 `RecordApi.listRecords`。首页展示今日睡眠、运动合计和最近 5 条记录。按新加坡日期查询当天数据并取完分页后再计算总量，最近 5 条单独查询。
- 历史页按日期倒序分组，提供全部、睡眠、运动筛选和日期范围、加载更多、空状态、失败重试。切换条件时清空旧游标。切换账号时清空旧数据。
- **与 B、C 的建议约定**　首页新增时不传记录 ID。点击已有记录时根据 `kind` 打开对应模块并传入 `id: Long`。当前页面只有 `onBack`，接入详情时共同补充 `recordId: Long?` 和 `onSaved` 等回调。写入成功再刷新首页和历史，保留筛选条件。取消操作直接返回。
- **验收**　两类入口、底部导航和系统返回键正常。跨页数据无重复或漏算。保存或删除后不必重启应用即可看到变化。

## 前后端接口约定

Retrofit 的 Base URL 以 `/api/v1/` 结尾，下表路径均相对于该前缀。联调时使用团队提供的、设备可达的 HTTPS 地址。Android 模拟器里的 `localhost` 指向模拟器自身。不要在源码中写死个人 IP 或凭据。

| 使用方 | 方法和路径 | 请求要点 | 成功结果 |
| --- | --- | --- | --- |
| A | `POST auth/login` · `login` | `LoginRequest(email, password)` | 200 · `LoginResponse(accessToken, expiresAt)` |
| A | `POST auth/logout` · `logout` | 当前会话，无请求体 | 204 · 空响应 |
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
