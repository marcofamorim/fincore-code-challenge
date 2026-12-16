package br.com.fincore.ui;

import br.com.fincore.domain.RecorrenciaMensal;
import br.com.fincore.domain.StatusTransacao;
import br.com.fincore.domain.TipoTransacao;
import br.com.fincore.domain.Transacao;
import br.com.fincore.service.FluxoCaixaService;
import br.com.fincore.service.RecorrenciaService;
import br.com.fincore.service.ResumoFluxoCaixa;
import br.com.fincore.service.TransacaoService;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Scanner;

/**
 * Interface de linha de comando (CLI) responsável pela interação com o usuário.
 * Comunica-se exclusivamente com a camada de serviços, mantendo a UI desacoplada do banco.
 */
public class ConsoleUI {

    private static final DateTimeFormatter FORMATO_DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter FORMATO_COMPETENCIA = DateTimeFormatter.ofPattern("MM/yyyy");

    private final TransacaoService transacaoService;
    private final RecorrenciaService recorrenciaService;
    private final FluxoCaixaService fluxoCaixaService;
    private final Scanner teclado;

    public ConsoleUI(TransacaoService transacaoService,
                           RecorrenciaService recorrenciaService,
                           FluxoCaixaService fluxoCaixaService){
        if(transacaoService == null){
            throw new IllegalArgumentException("O repositório de transações é obrigatório!");
        }
        if(recorrenciaService == null){
            throw new IllegalArgumentException("O repositório de recorrências é obrigatório!");
        }
        if(fluxoCaixaService == null){
            throw new IllegalArgumentException("O repositório do fluxo do caixa é obrigatório!");
        }
        this.transacaoService = transacaoService;
        this.recorrenciaService = recorrenciaService;
        this.fluxoCaixaService = fluxoCaixaService;
        this.teclado = new Scanner(System.in);
    }

    /**
     * Inicia o loop principal do menu e captura exceções de entrada ou regra de negócio
     * para evitar o encerramento abrupto da aplicação.
     */
    public void iniciar() {
        boolean executando = true;

        while (executando) {
            exibirMenu();
            try {
                int opcao = lerInteiro("Escolha uma opção: ");
                System.out.println();

                switch (opcao) {
                    case 1 -> cadastrarTransacao();
                    case 2 -> listarTodasTransacoes();
                    case 3 -> listarTransacoes(transacaoService.listarContasAPagar(), "CONTAS A PAGAR (PENDENTES)");
                    case 4 -> listarTransacoes(transacaoService.listarContasAReceber(), "CONTAS A RECEBER (PENDENTES)");
                    case 5 -> listarVencidas();
                    case 6 -> liquidarTransacao();
                    case 7 -> cancelarTransacao();
                    case 8 -> cadastrarRecorrencia();
                    case 9 -> gerarLancamentosRecorrencia();
                    case 10 -> desativarRecorrencia();
                    case 11 -> exibirFluxoCaixa();
                    case 12 -> atualizarTransacao();
                    case 0 -> {
                        executando = false;
                        System.out.println("Encerrando o FinCore...");
                    }
                    default -> System.out.println("Opção inválida. Tente novamente.");
                }
            } catch (DateTimeParseException e) {
                System.out.println("Formato de data inválido. Use dd/MM/yyyy (ou MM/yyyy para competência).");
            } catch (NumberFormatException e) {
                System.out.println("Valor numérico inválido. Digite apenas números.");
            } catch (IllegalArgumentException | IllegalStateException e) {
                System.out.println("Aviso: " + e.getMessage());
            } catch (Exception e) {
                System.out.println("Erro inesperado: " + e.getMessage());
            }
        }
    }
    private void exibirMenu(){
        System.out.println("\n================ FINCORE - GESTÃO FINANCEIRA ================");
        System.out.println("1. Cadastrar nova transação");
        System.out.println("2. Listar todas as transações");
        System.out.println("3. Listar contas a pagar (despesas pendentes)");
        System.out.println("4. Listar contas a receber (receitas pendentes)");
        System.out.println("5. Listar contas vencidas");
        System.out.println("6. Liquidar transação");
        System.out.println("7. Cancelar transação");
        System.out.println("8. Cadastrar recorrência mensal");
        System.out.println("9. Gerar lançamentos mensais de recorrências");
        System.out.println("10. Desativar recorrência mensal");
        System.out.println("11. Consultar fluxo de caixa (Realizado x Previsto)");
        System.out.println("12. Editar transação");
        System.out.println("0. Sair");
        System.out.println("=============================================================");
    }

