# card-unlock-master · 解卡大师

针对 `com.license.verify2` 卡密注入链路的专用解除工具（Android，纯 Java/DEX，无 androidx 依赖）。手机端可独立完成 APK 分析、卡密生成、dex 补丁、重打包与重签名。

## 基本信息

| 项 | 值 |
|---|---|
| 包名 | `com.crackmaster.app` |
| 当前版本 | 1.7.0（versionCode 12） |
| minSdk / targetSdk / compileSdk | 24 / 35 / 35 |
| 签名 | v2 + v3（自签名） |
| 市场编号 | 11 |
| 源码仓 | `180lisilence/card-unlock-master`（分支 `main`） |
| 归档仓 | `180lisilence/yunshen-apks`（Release 存历史 APK） |

## 功能特性

双模式，按需选择：

- **方式 A · 一键发卡（不改目标 APK）**：从被锁包的 `assets/license_cfg.txt` 提取共享密钥，按目标设备码生成对应类型卡密。支持全类型卡（分钟 / 小时 / 天 / 周 / 月 / 季 / 半年 / 年 / 终身 / 自定义），ALPHA 与 DIGIT 两种字符集，L10 / L16 / L32 三种长度，批量去重生成。
- **方式 B · 免卡密破解（重打包重签名）**：字节手术补丁验证模块的 `isValid / verifyInternal / isExpired` 三方法恒真，重打包并重签名产出可安装 APK；产物在签名后做二次结构校验，校验不通过不交给安装器。

配套能力：

- APK 分析：定位验证 dex、提取密钥与目标启动页、检测 manifest 验证页、多版本 verify 包探测（verify1/2/3/4）。
- 原版协调：纯 Java AXML 解析真实包名 / 应用名 / 版本，探测原版安装状态，确认后直达系统卸载页，支持「先卸载并安装」联动。
- 日志：环形缓冲 500 行 + 落盘 + 导出 / 分享。
- 健壮性：选文件缓存按哈希命名防覆盖，>200MB 包体内存占用告警，补丁后二次校验。
- v1.7.0 配套模块：卡密签发台（类型/格式/长度/数量/设备码绑定/本地 HMAC 复算校验/清单导出）；解卡多选队列与记录存档；链接爬取多页递归合并内链素材、TXT/JSON 导出与历史；收藏标签分组/搜索/HTML 书签导入；二维码模板/配色/Logo 叠加/批量拼接/历史；深浅主题与备份恢复。

## 适用范围与限制

- 仅处理被注入 `com.license.verify2` 链路的 APK；非该链路的包在分析阶段即被识别并提示不适用。
- 破解版与原版签名不同，**必须先卸载原版**才能安装，两者不能共存，也不能互相覆盖升级。
- 大体积目标 APK（>200MB）需在存储空间充足、内存充裕的设备上执行方式 B。

## 目录结构

```
10-解卡大师-v1.0/
├─ crackmaster/
│  ├─ AndroidManifest.xml
│  ├─ assets/crack.keystore            自签名密钥库（PKCS12, alias=crackmaster）
│  ├─ src/com/crackmaster/app/
│  │  ├─ MainActivity.java            全代码 UI（无布局 XML）
│  │  ├─ CrackEngine.java              破解编排：扫描 → 补丁 → 重打包 → 签名 → 产物二次校验
│  │  ├─ DexPatcher.java               dex 字节手术（核心）
│  │  ├─ CardFactory.java              卡密算法 1:1 移植 + 全类型卡生成
│  │  ├─ ApkAnalyzer.java              APK 分析：验证 dex / 密钥 / 验证页 / 多版本探测
│  │  ├─ Signer.java                   apksig v1+v2+v3 签名封装
│  │  ├─ CrackProvider.java            自实现 ContentProvider（只读开放产物给安装器）
│  │  ├─ AxmlReader.java                二进制 AXML 解析，提取真实包名 / 应用名
│  │  ├─ OriginalApp.java               原版检测与卸载（PackageManager + ACTION_DELETE）
│  │  └─ LogStore.java                 运行日志环形缓冲 + 落盘 + 导出
│  ├─ src/com/licenseinjector/app/core/ZipRewriter.java   ZIP 重写（含 .so 16KB 对齐）
│  ├─ harness/                          桌面端测试桩（算法自测、回放自洽、交叉验证、E2E 流水线）
│  ├─ build.ps1                         一键构建脚本
│  └─ lib_apksig/                       apksig 签名库（编译进 dex，运行期无外部 jar 依赖）
├─ docs/
│  ├─ 需求与架构.md
│  ├─ 路线图与排期.md
│  ├─ 项目复盘.md
│  ├─ 开发记录.md
│  ├─ 后期方向展望.md
│  └─ AI开发对话总结.md
├─ 解卡大师-使用说明.md                 面向使用者的操作说明
├─ index.html                           介绍页
├─ LICENSE
└─ README.md
```

## 快速构建

```powershell
cd crackmaster
pwsh build.ps1                  # 默认 versionCode=12 / versionName=1.7.0
pwsh build.ps1 -Code 12 -Name 1.7.0
```

脚本自动完成：javac 编译 → 合并 class 打 jar → d8 出 dex → aapt2 链接 manifest → 组包 → zipalign 对齐 → apksigner 签名，并在末尾做 `apksigner verify` 与 `zipalign -c` 校验。

工具链基线：JDK（`--release 8 -nowarn`）、android.jar android-35、build-tools 35.0.0。

## 桌面自测

```powershell
# 类型 / 分段 / 边界（纯 JVM）
java -cp build/classes harness.CardTypeSelfTest
# 算法回放自洽 + 反向用例
java -cp build/classes harness.VerifySelfHarness
```

当前基线：`CardTypeSelfTest` 147/147 通过；`VerifySelfHarness` 17/17 通过。

## 破解原理（概要）

只改 `com.license.verify2.LicenseVerify` 的三个方法，方法体开头覆写为：

```
const/4 v0, 1      ; 12 10
return v0          ; 0f 00
```

| 方法 | 签名 | 作用 |
|---|---|---|
| `isValid` | `(Landroid/content/Context;)Z` | App 内主动查是否已授权 |
| `verifyInternal` | `(String,String,CardFormat,CardLength)Z` | 卡密核心校验（指纹段 + HMAC 段比对） |
| `isExpired` | `(String,String,JJ)Z` | 到期判断 |

三者恒返回 `true`，任何卡密都通过、授权永不过期。实现铁律：不缩短 `insns_size`（保持原值 + `nop` 填槽），补丁后重算 dex SHA-1 签名与 Adler32 校验和。细节见 `docs/项目复盘.md` 与 `docs/开发记录.md`。

## 文档索引

- `解卡大师-使用说明.md`：安装、三步用法、两条路径对比、注意事项。
- `docs/需求与架构.md`：需求范围、分层架构、关键数据结构、安全边界。
- `docs/开发记录.md`：版本迭代时间线、提交记录、踩坑处置与度量基线。
- `docs/后期方向展望.md`：后续待办分级、前置条件与技术债清单。
- `docs/AI开发对话总结.md`：AI 协助开发的过程梳理、关键决策与验证闭环。
- `docs/路线图与排期.md`：版本路线图、已完成 / 受限 / 待排期项。
- `docs/项目复盘.md`：决策、踩坑记录、缺口与基线。
