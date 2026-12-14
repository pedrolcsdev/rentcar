package com.pedrolcs.rentcar.security;

import com.pedrolcs.rentcar.modules.usuario.dto.UsuarioResponseDto;
import com.pedrolcs.rentcar.modules.usuario.repository.UsuarioRepository;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import jakarta.servlet.DispatcherType;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@SecurityScheme(name = "bearerAuth", type = SecuritySchemeType.HTTP, scheme = "bearer", bearerFormat = "JWT")
public class SecurityConfig {
    private static final String[] CONSULTAS_PUBLICAS = {
            "/categorias", "/veiculos/catalogo", "/veiculos/*/disponibilidade", "/veiculos/*/periodos-ocupados"
    };
    private static final String[] CONSULTAS_RESERVAS = {"/reservas/*", "/reservas/usuario/*"};

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, JwtService jwt, UsuarioRepository usuarios,
                                            @Value("${springdoc.swagger-ui.enabled}") boolean swagger) {
        return http
                .csrf(AbstractHttpConfigurer::disable)
                .requestCache(AbstractHttpConfigurer::disable)
                .sessionManagement(config -> config.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(config -> config.authenticationEntryPoint((request, response, ex) -> {
                    response.setHeader(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
                    response.sendError(HttpStatus.UNAUTHORIZED.value());
                }))
                .authorizeHttpRequests(auth -> {
                    auth.dispatcherTypeMatchers(DispatcherType.ERROR).permitAll();
                    if (swagger) {
                        auth.requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs",
                                "/v3/api-docs.yaml", "/v3/api-docs/**").permitAll();
                    }
                    auth.requestMatchers(HttpMethod.POST, "/usuarios", "/usuarios/login").permitAll()
                        .requestMatchers(HttpMethod.GET, CONSULTAS_PUBLICAS).permitAll()
                        .requestMatchers(HttpMethod.HEAD, CONSULTAS_PUBLICAS).permitAll()
                        .requestMatchers(HttpMethod.GET, "/usuarios/me").authenticated()
                        .requestMatchers(HttpMethod.HEAD, "/usuarios/me").authenticated()
                        .requestMatchers(HttpMethod.POST, "/reservas").hasRole("CLIENTE")
                        .requestMatchers(HttpMethod.GET, "/reservas/minhas").hasRole("CLIENTE")
                        .requestMatchers(HttpMethod.HEAD, "/reservas/minhas").hasRole("CLIENTE")
                        .requestMatchers(HttpMethod.GET, CONSULTAS_RESERVAS).hasAnyRole("CLIENTE", "ADMIN")
                        .requestMatchers(HttpMethod.HEAD, CONSULTAS_RESERVAS).hasAnyRole("CLIENTE", "ADMIN")
                        .requestMatchers(HttpMethod.PATCH, "/reservas/*/cancelar").hasAnyRole("CLIENTE", "ADMIN")
                        .requestMatchers("/usuarios", "/usuarios/**", "/categorias", "/categorias/**",
                                "/veiculos", "/veiculos/**", "/reservas").hasRole("ADMIN")
                        .anyRequest().denyAll();
                })
                .addFilterBefore(new JwtFiltro(jwt, usuarios), UsernamePasswordAuthenticationFilter.class)
                .build();
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }

    @Bean
    AuthenticationManager authenticationManager(UsuarioRepository usuarios, PasswordEncoder encoder) {
        var provider = new DaoAuthenticationProvider(email -> {
            var contas = usuarios.findByEmailIgnoreCase(email);
            if (contas.size() != 1) {
                throw new UsernameNotFoundException("Usuário não encontrado");
            }
            var usuario = contas.getFirst();
            return new UsuarioLogin(UsuarioResponseDto.de(usuario), usuario.getSenha());
        });
        provider.setPasswordEncoder(encoder);
        return new ProviderManager(provider);
    }
}
