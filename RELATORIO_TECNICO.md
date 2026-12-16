# Relatório Técnico — FinCore (Desafio DEV1)

## 1. Contextualização do Problema
A FinCore é uma empresa fictícia em expansão que realiza o controle financeiro de receitas, despesas e compromissos mensais em planilhas dispersas. Esse modelo dificulta a consolidação confiável do saldo disponível, o acompanhamento de contas pendentes ou vencidas e a projeção de obrigações futuras.

O objetivo do projeto foi desenvolver o núcleo de um sistema de gestão financeira capaz de centralizar os lançamentos, garantir a integridade dos dados monetários e transacionais e fornecer visões claras do fluxo de caixa.

## 2. Interpretação do Desafio
A partir dos requisitos do desafio DEV1, estruturei a solução para cobrir quatro pilares principais:
- **Gestão de Transações:** Cadastro, consulta, atualização, liquidação e cancelamento de receitas e despesas, exigindo valores positivos, controle de status (`PENDENTE`, `LIQUIDADO`, `CANCELADO`) e data de liquidação apenas quando liquidada.
- **Contas a Pagar, a Receber e Vencidas:** Separação entre despesas e receitas pendentes, identificação de contas vencidas com base em uma data de referência e bloqueio de dupla liquidação.
- **Transações Recorrentes:** Cadastro de recorrências mensais e geração automática de lançamentos para uma competência informada, impedindo duplicidade no mesmo período e tratando meses com menos de 31 dias.
- **Fluxo de Caixa e Relatórios:** Consolidação financeira por intervalo de datas e categoria opcional, diferenciando o regime realizado (baseado na data de liquidação de itens liquidados) do regime previsto (baseado na data de vencimento de itens pendentes), desconsiderando lançamentos cancelados.

## 3. Arquitetura e Abordagem Escolhida
Adotei uma arquitetura em camadas com separação explícita de responsabilidades e composição manual de dependências a partir da classe `Main`:

```text
src/main/java/br/com/fincore/
├── domain/       # Entidades JPA, Enums e regras de negócio do núcleo
├── repository/   # Interfaces e implementações JPA/JPQL com controle transacional
├── service/      # Regras de aplicação, recorrências e consolidação de fluxo de caixa
├── ui/           # Interface interativa em linha de comando (ConsoleUI)
└── Main.java     # Inicialização do EntityManagerFactory, montagem das camadas e encerramento seguro
```

- **Domínio rico em regras:** Validações de campos obrigatórios, valores positivos, transições de estado e verificação de vencimento ficam encapsuladas nas entidades (`Transacao` e `RecorrenciaMensal`) e enums (`TipoTransacao`, `StatusTransacao`).
- **Persistência desacoplada:** Os serviços dependem de abstrações (`TransacaoRepository` e `RecorrenciaRepository`) sem prefixo `I`, isolando a lógica de negócio do acesso direto ao `EntityManager`.
- **Interface CLI:** A `ConsoleUI` interage apenas com a camada de serviço, tratando erros de formatação e regras de negócio sem encerrar o loop do menu.

### Ciclo de Vida da Transação
```mermaid
stateDiagram-v2
    [*] --> PENDENTE : Cadastro / Recorrência
    [*] --> LIQUIDADO : Cadastro já liquidado
    PENDENTE --> LIQUIDADO : liquidar(dataLiquidacao)
    PENDENTE --> CANCELADO : cancelar()
    LIQUIDADO --> [*] : Bloqueia nova liquidação, edição e cancelamento
    CANCELADO --> [*] : Bloqueia liquidação (desconsiderado no fluxo de caixa)
```

