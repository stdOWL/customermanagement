package com.allica.customermanagement

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication

/**
 * Spring Boot application entry point for the Customer Management service.
 */
@SpringBootApplication
class CustomermanagementApplication

/**
 * Boots the Customer Management Spring application.
 */
fun main(args: Array<String>) {
	runApplication<CustomermanagementApplication>(*args)
}
