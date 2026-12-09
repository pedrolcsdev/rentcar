package com.pedrolcs.rentcar.modules.veiculo.model;

import com.pedrolcs.rentcar.modules.categoria.model.Categoria;
import com.pedrolcs.rentcar.modules.veiculo.enums.Cambio;

import jakarta.persistence.*;

import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Table(name = "veiculo")
@Getter
@Setter
public class Veiculo {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String marca;

    @Column(nullable = false)
    private String modelo;

    @Column(nullable = false)
    private Integer ano;

    @Column(nullable = false, unique = true)
    private String placa;

    private String descricao;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal valorDiaria;

    private String imagemUrl;

    @Enumerated(EnumType.STRING)
    private Cambio cambio;

    @Column(nullable = false)
    private Boolean ativo = true;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "categoria_id", nullable = false)
    private Categoria categoria;
}
