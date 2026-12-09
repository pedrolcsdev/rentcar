package com.pedrolcs.rentcar.modules.usuario.controller;

import com.pedrolcs.rentcar.modules.usuario.dto.UsuarioRequestDto;
import com.pedrolcs.rentcar.modules.usuario.dto.LoginRequestDto;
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
import java.util.Locale;
import org.springframework.transaction.annotation.Transactional;

@RestController
@RequestMapping("/usuarios")
@RequiredArgsConstructor
public class UsuarioController {
    private final UsuarioRepository repository;
    private final org.springframework.jdbc.core.JdbcTemplate jdbc;

    private UsuarioResponseDto response(Usuario u) {
        return new UsuarioResponseDto(
                u.getId(), u.getNome(), u.getEmail(), u.getTelefone(), u.getPerfil());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public UsuarioResponseDto criar(@Valid @RequestBody UsuarioRequestDto request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        jdbc.queryForList("SELECT pg_advisory_xact_lock(hashtextextended(?, 0))", email);
        if (!repository.findByEmailIgnoreCase(email).isEmpty())
            throw new ResponseStatusException(HttpStatus.CONFLICT, "E-mail já cadastrado");
        Usuario u = new Usuario();
        u.setNome(request.nome());
        u.setEmail(email);
        u.setTelefone(request.telefone());
        u.setSenha(request.senha());
        u.setPerfil(PerfilUsuario.CLIENTE);
        return response(repository.saveAndFlush(u));
    }

    @PostMapping("/login")
    public UsuarioResponseDto login(@Valid @RequestBody LoginRequestDto request) {
        List<Usuario> encontrados = repository.findByEmailIgnoreCase(request.email().trim());
        if (encontrados.size() > 1)
            throw new ResponseStatusException(HttpStatus.CONFLICT, "E-mail associado a mais de uma conta; corrija os registros existentes");
        Usuario usuario = encontrados.stream().findFirst()
                .filter(u -> u.getSenha().equals(request.senha()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "E-mail ou senha inválidos"));
        return response(usuario);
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
