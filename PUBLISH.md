# 发布记录

Tick 的公开仓库与安装包，全部信息可逐项复核。

## 一、地址

| 项目 | 地址 |
| --- | --- |
| 仓库（public） | https://github.com/1232712327123271/Catty-House |
| Release v1.0 | https://github.com/1232712327123271/Catty-House/releases/tag/v1.0 |
| 直接下载 APK | https://github.com/1232712327123271/Catty-House/releases/download/v1.0/Tick-1.0.apk |

## 二、产物指纹

| 项 | 值 |
| --- | --- |
| 文件 | `Tick-1.0.apk` |
| 大小 | 49,960 字节 |
| SHA-256 | `eaca466ccfb0c6545837a629a9243a81be2ca04337ddeaa14113d0cff295da54` |
| 签名 | `CN=Tick, O=Tick, C=CN`（apksigner verify 通过） |
| 兼容 | minSdk 24 / targetSdk 34 / compileSdk 35 |

GitHub 侧对上传资产的 digest 为 `sha256:eaca466ccfb0c6545837a629a9243a81be2ca04337ddeaa14113d0cff295da54`，与本机 `sha256sum Tick-1.0.apk` 一致。

## 三、执行过程（按时间顺序）

1. 本机 `git init -b main`，两次提交：`21d5c53` 源码与 APK、`29e29f4` README 补充发布步骤。
2. GitHub 设备码授权（OAuth Device Flow），首次 `public_repo` 范围无法看到已存在的私有仓库，改为 `repo` 范围重新授权。
3. 确认 `1232712327123271/Catty-House` 存在、为空、默认分支 `main`，按 REST API `PATCH /repos` 改为 public。
4. `git push -u origin main`，远端 `refs/heads/main` 指向 `29e29f4bd52230c4b82655018017776afc090037`。
5. `POST /repos/.../releases` 创建 `v1.0`（id 461328462）。
6. `POST uploads.github.com/.../assets?name=Tick-1.0.apk` 上传安装包，返回 `state=uploaded`、`size=49960`、digest 与本地一致。

## 四、复现与复核

```bash
git clone https://github.com/1232712327123271/Catty-House.git
cd Catty-House
sha256sum Tick-1.0.apk        # 应等于上面的 SHA-256
openssl dgst -sha256 Tick-1.0.apk   # Windows: certutil -hashfile Tick-1.0.apk SHA256
```

提交历史：`git log --oneline`，标签：`git tag -l`。

## 五、注记

- 本机访问 GitHub 走 127.0.0.1:443 的本地代理，`hosts` 里 github 相关域名指向 127.0.0.1，因此 git 需要 `http.schannelCheckRevoke=false`；token 通过一次性 `http.extraheader` 传递，未写入 `.git/config`。
- `tick/toolchain/`、`tick/cache/`、`tick/build/`、`tick/tick-release.jks` 均被 `.gitignore` 排除，仓库只含源码、文档、示例与成品 APK。