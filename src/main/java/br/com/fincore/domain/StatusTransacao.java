package br.com.fincore.domain;

public enum StatusTransacao {
    PENDENTE,  // Lançamento previsto, ainda não pago ou recebido
    LIQUIDADO, // Lançamento efetivamente pago ou recebido (compõe o saldo realizado)
    CANCELADO  // Lançamento invalidado (desconsiderado nos cálculos de fluxo de caixa)
}
