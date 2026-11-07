package com.mesatech.catalogo.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * DTOs del microservicio Catalogo agrupados en un solo archivo para facilitar la lectura.
 */
public final class Dtos {

    private Dtos() {
    }

    /** Cuerpo para crear/actualizar una categoria. */
    public record CategoriaRequest(
            @NotBlank(message = "El nombre es obligatorio")
            @Size(max = 100, message = "El nombre admite hasta 100 caracteres")
            String nombre,

            @Size(max = 255, message = "La descripcion admite hasta 255 caracteres")
            String descripcion,

            @NotNull(message = "La prioridad es obligatoria")
            @Positive(message = "El id de prioridad debe ser mayor que cero")
            Long prioridadId
    ) {
    }

    /** Cuerpo para crear una prioridad. */
    public record PrioridadRequest(
            @NotBlank(message = "El nombre es obligatorio")
            @Size(max = 50, message = "El nombre admite hasta 50 caracteres")
            String nombre,

            @NotNull(message = "El tiempo de respuesta es obligatorio")
            @Positive(message = "El tiempo de respuesta debe ser mayor que cero")
            Integer tiempoRespuestaHoras
    ) {
    }

    public record PrioridadResponse(Long id, String nombre, Integer tiempoRespuestaHoras) {
    }

    /** Respuesta de la API v1: solo datos basicos de la categoria. */
    public record CategoriaV1(Long id, String nombre, String descripcion) {
    }

    /** Respuesta de la API v2: agrega la prioridad asociada. */
    public record CategoriaV2(Long id, String nombre, String descripcion, PrioridadResponse prioridad) {
    }

    public record CatalogoV1(java.util.List<CategoriaV1> categorias, java.util.List<PrioridadResponse> prioridades) {
    }

    public record CatalogoV2(java.util.List<CategoriaV2> categorias, java.util.List<PrioridadResponse> prioridades) {
    }

    /**
     * Contrato del evento publicado en RabbitMQ al crear una categoria.
     * fechaEvento: ISO-8601 en UTC (ej. 2026-11-04T15:30:12.123456Z).
     */
    public record EventoCategoria(
            String eventId,
            String tipoEvento,
            String fechaEvento,
            Long categoriaId,
            String nombre
    ) {
    }
}
