package com.pedrolcs.rentcar.modules.veiculo.dto;

import jakarta.validation.constraints.*;
import com.pedrolcs.rentcar.modules.veiculo.enums.Cambio;

import java.math.BigDecimal;
import java.time.*;

public record VeiculoResponseDto(
        Long id,
        String marca,
        String modelo,
        Integer ano,
        String placa,
        String descricao,
        BigDecimal valorDiaria,
        String imagemUrl,
        Boolean ativo,
        Long categoriaId,
        Cambio cambio) {
}