## 4. Principais Decisões Técnicas
- **Java 21 + Jakarta Persistence (JPA / Hibernate 6.6) + PostgreSQL:** Embora o enunciado cite Spring Boot, Node.js ou Python como exemplos de stack, optei por Java 21 com Maven, Hibernate ORM e PostgreSQL (`fincore_db`) sem framework web para manter controle explícito sobre o ciclo de vida do `EntityManager`, transações (`begin`, `commit`, `rollback`) e mapeamento relacional.
- **Convenções de nomenclatura:** Pacotes, classes, enums e records seguem as convenções obrigatórias da linguagem Java (minúsculas para pacotes, PascalCase para tipos, camelCase para métodos e atributos), mantendo interfaces sem o prefixo `I` e commits semânticos na branch `feature/code-challenge`.
- **Precisão monetária com `BigDecimal`:** Todos os valores financeiros utilizam `BigDecimal` com precisão `(15, 2)` no banco e operações via `compareTo`, `add` e `subtract`, evitando imprecisões de ponto flutuante.
- **Prevenção de duplicidade em recorrências:** A duplicidade de lançamentos para a mesma recorrência e competência (`YYYY-MM`) é bloqueada tanto na aplicação (consulta antes de gerar) quanto no banco de dados (restrição única composta `uk_transacao_recorrencia_competencia` em `recorrencia_id` e `competencia`).
- **Ajuste de fim de mês:** Ao gerar lançamentos para um `YearMonth`, o dia de vencimento cadastrado é limitado ao último dia válido daquele mês via `Math.min(diaVencimento, competencia.lengthOfMonth())` (ex.: dia `31` em fevereiro torna-se dia `28` ou `29`, conforme o ano).
- **Diferenciação entre vencimento e liquidação no fluxo de caixa:** O resumo consolidado (`ResumoFluxoCaixa`, implementado como `record` do Java 21) separa o realizado (transações `LIQUIDADO` cuja `dataLiquidacao` está no intervalo) do previsto (transações `PENDENTE` cuja `dataVencimento` está no intervalo), ignorando transações `CANCELADO`.
- **Ordenação configurável na listagem geral:** A opção de listar todas as transações permite escolher entre ordem de cadastro (`id ASC`) e ordem cronológica de vencimento (`dataVencimento ASC`), ambas executadas diretamente em JPQL no banco.
- **Exclusão lógica em vez de remoção física:** Optei por tratar a remoção de transações via cancelamento (`StatusTransacao.CANCELADO`) em vez de `DELETE` no banco, preservando a rastreabilidade histórica do domínio financeiro e desconsiderando esses registros no cálculo do fluxo de caixa.

## 5. Dificuldades Encontradas
- **Estruturação da cadeia de código entre camadas:** O principal desafio arquitetural foi organizar corretamente o fluxo entre `domain`, `repository`, `service`, `ui` e `Main`, garantindo que cada responsabilidade permanecesse em seu devido lugar sem misturar regras de negócio, comandos JPA e interação de console.
- **Ajustes finos no controle de datas das recorrências:** Garantir a consistência das datas durante a geração mensal por competência (`MM/yyyy`), tratando vencimentos nos dias 29, 30 ou 31 em meses mais curtos sem lançar exceções de data inválida e mantendo o vínculo correto com o período de vigência.
- **Definição completa dos métodos necessários em cada camada:** Mapear de forma antecipada todos os contratos e operações exigidos pelo domínio antes de conectar a interface. Durante a revisão do código, isso ficou evidente ao identificar que o método `atualizar` já existia em `TransacaoService` mas ainda não estava exposto na `ConsoleUI` (sendo então conectado à opção `12. Editar transação`), além da necessidade de criar consultas distintas para ordenação por ID e por data de vencimento.

## 6. Uso de Inteligência Artificial

Em conformidade com a política de IA do desafio DEV1, registro de forma transparente como ferramentas de Inteligência Artificial foram utilizadas ao longo do projeto.

Meu fluxo de trabalho não foi de cópia automática sem revisão: utilizei a IA como fonte de referências, gabaritos iniciais e revisão técnica, enquanto fui programando e integrando as classes no IntelliJ, conferindo cada etapa, tomando decisões de melhoria e testando a aplicação na prática.

**O que eu mesmo conduzi, programei e validei:**
- **Ambiente e persistência real:** Configuração do Java 21, Maven e PostgreSQL, criação do banco `fincore_db` e validação da gravação dos dados (incluindo encerrar e reabrir o sistema para confirmar a persistência).
- **Codificação, integração e anotações próprias:** Escrita e montagem das classes entre `domain`, `repository`, `service`, `ui` e `Main` a partir das referências estudadas, mantendo comentários próprios sobre decisões como `FetchType.LAZY` em `@ManyToOne`, o construtor protegido exigido pelo JPA e a diferença entre `persist` (`INSERT`) e `merge` (`UPDATE`).
- **Decisões de projeto e revisão crítica:** Avaliação do código durante os testes — como manter duas opções de ordenação na listagem geral (por ID e por data de vencimento) e identificar o método `atualizar` sem uso em `TransacaoService`, conectando-o à opção `12. Editar transação` no menu.
- **Testes e cuidados finais da entrega:** Execução ponta a ponta dos cenários principais (cadastro, cancelamento, geração de recorrência em fevereiro, listagens ordenadas e demais fluxos), revisão do `.gitignore`, identificação do alerta `Multiple root tags` no `README.md`, substituição da senha no `persistence.xml` e condução dos envios no GitHub.

