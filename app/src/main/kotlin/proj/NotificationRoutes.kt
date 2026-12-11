package proj

import io.ktor.server.application.*
import io.ktor.server.pebble.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import java.time.Clock
import java.time.LocalDateTime
import java.util.UUID

private const val notificationCookie = "unileeds_notification_user"

private fun notificationUser(call: ApplicationCall): String {
    validNotificationUserId(call.request.cookies[notificationCookie])?.let { return it }
    val id = UUID.randomUUID().toString()
    call.response.cookies.append(
        name = notificationCookie, value = id, path = "/",
        maxAge = 31536000, httpOnly = true,
        extensions = mapOf("SameSite" to "Lax")
    )
    return id
}

fun Route.notificationRoutes(databaseURL: String, clock: Clock) {
    get("/notifications") {
        val userId = notificationUser(call)
        val items = refreshNotifications(databaseURL, userId, LocalDateTime.now(clock))
        call.respond(PebbleContent("notifications.peb", mapOf(
            "notifications" to items,
            "unreadCount" to items.count { !it.read },
            "empty" to items.isEmpty()
        )))
    }
    post("/notifications/{id}/read") {
        // Only update a notification belonging to this browser's UUID.
        val userId = validNotificationUserId(call.request.cookies[notificationCookie])
        val id = call.parameters["id"]?.toIntOrNull()
        if (userId != null && id != null && id > 0) {
            markNotificationRead(databaseURL, userId, id)
        }
        call.respondRedirect("/notifications")
    }
}