    // 1
    private void cadastrarTransacao() {
        System.out.println("--- Nova Transação ---");
        String descricao = lerTexto("Descrição: ");
        String categoria = lerTexto("Categoria: ");
        TipoTransacao tipo = lerTipoTransacao();
        BigDecimal valor = lerValor("Valor (R$): ");
        LocalDate dataVencimento = lerData("Data de vencimento (dd/MM/yyyy):");

        String jaLiquidada = lerTexto("Já está liquidada? (S/N): ");
        StatusTransacao status;
        LocalDate dataLiquidacao = null;

        if(jaLiquidada.equalsIgnoreCase("S")){
            status = StatusTransacao.LIQUIDADO;
            dataLiquidacao = lerData("Data de liquidação (dd/MM/yyyy): ");
        } else {
            status = StatusTransacao.PENDENTE;
        }
        Transacao salva = transacaoService.cadastrar(descricao, categoria, tipo,
                valor, dataVencimento,status,dataLiquidacao);
        System.out.println("Transação cadastrada com sucesso! ID: " + salva.getId());
    }

    //2
    private void listarTodasTransacoes() {
        String escolha = lerTexto("Ordenar por (1 - Ordem de cadastro/ID | 2 - Data de vencimento): ");
        if (escolha.equals("2")) {
            listarTransacoes(transacaoService.listarTodasPorVencimento(), "TODAS AS TRANSAÇÕES (POR VENCIMENTO)");
        } else {
            listarTransacoes(transacaoService.listarTodas(), "TODAS AS TRANSAÇÕES (POR ID)");
        }
    }

    private void listarTransacoes(List<Transacao> lista, String titulo){
        System.out.println("--- " + titulo + "---");
        if (lista.isEmpty()){
            System.out.println("Nenhum registro foi encontrado!");
            return;
        }
        for (Transacao t : lista) {
            String liq = t.getDataLiquidacao() != null ? t.getDataLiquidacao().format(FORMATO_DATA) : "-";
            String comp = t.getCompetencia() != null ? " | Comp: " + t.getCompetencia() : "";
            System.out.printf("ID: %d | [%s] %s (%s) | R$ %.2f | Venc: %s | Liq: %s | Status: %s%s%n",
                    t.getId(),
                    t.getTipo(),
                    t.getDescricao(),
                    t.getCategoria(),
                    t.getValor(),
                    t.getDataVencimento().format(FORMATO_DATA),
                    liq,
                    t.getStatus(),
                    comp
            );
        }
    }
    //5
    private void listarVencidas(){
        LocalDate hoje = LocalDate.now();
        List<Transacao> vencidas = transacaoService.listarVencidas(hoje);
        listarTransacoes(vencidas, "CONTAS VENCIDAS (Ref: " + hoje.format(FORMATO_DATA) + ")");

    }
    //6
    private void liquidarTransacao(){
        Long id = lerLong("Informe o ID da transação para liquidar:");
        LocalDate dataLiquidacao = lerData("Data da liquidação (dd/MM/yyyy): ");
        Transacao liquidada = transacaoService.liquidar(id, dataLiquidacao);
        System.out.println("Transação ID " + liquidada.getId() + " liquidada com sucesso!");
    }
    //7
    private void cancelarTransacao() {
        Long id = lerLong("Informe o ID da transação para cancelar: ");
        Transacao cancelada = transacaoService.cancelar(id);
        System.out.println("Transação ID " + cancelada.getId() + " cancelada.");
    }
    //8
    private void cadastrarRecorrencia() {
        System.out.println("--- Nova Recorrência Mensal ---");
        String descricao = lerTexto("Descrição: ");
        String categoria = lerTexto("Categoria: ");
        TipoTransacao tipo = lerTipoTransacao();
        BigDecimal valor = lerValor("Valor mensal (R$): ");
        Integer diaVencimento = lerInteiro("Dia do vencimento (1 a 31): ");
        LocalDate dataInicio = lerData("Data de início (dd/MM/yyyy): ");
        LocalDate dataFim = lerDataOpcional("Data de fim (dd/MM/yyyy ou Enter para sem prazo): ");

        RecorrenciaMensal salva = recorrenciaService.cadastrar(
                descricao, categoria, tipo, valor, diaVencimento, dataInicio, dataFim
        );
        System.out.println("Recorrência cadastrada com sucesso! ID: " + salva.getId());
    }
    //9
    private void gerarLancamentosRecorrencia() {
        YearMonth competencia = lerCompetencia("Informe a competência para gerar (MM/yyyy): ");
        List<Transacao> geradas = recorrenciaService.gerarLancamentosDoMes(competencia);
        System.out.println("Total de novos lançamentos gerados para " + competencia + ": " + geradas.size());
        listarTransacoes(geradas, "LANÇAMENTOS GERADOS");
    }
    //10
    private void desativarRecorrencia() {
        List<RecorrenciaMensal> ativas = recorrenciaService.listarAtivas();
        if (ativas.isEmpty()) {
            System.out.println("Não há recorrências ativas no momento.");
            return;
        }
        for (RecorrenciaMensal r : ativas) {
            System.out.printf("ID: %d | [%s] %s | R$ %.2f | Dia: %d%n",
                    r.getId(), r.getTipo(), r.getDescricao(), r.getValor(), r.getDiaVencimento());
        }
        Long id = lerLong("Informe o ID da recorrência para desativar: ");
        RecorrenciaMensal desativada = recorrenciaService.desativar(id);
        System.out.println("Recorrência ID " + desativada.getId() + " desativada.");
    }
    //11
    private void exibirFluxoCaixa() {
        System.out.println("--- Relatório de Fluxo de Caixa ---");
        LocalDate inicio = lerData("Data inicial (dd/MM/yyyy): ");
        LocalDate fim = lerData("Data final (dd/MM/yyyy): ");
        String categoria = lerTexto("Filtrar por categoria (ou Enter para todas): ");

        ResumoFluxoCaixa resumo = fluxoCaixaService.gerarResumo(inicio, fim, categoria);

        System.out.println("\n================ RESUMO DO PERÍODO ================");
        System.out.printf("Receitas Realizadas (Liquidadas): R$ %.2f%n", resumo.receitasRealizadas());
        System.out.printf("Despesas Realizadas (Liquidadas): R$ %.2f%n", resumo.despesasRealizadas());
        System.out.printf("SALDO REALIZADO:                  R$ %.2f%n", resumo.saldoRealizado());
        System.out.println("---------------------------------------------------");
        System.out.printf("Receitas Previstas (Pendentes):   R$ %.2f%n", resumo.receitasPrevistas());
        System.out.printf("Despesas Previstas (Pendentes):   R$ %.2f%n", resumo.despesasPrevistas());
        System.out.printf("SALDO PREVISTO:                   R$ %.2f%n", resumo.saldoPrevisto());
        System.out.println("---------------------------------------------------");
        System.out.printf("SALDO PROJETADO TOTAL:            R$ %.2f%n", resumo.saldoProjetadoTotal());
        System.out.println("===================================================");
    }

