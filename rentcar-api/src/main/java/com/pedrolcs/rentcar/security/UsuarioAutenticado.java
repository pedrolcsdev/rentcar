package com.pedrolcs.rentcar.security;

import com.pedrolcs.rentcar.modules.usuario.enums.PerfilUsuario;

public record UsuarioAutenticado(Long id, PerfilUsuario perfil) {
    public boolean admin() {
        return perfil == PerfilUsuario.ADMIN;
    }
}
