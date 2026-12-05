package proj

import io.ktor.http.HttpStatusCode
import io.ktor.server.application.*
import io.ktor.server.pebble.*
import io.ktor.server.plugins.statuspages.*
import io.pebbletemplates.pebble.loader.ClasspathLoader
import java.time.Clock
import java.time.LocalDate
import java.time.LocalDateTime

import java.time.ZoneId

fun main(args: Array<String>) {
    io.ktor.server.netty.EngineMain.main(args)
}

fun Application.module() {
    val databaseUrl = environment.config.property("database.url").getString()
    val clock = Clock.system(ZoneId.of("Europe/London"))
    //val zone = ZoneId.of("Europe/London")
    //val clock = Clock.fixed(
    //    LocalDateTime.of(2026, 12, 7, 10, 5)
    //    .atZone(zone)
    //    .toInstant(),
    //    zone
    //)
    initialiseDatabase(databaseUrl, LocalDate.now(clock))
    configureApplication(databaseUrl, clock)
}

fun Application.configureApplication(databaseUrl: String, clock: Clock) {
    configureTemplates()
    install(StatusPages) {
        exception<Exception> { call, error ->
            this@configureApplication.log.error("Unable to process request", error)
            call.response.status(HttpStatusCode.InternalServerError)
            call.respondTemplate("error.peb", mapOf("message" to
                "We could not complete your request. Please try again."))
        }
        status(HttpStatusCode.NotFound) { call, _ ->
            call.respondTemplate("error.peb", mapOf("message" to "Page not found."))
        }
    }
    configureRouting(databaseUrl, clock)
}

fun Application.configureTemplates(){
    install(Pebble){
        loader(
            ClasspathLoader().apply{
                prefix="templates"
            }
        )
    }
}
