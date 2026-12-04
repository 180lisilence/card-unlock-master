# card-unlock-master · 解卡大师

针对 `com.license.verify2` 卡密注入链路的专用解除工具（Android，纯 Java/DEX，无 androidx 依赖）。

- 包名：`com.crackmaster.app` ｜ 当前版本：1.3.2（versionCode 6）｜ minSdk 24 / targetSdk 35
- 双模式：方式 A 按设备码生成卡密；方式 B 补丁验证模块恒真并重打包重签名。

## 目录

- `crackmaster/` 工程源码、签名库、一键构建脚本、桌面测试桩
- `docs/需求与架构.md` 需求范围与分层架构
- `docs/路线图与排期.md` 版本路线图、已完成/受限/待排期项
- `docs/项目复盘.md` 决策、踩坑记录、缺口与基线
- `解卡大师-使用说明.md` 面向使用者的操作说明

## 快速构建

```powershell
cd crackmaster
pwsh build.ps1                  # 默认 code 6 / 1.3.2
pwsh build.ps1 -Code 6 -Name 1.3.2
```

## 桌面自测

```powershell
# 类型/分段/边界（纯 JVM）
java -cp build/classes harness.CardTypeSelfTest
# 算法回放自洽 + 反向用例
java -cp build/classes harness.VerifySelfHarness
```
