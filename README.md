# skMedia

安卓端本地媒体整理应用：把下载目录里的图片/视频按图库展示，选中后移动到自定义相册。

## 功能

- **图库**：扫描 `图库来源目录`（含子目录，跳过隐藏文件/目录），按修改时间倒序分页显示（每页按屏幕剩余空间动态容纳，底部页码栏：最左是删除按钮（删除当前选中的文件）、中间是可点击页码、右侧依次是上一页/下一页/确认按钮，刷新在左上角来源筛选左侧）；支持图片、GIF、视频（视频首帧缩略图 + 播放）。无滑动/滚动操作。
- **选择与预览**：点击缩略图立即选中并进入选择模式，再次点击切换选中；每个缩略图左下角有预览角标（视频为播放、图片为放大），点左下角即可打开单文件预览，长按也可打开（图片支持双指缩放/放大后拖动）；拖动缩略图可连续多选；右上角「×」按钮或返回键退出选择模式。文件名最多显示 3 行，超出省略。
- **UI 风格**：遵循项目根目录 `design.md` 的 Subtle Skeuomorphic UI：低对比竖向渐变、细微高光/阴影、圆形凸起按钮、带细边框的缩略图，以及双线凹槽分隔。
- **相册**：一个相册名对应一个文件夹，直接位于相册根目录下：`<相册根目录>/<相册名>`（例如 `skMedia/🤏🐣`、`skMedia/胖熊🐻`），不再按字符拆成嵌套目录。
- **移动到相册（分批暂存 + 统一确认）**：底部常驻平铺显示所有目标相册（不分来源/分类；合并自两份原始列表并去重，原始列表保存在 `AlbumPresets.kt` 作参考，`tt`、`k1` 不显示在 App 预设中）；先点图片选中，再点目标相册即可把这批图片加入「待移动」并清空当前选择（缩略图变暗并显示对应相册名），随后可以继续选图并点另一个相册，把不同图片分配给不同相册；再次选中已暂存图片并点它当前的相册会取消待移动（点其他相册则改到新相册）；全部分配好后点右下角 ✓ 确认按钮统一移动。也可全选或点「自定义」输入其他相册名/选择已有相册，同样加入待移动。已确认移入相册的文件会从图库隐藏（包括与相册文件同名同大小而仍留在来源目录中的副本，或相册根目录与来源目录重叠的情况）。
- **删除选中文件**：页码栏最左侧的垃圾箱按钮可删除当前选中的全部文件，会先弹出确认对话框（提示永久删除、无法恢复）；确认后会同时删除同名附属文件（如 `.description` / `.info.json`），并清除这些文件的待移动记录。
- **确认数据收集**：每次按 ✓ 成功移动文件时，每个被确认移入相册的文件都会追加记录到 App 专属文件 `Android/data/gay.fatty.skmedia/files/confirmed_media.tsv`（时间、目标相册、原路径、目标路径）。目前只收集/计数，不在界面展示也不影响其他功能；`ConfirmedMediaStore.count()` / `countsByAlbum()` 可读取统计。
- **调试模糊**：设置中可开启「模糊所有媒体」，模糊缩略图、相册封面和预览，便于调试时隐藏实际照片/视频。
- **调试模拟文件**：设置中可开启「模拟文件模式」，用 App 专属目录中的 60 个模拟图片替代真实来源目录；「重置模拟文件」会删除并重新生成这些文件。模拟逻辑全部集中在 `SimulatedMedia.kt`。已移入相册的模拟文件不会在下次启动时自动重建，只有手动重置才会重新生成。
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

Debug APK（debug 签名，不能覆盖安装 release 版）：

```bash
adb -s <设备序列号> install -r app/build/outputs/apk/debug/app-debug.apk
```

签名 release APK（与 GitHub Release 同一签名，可原地升级）：

```bash
./gradlew :app:assembleRelease
adb -s <设备序列号> install -r app/build/outputs/apk/release/app-release.apk
```

首次打开按提示授予「所有文件访问权限」，返回应用即可自动刷新。

## 签名与发布

- release 复用 VoltChime 的签名 key（keystore 只有别名 `upload` 一个条目）。本地从用户级 `GRADLE_USER_HOME/gradle.properties` 读取 `VOLTCHIME_KEYSTORE_PATH`、`VOLTCHIME_STORE_PASSWORD`、`VOLTCHIME_KEY_PASSWORD`（可选 `VOLTCHIME_KEY_ALIAS`，默认 `upload`）；CI 从同名环境变量读取。
- `.github/workflows/build-release.yml` 在 push 到 `main` 或手动触发时：跑单元测试 → 解码 keystore → 构建签名 release APK → 发布 GitHub Release。tag 为 `v1.0.<run_number>`，资产名为 `skMedia-v1.0.<run_number>-release.apk`；`versionCode = run_number`，`versionName = 1.0.<run_number>`。
- 仓库 Actions Secrets（不要提交进仓库）：`VOLTCHIME_KEYSTORE_BASE64`（`voltchime-release.jks` 的 base64）、`VOLTCHIME_STORE_PASSWORD`、`VOLTCHIME_KEY_PASSWORD`。
- release 签名证书 SHA-256：`CA:12:8A:1C:74:AF:81:7A:B9:07:66:30:92:7A:FF:A4:97:F7:09:AC:75:9F:1F:D3:BA:4E:82:7A:88:68:A1:3A`。调试构建（debug）仍使用 debug 签名。

## 已知限制

- 不支持删除文件、撤销移动或手动刷新相册顺序（列表按名称排序，媒体按修改时间倒序）。
- 相册名直接作为一个文件夹名，最多 48 个字符；不能含 `.`、`/ \ : * ? " < > |` 或控制字符；空格和 emoji 都保留在同一个文件夹名里。
- 相册是相册根目录下的直接子文件夹；不会递归展开子文件夹为相册。
- 视频播放使用系统 `VideoView` 渲染画面，但不再附带系统 `MediaController`；播放/暂停、进度条拖动和时间为 App 内的 Compose 控件。预览改为当前 Activity 内的全屏覆盖层（不再使用独立 `Dialog` 窗口），因此从屏幕边缘滑动返回不会和播放控件或窗口焦点冲突。
- 模拟文件使用的本地样片位于 `app/src/main/assets/debug_simulated/`（已被 git 忽略，不会提交真实媒体）；缺少该样片时会自动生成彩色占位图。
