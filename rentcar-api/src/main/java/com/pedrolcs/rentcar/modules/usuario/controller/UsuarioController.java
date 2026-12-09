package com.pedrolcs.rentcar.modules.usuario.controller;

import com.pedrolcs.rentcar.modules.usuario.dto.UsuarioRequestDto;
import com.pedrolcs.rentcar.modules.usuario.dto.UsuarioResponseDto;
import com.pedrolcs.rentcar.modules.usuario.dto.AlterarPerfilRequestDto;
import com.pedrolcs.rentcar.modules.usuario.enums.PerfilUsuario;
import com.pedrolcs.rentcar.modules.usuario.model.Usuario;
import com.pedrolcs.rentcar.modules.usuario.repository.UsuarioRepository;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/usuarios")
@RequiredArgsConstructor
public class UsuarioController {
    private final UsuarioRepository repository;

    private UsuarioResponseDto response(Usuario u) {
        return new UsuarioResponseDto(
                u.getId(), u.getNome(), u.getEmail(), u.getTelefone(), u.getPerfil());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UsuarioResponseDto criar(@Valid @RequestBody UsuarioRequestDto request) {
        Usuario u = new Usuario();
        u.setNome(request.nome());
        u.setEmail(request.email());
        u.setTelefone(request.telefone());
        u.setSenha("credencial-ficticia-desenvolvimento");
        u.setPerfil(PerfilUsuario.CLIENTE);
        return response(repository.saveAndFlush(u));
    }

    @GetMapping
    public List<UsuarioResponseDto> listar() {
        return repository.findAll().stream().map(this::response).toList();
    }

    @GetMapping("/{id}")
    public UsuarioResponseDto buscar(@PathVariable Long id) {
        return response(
                repository.findById(id)
                        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuário não encontrado")));
    }

    @PatchMapping("/{id}/perfil")
    public UsuarioResponseDto alterarPerfil(@PathVariable Long id, @Valid @RequestBody AlterarPerfilRequestDto request) {
        Usuario usuario = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuário não encontrado"));
        usuario.setPerfil(request.perfil());
        return response(repository.saveAndFlush(usuario));
    }
}
