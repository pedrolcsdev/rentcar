package com.pedrolcs.rentcar.modules.usuario.controller;

import com.pedrolcs.rentcar.modules.usuario.dto.AlterarPerfilRequestDto;
import com.pedrolcs.rentcar.modules.usuario.dto.LoginRequestDto;
import com.pedrolcs.rentcar.modules.usuario.dto.LoginResponseDto;
import com.pedrolcs.rentcar.modules.usuario.dto.UsuarioRequestDto;
import com.pedrolcs.rentcar.modules.usuario.dto.UsuarioResponseDto;
import com.pedrolcs.rentcar.modules.usuario.service.AutenticacaoService;
import com.pedrolcs.rentcar.modules.usuario.service.UsuarioService;
import com.pedrolcs.rentcar.security.UsuarioAutenticado;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/usuarios")
@RequiredArgsConstructor
public class UsuarioController {
    private final UsuarioService usuarios;
    private final AutenticacaoService autenticacao;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UsuarioResponseDto criar(@Valid @RequestBody UsuarioRequestDto request) {
        return autenticacao.cadastrar(request);
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponseDto> login(@Valid @RequestBody LoginRequestDto request) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(autenticacao.login(request));
    }

    @GetMapping("/me")
    @SecurityRequirement(name = "bearerAuth")
    public UsuarioResponseDto perfil(@AuthenticationPrincipal UsuarioAutenticado autor) {
        return usuarios.buscar(autor.id());
    }

    @GetMapping
    @SecurityRequirement(name = "bearerAuth")
    public List<UsuarioResponseDto> listar() {
        return usuarios.listar();
    }

    @GetMapping("/{id}")
    @SecurityRequirement(name = "bearerAuth")
    public UsuarioResponseDto buscar(@PathVariable Long id) {
        return usuarios.buscar(id);
    }

    @PatchMapping("/{id}/perfil")
    @SecurityRequirement(name = "bearerAuth")
    public UsuarioResponseDto alterarPerfil(@PathVariable Long id, @Valid @RequestBody AlterarPerfilRequestDto request,
                                            @AuthenticationPrincipal UsuarioAutenticado autor) {
        return usuarios.alterarPerfil(autor.id(), id, request.perfil());
    }
}
