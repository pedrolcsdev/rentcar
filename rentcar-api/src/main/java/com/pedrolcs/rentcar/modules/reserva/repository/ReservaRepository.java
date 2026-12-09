package com.pedrolcs.rentcar.modules.reserva.repository;

import com.pedrolcs.rentcar.modules.reserva.enums.StatusReserva;
import com.pedrolcs.rentcar.modules.reserva.model.Reserva;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface ReservaRepository extends JpaRepository<Reserva, Long> {
    boolean existsByVeiculoIdAndStatusAndDataInicioLessThanAndDataFimGreaterThan(
            Long veiculoId, StatusReserva status, LocalDate fim, LocalDate inicio);

    List<Reserva> findByUsuarioId(Long usuarioId);
}
