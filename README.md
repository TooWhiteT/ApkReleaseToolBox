# ApkReleaseToolBox

## 简介说明

入职新公司发包流程需要，多个命令行复制粘贴嫌麻烦，学了Compose又技痒就诞生了这个产品，迭代至今支持使用**百度加固**命令行工具加固后下载加固包到本地，**apk签名**，以及集成**腾讯VasDolly**多渠道生成

## 界面预览

开启「自动传递」后，点击「启动流水线」即可依次完成 APK 加固、签名与验签、渠道包生成。截图中的配置和日志均为示例，点击图片可查看大图。

[![APK 加固页面，已开启自动传递，下方显示各步骤的运行日志](docs/screenshots/protection.png)](docs/screenshots/protection.png)

| APK 签名 | 渠道生成 |
| :---: | :---: |
| [![选择密钥库和签名版本，支持切换签名历史](docs/screenshots/signing.png)](docs/screenshots/signing.png) | [![勾选固定渠道并开启多线程生成渠道包](docs/screenshots/channels.png)](docs/screenshots/channels.png) |

## 用 GitHub Actions 下载安装包

1. 打开仓库的 [Actions](https://github.com/TooWhiteT/ApkReleaseToolBox/actions)，选择 **Windows MSI**（x64）或 **macOS DMG**（Apple Silicon）。
2. 点击 **Run workflow**，选择要打包的分支并运行。
3. 构建成功后打开本次运行，在 **Artifacts** 中直接下载 `.msi` 或 `.dmg`。

推送 `1.0.7` 或 `v1.0.7` 这种格式的版本标签会同时触发两个工作流。安装包版本取自 [build.gradle.kts](build.gradle.kts) 中的 `packageVersion`，打标签前请先更新该值。工作流只上传安装包到 Actions，不会自动发布 GitHub Release。

## 使用简介

### 加固配置项

* 需要加固的apk路径配置(支持拖拽获取文件路径)
* 百度加固脚本命令行下载后配置([命令行下载地址](https://apkprotect.baidu.com/doc#/apk-cl-instraction))
  * tips: ⚠️选择对应操作系统
* 百度加固的Akey 登录百度加固-控制台-帐户信息-个人中心 可获取Akey
* 百度加固的Skey 登录百度加固-控制台-帐户信息-个人中心 可获取Skey

### apk签名配置项

* 需要签名的apk路径配置(同上)
* 签名脚本路径配置(开发者可以直接配置sdk下载的build-tools中随便选个版本的apksigner即可，不是开发者需要下载build-tools并配置apksigner)
* KeyStrokeFile 密钥文件路径
* 填写密钥库密码、密钥别名（Alias）和密钥密码
* 签名算法版本勾选

#### 签名历史

* 单独签名或自动传递时，签名和验签都成功后，密钥库才会加入「签名历史」。失败不会覆盖已保存的密码。
* 点击密钥库文件右侧的「签名历史」即可切换文件、别名和两项密码。当前 APK、签名工具路径和签名版本保持不变。
* 密钥库改名、移动或复制后，重新选择、拖入或输入新路径即可按文件内容恢复记录。同一文件有多个别名时默认使用最近签名成功的别名，其他别名可从下拉列表选择。
* 历史文件 `~/.apk-release-toolbox/sign_history.json` 仅保存 SHA-256 文件指纹、路径和别名。密码保存在系统凭据库中，系统凭据库不可用时仅在当前运行期间记住密码。

### 多渠道配置项

* 基准包
* VallDolly的jar包下载([jar包](https://github.com/Tencent/VasDolly/tree/master/command/jar))
* 生成渠道类型选择(不同渠道所需配置不同可进行探索)
* FastMode、多线程支持 是否开启，开启勾选即可

#### 固定渠道

* 在「渠道生成 → 固定渠道 → 编辑渠道」中添加、删除或修改渠道。显示名称用于勾选，Value 是写入 APK 的值。悬停在渠道上可查看完整名称和 Value。
* 编辑后点击「保存」生效。「恢复默认」会在确认后将草稿还原为原有的 10 个渠道并清空勾选，保存前仍可取消。
* 勾选、全选和取消全选会自动保存到 `~/.apk-release-toolbox/fixed_channels.json`，无需先打包。首次使用时自动迁移旧版勾选记录。改名或修改 Value 保留勾选状态。
* 各渠道的 Value 必须唯一且非空，不能包含英文逗号、控制字符或路径分隔符。已开始的任务使用启动时选中的 Value。

### Other项

* 支持查看apk渠道
* 支持删除apk渠道 (方便直接对apk进行渠道编辑)
* 获取apk签名方式
* 菜单栏-是否开启自动传递(勾选后会进入流水线工作模式，固定从加固开始依次流转签名，再渠道)
  * tips: ⚠️开始之前记得把所需配置项配置好
