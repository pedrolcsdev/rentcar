package com.pedrolcs.rentcar.modules.usuario.dto;

import jakarta.validation.constraints.*;

import java.time.*;

public record UsuarioRequestDto(
        @NotBlank @Size(max = 255) String nome,
        @NotBlank @Email @Size(max = 255) String email,
        @NotBlank @Pattern(regexp = "[1-9][0-9](?:[2-5][0-9]{7}|9[0-9]{8})", message = "Informe um telefone brasileiro com DDD") String telefone,
        @NotBlank @Size(max = 255) String senha) {
}
