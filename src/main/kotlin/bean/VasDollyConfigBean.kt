package bean

import kotlinx.serialization.Serializable

// 多渠道打包信息
@Serializable
data class VasDollyConfigBean(

    /**
     * 基准包路径
     */
    var baseApkPath: String? = null,

    /**
     * VasDolly 命令行工具路径
     */
    var vasDollyJarPath: String? = null,

    /**
     * 生成模式
     * 0 - 默认 单个渠道
     * 1 - 多个渠道 字符串拼接
     * 2 - 多个渠道 文件格式
     * 3 - 多个渠道 勾选
     */
    var mode: Int = 0,

    /**
     * 单个渠道
     */
    var singleChannelName: String? = null,

    /**
     * 多个渠道-字符串,拼接
     */
    var channelArrays: List<String>? = null,

    /**
     * 多个渠道-文件格式 channel.txt
     */
    var channelFilePath: String? = null,

    /**
     * 仅在首次初始化固定渠道时读取旧版勾选值。
     */
    var checkChannels: List<String>? = null,

    /**
     * 多渠道打包开启多线程
     * -mtc
     */
    var isMultiThreaded: Boolean = false,

    /**
     * 是否开启FastMode, 生成渠道包时不进行强校验，速度可提升10倍以上
     * -f
     */
    var isFastMode: Boolean = false,
)
