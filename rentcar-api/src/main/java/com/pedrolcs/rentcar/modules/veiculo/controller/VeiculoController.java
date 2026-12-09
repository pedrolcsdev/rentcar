package com.pedrolcs.rentcar.modules.veiculo.controller;

import com.pedrolcs.rentcar.modules.veiculo.dto.VeiculoRequestDto;
import com.pedrolcs.rentcar.modules.veiculo.enums.Cambio;
import com.pedrolcs.rentcar.modules.veiculo.dto.VeiculoResponseDto;
import com.pedrolcs.rentcar.modules.veiculo.service.VeiculoService;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/veiculos")
@RequiredArgsConstructor
public class VeiculoController {
    private final VeiculoService service;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public VeiculoResponseDto criar(@Valid @RequestBody VeiculoRequestDto r) {
        return service.criar(r);
    }

    @GetMapping
    public List<VeiculoResponseDto> listar(
            @RequestParam(required = false) Long categoriaId,
            @RequestParam(required = false) Cambio cambio,
            @RequestParam(required = false) Boolean ativo,
            @RequestParam(required = false) LocalDate dataInicio,
            @RequestParam(required = false) LocalDate dataFim) {
        return service.listar(categoriaId, cambio, ativo, dataInicio, dataFim);
    }

    @GetMapping("/catalogo")
    public List<VeiculoResponseDto> catalogo(
            @RequestParam(required = false) Long categoriaId,
            @RequestParam(required = false) Cambio cambio,
            @RequestParam(required = false) LocalDate dataInicio,
            @RequestParam(required = false) LocalDate dataFim) {
        return service.listar(categoriaId, cambio, true, dataInicio, dataFim);
    }

    @GetMapping("/{id}")
    public VeiculoResponseDto buscar(@PathVariable Long id) {
        return service.buscar(id);
    }

    @PutMapping("/{id}")
    public VeiculoResponseDto atualizar(
            @PathVariable Long id, @Valid @RequestBody VeiculoRequestDto r) {
        return service.atualizar(id, r);
    }

    @PatchMapping("/{id}/ativar")
    public VeiculoResponseDto ativar(@PathVariable Long id) {
        return service.ativar(id, true);
    }

    @PatchMapping("/{id}/desativar")
    public VeiculoResponseDto desativar(@PathVariable Long id) {
        return service.ativar(id, false);
    }

    @GetMapping("/{id}/periodos-ocupados")
    public List<VeiculoService.PeriodoOcupado> periodosOcupados(
            @PathVariable Long id, @RequestParam LocalDate dataInicio, @RequestParam LocalDate dataFim) {
        return service.periodosOcupados(id, dataInicio, dataFim);
    }

    @GetMapping("/{id}/disponibilidade")
    public boolean disponivel(
            @PathVariable Long id,
            @RequestParam LocalDate dataInicio,
            @RequestParam LocalDate dataFim) {
        return service.disponivel(id, dataInicio, dataFim);
    }
}
