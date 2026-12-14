package com.pedrolcs.rentcar.modules.categoria.controller;

import com.pedrolcs.rentcar.modules.categoria.dto.CategoriaRequestDto;
import com.pedrolcs.rentcar.modules.categoria.dto.CategoriaResponseDto;
import com.pedrolcs.rentcar.modules.categoria.service.CategoriaService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/categorias")
@RequiredArgsConstructor
public class CategoriaController {
    private final CategoriaService service;

    @GetMapping
    public List<CategoriaResponseDto> listar() {
        return service.listar();
    }

    @GetMapping("/{id}")
    @SecurityRequirement(name = "bearerAuth")
    public CategoriaResponseDto buscar(@PathVariable Long id) {
        return service.buscar(id);
    }

    @PostMapping
    @SecurityRequirement(name = "bearerAuth")
    @ResponseStatus(HttpStatus.CREATED)
    public CategoriaResponseDto criar(@Valid @RequestBody CategoriaRequestDto request) {
        return service.criar(request);
    }

    @PutMapping("/{id}")
    @SecurityRequirement(name = "bearerAuth")
    public CategoriaResponseDto atualizar(
            @PathVariable Long id, @Valid @RequestBody CategoriaRequestDto request) {
        return service.atualizar(id, request);
    }

    @DeleteMapping("/{id}")
    @SecurityRequirement(name = "bearerAuth")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void excluir(@PathVariable Long id) {
        service.excluir(id);
    }
}
