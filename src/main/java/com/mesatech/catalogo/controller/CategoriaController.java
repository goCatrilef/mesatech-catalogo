package com.mesatech.catalogo.controller;

import com.mesatech.catalogo.dto.Dtos.*;
import com.mesatech.catalogo.model.Categoria;
import com.mesatech.catalogo.publisher.CategoriaPublisher;
import com.mesatech.catalogo.service.CategoriaService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Catalogo detras del BFF. v1 y v2 conviven: v2 agrega la prioridad en la respuesta.
 */
@RestController
@RequestMapping("/api")
public class CategoriaController {

    private static final Logger log = LoggerFactory.getLogger(CategoriaController.class);

    private final CategoriaService categoriaService;
    private final CategoriaPublisher categoriaPublisher;

    public CategoriaController(CategoriaService categoriaService, CategoriaPublisher categoriaPublisher) {
        this.categoriaService = categoriaService;
        this.categoriaPublisher = categoriaPublisher;
    }

    // ---------------- v1 ----------------

    /** Catalogo completo: categorias y prioridades. */
    @GetMapping("/v1/catalogo")
    public CatalogoV1 catalogoV1() {
        return new CatalogoV1(
                categoriaService.listar().stream().map(CategoriaService::aV1).toList(),
                categoriaService.listarPrioridades().stream().map(CategoriaService::aResponse).toList());
    }

    @GetMapping("/v1/catalogo/categorias")
    public List<CategoriaV1> listarV1() {
        return categoriaService.listar().stream().map(CategoriaService::aV1).toList();
    }

    @GetMapping("/v1/catalogo/categorias/{id}")
    public CategoriaV1 obtenerV1(@PathVariable Long id) {
        return CategoriaService.aV1(categoriaService.obtener(id));
    }

    /**
     * 1) guarda en RDS Catalogo (commit)  2) publica el evento y espera confirmacion del broker.
     * Son dos operaciones separadas: si la 2 falla, la categoria queda guardada igual (respuesta 502 lo indica).
     */
    @PostMapping("/v1/catalogo/categorias")
    public ResponseEntity<?> crearV1(@Valid @RequestBody CategoriaRequest request) {
        return crearYPublicar(request, false);
    }

    @PutMapping("/v1/catalogo/categorias/{id}")
    public CategoriaV1 actualizarV1(@PathVariable Long id, @Valid @RequestBody CategoriaRequest request) {
        return CategoriaService.aV1(categoriaService.actualizar(id, request));
    }

    @DeleteMapping("/v1/catalogo/categorias/{id}")
    public ResponseEntity<Void> eliminarV1(@PathVariable Long id) {
        categoriaService.eliminar(id);
        return ResponseEntity.noContent().build();
    }

    // ---------------- v2 ----------------

    /** v2: las categorias incluyen su prioridad asociada. */
    @GetMapping("/v2/catalogo")
    public CatalogoV2 catalogoV2() {
        return new CatalogoV2(
                categoriaService.listar().stream().map(CategoriaService::aV2).toList(),
                categoriaService.listarPrioridades().stream().map(CategoriaService::aResponse).toList());
    }

    @GetMapping("/v2/catalogo/categorias")
    public List<CategoriaV2> listarV2() {
        return categoriaService.listar().stream().map(CategoriaService::aV2).toList();
    }

    @GetMapping("/v2/catalogo/categorias/{id}")
    public CategoriaV2 obtenerV2(@PathVariable Long id) {
        return CategoriaService.aV2(categoriaService.obtener(id));
    }

    @PostMapping("/v2/catalogo/categorias")
    public ResponseEntity<?> crearV2(@Valid @RequestBody CategoriaRequest request) {
        return crearYPublicar(request, true);
    }

    // ---------------- comun ----------------

    private ResponseEntity<?> crearYPublicar(CategoriaRequest request, boolean v2) {

        Categoria categoria = categoriaService.crear(request);              // paso 1: RDS
        var evento = categoriaPublisher.construirEvento(categoria);

        log.info("Categoria guardada en RDS: categoriaId={} nombre={} eventId={}",
                categoria.getId(), categoria.getNombre(), evento.eventId());

        try {
            categoriaPublisher.publicar(evento);                            // paso 2: RabbitMQ
        } catch (AmqpException e) {
            log.error("Categoria {} guardada pero evento {} NO confirmado: {}",
                    categoria.getId(), evento.eventId(), e.getMessage());

            Map<String, Object> cuerpo = new LinkedHashMap<>();
            cuerpo.put("error", "PUBLICACION_NO_CONFIRMADA");
            cuerpo.put("mensaje", "No se pudo confirmar la publicacion en RabbitMQ. "
                    + "La categoria pudo quedar guardada en la base de datos de Catalogo.");
            cuerpo.put("categoriaId", categoria.getId());
            cuerpo.put("eventId", evento.eventId());
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(cuerpo);
        }

        Object cuerpo = v2 ? CategoriaService.aV2(categoria) : CategoriaService.aV1(categoria);
        return ResponseEntity.status(HttpStatus.CREATED)
                .header("X-Event-Id", evento.eventId())      // permite relacionar HTTP, categoriaId y evento
                .body(cuerpo);
    }
}
