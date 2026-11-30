# 发布记录

Tick 的公开仓库与安装包，全部信息可逐项复核。

## 一、地址

| 项目 | 地址 |
| --- | --- |
| 仓库（public） | https://github.com/1232712327123271/Catty-House |
| Release v2.0 | https://github.com/1232712327123271/Catty-House/releases/tag/v2.0 |
| 2.0 直接下载 | https://github.com/1232712327123271/Catty-House/releases/download/v2.0/Tick-2.0.apk |
| 2.0 安装包（仓库内） | https://github.com/1232712327123271/Catty-House/raw/main/Tick-2.0.apk |
| Release v1.0 | https://github.com/1232712327123271/Catty-House/releases/tag/v1.0 |
| v1.0 直接下载 | https://github.com/1232712327123271/Catty-House/releases/download/v1.0/Tick-1.0.apk |

## 二、产物指纹

### 2.0（当前）

| 项 | 值 |
| --- | --- |
| 文件 | `Tick-2.0.apk` |
| 大小 | 156,518 字节 |
| SHA-256 | `c12ec6771e362e214fdd45f49f52252ae244f0584a6786c304243e0063f4dc38` |
| 版本 | `versionCode=2` / `versionName=2.0` |
| 签名 | `tick-release.jks`，alias `tick`（与 1.0 同一张证书，可覆盖安装） |
| 兼容 | minSdk 24 / targetSdk 34 / compileSdk 35 |

### 1.0（历史）

| 项 | 值 |
| --- | --- |
| 文件 | `Tick-1.0.apk`（仅存于 Release v1.0 资产） |
| 大小 | 49,960 字节 |
| SHA-256 | `eaca466ccfb0c6545837a629a9243a81be2ca04337ddeaa14113d0cff295da54` |
| 签名 | `CN=Tick, O=Tick, C=CN` |

## 三、执行过程（按时间顺序）

### 1.0

1. 本机 `git init -b main`，两次提交：`21d5c53` 源码与 APK、`29e29f4` README 补充发布步骤。
2. GitHub 设备码授权（OAuth Device Flow），首次 `public_repo` 范围无法看到已存在的私有仓库，改为 `repo` 范围重新授权。
3. 确认 `1232712327123271/Catty-House` 存在、为空、默认分支 `main`，按 REST API `PATCH /repos` 改为 public。
4. `git push -u origin main`，远端 `refs/heads/main` 指向 `29e29f4bd52230c4b82655018017776afc090037`。
5. `POST /repos/.../releases` 创建 `v1.0`（id 461328462）。
6. `POST uploads.github.com/.../assets?name=Tick-1.0.apk` 上传安装包，返回 `state=uploaded`、`size=49960`、digest 与本地一致。

### 2.0

1. 以工作区源码为准整体覆盖 `tick/`（`app/`、`test/`、`tools/`、`samples/`、`build.sh`、`test.sh`、`README.md`），新增 `tick/app/assets/pinyin.txt` 与 `tick/app/src/com/tick/app/Py.java`。
2. `tick/build.sh` 仅改一处适配仓库布局：`OUT="../Tick-2.0.apk"`；版本号 `VER_CODE=2`、`VER_NAME="2.0"`，`aapt2 link` 带 `-A app/assets` 把拼音表打进包。
3. 仓库根删除 `Tick-1.0.apk`，新增 `Tick-2.0.apk`。
4. `git push` 到 `main`：`5ca87cc..41199c4`，提交 `41199c4`。
5. `POST /repos/.../releases` 创建 `v2.0`（id 463551911，指向 `main`）。
6. `POST uploads.github.com/.../assets?name=Tick-2.0.apk` 上传，返回 `state=uploaded`、`size=156518`、`digest=sha256:c12ec6771e362e214fdd45f49f52252ae244f0584a6786c304243e0063f4dc38`，与本地一致。

## 四、复现与复核

```bash
git clone https://github.com/1232712327123271/Catty-House.git
cd Catty-House
sha256sum Tick-2.0.apk        # 应等于上面的 SHA-256
openssl dgst -sha256 Tick-2.0.apk   # Windows: certutil -hashfile Tick-2.0.apk SHA256
```

在仓库内重新打包并校验：

```bash
cd tick
bash build.sh
bash test.sh            # 151 项断言
node tools/verify_apk.js ../Tick-2.0.apk   # APK VERIFY: OK
```

提交历史：`git log --oneline`，标签：`git tag -l`。

## 五、注记

- 本机访问 GitHub 走 127.0.0.1:443 的本地代理，`hosts` 里 github 相关域名指向 127.0.0.1，因此 git 需要 `http.schannelCheckRevoke=false`；token 通过一次性 `http.extraheader` 传递，未写入 `.git/config`。
- `tick/toolchain/`、`tick/cache/`、`tick/build/`、`tick/tick-release.jks` 均被 `.gitignore` 排除，仓库只含源码、文档、示例与成品 APK。
