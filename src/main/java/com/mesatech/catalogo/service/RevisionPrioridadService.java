package com.mesatech.catalogo.service;

import com.mesatech.catalogo.kafka.PrioridadEventos.PrioridadRenombrada;
import com.mesatech.catalogo.model.RevisionPrioridad;
import com.mesatech.catalogo.repository.RevisionPrioridadRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Locale;

@Service
public class RevisionPrioridadService {

    public static final String REQUIERE_REVISION = "REQUIERE_REVISION";
    public static final String CORRECCION_FORMATO = "CORRECCION_FORMATO";

    private final RevisionPrioridadRepository repository;
    private final long retardoMs;

    public RevisionPrioridadService(RevisionPrioridadRepository repository,
                                    @Value("${app.kafka.process-delay-ms:0}") long retardoMs) {
        this.repository = repository;
        this.retardoMs = retardoMs;
    }

    /** Quita mayusculas/minusculas y espacios de mas (extremos y repetidos). */
    static String normalizar(String nombre) {
        return nombre.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }

    /**
     * Regla 3: si los nombres solo difieren en mayusculas o espacios -> CORRECCION_FORMATO;
     * cualquier otra diferencia -> REQUIERE_REVISION. Devuelve el resultado o null si el evento era duplicado.
     */
    @Transactional
    public String procesar(PrioridadRenombrada ev, String topico, int particion, long offset, String key) {
        if (retardoMs > 0) {
            try {
                Thread.sleep(retardoMs);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        if (repository.existsByEventId(ev.eventId())) {
            return null;
        }
        RevisionPrioridad r = new RevisionPrioridad();
        r.eventId = ev.eventId();
        r.prioridadId = ev.prioridadId();
        r.nombreAnterior = ev.nombreAnterior();
        r.nombreNuevo = ev.nombreNuevo();
        r.resultado = normalizar(ev.nombreAnterior()).equals(normalizar(ev.nombreNuevo())) ? CORRECCION_FORMATO : REQUIERE_REVISION;
        r.topico = topico;
        r.particion = particion;
        r.offsetKafka = offset;
        r.claveKafka = key;
        r.fechaOperacion = ev.fechaOperacion();
        r.fechaProceso = Instant.now();
        repository.save(r);
        return r.resultado;
    }
}
