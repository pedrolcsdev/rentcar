package com.pedrolcs.rentcar.modules.veiculo.dto;

import jakarta.validation.constraints.*;
import com.pedrolcs.rentcar.modules.veiculo.enums.Cambio;

import java.math.BigDecimal;
import java.time.*;

public record VeiculoRequestDto(
        @NotBlank @Size(max = 255) String marca,
        @NotBlank @Size(max = 255) String modelo,
        @NotBlank @Pattern(regexp = "(?!0000)[0-9]{4}") String ano,
        @NotBlank @Size(max = 255) String placa,
        @Size(max = 255) String descricao,
        @NotNull @DecimalMin(value = "0.01") @Digits(integer = 17, fraction = 2)
                BigDecimal valorDiaria,
        @Size(max = 255) String imagemUrl,
        @NotNull Long categoriaId,
        Cambio cambio) {
}
