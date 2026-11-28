# Android 端汉化说明

这份改动把 ProCraft 的 **Android 界面**翻成中文。桌面端（egui）和 iPad（SwiftUI）没动。

上游仓库原本没有做国际化的基础设施：`res/values/string.xml` 里只有 3 条，全部界面文字都以英文字面量写死在 Kotlin 里（55 个文件、1000 多条）。逐条改写不现实，所以这份改动换了个做法。

## 做法：在渲染层拦截

Android 侧所有界面文字最终都交给 `androidx.compose.material3.Text` 画出来。全树只有一种 import 写法（`import androidx.compose.material3.Text`），35 个文件用过它。于是：

1. 新建 `android/app/src/main/java/io/github/artcraftandroid/procraft/ui/ZhText.kt`，在 `ui` 包里定义**同名**的 `@Composable fun Text(...)`，参数与 material3 的完全一致（顺序、默认值都一样），内部把字符串过一遍词表再转调真正的 `androidx.compose.material3.Text`。
2. 删掉那 34 个 `ui` 包内文件里的 `import androidx.compose.material3.Text`——同包内解析自动落到新的 `Text`。`SettingsActivity.kt` 在包外，补一行 `import io.github.artcraftandroid.procraft.ui.Text`。
3. `FloatingPanels.kt` 里有 9 处**全限定调用** `androidx.compose.material3.Text(...)`，改成裸 `Text(...)`。

调用点一个字符都没改（除了 61 处 `contentDescription` / `Toast`，见下），翻译全集中在词表里。模型层传下来的英文（比如 `Row("Opacity", …)` 之后 `Text(row.label)`）也会被同一个 `Text` 截住，这是这个做法比逐条替换字面量更省的地方。

**词表**：`ui/Zh.kt`，1458 条，由 `tools/zh_gen.py` 从 `tools/zh_dict.json` 生成。**别手改 Zh.kt**，改字典再重跑脚本：

```powershell
& $PY tools\zh_dict_xxx.py   # 往 zh_dict.json 里补词（只补不覆盖）
& $PY tools\zh_gen.py        # 重新生成 ui/Zh.kt
```

`Zh.kt` 拆成 10 个 `fillNN()` 方法，每条 150 词。原因：1300+ 条的单个 `mapOf(...)` 会超过 JVM 单方法 64KB 字节码上限，`d8` 直接报 `Method too large`。

**查表**（`ZhText.kt` 的 `zh()`）三级：原串 → `trim()` 后的小写 → 整个串的小写。第三级是为了 `SettingsActivity.kt:150` 的 `Text(heading.uppercase(), …)`——字典里存的是原大小写，只有小写兜底能命中。命中时保留原串的前后缀空格，因为有些地方靠那个空格做排版（`Text(" $unit")`）。

**中文排版**：`ui/Type.kt:48` 有 `private const val TRACKING = -0.045f`，Inter 靠这个负字距压到设计宽度。Inter 没有中文字形，中文走系统字体，负字距会把汉字挤到一起。所以 `ZhText.kt` 里加了 `CJK_TRACKING = 0.02f.em`：只要这一串含汉字（0x4E00–0x9FFF / 0x3400–0x4DBF / 0xFF00–0xFFEF / 0x3000–0x303F）且调用点没显式给 `letterSpacing`，就换成它。`Type.kt` 本身没动。

## `Text` 之外的出口

`Text` 拦不到的，单独处理了：

| 位置 | 处理 |
| --- | --- |
| `contentDescription`（59 处） | 包成 `zh("…")`，读屏软件读中文 |
| `Toast.makeText`（4 处） | 同上（其中 2 处字面量已包 `zh()`，另 2 处是插值串，分支里直写中文）；`SettingsActivity` 用 `LOG_NOT_READY`，经下面那条常量改动而汉化 |
| `CanvasViewModel.showNotice()` | 内部 `Notice(zh(text), …)`，25 处调用点自动生效 |
| `CanvasViewModel.message` 的 setter | `messageText = text?.let { zh(it) }`，该文件 100+ 处 `message = "…"` 全部生效 |
| `CanvasViewModel.tellImport()` | `importTrouble` 对话框标题+正文 |
| `MainActivity` 键盘快捷键列表 | `KeyboardShortcutInfo(zh(row.does), …)`、`KeyboardShortcutGroup(zh(group.heading), …)` |
| `AlertUi` 的面板测宽 | 先 `zh()` 再 `measure()`，否则面板宽度按英文短语算 |
| `Chrome.kt` 的 `buildAnnotatedString` | 两个词分别 `zh()`（`AnnotatedString` 整串查不到词表） |
| `ActionsPanel.LOG_NOT_READY` | `const val` 改 `val`，值里调 `zh()`（`const` 不能调函数） |
| `res/values/strings.xml` | 桌面图标名保留 `ProCraft`；小组件改「最近作品」/「打开 ProCraft，直接回到你上次画的作品。」 |

**模板句**（含插值、整句查不到词表的）直接改成中文，因为中文语序和英文不一样，不能拼接。改到的地方：`ActionsPanel.kt:337/767`、`AppRoot.kt:710`（外加 `BlockedDialog` 的 8 条 message 和 `hiddenMessage()`）、`GalleryScreen.kt:801/802/813/814/1533/2031`、`AnimationUi.kt:295`、`BrushStudio.kt:1014/1047`、`ColorDropUi.kt:229`、`SelectionUi.kt:283`、`CanvasInfoUi.kt:257/371`、`LayersPanel.kt:983`、`CanvasViewModel.kt:5421`。

