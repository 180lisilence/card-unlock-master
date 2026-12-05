# 解卡大师 · AI 开发对话总结记录

> 本文件按协作过程梳理本工程在 AI 辅助下的需求拆解、分阶段产出、关键技术决策、验证闭环与协作约定，便于后续回溯每一轮对话解决了什么问题、留下了哪些基线。

## 1. 项目背景与协作目标

- **被分析对象**：`卡密工具箱-v2.0`（包名 `com.licenseinjector.app`），可向任意 APK 注入 `com.license.verify2` 卡密锁——塞入 `payload.dex`、把 `VerifyActivity` 设为启动页、写入 `assets/license_cfg.txt`（`key=` / `target=`）并重签名。被注入 App 启动时先过算法、设备指纹、HMAC 校验段三重比对。
- **产出工具**：解卡大师（`com.crackmaster.app`），纯 Java/DEX、无 androidx 依赖，手机端独立完成分析、补丁、重打包、签名。
- **协作目标**：在不依赖手机端 aapt2 / smali 的前提下，提供两条独立解除路径——不改目标包的发卡路径，与改包重签名的免卡密破解路径，并保证桌面可复现构建、可纯 JVM 回归。

## 2. 需求拆解链路

1. 逆向注入器产出的 verify2 模块：dex 结构、`LicenseVerify` 三方法、卡密分段表、设备指纹与 HMAC 算法。
2. 算法对齐：卡密分段、指纹、HMAC 提取先与原始 verify2 逐位比对，再写上层 UI。
3. 双路径实现：方式 A 复用提取密钥 + 设备码生成卡密；方式 B 字节手术恒真补丁 + 重打包重签名。
4. 工程化：一键构建脚本、桌面自测桩、日志持久化、原版探测卸载、健壮性护栏。
5. 投递与回归：出包验签、主源 + 归档分发、真机安装启动回归。

## 3. 分阶段对话产出

### 阶段一 · 初始双模式闭环（v1.0 / code 1）

- 交付双模式发卡 / 破解链路、dex 字节手术、重打包重签名、E2E 与算法桌面自测。
- 产出 `解卡大师-v1.0.apk`、使用说明文档。
- 建立算法交叉验证（Keygen 与原始 `LicenseVerify` 12/12）、E2E 破解流水线 9/9、真实 payload.dex 双链路闭环 11/11。

### 阶段二 · 原版协调（v1.1 / code 2）

- 需求：破解版与原版签名不同无法覆盖安装，需 App 内提供确认后卸载入口。
- 新增 `AxmlReader`（纯 Java AXML 解析）与 `OriginalApp`（原版探测 + 系统卸载页联动）。
- 交互细化：状态探测、自绘三选项确认框、安装守卫、`onResume` 与执行前二次刷新。

### 阶段三 · 全类型与健壮性（v1.2 / code 3）

- 全类型卡映射、多 verify 包探测、签名后二次结构校验、缓存哈希命名、一键构建脚本。
- 边界自测与算法回放桩、日志持久化与导出、大包内存护栏。
- 提交 `2993bb1`、`87c9369`，清理构建产物与逆向临时目录并更新 `.gitignore`。

### 阶段四 · 兼容性修复（v1.3 → v1.3.1 / code 4 → 5）

- code4 初版恒真补丁 + 一键构建，但 arsc DEFLATE 导致 R+ 安装 -124，线上 prune。
- code5 定位根因：`resources.arsc` 必须 STORED 未压缩；`ZipRewriter` 强制转存，复核 zipalign 与 v2/v3 签名。

### 阶段五 · 权限、守卫与加固（v1.3.2 / code 6）

- Manifest 补 `REQUEST_INSTALL_PACKAGES`、`QUERY_ALL_PACKAGES`。
- 破解链路：重打包前强制 arsc STORED，产物复核断言；dex 补丁寄存器守卫。
- 健壮性：日志落盘缓冲与内存环形一致封顶、选包缓存清理、发卡子线程主线程提前取选项。
- 自测桩补 arsc STORED 与 v2/v3 签名方案断言；文档 / 站点 / 路线图 / 复盘同步到 1.3.2。
- 出包 code6/1.3.2，双机真机安装启动回归通过，ECS 主源与 GitHub 归档投递核验完成，源码仓推送至 `65412a4`。

## 4. AI 落地的关键技术决策

