package com.mesatech.catalogo.service;

import com.mesatech.catalogo.dto.Dtos.*;
import com.mesatech.catalogo.model.Categoria;
import com.mesatech.catalogo.model.Prioridad;
import com.mesatech.catalogo.repository.CategoriaRepository;
import com.mesatech.catalogo.repository.PrioridadRepository;
import com.mesatech.catalogo.kafka.EventPublisher;
import com.mesatech.catalogo.kafka.PrioridadEventos.PrioridadRenombrada;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class CategoriaService {

    private final CategoriaRepository categoriaRepository;
    private final PrioridadRepository prioridadRepository;
    private final EventPublisher eventPublisher;
    private final String topicoPrioridad;

    public CategoriaService(CategoriaRepository categoriaRepository, PrioridadRepository prioridadRepository,
                            EventPublisher eventPublisher,
                            @Value("${app.kafka.topics.prioridad-renombrada}") String topicoPrioridad) {
        this.categoriaRepository = categoriaRepository;
        this.prioridadRepository = prioridadRepository;
        this.eventPublisher = eventPublisher;
        this.topicoPrioridad = topicoPrioridad;
    }

    /** Guarda la categoria en el RDS de Catalogo. Al retornar, la transaccion ya esta confirmada (commit). */
    @Transactional
    public Categoria crear(CategoriaRequest request) {
        if (categoriaRepository.existsByNombreIgnoreCase(request.nombre().trim())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Ya existe una categoria con el nombre '" + request.nombre().trim() + "'");
        }
        Categoria categoria = new Categoria();
        aplicar(categoria, request);
        return categoriaRepository.save(categoria);
    }

    /** EP1: actualizar no publica eventos. */
    @Transactional
    public Categoria actualizar(Long id, CategoriaRequest request) {
        Categoria categoria = obtener(id);
        aplicar(categoria, request);
        return categoriaRepository.save(categoria);
    }

    /** EP1: eliminar no publica eventos. */
    @Transactional
    public void eliminar(Long id) {
        categoriaRepository.delete(obtener(id));
    }

    @Transactional(readOnly = true)
    public Categoria obtener(Long id) {
        return categoriaRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Categoria " + id + " no encontrada"));
    }

    @Transactional(readOnly = true)
    public List<Categoria> listar() {
        return categoriaRepository.findAll();
    }

    // ---- Prioridades ----

    @Transactional
    public Prioridad crearPrioridad(PrioridadRequest request) {
        Prioridad prioridad = new Prioridad();
        String nombreAnterior = prioridad.getNombre();
        prioridad.setNombre(request.nombre().trim());
        prioridad.setTiempoRespuestaHoras(request.tiempoRespuestaHoras());
        Prioridad guardada = prioridadRepository.save(prioridad);
        // Evento Kafka (key = id de la prioridad) solo si el nombre cambio. Lleva el nombre tal como lo escribio el usuario,
        // para que el consumidor distinga una correccion de formato (mayusculas/espacios) de un cambio real.
        if (!request.nombre().equals(nombreAnterior)) {
            String eventId = UUID.randomUUID().toString();
            PrioridadRenombrada ev = new PrioridadRenombrada(eventId, guardada.getId(), nombreAnterior,
                    request.nombre(), Instant.now());
            eventPublisher.publicar(topicoPrioridad, String.valueOf(guardada.getId()), eventId, ev.aJson());
        }
        return guardada;
    }

    @Transactional
    public Prioridad actualizarPrioridad(Long id, PrioridadRequest request) {
        Prioridad prioridad = prioridadRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Prioridad " + id + " no encontrada"));
        String nombreAnterior = prioridad.getNombre();
        prioridad.setNombre(request.nombre().trim());
        prioridad.setTiempoRespuestaHoras(request.tiempoRespuestaHoras());
        Prioridad guardada = prioridadRepository.save(prioridad);
        // Evento Kafka (key = id de la prioridad) solo si el nombre cambio. Lleva el nombre tal como lo escribio el usuario,
        // para que el consumidor distinga una correccion de formato (mayusculas/espacios) de un cambio real.
        if (!request.nombre().equals(nombreAnterior)) {
            String eventId = UUID.randomUUID().toString();
            PrioridadRenombrada ev = new PrioridadRenombrada(eventId, guardada.getId(), nombreAnterior,
                    request.nombre(), Instant.now());
            eventPublisher.publicar(topicoPrioridad, String.valueOf(guardada.getId()), eventId, ev.aJson());
        }
        return guardada;
    }

    @Transactional
    public void eliminarPrioridad(Long id) {
        Prioridad prioridad = prioridadRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Prioridad " + id + " no encontrada"));
        if (categoriaRepository.existsByPrioridadId(id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "No se puede eliminar: hay categorias que usan la prioridad " + id);
        }
        prioridadRepository.delete(prioridad);
    }

    @Transactional(readOnly = true)
    public List<Prioridad> listarPrioridades() {
        return prioridadRepository.findAll();
    }

    // ---- Mapeos ----

    private void aplicar(Categoria categoria, CategoriaRequest request) {
        Prioridad prioridad = prioridadRepository.findById(request.prioridadId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,
                        "La prioridad " + request.prioridadId() + " no existe"));
        categoria.setNombre(request.nombre().trim());
        categoria.setDescripcion(request.descripcion());
        categoria.setPrioridad(prioridad);
    }

    public static CategoriaV1 aV1(Categoria c) {
        return new CategoriaV1(c.getId(), c.getNombre(), c.getDescripcion());
    }

    public static CategoriaV2 aV2(Categoria c) {
        Prioridad p = c.getPrioridad();
        return new CategoriaV2(c.getId(), c.getNombre(), c.getDescripcion(),
                new PrioridadResponse(p.getId(), p.getNombre(), p.getTiempoRespuestaHoras()));
    }

    public static PrioridadResponse aResponse(Prioridad p) {
        return new PrioridadResponse(p.getId(), p.getNombre(), p.getTiempoRespuestaHoras());
    }
}