**故意不译**：`sRGB IEC61966-2.1`、`Display P3`（色彩空间名）、`Alpha`（通道名）、数百个笔刷专名（产品数据）、字体族名、`AppLog.kt` 里只进日志不进界面的英文、`BasicTextField` 的输入内容（那是用户打的字）、以及 `animateFloatAsState(..., label = "knob")` 这类 Compose 动画标签（只给调试器看，不显示）。

`tools/zh_sinks.py` 最后扫出的 16 条「未命中词表」全部属于最后一类（`label = "fade"`、`label = "swipe"`、`label = "title"` 等），再加 `Export\nSettings`、`Make`、`More Options` 三条已补进词表。

## 改动清单

相对上游 `main`：

- **新增 3 个文件**：`ui/ZhText.kt`（171 行）、`ui/Zh.kt`（1890 条词表）、`docs/LOCALIZATION-zh.md`（本文）。
- **修改 42 个文件**：41 个 Kotlin（35 个 import 切换 + 各出口的包装与模板句）+ `res/values/strings.xml`。
- **`tools/` 下新增一批脚本**，用于生成与自检（见下表）。它们不属于 app，不参与构建；上游仓库本来就有 `tools/`（放图标/打包脚本），所以这些只多出几十 KB。

`tools/` 里的脚本：

| 脚本 | 作用 |
| --- | --- |
| `zh_scan.py` / `zh_filter.py` | 扫源码里的字面量，滤掉 SVG 路径、资源路径、驼峰键等噪声 |
| `zh_dict*.py` / `zh_dict.json` / `zh_merge.py` / `zh_fix.py` | 词表的增量维护（只补不覆盖） |
| `zh_gen.py` | 从 `zh_dict.json` 生成 `ui/Zh.kt` |
| `zh_core_*.py` | 扫 `crates/core` 里会显示到界面的标签与整句（Rust 侧没改，靠词表翻） |
| `zh_selfcheck.py` / `zh_check_calls.py` / `zh_balance.py` | 自检：残留的 material3 引用、`zh()` 的可见性、括号配平（与原始 zip 逐文件对照） |
| `zh_changes.py` | 与原始下载包对比，列出所有改动文件 |
| `zh_pack.py` | 把上面的改动（新增+修改）打成一个 zip，可直接盖到上游 clone 上 |

## 自检结果

```
kotlin files: 97
material3.Text call: 2          ← 都在 ui/ZhText.kt 内部转调，正常
material3.Text import: 0
doubled prefix: 0
nested zh: 0
files calling zh(): 32, problems: 0
括号配平: files compared 95, balance changed in 0
词表覆盖: 界面字面量 829 条 missing 0；core 整句 101 条 missing 0；core 标签 remaining 0
```

“用了 `Text` 却接不到 wrapper”的文件：0 个。

## 已知限制

1. **本机没编过**。这台机器上没有 JDK、没有 Android SDK/NDK、没有 Rust 工具链，所以只做了静态校验，没有 `gradlew assembleRelease`。第一次真机构建如果报错，最可能出在 `Zh.kt` 的体积（已按 150 条/方法拆分规避）或某个 `Text` 调用点用了 wrapper 没声明的参数——后者 `zh_check_calls.py` 已逐个核对过命名参数白名单，结果 0 问题。
2. **中文回落到系统字体**。Inter 没有中文字形，Android 会用系统默认中文字体（各厂商不同，观感会有差异）。要统一观感得往 `assets/fonts` 塞一个中文字体并在 `Type.kt` 的 `FontFamily` 里按语言切换——没做，因为中文字体动辄几 MB，会显著增大 APK。
3. **`letterSpacing` 只在调用点没指定时替换**。有 8 个调用点显式写了 `letterSpacing`（都是动画/字距排版用），那些地方中文仍按原字距。
4. **不看语言设置**。这份改动是「中文版」，不是「中英双语切换」：没有跟随系统语言，也没做 `values-zh` 资源。要变成可切换的，得把 `zh()` 改成读 `Locale.getDefault()`，词表保留英文原串作 fallback。
5. **`crates/core`（Rust）没改**。core 里的标签、提示句、插件说明仍输出英文，靠词表在渲染层翻。好处是不用重建 Rust 库、不影响桌面端；代价是新版本上游加了新句子就得往字典里补。

## 怎么用

改动在 `D:\29354\DSH\work\procraft-main`（上游 `main` 的解压副本）。打好的补丁包在 `D:\29354\DSH\work\procraft-zh-android.zip`（45 个文件，1.8 MB 解压后）。

**推到自己 fork**：

```bash
# 在有 git 的机器上
git clone https://github.com/<你的账号>/procraft.git
cd procraft
# 把补丁包解压覆盖过来（android/ 与 docs/ 两部分）
unzip -o procraft-zh-android.zip -d .
git checkout -b zh-cn
git add -A
git commit -m "Android: Chinese interface"
git push -u origin zh-cn
```

上游 fork 只能在网页点 Fork 按钮（需要你的账号），这一步没法代做。

**构建 APK**（需要 JDK 17+、Android SDK API 37、NDK 29.0.14206865、rustup + `aarch64-linux-android` target + `cargo-ndk ^4`，约 6GB 磁盘）：

```bash
cd android
./gradlew assembleRelease -Pprocraft.abis=arm64-v8a
```

没有 release 签名密钥时会用 debug 密钥签（能装，但装不到已发布的同一包名之上，因为 `applicationId` 还是 `io.github.artcraftandroid.procraft`）。想和上游共存，把 `android/app/build.gradle.kts:144` 的 `applicationId` 改成自己的，比如 `io.github.artcraftandroid.procraft.zh`。