**Onde a IA atuou como gabarito, apoio e revisão:**
- **Referências e estrutura:** Exemplos e gabaritos para estruturar camadas, consultas JPQL, pipelines com `Java Streams` (`FluxoCaixaService`), `BigDecimal`, `Optional`, sobrecarga de métodos e montagem da `ConsoleUI`/`Main`.
- **Ajuste de dias na competência (`RecorrenciaService`):** Para tratar meses com menos de 31 dias sem gerar datas inválidas, adotei a solução sugerida combinando `competencia.lengthOfMonth()` e `Math.min(diaVencimento, competencia.lengthOfMonth())`, revisando em seguida como a regra funciona.
- **Revisão e depuração:** Checagem de erros pontuais de sintaxe ou parâmetros (como `dataFim` na sobrecarga de `gerarResumo`), conferência das travas de estado e validação do tratamento de exceções no console.
- **Documentação e fluxo Git:** Revisão de Javadoc, estruturação do `README.md`, organização deste relatório técnico e orientação nos comandos de Git e Pull Request.

## 7. Validação e Testes Manuais

Na ausência de testes automatizados nesta entrega, os fluxos críticos foram validados manualmente de ponta a ponta via `ConsoleUI` contra o banco PostgreSQL (`fincore_db`). A matriz abaixo resume os cenários verificados:

| Módulo | Cenário Testado | Resultado Verificado |
| :--- | :--- | :--- |
| **Transações e Ciclo de Vida** | Cadastro (`PENDENTE` e `LIQUIDADO`), edição (opção `12`) e cancelamento (`CANCELADO`) | Registros persistidos e atualizados corretamente; transações canceladas mantidas no histórico sem `dataLiquidacao` |
| **Regras de Estado** | Liquidação duplicada ou de item cancelado; edição ou cancelamento de transação já liquidada | Operações bloqueadas pelas validações de domínio, com exibição de aviso no console sem encerrar a execução |
| **Entradas e Precisão Monetária** | Valores com vírgula ou ponto, datas fora de `dd/MM/yyyy`, campos numéricos inválidos e valores não positivos | Vírgula convertida corretamente para `BigDecimal (15, 2)`; entradas inválidas interceptadas com mensagens claras |
| **Visões Operacionais** | Listagem geral (opção `2`), contas a pagar, contas a receber e contas vencidas | Alternância validada em JPQL entre ordenação por ID e por `dataVencimento`; filtros separando corretamente receitas, despesas pendentes e vencidas |
| **Recorrências Mensais** | Cadastro, geração de vencimento dia `31` na competência `2027-02`, reexecução no mesmo período e desativação | Vencimento ajustado automaticamente para `28/02/2027` (`PENDENTE`); duplicidade bloqueada na mesma competência; recorrência desativada excluída das próximas gerações |
| **Fluxo de Caixa** | Consulta por intervalo de datas com e sem filtro por categoria | Separação exata entre Realizado (`LIQUIDADO` por `dataLiquidacao`) e Previsto (`PENDENTE` por `dataVencimento`), desconsiderando `CANCELADO` |
| **Persistência** | Encerramento e reinicialização completa da aplicação após os lançamentos | Registros gravados no PostgreSQL recuperados integralmente na sessão seguinte |

## 8. Possíveis Melhorias Futuras
- Adicionar testes automatizados (unitários com JUnit/Mockito para regras de domínio e serviços, e de integração com banco de dados).
- Incluir exportação de relatórios de fluxo de caixa em CSV ou PDF e filtros adicionais (como intervalo de competências ou status).
- Evoluir a interface para uma API REST ou aplicação web/gráfica com documentação OpenAPI/Swagger.
- Containerizar a aplicação e o PostgreSQL com `Dockerfile` e `docker-compose.yml` para facilitar a execução reprodutível.

## 9. Conclusão
O desafio DEV1 foi concluído com um núcleo financeiro funcional, persistido em PostgreSQL via JPA/Hibernate e organizado em camadas claras. A separação entre domínio, persistência, serviços e interface permitiu validar regras críticas de integridade, recorrências e fluxo de caixa com rastreabilidade no Git e documentação completa do processo de desenvolvimento.