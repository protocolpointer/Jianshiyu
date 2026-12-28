# Jianshiyu（简食鱼）项目维护交接

> 这是给 AI 助手的项目指令文件，DSH 会在新会话的首个请求自动读取。
> 本文件面向公开仓库，不含任何密钥、真实身体数据或本机私有信息；
> 本机专属信息放在同目录的 `AGENTS.local.md`（已被 gitignore，DSH 同样会自动读取）。

## 一、用户风格（先读这个）

- **中文交流**，简洁直接。用户提需求常分条（1、2、3），回复也按条对应，逐条交代结果。
- **先对齐再动手**：有歧义的产品决策（公式、取舍、数据迁移、要不要覆盖）先问一句再改；明确的小改动直接做。问的时候给选项和推荐，不要开放题。
- **讨厌过度设计**：极简优先。不做食物库、账号、云同步、趋势拟合、花哨动效。能少改就少改。
- **不要静默失败**：改完必须验证真的生效——查数据库、装到模拟器点一遍、看日志/接口返回。禁止只说"应该可以了"。
- **如实说风险与取舍**：做不到、有副作用、有隐私隐患，直接讲；不要粉饰，不要偷偷扩大改动范围。
- **汇报格式**：结论先行 → 证据（表格/命令输出/截图）→ 风险或没做完的部分。「验证」要写清楚验证了什么、怎么验证的。
- **用户说「先这样吧」就收尾**：停止继续改，简短汇报状态即可，不要画蛇添足。
- **数据是用户的命**：模拟器/真机里有真实记录，测试用的任何写入都要还原；测试前先备份数据库。之前踩过坑，务必记住。
- **不要在任何回复、文档、代码注释里复述 API Key**，哪怕掩码也不行。
- **仓库是公开的**：写进仓库的每个字都要想一下"公开是否合适"。真实体重/目标/身体数据、截图、数据库、密钥、CSV 导出都不得入库。
- **发布要克制**：改完先本地验证；打 tag / 发 GitHub Release 属于对外动作，除非用户明确要求，否则先问。
- **不要动包名和应用 ID**（`com.fatloss.diary`）：会丢用户数据。改显示名（`strings.xml` 的 `app_name`）不影响数据，可以改。
- 用户喜欢直接告诉他「怎么验证」和「有什么风险」，不喜欢空泛的保证。

## 二、项目一句话

极简减脂日记 Android App「简食鱼」。包名 `com.fatloss.diary`，Kotlin 2.3 + Jetpack Compose (Material 3) + 原生 `SQLiteOpenHelper`（不用 Room），数据全本地。
**唯一联网功能**是可选的拍照识别热量（火山方舟豆包视觉，用户自备 API Key；不填 Key 不联网）。

## 三、当前状态（以 git log/标签/Release 为准）

- 版本 **1.1.1**（versionCode 3），tag `v1.1.1`，GitHub Release 已发布 APK。
- `main` 已含未发布改动：记录页周汇总 + 趋势页体重折线图及节点详情（2026-12-28，已测试，未打 tag/未发 Release；下次发版升 versionCode 4 / v1.1.2）。
- 仓库：`https://github.com/protocolpointer/Jianshiyu`（公开，原 `FatLoss` 已改名）。
- 本地路径：`D:\dev\Jianshiyu`（原 `D:\dev\FatLoss`，目录改名后旧会话的 cwd 可能失效，新会话请选新目录作为工作区）。
- 分支 `main`，远端 SSH 推送偶尔 reset，需要重试。
- 详细项目介绍见 `README.md`，每次改动见 `docs/CHANGELOG.md`。

## 四、功能与数据模型要点

### 数据库（SQLiteOpenHelper，`DB_VERSION = 10`）

- `daily_log`：date PK、weight_kg、早/午/晚/加餐文字、summary、updated_at、四餐热量、activity_level、weight_time、四餐照片、**exercise、exercise_kcal**（v10 加入）。
- `goal`：id=1、start_weight、goal_weight、start_date、target_date。
- `profile`：id=1、height_cm、weight_unit、reminder_enabled、reminder_hour、reminder_minute、sex、age、activity_level。
- 迁移原则：**只加列，不动旧数据**。每次升版本写清 `onUpgrade` 分支。

### 公式（已和用户确认）

- BMR：Mifflin-St Jeor；活动系数 1.2 / 1.375 / 1.55 / 1.725 / 1.9。
- **今日总消耗 = 基础代谢 × 活动系数 + 锻炼消耗**（活动系数已含日常活动，锻炼额外加）。
- 缺口 = 今日总消耗 − 总摄入；建议摄入 = 今日总消耗 − 500（下限 1000）。
- 活动水平按天存；某天没设就沿用之前最近一次，再回退 profile。
- 单位：DB 统一 kg；kg 保留 0.1、斤 保留 0.05。BMI 用中国标准分段。

