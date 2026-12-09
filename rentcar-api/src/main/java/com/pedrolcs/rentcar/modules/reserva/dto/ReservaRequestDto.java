package com.pedrolcs.rentcar.modules.reserva.dto;

import jakarta.validation.constraints.*;

import java.time.*;

public record ReservaRequestDto(
        @NotNull Long usuarioId,
        @NotNull Long veiculoId,
        @NotNull LocalDate dataInicio,
        @NotNull LocalDate dataFim) {
}
