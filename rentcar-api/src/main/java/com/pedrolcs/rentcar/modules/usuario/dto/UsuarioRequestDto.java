package com.pedrolcs.rentcar.modules.usuario.dto;

import jakarta.validation.constraints.*;

import java.time.*;

public record UsuarioRequestDto(
        @NotBlank @Size(max = 255) String nome,
        @NotBlank @Email @Size(max = 255) String email,
        @NotBlank @Size(max = 255) String telefone) {
}
