package br.com.fincore.repository;

import br.com.fincore.domain.RecorrenciaMensal;

import java.util.List;
import java.util.Optional;

/**
 * Contrato de persistência para operações da entidade RecorrenciaMensal.
 */
public interface RecorrenciaRepository {

    RecorrenciaMensal salvar(RecorrenciaMensal recorrencia);

    Optional<RecorrenciaMensal> buscarPorId(long id);

    List<RecorrenciaMensal> listarTodas();
    List<RecorrenciaMensal> listarAtivas();


}