| 决策点 | 结论 | 原因 |
|---|---|---|
| dex 补丁不缩短 `insns_size` | 保持原值，`nop` 填槽 | code_item 按偏移顺序排列且 4 字节对齐，缩短会失对齐，触发 `outs_size > registers_size` |
| 补丁后重算完整性 | 重算 SHA-1 signature 与 Adler32 checksum | 否则先报 `Bad checksum` |
| 签名库编译进 dex | apksig 全量解包到 `lib_apksig`，d8 进 dex | 手机端独立完成 v1+v2+v3 签名，运行期无外部 jar 依赖 |
| apksig 仅走 `-cp` | 不进 sourcepath | 避免残缺目录抢占 classpath 导致类冲突 / NoSuchFieldError |
| 不依赖 smali | 纯字节手术解析 dex header → class_defs → class_data_item → code_item | 规避 ART 上 smali/baksmali 兼容性坑 |
| 隐藏 API 替代 | 自实现 `InputFilter` 子类 | `AllCapsFilter` 为 @hide，android.jar 中不存在 |
| AXML 偏移口径 | `attributeStart` 相对 attrExt 而非 chunk 起点 | 否则属性全空、元素名正常 |
| arsc 强制 STORED | 重打包时单独转存未压缩 | R+（API30+）对未压缩资源有硬性要求，DEFLATE 会安装失败 -124 |

## 5. 验证闭环

| 层级 | 内容 | 当前结果 |
|---|---|---|
| 纯 JVM 自测 | `CardTypeSelfTest` 类型 / 分段 / 边界 | 147/147 通过 |
| 算法回放 | `VerifySelfHarness` 指纹段 + HMAC 复算 + 三类反向用例 | 17/17 通过 |
| 历史交叉验证 | Keygen 与原始 `LicenseVerify` 正反向用例 | 12/12 通过 |
| 历史 E2E | 破解流水线 / 真实 payload.dex 闭环 | 9/9、11/11 |
| 产物结构 | dexdump rc=0；zipalign -c 4 PASS；apksigner v2/v3 true | PASS |
| 真机回归 | NTN-AN20（SDK31）、emulator-5554（SDK35）安装启动 | 双机 Success、无 FATAL、进程存活、UI 正常 |
| 分发核验 | ECS 清单 size/md5/sha256/指纹一致，openssl 验签 Verified OK；GitHub 归档下载 HASH 一致 | 通过 |

## 6. 协作约定（沉淀自本轮迭代）

- **目录绑定**：工程固定在 `E:\new-address\10-解卡大师-v1.0`，产物存 E 盘，不写 C 盘会话目录。
- **构建闸门**：编译 0 错误才发版，失败停下回报；每次出包前先跑桌面自测。
- **投递规则**：命名 `11_com.crackmaster.app_<code>_<ver>.apk`，只增不删；主源 ECS 59.110.105.227，归档 GitHub Release；源码改动直接升版本、编译、验签、投递并推送，无需逐次确认。
- **凭据管理**：GitHub 推送用内嵌 PAT 的 HTTPS 一次性 URL 绕开 GCM 弹窗；凭据走环境变量 / 私钥，不写命令行与日志。
- **范围边界**：汇报与操作仅限阿里云 ECS 主源；浪浪云 / 博客机等其他服务器不纳入处理。

## 7. 受限与未完成项（对话中已记录，未在本轮闭环）

- 破解链路真机恒真复核与 E2E 交叉验证缺 verify2 样本 APK；`work_crack/` 素材已清。
- v1（JAR）签名未被 apksigner 认可，v2/v3 有效，minSdk24 安装不依赖 v1，低版本 ROM 待复测。
- 大体积目标 APK 未做流式重写，当前为内存告警护栏。
- 市场图标 / 截图素材缺失；崩溃上报通道待评估。
- Gitee 镜像同步阻塞于无凭据；反代 8443 新包 404 属范围外边缘缓存。
- 源码仓根目录仍跟踪 4 个历史旧 APK 二进制，整洁化列入低优路线图。

## 8. 回溯入口

- 需求与架构：`docs/需求与架构.md`
- 版本与踩坑：`docs/开发记录.md`
- 待办与优先级：`docs/后期方向展望.md`、`docs/路线图与排期.md`
- 决策复盘：`docs/项目复盘.md`
- 使用者操作：`解卡大师-使用说明.md`
- 源码仓：`180lisilence/card-unlock-master`（`main`，当前 `65412a4`）