### 交互约定

- **手动保存**：不点保存不落库；有未保存修改时切日期要拦截问一次；保存后弹提示。
- 称重时间：手动输入自动补冒号、±10 分钟步进、时间盘。
- 每字段上限 512 字（到 400 显示计数）。
- 加餐和锻炼都是可选的，折叠在「+ 加餐（可选）」「+ 锻炼（可选）」里。
- 识别结果填入：热量进输入框，同时把食物明细按 `名称 · 分量 · 热量` 一行一条写进该餐文字（会替换原有文字）；模型漏分量时显示「分量未识别」。提示词要求 `portion` 带数量+克数（如「1个（约50g）」）。
- 拍照识别需要用户自己的 Key；Key 存设备本地 `shared_prefs/vision.xml`（`api_key`），绝不入库、不入 APK。
- 照片存 `filesDir/photos/YYYY-MM-DD_{breakfast|lunch|dinner|snack}.jpg`（长边 1280、JPEG 80）；分享给豆包；照片不进 CSV 导出。
- 提醒用 WorkManager 每天一次（不申请精确闹钟权限）。
- CSV/xlsx 导出导入；CSV 列：`date,weight_kg,breakfast,lunch,dinner,snack,summary,breakfast_kcal,lunch_kcal,dinner_kcal,snack_kcal,exercise,exercise_kcal`。
- 语录 120 条精选（v1.1.1 起），生成与审计在 `scripts/build_quotes.py`、`scripts/audit_quotes.py`。
- 记录页顶部有周汇总卡片：周一至周日，默认本周，可左右切周（最早到第一条记录的周、不能看未来周）；平均摄入/缺口只算已记热量的天数，低于 800 大卡会提示。
- 底部导航为 今日 / 记录 / 趋势 / 我的；体重趋势折线图在「趋势」页：范围 7天/30天/全部（默认 30 天），只连实际称重日；7/30 天以今天为终点，全部范围取最早到最晚称重。
- 点击趋势页折线上的节点，在图表下方显示日期（含星期）、体重、称重时间（未填为「未记录」）和当天备注（`summary`，未填为「未记录」）；点空白处或「收起」关闭，切换范围会清空选中。

## 五、文档地图

| 文档 | 内容 |
|---|---|
| `README.md` | 定位、功能、技术栈、已知限制 |
| `docs/CHANGELOG.md` | 每个版本改了什么（改功能时同步更新） |
| `docs/构建与签名说明.md` | 构建、签名、出正式包 |
| `docs/测试报告.md` | 测试范围与结论（数值已脱敏） |
| `docs/拍照与分享说明.md` | 拍照、识别、分享、导出边界 |
| `docs/语录来源说明.md` | 语录来源与筛选规则 |
| `docs/01-需求与方案.md` | 早期需求与设计决策 |

## 六、开发环境与本机命令

- JDK 21，Android SDK（compileSdk/targetSdk 36，minSdk 26）。
- 常用：`gradlew assembleDebug`、`testDebugUnitTest`、`assembleRelease`。
- 单测 97 条（截至 2026-12-28 趋势页节点详情）；设备侧测试 3 条。
- 模拟器为 MuMu（adb 目标 `127.0.0.1:7555`），同时会显示 `emulator-5554`。
- **不要用 AGP 的 `connectedDebugAndroidTest`**：它会重装/卸载 APK 并清掉应用数据，用户数据会丢。设备测试用：
  `adb shell am instrument -w com.fatloss.diary.test/androidx.test.runner.AndroidJUnitRunner`
- 截图：`adb shell screencap -p /sdcard/x.png` 再 `adb pull`（不要用别的截屏方式）。
- `uiautomator dump` 在这台模拟器上不可靠（会 SIGSEGV 或留旧 XML）；盲点坐标也易失手——先截图确认位置，滚动位置会变。
- 模拟器默认输入法会篡改 adb 输入的文本（尤其 ASCII），输入测试时注意。
- ADB 输出重定向用 `cmd /c "adb ... > file"`，不要用 PowerShell `>`（会写成 UTF-16）。
- PowerShell 输出/文件编码：改文本文件用 UTF-8 无 BOM；`.ps1` 脚本需要 UTF-8 BOM。
- `gradle.properties` 堆内存需足够（当前 `-Xmx3072m -XX:MaxMetaspaceSize=768m`），太低时 R8 会 native 崩溃。
- 改 Kotlin 建议精确锚点替换并校验锚点存在；PowerShell `.Replace()` 失败时容易静默不生效。
- git 全局 `url.https://gh-proxy.com/... insteadOf` 会破坏 HTTPS 推送与凭证，用 SSH 或 `gh api`。
- `gh` 已登录（protocolpointer）；API 偶尔 TLS 超时，重试即可。
- 正式签名：`keystore/fatloss-release.jks` + `keystore.properties`，**都不入库**，丢失就无法覆盖升级。每天改动前确认它们还在。
- 发布 APK 放 `docs/releases/`（已 gitignore，仅本地）。

