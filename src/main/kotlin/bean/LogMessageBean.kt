package bean

import kotlin.random.Random

data class LogMessageBean(val message: String) {
    val timestamp: Long
        get() {
            val res = Random.nextLong(-255L, 255L)
            return System.currentTimeMillis() + res
        }
}
