package br.com.fincore.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Entidade central do domínio que representa um lançamento financeiro avulso
 * ou originado de uma recorrência mensal.
 */
@Entity
@Table(
        name = "transacao",
        uniqueConstraints = {
                // Impede no banco de dados que a mesma recorrência gere duas linhas na mesma competência (ex: 2026-12)
                @UniqueConstraint(
                        name = "uk_transacao_recorrencia_competencia",
                        columnNames = {"recorrencia_id", "competencia"}
                )
        }
)
public class Transacao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String descricao;

    @Column(nullable = false)
    private String categoria;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false,length = 12)
    private TipoTransacao tipo;

    @Column(nullable = false, precision =  15, scale = 2)
    private BigDecimal valor;

    @Column(name = "data_vencimento", nullable = false)
    private LocalDate dataVencimento;

    // Permanece nula enquanto o status for PENDENTE ou CANCELADO
    @Column(name = "dataLiquidacao")
    private LocalDate dataLiquidacao;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 12)
    private StatusTransacao status;

    // Relacionamento opcional: nulo quando a transação for avulsa
    // @ManyToOne: muitas transações podem vir de uma mesma RecorrenciaMensal.
    // LAZY evita carregar a recorrência inteira se você só quer olhar a transação.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "recorrencia_id")
    private RecorrenciaMensal recorrencia;

    // Armazena o mês/ano de referência no formato "YYYY-MM" quando gerada por recorrência
    @Column(length = 7)
    private String competencia;

    // Exigido pelo JPA/Hibernate para instanciar objetos via reflexão ao ler do banco
    protected  Transacao() {
    }

    // Construtor para transação avulsa (sem recorrência)
    // Transacao sem recorrência
    public Transacao(String descricao, String categoria, TipoTransacao tipo,
                     BigDecimal valor, LocalDate dataVencimento,
                     StatusTransacao status, LocalDate dataLiquidacao) {
        this(descricao, categoria, tipo, valor, dataVencimento, status, dataLiquidacao, null, null);
    }

    /**
     * Construtor principal: valida todas as regras de negócio antes de instanciar
     * tanto lançamentos avulsos quanto recorrentes.
     */
    public Transacao(String descricao, String categoria, TipoTransacao tipo,
                     BigDecimal valor, LocalDate dataVencimento,
                     StatusTransacao status, LocalDate dataLiquidacao,
                     RecorrenciaMensal recorrencia, String competencia) {
        validarDados(descricao, categoria, tipo, valor, dataVencimento, status, dataLiquidacao);
        this.descricao = descricao.trim();
        this.categoria = categoria.trim();
        this.tipo = tipo;
        this.valor = valor;
        this.dataVencimento = dataVencimento;
        this.status = status;
        this.dataLiquidacao = dataLiquidacao;
        this.recorrencia = recorrencia;
        this.competencia = competencia;
    }

    private void validarDados(String descricao, String categoria, TipoTransacao tipo,
                              BigDecimal valor, LocalDate dataVencimento,
                              StatusTransacao status, LocalDate dataLiquidacao){
        if (descricao == null || descricao.isBlank()) {
            throw new IllegalArgumentException("A descrição é obrigatória.");
        }
        if (categoria == null || categoria.isBlank()) {
            throw new IllegalArgumentException("A categoria é obrigatória.");
        }
        if (tipo == null) {
            throw new IllegalArgumentException("O tipo (RECEITA ou DESPESA) é obrigatório.");
        }
        // Em BigDecimal, compareTo retorna <= 0 se valor for menor ou igual a zero
        if (valor == null || valor.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("O valor deve ser maior que zero.");
        }
        if (dataVencimento == null) {
            throw new IllegalArgumentException("A data de vencimento é obrigatória.");
        }
        if (status == null) {
            throw new IllegalArgumentException("O status é obrigatório.");
        }
        // Coerência entre status e data de liquidação
        if (status == StatusTransacao.LIQUIDADO && dataLiquidacao == null) {
            throw new IllegalArgumentException("Transação liquidada exige data de liquidação.");
        }
        if (status != StatusTransacao.LIQUIDADO && dataLiquidacao != null) {
            throw new IllegalArgumentException("Apenas transação liquidada pode ter data de liquidação.");
        }
    }

    /**
     * Efetiva o pagamento ou recebimento da transação, bloqueando liquidações duplicadas
     * ou de lançamentos previamente cancelados.
     */
    public void liquidar(LocalDate dataLiquidacao) {
        if (this.status == StatusTransacao.LIQUIDADO) {
            throw new IllegalStateException("Transação já está liquidada.");
        }
        if (this.status == StatusTransacao.CANCELADO) {
            throw new IllegalStateException("Transação cancelada não pode ser liquidada.");
        }
        if (dataLiquidacao == null) {
            throw new IllegalArgumentException("Informe a data de liquidação.");
        }
        this.status = StatusTransacao.LIQUIDADO;
        this.dataLiquidacao = dataLiquidacao;
    }

    /**
     * Cancela a transação caso ainda não tenha sido liquidada.
     */
    public void cancelar() {
        if (this.status == StatusTransacao.LIQUIDADO) {
            throw new IllegalStateException("Transação liquidada não pode ser cancelada.");
        }
        this.status = StatusTransacao.CANCELADO;
        this.dataLiquidacao = null;
    }

    /**
     * Verifica se a transação está em aberto e com vencimento anterior à data de referência.
     */
    public boolean estaVencida(LocalDate dataReferencia) {
        if (dataReferencia == null) {
            throw new IllegalArgumentException("Data de referência é obrigatória.");
        }
        return this.status == StatusTransacao.PENDENTE && this.dataVencimento.isBefore(dataReferencia);
    }

    /**
     * Atualiza os dados cadastrais da transação enquanto ela ainda não foi liquidada.
     */
    public void atualizar(String descricao, String categoria, TipoTransacao tipo,
                          BigDecimal valor, LocalDate dataVencimento) {
        if (this.status == StatusTransacao.LIQUIDADO) {
            throw new IllegalStateException("Não é possível alterar transação já liquidada.");
        }
        validarDados(descricao, categoria, tipo, valor, dataVencimento, this.status, this.dataLiquidacao);
        this.descricao = descricao.trim();
        this.categoria = categoria.trim();
        this.tipo = tipo;
        this.valor = valor;
        this.dataVencimento = dataVencimento;
    }

    public Long getId() {return id;}
    public String getDescricao() {return descricao;}
    public String getCategoria() {return categoria;}
    public TipoTransacao getTipo() {return tipo;}
    public BigDecimal getValor() {return valor;}
    public LocalDate getDataVencimento() {return dataVencimento;}
    public LocalDate getDataLiquidacao() {return dataLiquidacao;}
    public StatusTransacao getStatus() {return status;}
    public RecorrenciaMensal getRecorrencia() {return recorrencia;}
    public String getCompetencia() {return competencia;}
}
