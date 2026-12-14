package com.pedrolcs.rentcar.modules.reserva.controller;

import com.pedrolcs.rentcar.modules.reserva.dto.ReservaRequestDto;
import com.pedrolcs.rentcar.modules.reserva.dto.ReservaResponseDto;
import com.pedrolcs.rentcar.modules.reserva.service.ReservaService;
import com.pedrolcs.rentcar.security.UsuarioAutenticado;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/reservas")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
public class ReservaController {
    private final ReservaService service;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ReservaResponseDto criar(@Valid @RequestBody ReservaRequestDto request,
                                    @AuthenticationPrincipal UsuarioAutenticado autor) {
        return service.criar(request, autor.id());
    }

    @GetMapping
    public List<ReservaResponseDto> listar() {
        return service.listar();
    }

    @GetMapping("/minhas")
    public List<ReservaResponseDto> minhas(@AuthenticationPrincipal UsuarioAutenticado autor) {
        return service.porUsuario(autor.id(), autor);
    }

    @GetMapping("/{id}")
    public ReservaResponseDto buscar(@PathVariable Long id, @AuthenticationPrincipal UsuarioAutenticado autor) {
        return service.buscar(id, autor);
    }

    @GetMapping("/usuario/{usuarioId}")
    public List<ReservaResponseDto> porUsuario(@PathVariable Long usuarioId,
                                               @AuthenticationPrincipal UsuarioAutenticado autor) {
        return service.porUsuario(usuarioId, autor);
    }

    @PatchMapping("/{id}/cancelar")
    public ReservaResponseDto cancelar(@PathVariable Long id, @AuthenticationPrincipal UsuarioAutenticado autor) {
        return service.cancelar(id, autor);
    }
}