    private void atualizarTransacao() {
        System.out.println("--- Editar Transação ---");
        Long id = lerLong("Informe o ID da transação para editar: ");
        String descricao = lerTexto("Nova descrição: ");
        String categoria = lerTexto("Nova categoria: ");
        TipoTransacao tipo = lerTipoTransacao();
        BigDecimal valor = lerValor("Novo valor (R$): ");
        LocalDate dataVencimento = lerData("Nova data de vencimento (dd/MM/yyyy): ");

        Transacao atualizada = transacaoService.atualizar(
                id, descricao, categoria, tipo, valor, dataVencimento
        );
        System.out.println("Transação ID " + atualizada.getId() + " atualizada com sucesso!");
    }


    // Métodos Auxiliares:


    private String lerTexto(String prompt) {
        System.out.print(prompt);
        return teclado.nextLine().trim();
    }
    //
    private int lerInteiro(String prompt) {
        return Integer.parseInt(lerTexto(prompt));
    }
    //
    private long lerLong(String prompt) {
        return Long.parseLong(lerTexto(prompt));
    }
    //
    private BigDecimal lerValor(String prompt) {
        // Aceita tanto vírgula quanto ponto como separador decimal
        String entrada = lerTexto(prompt).replace(",", ".");
        return new BigDecimal(entrada);
    }
    //
    private LocalDate lerData(String prompt) {
        return LocalDate.parse(lerTexto(prompt), FORMATO_DATA);
    }
    //
    private LocalDate lerDataOpcional(String prompt) {
        String entrada = lerTexto(prompt);
        if (entrada.isBlank()) {
            return null;
        }
        return LocalDate.parse(entrada, FORMATO_DATA);
    }
    //
    private YearMonth lerCompetencia(String prompt) {
        return YearMonth.parse(lerTexto(prompt), FORMATO_COMPETENCIA);
    }
    //
    private TipoTransacao lerTipoTransacao() {
        String entrada = lerTexto("Tipo (1 - RECEITA | 2 - DESPESA): ");
        if (entrada.equals("1") || entrada.equalsIgnoreCase("RECEITA")) {
            return TipoTransacao.RECEITA;
        }
        if (entrada.equals("2") || entrada.equalsIgnoreCase("DESPESA")) {
            return TipoTransacao.DESPESA;
        }
        throw new IllegalArgumentException("Tipo inválido. Digite 1 para RECEITA ou 2 para DESPESA.");
    }
}
