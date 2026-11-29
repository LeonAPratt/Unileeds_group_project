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


fun Application.configureRouting(databaseURL:String, clock: Clock){
    routing{
        staticResources("/static", "static")

        get("/"){
            val next_session = nextSession(databaseURL, LocalDateTime.now(clock))
            call.respond(PebbleContent("home.peb", if (next_session == null) emptyMap() else mapOf("session" to next_session)))
        }

        get("/timetable"){
            call.respond(PebbleContent("timetable.peb",emptyMap()))
        }

    }
}