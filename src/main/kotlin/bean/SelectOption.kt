package bean

data class SelectOption(
    val id: String,
    val text: String,
    var isSelected: Boolean = false
)
