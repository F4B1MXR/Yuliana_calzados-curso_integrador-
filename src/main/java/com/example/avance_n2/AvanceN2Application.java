package com.example.avance_n2;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Punto de entrada de la aplicación Yuliana Calzados (Spring Boot). Activa las tareas programadas de mantenimiento.
 */
@SpringBootApplication
@EnableScheduling
public class AvanceN2Application {

	public static void main(String[] args) {
		SpringApplication.run(AvanceN2Application.class, args);
	}

}
