package com.mesatech.catalogo.kafka;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.Instant;

import static com.mesatech.catalogo.kafka.OperacionLog.esc;

public final class PrioridadEventos {

    private PrioridadEventos() {
    }

    static final String UUID_REGEX = "^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$";

    /** Hecho: se renombra una prioridad. Key del evento = prioridadId. */
    public record PrioridadRenombrada(
            @NotBlank(message = "eventId es obligatorio")
            @Pattern(regexp = UUID_REGEX, message = "eventId debe ser un UUID")
            String eventId,

            @NotNull(message = "prioridadId es obligatorio")
            @Positive(message = "prioridadId debe ser mayor que cero")
            Long prioridadId,

            @NotBlank(message = "nombreAnterior es obligatorio")
            @Size(max = 50, message = "nombreAnterior admite hasta 50 caracteres")
            String nombreAnterior,

            @NotBlank(message = "nombreNuevo es obligatorio")
            @Size(max = 50, message = "nombreNuevo admite hasta 50 caracteres")
            String nombreNuevo,

            @NotNull(message = "fechaOperacion es obligatoria")
            Instant fechaOperacion
    ) {
        public String aJson() {
            return "{\"eventId\":\"" + esc(eventId) + "\",\"prioridadId\":" + prioridadId
                    + ",\"nombreAnterior\":\"" + esc(nombreAnterior) + "\",\"nombreNuevo\":\"" + esc(nombreNuevo)
                    + "\",\"fechaOperacion\":\"" + fechaOperacion + "\"}";
        }
    }
}
