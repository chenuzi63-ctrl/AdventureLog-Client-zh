# AdventureLog-Client 简体中文汉化补丁（F-Droid 云编译版）

基于上游仓库 `DesarrolloAntonio/AdventureLog-Client`（commit `b2f6aa6`）制作，面向个人使用的简体中文 Android 客户端。

## 包含内容

1. **Android 端 UI 简体中文汉化（128 个 Kotlin 文件）**
   - 覆盖首页、地点、行程/日程/交通/住宿/笔记/清单、统计、周边推荐、地图、日历、足迹、全局搜索、登录/2FA、账户资料与设置页、新建/编辑弹窗、操作菜单与空状态提示。
   - 保持 Android 客户端单语中文体验；未改动 `commonMain/kotlin` 与单元测试文件。
2. **本地化字符串资源（3 个 `strings.xml`）**
   - `core/resources/src/commonMain/composeResources/values-zh-rCN/strings.xml`
   - `core/resources/src/commonMain/composeResources/values-zh/strings.xml`
   - `composeApp/src/androidMain/res/values-zh-rCN/strings.xml`
3. **GitHub Actions 云编译工作流**
   - `.github/workflows/build-zh-apk.yml`
   - 推送或手动触发后构建 **F-Droid Debug APK**（MapLibre 地图，无 GMS 依赖）。
   - Artifact 名称：`adventurelog-zh-fdroid-debug-apk`

## 使用方式

1. 在 GitHub 上 Fork `DesarrolloAntonio/AdventureLog-Client`。
2. 将本覆盖层解压后直接覆盖到仓库根目录。
3. 提交并推送到 `main`，或推送后手动运行 `Build Simplified Chinese APK` 工作流。
4. 打开 GitHub Actions，等待运行完成，在 Artifacts 下载 `adventurelog-zh-fdroid-debug-apk` 并安装。

## 说明

- 仅构建 F-Droid Debug 变体，不需要 Google Play Services，也不需要 `MAPS_API_KEY`。
- 这是供个人使用的中文单语版本；如需提交上游多语言 PR，应改用字符串资源体系并同步更新设备 UI 测试。
