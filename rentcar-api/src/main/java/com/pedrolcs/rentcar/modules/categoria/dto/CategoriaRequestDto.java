package com.pedrolcs.rentcar.modules.categoria.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CategoriaRequestDto(
        @NotBlank @Size(max = 255) String nome,
        @Size(max = 255) String descricao) {
}
