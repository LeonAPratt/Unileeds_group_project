package proj

import java.sql.DriverManager
import java.sql.ResultSet

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters


data class TeachingSession(
    val id:Int,
    val moduleCode:String,
    val moduleName:String,
    val date:String,
    val startTime:String,
    val endTime:String,
    val location:String,
    val checked_in:Boolean
)

data class CheckInSession(
    val id:Int,
    val session_id:Int,
    val time:String
)

fun mondayOf(date: LocalDate): LocalDate =
    date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

fun openDatabase(url:String,) = DriverManager.getConnection(url).apply {
    createStatement().use {it.executeUpdate("PRAGMA foreign_keys = ON")}
}

fun initialiseDatabase(url: String, today: LocalDate, seedDemo: Boolean = true) {
    openDatabase(url).use { db ->
        db.createStatement().use { statement ->
            statement.executeUpdate("""
                CREATE TABLE IF NOT EXISTS sessions (
                    id INTEGER PRIMARY KEY,
                    module_code TEXT NOT NULL,
                    module_name TEXT NOT NULL,
                    date TEXT NOT NULL,
                    start_time TEXT NOT NULL,
                    end_time TEXT NOT NULL,
                    location TEXT NOT NULL,
                    attendance_code TEXT NOT NULL,
                    checked_in BOOL DEFAULT 0
                )
            """.trimIndent())
            statement.executeUpdate("""
                CREATE TABLE IF NOT EXISTS attendance (
                    id INTEGER PRIMARY KEY,
                    session_id INTEGER NOT NULL UNIQUE REFERENCES sessions(id),
                    time TEXT NOT NULL
                )
            """.trimIndent())
        }
        initialiseNotifications(db)
        val empty = db.createStatement().use { statement ->
            statement.executeQuery("SELECT COUNT(*) FROM sessions").use {
                it.next()
                it.getInt(1) == 0
            }
        }
        if (seedDemo && empty) {
            db.autoCommit = false
            try {
                db.prepareStatement("""
                    INSERT INTO sessions
                    (module_code, module_name, date, start_time, end_time, location, attendance_code, checked_in)
                    VALUES (?, ?, ?, ?, ?, ?, ?,?)
                """.trimIndent()).use { statement ->
                    for (week in 0..2) {
                        val monday = mondayOf(today).plusWeeks(week.toLong())
                        val rows = listOf(
                            listOf("COMP2850", "Software Engineering", monday.toString(), "10:00", "11:00", "William Bragg Computing UG teaching lab (2.05)", "WG205","0"),
                            listOf("COMP2860", "Beyond the Core", monday.plusDays(1).toString(), "13:00", "15:00", "Chemistry LTA A (2.15)", "C215","0"),
                            listOf("COMP2870", "Theoret Found of Comp Sci II", monday.plusDays(0).toString(), "09:00", "10:00", "EC Stoner SR (7.78)", "EC778","0")
                        )
                        for (row in rows) {
                            row.forEachIndexed { index, value -> statement.setString(index + 1, value) }
                            statement.executeUpdate()
                        }
                    }
                }
                db.commit()
            } catch (error: Exception) {
                db.rollback()
                throw error
            }
        }
    }
}

private fun ResultSet.makeSession() = TeachingSession(
    getInt("id"), getString("module_code"), getString("module_name"), getString("date"), getString("start_time"), getString("end_time"), getString("location"), getBoolean("checked_in")
)

private fun ResultSet.makeCheckin() = CheckInSession(
    getInt("id"), getInt("session_id"), getString("time")
)


fun check_in(url:String, code:String, now:LocalDateTime):String{
    if (code.isBlank()) return "Please enter a valid attendance code"
    openDatabase(url).use {db -> 
    
        val sessionId = db.prepareStatement("""
            SELECT id FROM sessions WHERE attendance_code = ? AND date = ? AND start_time < ? AND end_time > ?
        """.trimIndent()).use() {statement ->
            statement.setString(1, code)
            statement.setString(2, now.toLocalDate().toString())
            statement.setString(3, now.toLocalTime().format(DateTimeFormatter.ofPattern("HH:mm:ss")))
            statement.setString(4, now.toLocalTime().format(DateTimeFormatter.ofPattern("HH:mm:ss")))
            statement.executeQuery().use {if (it.next()) it.getInt("id") else null}
        }
        if (sessionId == null) return "No active session matches that code."
        db.prepareStatement("""
        INSERT INTO attendance (session_id, time) VALUES (?, ?)
        """.trimIndent()).use {statement ->
            statement.setInt(1,sessionId)
            statement.setString(2, now.toLocalTime().format(DateTimeFormatter.ofPattern("HH:mm:ss")))
            if (statement.executeUpdate() == 1){
                db.prepareStatement("""
                UPDATE sessions SET checked_in = TRUE WHERE id = ?
                """.trimIndent()).use{ statement ->
                    statement.setInt(1, sessionId)
                    if (statement.executeUpdate() == 1) return "Attendance recorded successfully."
                    else return "Error while checking in"
                }
            }
            else {return "You have already checked in to this session."}
        }
    }
}

fun nextSession(url:String, now:LocalDateTime): TeachingSession?=
    openDatabase(url).use {db -> 
    
    db.prepareStatement("""
    SELECT * FROM sessions WHERE date > ? OR (date = ? AND end_time || ':00' >= ?)
    ORDER BY date, start_time, id LIMIT 1;
    """.trimIndent()).use() {statement ->
        statement.setString(1, now.toLocalDate().toString())
        statement.setString(2, now.toLocalDate().toString())
        statement.setString(3, now.toLocalTime().format(DateTimeFormatter.ofPattern("HH:mm:ss")))
        statement.executeQuery().use {if (it.next()) it.makeSession() else null}

    }
    }

fun getWeek(url:String, monday:LocalDate): List<TeachingSession> = 
    openDatabase(url).use {db ->
    db.prepareStatement(""" 
    SELECT * FROM sessions WHERE date >= ? AND date < ? ORDER BY date, start_time, id;
    """).use() { statement ->
        statement.setString(1, monday.toString())
        statement.setString(2, monday.plusWeeks(1).toString())
        statement.executeQuery().use {results ->
            buildList {while (results.next()) add(results.makeSession())}
        }
    }
    
    }

fun getPreviousSessions(url: String, now:LocalDateTime): List<TeachingSession> = 
    openDatabase(url).use {db ->
        db.prepareStatement("""
        SELECT * FROM sessions WHERE date < ? OR (date = ? AND start_time || ':00' <= ?)
        """.trimIndent()).use() {statement ->
            statement.setString(1, now.toLocalDate().toString())
            statement.setString(2, now.toLocalDate().toString())
            statement.setString(3, now.toLocalTime().format(DateTimeFormatter.ofPattern("HH:mm:ss")))
            statement.executeQuery().use {results ->
            buildList {while (results.next()) add(results.makeSession())}
        }
        }
    }

fun getCheckIns(url:String): List<CheckInSession> = 
    openDatabase(url).use {db ->
        db.prepareStatement("""
        SELECT * FROM attendance
        """.trimIndent()).use() {statement ->
            statement.executeQuery().use {results ->
            buildList {while (results.next()) add(results.makeCheckin())}
        }}
    }