package br.com.fincore.service;

import java.math.BigDecimal;

/**
 * Estrutura imutável (DTO) que transporta os totais consolidados do relatório de fluxo de caixa.
 */
public record ResumoFluxoCaixa(
    BigDecimal receitasRealizadas,
    BigDecimal despesasRealizadas,
    BigDecimal saldoRealizado,
    BigDecimal receitasPrevistas,
    BigDecimal despesasPrevistas,
    BigDecimal saldoPrevisto,
    BigDecimal saldoProjetadoTotal){
}
