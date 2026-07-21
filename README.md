# ApkReleaseToolBox

## 简介说明

入职新公司发包流程需要，多个命令行复制粘贴嫌麻烦，学了Compose又技痒就诞生了这个产品，迭代至今支持使用**百度加固**命令行工具加固后下载加固包到本地，**apk签名**，以及集成**腾讯VasDolly**多渠道生成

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
* StrokePassword、 KeyAlias、 KeyPassword (有持久化保存，只要执行过就会记录上一次运行的配置信息)
* 签名算法版本勾选

### 多渠道配置项

* 基准包
* VallDolly的jar包下载([jar包](https://github.com/Tencent/VasDolly/tree/master/command/jar))
* 生成渠道类型选择(不同渠道所需配置不同可进行探索)
* FastMode、多线程支持 是否开启，开启勾选即可

### Other项

* 支持查看apk渠道
* 支持删除apk渠道 (方便直接对apk进行渠道编辑)
* 获取apk签名方式
* 菜单栏-是否开启自动传递(勾选后会进入流水线工作模式，固定从加固开始依次流转签名，再渠道)
  * tips: ⚠️开始之前记得把所需配置项配置好
