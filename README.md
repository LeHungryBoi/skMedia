# skMedia

安卓端本地媒体整理应用：把下载目录里的图片/视频按图库展示，选中后移动到自定义相册。

## 功能

- **图库**：扫描 `图库来源目录`（含子目录，跳过隐藏文件/目录），按修改时间倒序显示网格；顶部可按来源筛选；支持图片、GIF、视频（视频首帧缩略图 + 播放）。
- **相册**：相册名 `ABCD` 映射为 `<相册根目录>/A/B/C/D`，每个字符一级文件夹。
- **移动到相册**：长按选择文件（可多选/全选）→「移动到相册」→ 输入相册名或点选已有相册。
- **移动规则**：
  - 目标已存在同名文件时不覆盖，自动改名为 `name (1).ext`、`name (2).ext`……
  - 同名的附属文件（`.description`、`.info.json`、`.srt`、`.vtt`、`.ass`、`.nfo`）跟随媒体一起移动，并在重名时同步改名。
  - 从相册移出文件后，清理因此变空的相册目录（不会删除根目录，也不会删除根目录外的来源目录）。
- **设置**：增删来源目录、修改相册根目录、查看/打开所有文件访问权限设置。移除来源不会删除文件。
- **权限**：Android 11+ 使用「所有文件访问权限」（`MANAGE_EXTERNAL_STORAGE`）；更低版本使用传统存储权限。

## 默认配置

- 来源目录：
  - `/storage/emulated/0/Download/X`
  - `/storage/emulated/0/Pictures/x`
  - `/storage/emulated/0/Pictures/ytdlnis`
  - `/storage/emulated/0/Pictures/PiliPlus`
- 相册根目录：`/storage/emulated/0/skMedia`

## 构建与测试

环境：JDK 21、Android SDK 36（`ANDROID_HOME`）、Gradle Wrapper（9.3.1）。

```bash
./gradlew :app:testDebugUnitTest :app:assembleDebug
```

APK 输出：`app/build/outputs/apk/debug/app-debug.apk`

## 安装

```bash
adb -s <设备序列号> install -r app/build/outputs/apk/debug/app-debug.apk
```

首次打开按提示授予「所有文件访问权限」，返回应用即可自动刷新。

## 已知限制

- 不支持删除文件、撤销移动或手动刷新相册顺序（列表按名称排序，媒体按修改时间倒序）。
- 相册名以字符为单位建目录，最多 48 个字符；不能含 `.`、`/ \ : * ? " < > |` 或控制字符；内部空格会变成名为空格的目录，不建议使用。
- 视频播放使用系统 `VideoView`，打开视频后自动播放。
