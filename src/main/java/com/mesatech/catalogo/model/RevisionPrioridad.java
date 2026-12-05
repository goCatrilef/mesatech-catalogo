package com.mesatech.catalogo.model;

import jakarta.persistence.*;

import java.time.Instant;

/** Resultado de procesar "prioridad renombrada": requiere revision o es correccion de formato. */
@Entity
@Table(name = "revision_prioridad")
public class RevisionPrioridad {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(name = "event_id", nullable = false, unique = true, length = 36)
    public String eventId;

    @Column(name = "prioridad_id", nullable = false)
    public Long prioridadId;

    @Column(name = "nombre_anterior", nullable = false, length = 50)
    public String nombreAnterior;

    @Column(name = "nombre_nuevo", nullable = false, length = 50)
    public String nombreNuevo;

    /** REQUIERE_REVISION o CORRECCION_FORMATO */
    @Column(nullable = false, length = 25)
    public String resultado;

    @Column(nullable = false, length = 100)
    public String topico;

    @Column(nullable = false)
    public Integer particion;

    @Column(name = "offset_kafka", nullable = false)
    public Long offsetKafka;

    @Column(name = "clave_kafka", length = 100)
    public String claveKafka;

    @Column(name = "fecha_operacion", nullable = false)
    public Instant fechaOperacion;

    @Column(name = "fecha_proceso", nullable = false)
    public Instant fechaProceso;
}
