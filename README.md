# Tick · 本地点名

安卓端点名工具，纯本地运行。这个文件夹里既有交付物，也有源码工程。

## 一、交付物

| 文件 | 说明 |
| --- | --- |
| `Tick-1.0.apk` | **安装包**，49,960 字节，Android 7.0+（minSdk 24），签名 CN=Tick |
| `Tick-1.0.apk.idsig` | apksigner 附带的 v4 签名旁证文件，安装时用不到，可忽略 |

装到手机：把 `Tick-1.0.apk` 传过去 → 允许「安装未知来源应用」→ 安装 → 打开 Tick。首次进入填一个管理员名字即可开始，点「＋ 新建班级」，导入名单有两种方式——「导入文件」选 Excel/CSV/TXT，或把名单复制到剪贴板后点「粘贴名单」——然后「开始点名」。

## 二、文件分类

| 位置 | 类别 | 内容 |
| --- | --- | --- |
| `Tick-1.0.apk` | 交付 | 安装包（`tick/build.sh` 直接写到这里） |
| `README.md` | 交付 | 本文件：导航与安装说明 |
| `tick/README.md` | 文档 | 完整说明：功能与操作、导入格式、存储结构、构建、测试、已知限制 |
| `tick/app/` | 源码 | `AndroidManifest.xml`、图标、6 个 Java 类（Main/Screens/RollScreen/Model/Parse/Ui） |
| `tick/samples/` | 素材 | 4 个示例名单：`示例名单.xlsx`、`示例名单.csv`、`示例名单.txt`、`只有姓名.txt`（也可直接打开复制内容测试「粘贴名单」） |
| `tick/test/` | 测试 | `TickTest.java`，115 项断言 |
| `tick/tools/` | 工具 | `make_icons.js`（生成图标）、`make_samples.js`（生成 xlsx 示例）、`verify_apk.js`（校验 APK） |
| `tick/toolchain/` | 依赖 | JDK 17、build-tools 35.0.1、android.jar、org.json（574 MB，构建必需） |
| `tick/cache/downloads/` | 缓存 | 原始下载的 zip（302 MB，可删；删后重新构建需重新下载） |
| `tick/build/` | 中间产物 | 编译输出（可删，`build.sh` 会重建） |
| `tick/build.sh`、`tick/test.sh` | 脚本 | 打包 / 测试 |
| `tick/tick-release.jks` | 签名 | 自签名证书，alias `tick`，口令 `tick123456`，续签请保留此文件 |
| `PROJECT-CARDS.md` | 会话 | DSH 的项目设置记录，与交付无关 |

## 三、改代码后重新打包

```bash
cd tick
bash build.sh                  # 覆盖 ../Tick-1.0.apk
bash test.sh                   # 115 项断言，通过时退出码 0
node tools/verify_apk.js       # 校验 APK 内容，输出 APK VERIFY: OK
```

签名不变，新包可直接覆盖安装，数据保留。

## 四、两个环境注意

- 项目路径含中文：原生 `aapt2` 只能用相对路径，`build.sh` 已按此写好（先 `cd` 到 `tick/`）。
- 构建产物都写在 `tick/build/` 与工作区根目录内，不往系统目录写文件。
## 五、发布到 GitHub

仓库已经在本地初始化好（`main` 分支，首次提交 `21d5c53`，27 个文件 / 272 KB）。`.gitignore` 排除了 `tick/toolchain/`、`tick/cache/`、`tick/build/`、`tick-release.jks` 与 `*.idsig`，所以公开出去不含工具链和签名私钥。

1. 打开 <https://github.com/new>，Repository name 填 `tick`，选 **Public**，不要勾 README / .gitignore / license，点 Create repository。
2. 把下面的 `USER` 换成你的 GitHub 用户名，在 `D:\FoldersForDSH\软件开发` 里执行：

```bash
git remote add origin https://github.com/USER/tick.git
git push -u origin main
```

3. 右键 `Tick-1.0.apk` → 属性 → 数字签名，确认签名者还是 `CN=Tick`，然后上传到 Release：仓库页右侧 Releases → Create a new release → Tag `v1.0`、Title `Tick 1.0` → 附件拖入 `Tick-1.0.apk` → Publish release。手机直接打开 Release 页就能下载安装。

`tick-release.jks` 不进仓库：`tick/build.sh` 第一次运行会自己生成一个新的签名证书（alias `tick`，口令 `tick123456`）。想让以后的安装包能覆盖安装这次发布的 APK，就把 `tick/tick-release.jks` 留在这台机器上，别删。