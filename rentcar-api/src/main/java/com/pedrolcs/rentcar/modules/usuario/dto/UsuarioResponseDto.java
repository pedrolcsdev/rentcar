package com.pedrolcs.rentcar.modules.usuario.dto;

import com.pedrolcs.rentcar.modules.usuario.enums.PerfilUsuario;
import com.pedrolcs.rentcar.modules.usuario.model.Usuario;

public record UsuarioResponseDto(
        Long id,
        String nome,
        String email,
        String telefone,
        PerfilUsuario perfil) {
    public static UsuarioResponseDto de(Usuario usuario) {
        return new UsuarioResponseDto(usuario.getId(), usuario.getNome(), usuario.getEmail(),
                usuario.getTelefone(), usuario.getPerfil());
    }
}
