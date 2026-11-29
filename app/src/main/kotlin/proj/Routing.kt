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
            call.respond(PebbleContent("home.peb", emptyMap()))
        }

        get("/timetable"){
            call.respond(PebbleContent("timetable.peb",emptyMap()))
        }

    }
}