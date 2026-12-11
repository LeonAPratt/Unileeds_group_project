package proj

import java.sql.Connection
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.UUID

data class Notification(
    val id: Int,
    val title: String,
    val message: String,
    val createdAt: String,
    val read: Boolean
)

// A browser identifier for the prototype, not an authenticated user account.
fun validNotificationUserId(value: String?): String? {
    if (value == null) return null
    return try {
        UUID.fromString(value).toString().takeIf { it.equals(value, ignoreCase = true) }
    } catch (_: IllegalArgumentException) {
        null
    }
}

fun initialiseNotifications(db: Connection) {
    db.createStatement().use { statement ->
        statement.executeUpdate("""
            CREATE TABLE IF NOT EXISTS notifications (
                id INTEGER PRIMARY KEY,
                user_id TEXT NOT NULL,
                event_key TEXT NOT NULL,
                title TEXT NOT NULL,
                message TEXT NOT NULL,
                created_at TEXT NOT NULL,
                is_read INTEGER NOT NULL DEFAULT 0 CHECK (is_read IN (0, 1)),
                UNIQUE (user_id, event_key)
            )
        """.trimIndent())
    }
}

private fun insertNotification(
    db: Connection, userId: String, eventKey: String,
    title: String, message: String, now: LocalDateTime
) {
    db.prepareStatement("""
        INSERT INTO notifications (user_id, event_key, title, message, created_at)
        VALUES (?, ?, ?, ?, ?)
        ON CONFLICT (user_id, event_key) DO NOTHING
    """.trimIndent()).use { statement ->
        statement.setString(1, userId)
        statement.setString(2, eventKey)
        statement.setString(3, title)
        statement.setString(4, message)
        statement.setString(5, now.format(DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm:ss")))
        statement.executeUpdate()
    }
}

fun refreshNotifications(url: String, userId: String, now: LocalDateTime): List<Notification> {
    val session = nextSession(url, now)
    return openDatabase(url).use { db ->
        insertNotification(db, userId, "welcome", "Welcome to UniLeeds",
            "Your timetable reminders will appear in the notification centre.", now)
        if (session != null) {
            insertNotification(db, userId,
                "session:${session.id}:${session.date}:${session.startTime}",
                "Teaching session reminder",
                "${session.moduleName} (${session.moduleCode}) — ${session.date}, " +
                    "${session.startTime} - ${session.endTime}, ${session.location}.", now)
        }
        db.prepareStatement("""
            SELECT id, title, message, created_at, is_read FROM notifications
            WHERE user_id = ? ORDER BY created_at DESC, id DESC
        """.trimIndent()).use { statement ->
            statement.setString(1, userId)
            statement.executeQuery().use { results ->
                buildList {
                    while (results.next()) {
                        add(Notification(results.getInt("id"), results.getString("title"),
                            results.getString("message"), results.getString("created_at"),
                            results.getInt("is_read") != 0))
                    }
                }
            }
        }
    }
}

fun markNotificationRead(url: String, userId: String, id: Int): Boolean =
    openDatabase(url).use { db ->
        db.prepareStatement("""
            UPDATE notifications SET is_read = 1
            WHERE id = ? AND user_id = ? AND is_read = 0
        """.trimIndent()).use { statement ->
            statement.setInt(1, id)
            statement.setString(2, userId)
            statement.executeUpdate() == 1
        }
    }