## 七、隐私与安全红线

- 禁止提交：API Key、真实体重/目标/身体数据截图、数据库快照、导出 CSV、`keystore.properties`、keystore、真实记录相关文件。
- `docs/screens/` 只保留 README 用的 4 张演示图（`readme-*.png`，由 `scripts/seed_demo_profile.py` 生成）和 1 张识别结果图（`test-v1-recognize.png`）。要新截图就用演示数据，不要用真实记录。
- 历史遗留问题：**旧的真实数据截图仍在 git 历史中**（仓库已是公开）。不要重新提交那些文件；如要彻底移除，需要 `git filter-repo` 重写历史 + 强推 + 重建 tag，动手前必须先得到用户明确同意。
- 用户之前在对话里贴过 API Key，已建议轮换；当前设备里可能还是旧 Key。**任何情况下不要在输出/文档里复述 Key**。
- 公开仓库发 Release 前确认 APK 内无密钥、无个人信息（可以拆 APK 看 dex/资源并搜索）。

## 八、已知坑（历史教训，别重犯）

1. `connectedDebugAndroidTest` 会卸载 APK 清库；先备份。
2. 测试会动用户真实数据，**测试完必须还原**（项目有多次还原记录）。
3. `uiautomator dump` 不可靠；截图用 `screencap -p` + pull。
4. 模拟器输入法会改文本。
5. 盲点坐标失手——先截图；日期栏固定在今日页顶部。
6. SSH 推送偶发 reset，重试 3–8 次；`gh` 偶发 TLS 超时。
7. PowerShell 字符串替换易漏（曾漏写照片字段），改完要 grep 确认。
8. 脚本/文档中文编码要小心（BOM 与 UTF-8）。
9. Gradle 构建曾因堆太小触发 native 崩溃（有 hs_err 日志，已入 gitignore）。
10. 用户不喜欢没验证就拿结果；每个改动都要有可展示的证据。

## 九、发版流程（用户要求发布时）

> **升级不丢数据红线**：用户真机装的是正式包。以后每个版本必须能直接覆盖安装：
> `applicationId` 保持 `com.fatloss.diary`；必须使用同一个发布签名；
> `versionCode` 严格递增（v1.1.1 = 3，下一版至少为 4）；数据库迁移只加列、不动旧数据。
> 禁止要求用户先卸载再装新包。发布前必须校验包名、版本和证书指纹与上一版一致。

1. 改 `app/build.gradle.kts`：`versionCode` +1、`versionName` 更新。
2. 更新 `docs/CHANGELOG.md`（新版本段落，写清变化与兼容性）。
3. `gradlew testDebugUnitTest assembleRelease`，确认 BUILD SUCCESSFUL、单测全绿。
4. 用 `aapt2 dump badging` 校验包名、`application-label` 与版本，用 `apksigner verify --print-certs` 校验发布证书指纹与上一版一致。
5. commit 并 push `main`（失败就重试）。
6. `git tag -a vX.Y.Z -m "..."`，`git push origin vX.Y.Z`。
7. 从 CHANGELOG 抽出该版本段落作为 notes，`gh release create vX.Y.Z <apk> --title "简食鱼 vX.Y.Z" --notes-file <notes>`。
8. `gh release view` 核对 tag、标题、附件；校验附件 sha256 与本地一致。
9. APK 复制到 `docs/releases/jianshiyu-X.Y.Z.apk`（仅本地）。

## 十、待办 / 可能方向

- 今日页摄入/缺口信息钉底（P2，多次提到但未做）
- 月汇总 / 其他指标趋势图
- 照片进导出 zip
- CI
- （需用户同意）彻底清理 git 历史里的旧真实数据截图
- 用户偏好可能变化，以当前对话为准；本文件写的是历史总结。

## 十一、新会话开工清单

1. 读 `README.md`、`docs/CHANGELOG.md`、本文件（以及 `AGENTS.local.md`）。
2. `git status`、`git log -3` 确认工作区状态与最新提交。
3. 大改动前先一句话对齐方案与影响；改完必须验证并如实汇报。
4. 涉及数据/密钥/公开仓库的操作，先想隐私红线。

---

（本文件随项目维护而更新；如与用户当前明确要求冲突，以用户要求为准。）
