package com.pedrolcs.rentcar.modules.usuario.dto;

import com.pedrolcs.rentcar.modules.usuario.enums.PerfilUsuario;

import jakarta.validation.constraints.*;

import java.time.*;

public record UsuarioResponseDto(
        Long id,
        String nome,
        String email,
        String telefone,
        PerfilUsuario perfil) {
}
