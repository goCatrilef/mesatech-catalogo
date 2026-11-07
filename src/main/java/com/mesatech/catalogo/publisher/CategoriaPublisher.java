package com.mesatech.catalogo.publisher;

import com.mesatech.catalogo.dto.Dtos.EventoCategoria;
import com.mesatech.catalogo.model.Categoria;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * Publica el evento "categoria creada" en el exchange direct de RabbitMQ.
 * Espera dos senales del broker antes de dar el envio por aceptado:
 *  - confirm (ack): el broker recibio el mensaje.
 *  - return: el mensaje NO se pudo enrutar a ninguna cola (mandatory=true).
 * Ninguna de las dos prueba que el consumidor ya lo guardo en su RDS.
 */
@Component
public class CategoriaPublisher {

    private static final Logger log = LoggerFactory.getLogger(CategoriaPublisher.class);
    public static final String TIPO_EVENTO = "CATEGORIA_CREADA";

    private final RabbitTemplate rabbitTemplate;
    private final String exchange;
    private final String routingKey;
    private final long confirmTimeoutSeconds;

    public CategoriaPublisher(
            RabbitTemplate rabbitTemplate,
            @Value("${app.rabbitmq.exchange}") String exchange,
            @Value("${app.rabbitmq.routing-key}") String routingKey,
            @Value("${app.rabbitmq.confirm-timeout-seconds:10}") long confirmTimeoutSeconds) {
        this.rabbitTemplate = rabbitTemplate;
        this.exchange = exchange;
        this.routingKey = routingKey;
        this.confirmTimeoutSeconds = confirmTimeoutSeconds;
    }

    /** Arma el evento (sin enviarlo todavia). El eventId tambien se usa como messageId y correlationId. */
    public EventoCategoria construirEvento(Categoria categoria) {
        return new EventoCategoria(
                UUID.randomUUID().toString(),
                TIPO_EVENTO,
                Instant.now().toString(),
                categoria.getId(),
                categoria.getNombre()
        );
    }

    /** Publica el evento y espera la confirmacion. Lanza AmqpException si no se confirma. */
    public void publicar(EventoCategoria evento) {

        CorrelationData correlationData = new CorrelationData(evento.eventId());

        try {
            rabbitTemplate.convertAndSend(
                    exchange,
                    routingKey,
                    evento,
                    message -> {
                        // PERSISTENT: el broker lo escribe a disco (necesario para sobrevivir a un reinicio, P5)
                        message.getMessageProperties().setDeliveryMode(MessageDeliveryMode.PERSISTENT);
                        message.getMessageProperties().setMessageId(evento.eventId());
                        return message;
                    },
                    correlationData
            );

            CorrelationData.Confirm confirm =
                    correlationData.getFuture().get(confirmTimeoutSeconds, TimeUnit.SECONDS);

            if (!confirm.ack()) {
                throw new AmqpException("RabbitMQ no confirmo la publicacion: " + confirm.reason());
            }

            if (correlationData.getReturned() != null) {
                throw new AmqpException("RabbitMQ no pudo dirigir el mensaje a ninguna cola (sin binding)");
            }

            log.info("Evento publicado y confirmado por RabbitMQ: eventId={} categoriaId={} nombre={} exchange={} routingKey={}",
                    evento.eventId(), evento.categoriaId(), evento.nombre(), exchange, routingKey);

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AmqpException("Se interrumpio la espera de confirmacion", e);

        } catch (ExecutionException | TimeoutException e) {
            throw new AmqpException("No se pudo confirmar la publicacion en RabbitMQ", e);
        }
    }
}
