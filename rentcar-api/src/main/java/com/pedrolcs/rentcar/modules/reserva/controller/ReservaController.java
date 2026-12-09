package com.pedrolcs.rentcar.modules.reserva.controller;

import com.pedrolcs.rentcar.modules.reserva.dto.ReservaRequestDto;
import com.pedrolcs.rentcar.modules.reserva.dto.ReservaResponseDto;
import com.pedrolcs.rentcar.modules.reserva.service.ReservaService;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/reservas")
@RequiredArgsConstructor
public class ReservaController {
    private final ReservaService service;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ReservaResponseDto criar(@Valid @RequestBody ReservaRequestDto r) {
        return service.criar(r);
    }

    @GetMapping
    public List<ReservaResponseDto> listar() {
        return service.listar();
    }

    @GetMapping("/{id}")
    public ReservaResponseDto buscar(@PathVariable Long id) {
        return service.buscar(id);
    }

    @GetMapping("/usuario/{usuarioId}")
    public List<ReservaResponseDto> porUsuario(@PathVariable Long usuarioId) {
        return service.porUsuario(usuarioId);
    }

    @PatchMapping("/{id}/cancelar")
    public ReservaResponseDto cancelar(@PathVariable Long id, @RequestParam Long usuarioId) {
        return service.cancelar(id, usuarioId);
    }
}
