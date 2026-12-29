package bean

import kotlinx.serialization.Serializable

/** id 仅用于识别同一行，只有 value 会传给 VasDolly。 */
@Serializable
data class FixedChannelBean(
    val id: String,
    val name: String,
    val value: String,
    val isSelected: Boolean = false
) {
    companion object {
        val defaults = listOf(
            FixedChannelBean("official", "官方", "bg_and_guanwang"),
            FixedChannelBean("360", "360", "bg_and_360"),
            FixedChannelBean("baidu", "百度", "bg_and_baidu"),
            FixedChannelBean("honor", "荣耀", "bg_and_honor"),
            FixedChannelBean("huawei", "华为", "bg_and_huawei"),
            FixedChannelBean("oppo", "OPPO", "bg_and_oppo"),
            FixedChannelBean("vivo", "VIVO", "bg_and_vivo"),
            FixedChannelBean("xiaomi", "小米", "bg_and_xiaomi"),
            FixedChannelBean("yingyongbao", "应用宝", "bg_and_yingyongbao"),
            FixedChannelBean("douyin", "抖音", "bg_and_douyin")
        )
    }
}

data class ChannelInputError(val index: Int, val message: String)

fun List<FixedChannelBean>.inputError(): ChannelInputError? {
    val values = mutableSetOf<String>()
    val ids = mutableSetOf<String>()
    forEachIndexed { index, channel ->
        val value = channel.value.trim()
        val reason = when {
            channel.id.isBlank() || !ids.add(channel.id) -> "渠道 ID 为空或重复"
            channel.name.isBlank() -> "显示名称不能为空"
            value.isEmpty() -> "渠道 Value 不能为空"
            channel.value.any { it == ',' || it.isISOControl() } -> "渠道 Value 不能包含英文逗号、换行或控制字符"
            // VasDolly 也会把渠道值用作输出 APK 的文件名前缀。
            '/' in value || '\\' in value -> "渠道 Value 不能包含路径分隔符"
            !values.add(value) -> "渠道 Value 重复"
            else -> null
        }
        if (reason != null) return ChannelInputError(index, "第 ${index + 1} 行$reason")
    }
    return null
}
