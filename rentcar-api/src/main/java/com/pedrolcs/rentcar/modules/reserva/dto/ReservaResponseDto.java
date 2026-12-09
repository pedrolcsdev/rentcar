package com.pedrolcs.rentcar.modules.reserva.dto;

import com.pedrolcs.rentcar.modules.reserva.enums.StatusReserva;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.*;

public record ReservaResponseDto(
        Long id,
        Long usuarioId,
        Long veiculoId,
        LocalDate dataInicio,
        LocalDate dataFim,
        BigDecimal valorDiaria,
        BigDecimal valorTotal,
        StatusReserva status,
        LocalDateTime dataCriacao,
        String usuarioNome,
        String veiculoMarca,
        String veiculoModelo) {
}
