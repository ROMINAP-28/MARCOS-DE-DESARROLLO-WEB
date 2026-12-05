package com.gestionproyectos.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Activa las tareas programadas (Spring Scheduler) de la plataforma. */
@Configuration
@EnableScheduling
public class ProgramacionConfig {
}