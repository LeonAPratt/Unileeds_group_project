package proj

import java.nio.file.Files
import java.time.LocalDateTime
import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class NotificationsTest {
    private val now = LocalDateTime.of(2026, 12, 7, 8, 0)

    private fun withDatabase(seed: Boolean = true, test: (String) -> Unit) {
        val file = Files.createTempFile("unileeds-notifications-", ".db")
        try {
            val url = "jdbc:sqlite:$file"
            initialiseDatabase(url, now.toLocalDate(), seedDemo = seed)
            test(url)
        } finally {
            Files.deleteIfExists(file)
        }
    }

    @Test
    fun `valid UUID is retained and malformed UUID is rejected`() {
        val id = UUID.randomUUID().toString()
        assertEquals(id, validNotificationUserId(id))
        assertNull(validNotificationUserId("not-a-uuid"))
        assertNull(validNotificationUserId(null))
        assertNull(validNotificationUserId("1-1-1-1-1"))
    }

    @Test
    fun `refresh creates welcome and session reminder without duplicates`() = withDatabase { url ->
        val user = UUID.randomUUID().toString()
        val first = refreshNotifications(url, user, now)
        assertEquals(2, first.size)
        assertTrue(first.any { it.title == "Teaching session reminder" })
        assertEquals(first, refreshNotifications(url, user, now))
    }

    @Test
    fun `users are isolated and read state persists`() = withDatabase { url ->
        val firstUser = UUID.randomUUID().toString()
        val secondUser = UUID.randomUUID().toString()
        val first = refreshNotifications(url, firstUser, now).first()
        val second = refreshNotifications(url, secondUser, now)
        assertFalse(second.any { it.id == first.id })
        assertFalse(markNotificationRead(url, secondUser, first.id))
        assertTrue(markNotificationRead(url, firstUser, first.id))
        assertFalse(markNotificationRead(url, firstUser, first.id))
        assertTrue(refreshNotifications(url, firstUser, now).first { it.id == first.id }.read)
        assertTrue(refreshNotifications(url, secondUser, now).none { it.read })
    }

    @Test
    fun `no scheduled session still shows welcome`() = withDatabase(seed = false) { url ->
        val items = refreshNotifications(url, UUID.randomUUID().toString(), now)
        assertEquals(listOf("Welcome to UniLeeds"), items.map { it.title })
    }

    @Test
    fun `a different upcoming session creates a new reminder`() = withDatabase { url ->
        val user = UUID.randomUUID().toString()
        refreshNotifications(url, user, now)
        val later = refreshNotifications(url, user, now.plusHours(1).plusMinutes(1))
        assertEquals(3, later.size)
        assertEquals(2, later.count { it.title == "Teaching session reminder" })
    }
}
