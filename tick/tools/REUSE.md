# tools 脚本登记

| 脚本 | 用途 | 参数 | 示例 |
| --- | --- | --- | --- |
| `make_samples.js` | 生成 `samples/` 下四个示例名单（xlsx/csv/txt/只有姓名） | 无 | `node tools/make_samples.js` |
| `make_icons.js` | 生成 `app/res/mipmap-*/ic_launcher.png` 图标 | 无 | `node tools/make_icons.js` |
| `make_pinyin.js` | 把 pinyin-data 的 `U+XXXX: 读音` 原始表转成 `app/assets/pinyin.txt`（第 1 行字符表、第 2 行带调音节；多音字优先取带调读音） | `[输入] [输出]`，默认 `precondition/pinyin.txt` → `app/assets/pinyin.txt` | `node tools/make_pinyin.js precondition/pinyin.txt app/assets/pinyin.txt` |
| `verify_apk.js` | 解析 APK 中央目录：必需条目（含 `assets/pinyin.txt`）、v1 签名块、dex 内关键字符串探针 | `[apk]`，默认 `Tick-2.0.apk` | `node tools/verify_apk.js Tick-2.0.apk` |

拼音原始表来源：`https://raw.githubusercontent.com/mozillazg/pinyin-data/master/pinyin.txt`（v0.16.1，985,560 B）。重新生成资产的完整命令：

```bash
curl -sS -o precondition/pinyin.txt https://raw.githubusercontent.com/mozillazg/pinyin-data/master/pinyin.txt
node tools/make_pinyin.js
```
