package com.mesatech.catalogo.kafka;

import org.springframework.kafka.support.KafkaUtils;
import com.mesatech.catalogo.kafka.PrioridadEventos.PrioridadRenombrada;
import com.mesatech.catalogo.service.RevisionPrioridadService;
import jakarta.validation.Valid;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

import static com.mesatech.catalogo.kafka.OperacionLog.campos;

@Component
public class PrioridadListener {

    private final RevisionPrioridadService service;
    private final OperacionLog operacionLog;

    public PrioridadListener(RevisionPrioridadService service, OperacionLog operacionLog) {
        this.service = service;
        this.operacionLog = operacionLog;
    }

    @KafkaListener(topics = "${app.kafka.topics.prioridad-renombrada}", groupId = "${app.kafka.groups.revision}",
            concurrency = "${app.kafka.concurrency:3}", clientIdPrefix = "revision")
    public void alRenombrarPrioridad(@Valid @Payload PrioridadRenombrada ev,
                                     @Header(KafkaHeaders.RECEIVED_TOPIC) String topico,
                                     @Header(KafkaHeaders.RECEIVED_PARTITION) int particion,
                                     @Header(KafkaHeaders.OFFSET) long offset,
                                     @Header(KafkaHeaders.RECEIVED_KEY) String key) {
        String resultado = service.procesar(ev, topico, particion, offset, key);
        operacionLog.info(campos("evento", "CONSUMO", "grupo", String.valueOf(KafkaUtils.getConsumerGroupId()), "topico", topico,
                "particion", particion, "offset", offset, "key", key, "eventId", ev.eventId(),
                "resultado", resultado == null ? "DUPLICADO_IGNORADO" : "PROCESADO", "decision", resultado));
    }
}