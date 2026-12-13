# 南医随连 · NJMU Wi-Fi

面向南京医科大学 `NJMU_WLAN` 的非官方 Android 手动认证工具。连接校园无线网络后，打开应用，点一次「一键连接」。不常驻后台，不需要 Root，不使用无障碍服务。

## 快速开始

1. 用系统 WLAN 设置连接 `NJMU_WLAN`。手机提示网络暂时无法上网时，请保持连接。
2. 在首页点「运营商」，选择自己的认证服务。输入学号和校园网密码，点「保存账号」。
3. 点击「一键连接」。按需开启系统定位并允许使用期间的精确位置权限，用于识别 Wi-Fi 名称。无需关闭移动数据。
4. 「校园 Wi-Fi 已联网」表示无需认证。「认证成功，校园 Wi-Fi 可上网」表示已提交认证且外网检测通过。

## 认证服务

| 选项 | 自动添加的后缀 |
| --- | --- |
| 中国移动 | `@cmcc` |
| 中国联通 | `@cucc` |
| 中国电信 | `@ctcc` |
| 校园网 | `@internet` |

只需输入学号。也可输入与当前选项一致的完整账号，应用不会重复添加后缀。默认选择中国移动，升级自移动单运营商版本时保留原有账号。应用只保存一组凭据。切换选项会沿用这组凭据，在下次需要认证时生效，不会注销已连接的会话。若密码不同，请在「管理账号」中更新。

## 隐私及限制

- 只在点击后发起检测。北京时间 00:00–05:00 暂停认证，两次提交至少间隔 90 秒。无后台监听、定时任务和开机运行。
- 使用 Wi-Fi 对应的网络连接发起请求。外网探测访问 Microsoft 和 Cloudflare。必要时使用不携带凭据的 HTTP 请求探测微软连接检测地址，并限制跳转范围。
- 登录只向学校的 `https://captiveportal-login.njmu.edu.cn/auth/index.html/u` 提交，使用系统 TLS 校验。提交后还会验证外网，单独收到 HTTP 200 不代表认证成功。
- 使用 Android Keystore 密钥和 AES-GCM 加密保存账号、密码。运营商选项、最近检测结果及上次提交时间保存在应用私有目录。点「管理账号 → 清除账号」可清除本地记录，不会注销校方会话。
- 不采集定位坐标，不集成广告或统计 SDK。仅限本人获授权的校园网账号使用，请遵守学校联网规定。
- 「未确认认证页」时请检查手机是否仍连接目标 Wi-Fi，必要时使用学校原始登录页。反馈问题请仅提供机型、系统版本、运营商和状态文字，不要上传密码、完整网址或抓包。

## 兼容性与验证

最低 Android 8.0（API 26），目标 API 33。旧版中国移动流程已在 HarmonyOS 4.3 手机上验证。1.2 的四种后缀均已进行离线表单测试，新增服务尚待对应账号实测。未针对 HarmonyOS NEXT 开发。

## Windows 构建

准备 JDK 17、Android SDK Platform 34 和 Windows Build Tools 34.0.0。确保 java、javac、jar、keytool 在 PATH 下。建议使用仅含该版本的 SDK 目录，脚本会递归查找工具。项目不依赖 Gradle 或第三方库。

在项目根目录用 PowerShell 执行以下命令，并将路径替换为本地 SDK 目录。

```powershell
.\build.ps1 -SdkRoot 'C:\Android\sdk34'
```

构建时先运行本地测试，再编译、对齐、签名并验证 APK。输出文件为 `NJMU-WiFi-1.2.apk`。首次构建默认在仓库上一级的 `private-njmu-key` 创建本地签名密钥，默认密码使用 Windows 当前账户保护。请妥善备份签名资料，切勿提交。用不同签名自行构建的 APK 无法直接覆盖发布版。

仅运行离线测试时可执行以下命令。

```powershell
New-Item -ItemType Directory -Force out | Out-Null
javac -encoding UTF-8 -d out src/local/njmu/wifi/Provider.java src/local/njmu/wifi/Policy.java tests/PolicyTest.java
java -cp out local.njmu.wifi.PolicyTest
```
