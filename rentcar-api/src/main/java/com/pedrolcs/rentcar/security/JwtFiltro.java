package com.pedrolcs.rentcar.security;

import com.pedrolcs.rentcar.modules.usuario.repository.UsuarioRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

final class JwtFiltro extends OncePerRequestFilter {
    private final JwtService jwt;
    private final UsuarioRepository usuarios;

    JwtFiltro(JwtService jwt, UsuarioRepository usuarios) {
        this.jwt = jwt;
        this.usuarios = usuarios;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String authorization = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (authorization != null && authorization.regionMatches(true, 0, "Bearer ", 0, 7)) {
            jwt.identificar(authorization.substring(7))
                    .flatMap(usuarios::findById)
                    .ifPresent(usuario -> {
                        var principal = new UsuarioAutenticado(usuario.getId(), usuario.getPerfil());
                        var autoridades = List.of(new SimpleGrantedAuthority("ROLE_" + principal.perfil().name()));
                        var contexto = SecurityContextHolder.createEmptyContext();
                        contexto.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(principal, null, autoridades));
                        SecurityContextHolder.setContext(contexto);
                    });
        }
        chain.doFilter(request, response);
    }
}
