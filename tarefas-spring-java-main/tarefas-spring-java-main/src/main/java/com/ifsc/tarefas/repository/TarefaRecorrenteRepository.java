package com.ifsc.tarefas.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ifsc.tarefas.model.TarefaRecorrente;

public interface TarefaRecorrenteRepository extends JpaRepository<TarefaRecorrente, Long> {
}