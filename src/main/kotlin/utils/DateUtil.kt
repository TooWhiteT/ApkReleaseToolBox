package utils

import java.text.SimpleDateFormat
import java.util.Date

fun Long.formatDate(format: String = "yyyy-MM-dd HH:mm:ss | SSS"): String {
    return SimpleDateFormat(format).format(Date(this))
}