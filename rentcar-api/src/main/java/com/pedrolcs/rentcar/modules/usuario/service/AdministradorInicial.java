package com.pedrolcs.rentcar.modules.usuario.service;

import com.pedrolcs.rentcar.modules.usuario.dto.UsuarioRequestDto;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.util.StringUtils;

import java.util.stream.Stream;

@Configuration
class AdministradorInicial {
    @Bean
    ApplicationRunner criarAdministradorInicial(UsuarioService usuarios, Environment env) {
        return args -> {
            String nome = env.getProperty("RENTCAR_ADMIN_NOME", "");
            String email = env.getProperty("RENTCAR_ADMIN_EMAIL", "");
            String telefone = env.getProperty("RENTCAR_ADMIN_TELEFONE", "");
            String senha = env.getProperty("RENTCAR_ADMIN_SENHA", "");
            boolean configurado = Stream.of(nome, email, telefone, senha).anyMatch(StringUtils::hasText);
            if (configurado) {
                usuarios.criarPrimeiroAdmin(new UsuarioRequestDto(nome, email, telefone, senha));
            }
        };
    }
}
