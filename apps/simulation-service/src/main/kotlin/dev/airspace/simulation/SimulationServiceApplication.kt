package dev.airspace.simulation

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication


@SpringBootApplication
class SimulationServiceApplication

fun main(args: Array<String>) {
    runApplication<SimulationServiceApplication>(*args)
}
