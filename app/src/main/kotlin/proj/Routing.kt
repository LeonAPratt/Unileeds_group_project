package proj

import io.ktor.http.HttpStatusCode
import io.ktor.server.application.*
import io.ktor.server.http.content.*
import io.ktor.server.pebble.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*

import java.time.Clock
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeParseException

data class TimeTableDay(val date:String, val name:String, val sessions: List<TeachingSession>)

fun GetAttendanceData(url:String, now:LocalDateTime): Pair< List<TeachingSession>, List<CheckInSession>>{
    val sessions = getPreviousSessions(url, now)
    val checkins = getCheckIns(url).reversed()
    return Pair(sessions, checkins)
}

fun Application.configureRouting(databaseURL:String, clock: Clock){
    routing{
        staticResources("/static", "static")
        notificationRoutes(databaseURL, clock)

        get("/"){
            val next_session = nextSession(databaseURL, LocalDateTime.now(clock))
            call.respond(PebbleContent("home.peb", if (next_session == null) emptyMap() else mapOf("session" to next_session)))
        }

        get("/timetable"){
            val supplied_week = call.queryParameters["week"]
            val selectedDate = if(supplied_week == null){
                LocalDate.now(clock)
            }else{
                LocalDate.parse(supplied_week)
            }

            val monday = mondayOf(selectedDate)
            
            val sessions = getWeek(databaseURL, monday)
            val days = (0..4L).map { offset ->
                val date = monday.plusDays(offset)
                TimeTableDay(date.toString(), date.dayOfWeek.toString().lowercase().replaceFirstChar {it.titlecase()}, sessions.filter {it.date == date.toString()})
                }
            
            call.respond(PebbleContent("timetable.peb", mapOf("days" to days, "week" to monday.toString(), "weekEnd" to monday.plusDays(4).toString(), "previousWeek" to monday.minusWeeks(1).toString(), "nextWeek" to monday.plusWeeks(1).toString(), "empty" to sessions.isEmpty())))
        }

        get("/attendance"){
            val (sessions, checkins) = GetAttendanceData(databaseURL, LocalDateTime.now(clock))
            call.respond(PebbleContent("attendance.peb", mapOf("checkins" to checkins, "sessions" to sessions)))
        }

        get("/checkin"){
            call.respond(PebbleContent("checkin.peb", emptyMap()))
        }

        post("/checkin"){
            val parameters = call.receiveParameters()
            val response = check_in(databaseURL, parameters["code"] ?: "", LocalDateTime.now(clock))
            if (response == "Attendance recorded successfully."){
                val (sessions, checkins) = GetAttendanceData(databaseURL, LocalDateTime.now(clock))
                call.respond(PebbleContent("attendance.peb", mapOf("checkins" to checkins, "sessions" to sessions)))
            }
            else{
                call.respond(PebbleContent("checkin.peb", mapOf("response" to response)))
            }
        }


    }
}