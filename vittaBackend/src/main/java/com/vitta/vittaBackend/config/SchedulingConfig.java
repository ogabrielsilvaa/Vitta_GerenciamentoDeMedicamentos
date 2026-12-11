package com.vitta.vittaBackend.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Liga as tarefas agendadas (ex.: limpeza diária dos refresh tokens). */
@Configuration
@EnableScheduling
public class SchedulingConfig {
}
