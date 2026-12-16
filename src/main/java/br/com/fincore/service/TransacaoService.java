package br.com.fincore.service;

import br.com.fincore.domain.StatusTransacao;
import br.com.fincore.domain.TipoTransacao;
import br.com.fincore.domain.Transacao;
import br.com.fincore.repository.TransacaoRepository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Camada de serviço responsável por orquestrar o ciclo de vida das transações
 * e fornecer visões operacionais (contas a pagar, a receber e vencidas).
 */
public class TransacaoService {
    private final TransacaoRepository transacaoRepository;

    public TransacaoService(TransacaoRepository transacaoRepository) {
        if (transacaoRepository == null) {
            throw new IllegalArgumentException("O repositório de transações é obrigatório.");
        }
        this.transacaoRepository = transacaoRepository;
    }

    public Transacao cadastrar(String descricao, String categoria, TipoTransacao tipo,
                               BigDecimal valor, LocalDate dataVencimento,
                               StatusTransacao status, LocalDate dataLiquidacao) {
        Transacao novaTransacao = new Transacao(
                descricao,
                categoria,
                tipo,
                valor,
                dataVencimento,
                status,
                dataLiquidacao
        );
        return transacaoRepository.salvar(novaTransacao);
    }

    public Transacao liquidar(Long id, LocalDate dataLiquidacao){
        Transacao transacao = buscar(id);
        transacao.liquidar(dataLiquidacao);
        return transacaoRepository.salvar(transacao);
    }
    public Transacao cancelar(Long id){
        Transacao transacao = buscar(id);
        transacao.cancelar();
        return transacaoRepository.salvar(transacao);
    }

    public Transacao atualizar(Long id, String descricao, String categoria,
                               TipoTransacao tipo, BigDecimal valor, LocalDate dataVencimento) {
        Transacao transacao = buscar(id);
        transacao.atualizar(descricao,categoria,tipo,valor,dataVencimento);
        return transacaoRepository.salvar(transacao);
    }
    public List<Transacao> listarTodas() {
        return transacaoRepository.listarTodas();
    }

    public List<Transacao> listarTodasPorVencimento() {
        return transacaoRepository.listarTodasPorVencimento();
    }

    public List<Transacao> listarContasAPagar(){
        return transacaoRepository.buscarPorTipoEStatus(TipoTransacao.DESPESA,StatusTransacao.PENDENTE);
    }

    public List<Transacao> listarContasAReceber(){
        return transacaoRepository.buscarPorTipoEStatus(TipoTransacao.RECEITA,StatusTransacao.PENDENTE);
    }

    /**
     * Filtra todas as transações pendentes cujo vencimento é anterior à data de referência informada.
     */

    public List<Transacao> listarVencidas(LocalDate dataReferencia){
        if (dataReferencia == null) {
            throw new IllegalArgumentException("A data de referência é obrigatória.");
        }return transacaoRepository.listarTodas().stream().filter(transacao -> transacao.estaVencida(dataReferencia)).toList();
    }

    private Transacao buscar(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("O ID da transação deve ser informado.");
        }
        return transacaoRepository.buscarPorId(id).orElseThrow(() -> new IllegalArgumentException("Transação não encontrada para o ID: " + id));
    }
}
