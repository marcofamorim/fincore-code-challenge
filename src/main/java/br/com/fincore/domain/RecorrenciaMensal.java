package br.com.fincore.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "recorrencia_mensal")
public class RecorrenciaMensal {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String descricao;

    @Column(nullable = false)
    private String categoria;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 12)
    private TipoTransacao tipo;

    // BigDecimal com precisão decimal (15 dígitos, 2 casas) evita erros de arredondamento monetário
    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal valor;

    @Column(name = "dia_vencimento", nullable = false)
    private Integer diaVencimento;

    @Column(name = "data_inicio", nullable = false)
    private LocalDate dataInicio;

    // Quando nulo, indica que a recorrência não possui prazo final definido
    @Column(name = "data_fim")
    private LocalDate dataFim;

    @Column(nullable = false)
    private boolean ativa = true;

    protected RecorrenciaMensal() {
        // Construtor exigido pelo JPA/Hibernate
    }


    /**
     * Cria uma nova recorrência mensal validando obrigatoriedade, valor positivo e intervalo de datas.
     */

    public RecorrenciaMensal(String descricao, String categoria, TipoTransacao tipo,
                             BigDecimal valor, Integer diaVencimento,
                             LocalDate dataInicio, LocalDate dataFim) {
        validarCampos(descricao, categoria, tipo, valor, diaVencimento, dataInicio, dataFim);
        this.descricao = descricao.trim();
        this.categoria = categoria.trim();
        this.tipo = tipo;
        this.valor = valor;
        this.diaVencimento = diaVencimento;
        this.dataInicio = dataInicio;
        this.dataFim = dataFim;
        this.ativa = true;
    }

    private void validarCampos(String descricao, String categoria, TipoTransacao tipo,
                               BigDecimal valor, Integer diaVencimento,
                               LocalDate dataInicio, LocalDate dataFim) {
        if (descricao == null || descricao.isBlank()) {
            throw new IllegalArgumentException("A descrição da recorrência é obrigatória.");
        }
        if (categoria == null || categoria.isBlank()) {
            throw new IllegalArgumentException("A categoria da recorrência é obrigatória.");
        }
        if (tipo == null) {
            throw new IllegalArgumentException("O tipo da transação (RECEITA ou DESPESA) é obrigatório.");
        }
        if (valor == null || valor.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("O valor da recorrência deve ser estritamente positivo.");
        }
        if (diaVencimento == null || diaVencimento < 1 || diaVencimento > 31) {
            throw new IllegalArgumentException("O dia de vencimento deve estar entre 1 e 31.");
        }
        if (dataInicio == null) {
            throw new IllegalArgumentException("A data de início da recorrência é obrigatória.");
        }
        if (dataFim != null && dataFim.isBefore(dataInicio)) {
            throw new IllegalArgumentException("A data de fim não pode ser anterior à data de início.");
        }
    }

    /**
     * Encerra a recorrência para impedir a geração de novos lançamentos nos meses seguintes.
     */
    public void desativar() {
        this.ativa = false;
    }

    // Getters e métodos de domínio
    public Long getId() { return id; }
    public String getDescricao() { return descricao; }
    public String getCategoria() { return categoria; }
    public TipoTransacao getTipo() { return tipo; }
    public BigDecimal getValor() { return valor; }
    public Integer getDiaVencimento() { return diaVencimento; }
    public LocalDate getDataInicio() { return dataInicio; }
    public LocalDate getDataFim() { return dataFim; }
    public boolean isAtiva() { return ativa; }

}

