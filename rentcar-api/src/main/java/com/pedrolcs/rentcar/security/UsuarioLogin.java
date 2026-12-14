package com.pedrolcs.rentcar.security;

import com.pedrolcs.rentcar.modules.usuario.dto.UsuarioResponseDto;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;

import java.util.List;

public final class UsuarioLogin extends User {
    private final UsuarioResponseDto usuario;

    UsuarioLogin(UsuarioResponseDto usuario, String hash) {
        super(usuario.email(), hash, List.of(new SimpleGrantedAuthority("ROLE_" + usuario.perfil().name())));
        this.usuario = usuario;
    }

    public UsuarioResponseDto usuario() {
        return usuario;
    }
}
