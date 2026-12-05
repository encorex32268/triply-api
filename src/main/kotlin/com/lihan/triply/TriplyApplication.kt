package com.lihan.triply

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.context.properties.ConfigurationPropertiesScan
import org.springframework.boot.runApplication

@SpringBootApplication
@ConfigurationPropertiesScan
class TriplyApplication

fun main(args: Array<String>) {
	runApplication<TriplyApplication>(*args)
}
