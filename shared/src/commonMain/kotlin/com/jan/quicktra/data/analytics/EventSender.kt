package com.jan.quicktra.data.analytics

/** An event with everything that is sent along. */
data class TrackedEvent(
    val name: String,
    val timestampMillis: Long,
    val properties: Map<String, Any?>,
)

fun interface EventSender {
    fun send(event: TrackedEvent)
}

/** For debug builds. */
class PrintingEventSender : EventSender {
    override fun send(event: TrackedEvent) = println("Analytics: ${event.name} ${event.properties}")
}
