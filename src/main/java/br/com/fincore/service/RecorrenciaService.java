package br.com.fincore.service;

import br.com.fincore.domain.RecorrenciaMensal;
import br.com.fincore.domain.StatusTransacao;
import br.com.fincore.domain.TipoTransacao;
import br.com.fincore.domain.Transacao;
import br.com.fincore.repository.RecorrenciaRepository;
import br.com.fincore.repository.TransacaoRepository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

/**
 * Serviço responsável pelo cadastro de recorrências mensais e pela geração
 * automática de transações pendentes por competência sem duplicidade.
 */

public class RecorrenciaService {
    private final RecorrenciaRepository recorrenciaRepository;
    private final TransacaoRepository transacaoRepository;

    public RecorrenciaService(RecorrenciaRepository recorrenciaRepository,
                              TransacaoRepository transacaoRepository){
        if (recorrenciaRepository == null) {
            throw new IllegalArgumentException("O repositório de recorrencia é obrigatório.");
        }
        if (transacaoRepository == null) {
            throw new IllegalArgumentException("O repositório de transações é obrigatório.");
        }
        this.recorrenciaRepository = recorrenciaRepository;
        this.transacaoRepository = transacaoRepository;
    }

    public RecorrenciaMensal cadastrar(String descricao, String categoria, TipoTransacao tipo,
                                       BigDecimal valor, Integer diaVencimento,
                                       LocalDate dataInicio, LocalDate dataFim) {
        RecorrenciaMensal novaRecorrencia = new RecorrenciaMensal(descricao, categoria, tipo, valor, diaVencimento, dataInicio, dataFim);
        return recorrenciaRepository.salvar(novaRecorrencia);
    }

    public RecorrenciaMensal desativar(Long id){
        if(id == null){
            throw new IllegalArgumentException("O ID da recorrência deve ser informado.");
        }
        RecorrenciaMensal recorrencia = recorrenciaRepository.buscarPorId(id).orElseThrow(() -> new IllegalArgumentException("Recorrência não encontrada para o ID: " + id));
        recorrencia.desativar();
        return recorrenciaRepository.salvar(recorrencia);
    }

    public List<RecorrenciaMensal> listarTodas(){
        return recorrenciaRepository.listarTodas();
    }

    public List<RecorrenciaMensal> listarAtivas(){
        return recorrenciaRepository.listarAtivas();
    }

    /**
     * Gera as transações pendentes para todas as recorrências ativas vigentes na competência informada.
     * Ajusta automaticamente dias inexistentes no mês (ex.: dia 31 em fevereiro vira dia 28 ou 29).
     */

    public List<Transacao> gerarLancamentosDoMes(YearMonth competencia) {
        if (competencia == null) {
            throw new IllegalArgumentException("A competência (mês/ano) é obrigatória.");
        }

        String competenciaTexto = competencia.toString(); // Ex: "2026-12"
        List<RecorrenciaMensal> ativas = recorrenciaRepository.listarAtivas();
        List<Transacao> lancamentosGerados = new ArrayList<>();

        for (RecorrenciaMensal recorrencia : ativas) {
            // 1. Verifica se a competência está dentro do período de vigência da recorrência
            YearMonth mesInicio = YearMonth.from(recorrencia.getDataInicio());
            if (competencia.isBefore(mesInicio)) {
                continue;
            }

            if (recorrencia.getDataFim() != null) {
                YearMonth mesFim = YearMonth.from(recorrencia.getDataFim());
                if (competencia.isAfter(mesFim)) {
                    continue;
                }
            }

            // 2. Evita gerar lançamento duplicado para a mesma recorrência e competência
            boolean jaExiste = transacaoRepository.existePorRecorrenciaECompetencia(
                    recorrencia.getId(),
                    competenciaTexto);
            if (jaExiste) {
                continue;
            }

            // 3. Ajusta o dia de vencimento caso o mês tenha menos dias (ex: fevereiro -> dia 28)
            int diaAjustado = Math.min(recorrencia.getDiaVencimento(), competencia.lengthOfMonth());
            LocalDate dataVencimento = competencia.atDay(diaAjustado);

            // 4. Cria e persiste a transação pendente vinculada à recorrência
            Transacao novaTransacao = new Transacao(
                    recorrencia.getDescricao(),
                    recorrencia.getCategoria(),
                    recorrencia.getTipo(),
                    recorrencia.getValor(),
                    dataVencimento,
                    StatusTransacao.PENDENTE,
                    null,
                    recorrencia,
                    competenciaTexto);

            Transacao salva = transacaoRepository.salvar(novaTransacao);
            lancamentosGerados.add(salva);
        }

        return lancamentosGerados;
    }


}