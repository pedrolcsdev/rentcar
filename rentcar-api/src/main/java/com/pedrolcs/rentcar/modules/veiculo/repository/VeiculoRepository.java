package com.pedrolcs.rentcar.modules.veiculo.repository;

import com.pedrolcs.rentcar.modules.veiculo.model.Veiculo;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.List;
import java.time.LocalDate;
import com.pedrolcs.rentcar.modules.veiculo.enums.Cambio;

public interface VeiculoRepository extends JpaRepository<Veiculo, Long>, JpaSpecificationExecutor<Veiculo> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select v from Veiculo v where v.id = :id")
    Optional<Veiculo> bloquear(@Param("id") Long id);
}
