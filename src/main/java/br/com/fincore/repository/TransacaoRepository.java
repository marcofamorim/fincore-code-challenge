package br.com.fincore.repository;

import br.com.fincore.domain.StatusTransacao;
import br.com.fincore.domain.TipoTransacao;
import br.com.fincore.domain.Transacao;

import java.util.List;
import java.util.Optional;

/**
 * Contrato de persistência para operações de leitura e escrita da entidade Transacao.
 */

public interface TransacaoRepository {
    Transacao salvar(Transacao transacao);

    // Opitional - Para busca não entregar erro caso id não encontrado
    Optional<Transacao> buscarPorId(Long id);

    List<Transacao> listarTodas();

    List<Transacao> listarTodasPorVencimento();

    List<Transacao> buscarPorTipoEStatus(TipoTransacao tipo, StatusTransacao status);

    boolean existePorRecorrenciaECompetencia(Long recorrenciaId, String competencia);

}
