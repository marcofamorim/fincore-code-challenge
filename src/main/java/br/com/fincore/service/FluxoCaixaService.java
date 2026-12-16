package br.com.fincore.service;

import br.com.fincore.domain.StatusTransacao;
import br.com.fincore.domain.TipoTransacao;
import br.com.fincore.domain.Transacao;
import br.com.fincore.repository.TransacaoRepository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Serviço analítico responsável por consolidar receitas e despesas realizadas (liquidadas)
 * e previstas (pendentes) em um intervalo de datas, com filtro opcional por categoria.
 */
public class FluxoCaixaService {
    private final TransacaoRepository transacaoRepository;

    public FluxoCaixaService(TransacaoRepository transacaoRepository){
        if(transacaoRepository == null){
            throw new IllegalArgumentException("O repositório de transações é obrogatório!");
        }
        this.transacaoRepository = transacaoRepository;
    }
    /**
     * Gera o resumo consolidado considerando todas as categorias no período informado.
     */
    public ResumoFluxoCaixa gerarResumo(LocalDate dataInicio, LocalDate dataFim){

        return gerarResumo(dataInicio,dataFim,null);
    }

    /**
     * Gera o resumo consolidado do fluxo de caixa separando regime realizado (dataLiquidacao)
     * e regime previsto (dataVencimento), desconsiderando transações canceladas.
     */
    public ResumoFluxoCaixa gerarResumo(LocalDate dataInicio, LocalDate dataFim, String categoriaFiltro){
        if(dataInicio == null || dataFim == null) {
            throw new IllegalArgumentException("As datas de inicio e fim são obrigatórias!");
        }
        if(dataFim.isBefore(dataInicio)){
            throw new IllegalArgumentException("A data de fim não pode vir antes da data de inicio!");
        }

        boolean filtrarCategoria = categoriaFiltro != null && !categoriaFiltro.isBlank();
        String categoriaNormalizada = filtrarCategoria ? categoriaFiltro.trim() : null;

        List<Transacao> todas = transacaoRepository.listarTodas();

        // Filtra primeiro por categoria (se informada) e descarta transações canceladas
        List<Transacao> elegiveis = todas.stream()
                .filter(t -> t.getStatus() != StatusTransacao.CANCELADO)
                .filter(t -> !filtrarCategoria || t.getCategoria().equalsIgnoreCase(categoriaNormalizada))
                .toList();

        // Regime Realizado: considera apenas transações liquidadas pela data de liquidação
        BigDecimal receitasRealizadas = somarRealizadas(elegiveis, TipoTransacao.RECEITA, dataInicio, dataFim);
        BigDecimal despesasRealizadas = somarRealizadas(elegiveis, TipoTransacao.DESPESA, dataInicio, dataFim);
        BigDecimal saldoRealizado = receitasRealizadas.subtract(despesasRealizadas);

        // Regime Previsto: considera apenas transações pendentes pela data de vencimento
        BigDecimal receitasPrevistas = somarPrevistas(elegiveis, TipoTransacao.RECEITA, dataInicio, dataFim);
        BigDecimal despesasPrevistas = somarPrevistas(elegiveis, TipoTransacao.DESPESA, dataInicio, dataFim);
        BigDecimal saldoPrevisto = receitasPrevistas.subtract(despesasPrevistas);

        BigDecimal saldoProjetadoTotal = saldoRealizado.add(saldoPrevisto);

        return new ResumoFluxoCaixa(
                receitasRealizadas,
                despesasRealizadas,
                saldoRealizado,
                receitasPrevistas,
                despesasPrevistas,
                saldoPrevisto,
                saldoProjetadoTotal
        );
    }

    private BigDecimal somarRealizadas(List<Transacao> transacoes, TipoTransacao tipo,
                                       LocalDate inicio, LocalDate fim) {
        return transacoes.stream()
                .filter(t -> t.getStatus() == StatusTransacao.LIQUIDADO)
                .filter(t -> t.getTipo() == tipo)
                .filter(t -> estaNoPeriodo(t.getDataLiquidacao(), inicio, fim))
                .map(Transacao::getValor)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
    private BigDecimal somarPrevistas(List<Transacao> transacoes, TipoTransacao tipo,
                                      LocalDate inicio, LocalDate fim) {
        return transacoes.stream()
                .filter(t -> t.getStatus() == StatusTransacao.PENDENTE)
                .filter(t -> t.getTipo() == tipo)
                .filter(t -> estaNoPeriodo(t.getDataVencimento(), inicio, fim))
                .map(Transacao::getValor)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private boolean estaNoPeriodo(LocalDate data, LocalDate inicio, LocalDate fim) {
        return data != null && !data.isBefore(inicio) && !data.isAfter(fim);
    }
}
