package com.mesatech.catalogo.kafka;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

/** Crea (si no existen) el topico de Catalogo con exactamente 3 particiones y su topico de rechazo .DLT. */
@Configuration
public class KafkaTopicsConfig {

    private static NewTopic topico(String nombre) {
        return TopicBuilder.name(nombre).partitions(3).replicas(1).build();
    }

    @Bean
    NewTopic prioridadRenombrada(@Value("${app.kafka.topics.prioridad-renombrada}") String t) { return topico(t); }

    @Bean
    NewTopic prioridadRenombradaDlt(@Value("${app.kafka.topics.prioridad-renombrada}") String t) { return topico(t + ".DLT"); }
}
