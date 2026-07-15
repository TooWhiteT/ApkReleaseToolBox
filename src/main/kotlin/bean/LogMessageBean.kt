package bean

import java.util.concurrent.atomic.AtomicLong

data class LogMessageBean(
    val message: String,
    val timestamp: Long = System.currentTimeMillis(),
    val id: Long = nextId()
) {
    companion object {
        private val idGenerator = AtomicLong(0L)

        private fun nextId(): Long = idGenerator.incrementAndGet()
    }
}
