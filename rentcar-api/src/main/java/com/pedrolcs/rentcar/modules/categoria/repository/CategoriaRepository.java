package com.pedrolcs.rentcar.modules.categoria.repository;

import com.pedrolcs.rentcar.modules.categoria.model.Categoria;

import org.springframework.data.jpa.repository.JpaRepository;

public interface CategoriaRepository extends JpaRepository<Categoria, Long> {}
