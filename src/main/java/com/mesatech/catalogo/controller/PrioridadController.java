package com.mesatech.catalogo.controller;

import com.mesatech.catalogo.dto.Dtos.PrioridadRequest;
import com.mesatech.catalogo.dto.Dtos.PrioridadResponse;
import com.mesatech.catalogo.service.CategoriaService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/catalogo/prioridades")
public class PrioridadController {

    private final CategoriaService categoriaService;

    public PrioridadController(CategoriaService categoriaService) {
        this.categoriaService = categoriaService;
    }

    @GetMapping
    public List<PrioridadResponse> listar() {
        return categoriaService.listarPrioridades().stream().map(CategoriaService::aResponse).toList();
    }

    @PostMapping
    public ResponseEntity<PrioridadResponse> crear(@Valid @RequestBody PrioridadRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(CategoriaService.aResponse(categoriaService.crearPrioridad(request)));
    }

    @PutMapping("/{id}")
    public PrioridadResponse actualizar(@PathVariable Long id, @Valid @RequestBody PrioridadRequest request) {
        return CategoriaService.aResponse(categoriaService.actualizarPrioridad(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        categoriaService.eliminarPrioridad(id);
        return ResponseEntity.noContent().build();
    }
}
