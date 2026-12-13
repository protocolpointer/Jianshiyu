# 简食鱼

> 每天花一分钟，记下三顿饭、一个体重、一句总结；进度条每天往前挪一点。

一个极简的减脂日记 Android 应用。数据只存在手机本地，没有账号，不上传服务器。

<!-- 截图使用演示数据，不含任何真实用户信息 -->
<img src="docs/screens/readme-today.png" width="260"> <img src="docs/screens/readme-history.png" width="260"> <img src="docs/screens/readme-profile.png" width="260">

## 它是什么

减脂最难的不是「知道该少吃」，而是「持续知道自己吃了什么」。

这个 App 只做一件事：让你每天愿意花一分钟把当天记下来。

**做**：记体重、三餐、加餐、热量、一句总结；看目标进度和热量缺口。

**不做**：食物数据库、卡路里自动匹配、趋势拟合、社区打卡、云同步、账号体系。

## 功能

### 记录

- 每天一条：体重（kg / 斤，数据库统一存 kg）、早/午/晚/加餐、一句总结
- 称重时间：可手动输入（敲 `0930` 自动变 `09:30`）、按 10 分钟步进、或弹时间盘
- 单字段 512 字上限，快到上限才显示计数
- **手动保存**：不点保存不会入库；没保存就切日期会被拦下来问一次

### 热量

- 每餐单独记热量，加餐计入总数
- 今日总摄入列出分项，避免折叠的餐次「隐身」
- 基础代谢（Mifflin-St Jeor）与每日总消耗（五档活动系数）按**当天体重**算
- 活动水平按天保存：改今天的不影响以前的日子

<img src="docs/screens/readme-today-mid.png" width="260">

### 记录页

- 累计 / 本周 / 连续天数
- 每行「摄入 · 消耗 · 缺口」，消耗按当天体重与活动水平估算
- 摄入偏低或没记热量时会标注，避免把漏记当成拼命

### 拍照与识别

- 每餐可拍照或从相册选图，照片压缩后只存本机
- 一键分享给豆包（装了就直接唤起并带图）
- **可选**接入火山方舟的豆包视觉模型：识别食物并估算热量，一键填入

<img src="docs/screens/test-v1-recognize.png" width="260">

> 识别需要使用者自己在「我的 → 拍照识别热量」里填一个 API Key。
> **应用不内置任何密钥**，不填就完全不联网，照片只留在本机。

### 目标与身体

- 目标进度：时间进度 + 减重进度双进度条
- BMI（中国成人标准）+ 四段色带 + 目标体重对应 BMI
- 每日提醒（WorkManager，不申请精确闹钟权限）

### 数据

- CSV / xlsx 导出导入，支持按表头识别列、自动换算「斤」
- 照片不进导出（换机会丢，数据不丢）

## 技术栈

| 项 | 选择 | 备注 |
|---|---|---|
| 语言 / UI | Kotlin 2.3 + Jetpack Compose | Material 3 |
| 数据库 | `SQLiteOpenHelper` | 不用 Room，避开 KSP 与 Kotlin 版本强耦合 |
| 后台任务 | WorkManager | 周期任务做每日提醒 |
| 依赖注入 | 手写 `AppContainer` | 单模块小应用，省一层注解处理 |
| 图片 | 系统相机 / 照片选择器 + FileProvider | 不申请相机权限 |
| minSdk / targetSdk | 26 / 36 | |

数据库经过 9 个版本迭代，迁移一律「只加列不动数据」。

## 构建

```bash
# 需要 JDK 17+ 与 Android SDK（compileSdk 36）
./gradlew assembleDebug          # 调试包
./gradlew testDebugUnitTest      # 单元测试
./gradlew assembleRelease        # 正式包（需要签名配置，见下）
```

正式包使用 R8 混淆与资源压缩：**13.3 MB → 2.3 MB**。

### 签名

签名材料放在仓库根目录的两个文件里，**都不入库**：

```
keystore/fatloss-release.jks
keystore.properties
```

没有这两个文件时，`assembleRelease` 会跳过签名（产出装不上的 unsigned 包），
`assembleDebug` 不受影响。

> ⚠️ 密钥文件一旦丢失，就无法再给已安装的用户推送更新。
> 详见 [docs/构建与签名说明.md](docs/构建与签名说明.md)。

## 数据与隐私

- 所有数据（数据库、照片、API Key）都存在应用私有目录
- 没有账号，没有埋点，没有第三方 SDK
- **唯一会联网的功能**是拍照识别，且必须使用者自己配置 Key 才会触发
- 卸载应用即清除全部数据；换机请先「导出 CSV」

## 测试

- JVM 单元测试 **77 条**：CSV/xlsx 解析、真实表格回归、BMI、基础代谢与总消耗、目标进度、单位换算、AI 返回解析
- 设备端测试 **3 条**：验证 Android 的 DOM 解析器与桌面 JDK 行为一致
- 手工走查记录见 [docs/测试报告.md](docs/测试报告.md)

## 已知限制

1. 识别热量是估算，同一张图两次调用可能差几十大卡，填入后可手改
2. 照片不随导出走，换机需要重拍
3. 手动保存模式下，进程被杀会丢失未保存的编辑
4. 未做云同步、未做周/月汇总报表
5. 提醒在 Doze 下可能晚几分钟到半小时（WorkManager 的取舍）

## 目录结构

```
app/src/main/kotlin/com/fatloss/diary/
├── data/        仓库、CSV/xlsx 编解码、照片存储、视觉识别客户端
├── domain/      纯 Kotlin 模型与算法（BMI、BMR、目标进度、单位换算）
├── ui/          Compose 页面与 ViewModel（今日 / 记录 / 我的）
├── reminder/    WorkManager 提醒
└── di/          手写依赖容器
```

## 版本

当前 **v1.0.0**，更新记录见 [docs/CHANGELOG.md](docs/CHANGELOG.md)。

---

图标素材由作者提供。语录部分来自作者整理的外部语料，筛选规则见 [docs/语录来源说明.md](docs/语录来源说明.md)。
