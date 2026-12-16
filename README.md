# FinCore — Sistema de Gestão Financeira

Sistema de gestão financeira desenvolvido em **Java 21** com **Jakarta Persistence (JPA / Hibernate)** e **PostgreSQL**, estruturado em camadas com foco em regras de domínio, integridade transacional e desacoplamento.

## Funcionalidades

- **Gestão de Transações:** Cadastro, edição, liquidação e cancelamento de receitas e despesas com validação de regras de ciclo de vida.
- **Visões Operacionais:** Listagem geral (ordenada por ID ou por vencimento), contas a pagar, contas a receber e contas vencidas.
- **Recorrências Mensais:** Cadastro de compromissos fixos com geração automática por competência (`MM/yyyy`), prevenção de duplicidade e ajuste automático para meses com menos de 31 dias.
- **Fluxo de Caixa:** Relatório consolidado por período e filtro opcional por categoria, separando **Regime Realizado** (por data de liquidação) e **Regime Previsto** (por data de vencimento).

## Arquitetura do Projeto

```text
src/main/java/br/com/fincore/
├── domain/       # Entidades JPA, Enums e regras de negócio intrínsecas
├── repository/   # Contratos e implementações JPA/JPQL com controle transacional
├── service/      # Orquestração de casos de uso, recorrências e cálculo de fluxo de caixa
├── ui/           # Interface de linha de comando (CLI) desacoplada da persistência
└── Main.java     # Composição manual de dependências e ciclo de vida do EntityManager
```

## Como Executar Localmente

1. **Pré-requisitos:** Java 21, Maven e PostgreSQL instalados.
2. **Banco de Dados:** Crie um banco vazio no PostgreSQL chamado `fincore_db`:
   ```sql
   CREATE DATABASE fincore_db;
   ```
3. **Configuração:** Abra `src/main/resources/META-INF/persistence.xml` e informe usuário e senha do seu PostgreSQL:
   ```xml
   <properties>
       <property name="jakarta.persistence.jdbc.user" value="postgres"/>
       <property name="jakarta.persistence.jdbc.password" value="SUA_SENHA_AQUI"/>
   </properties>
   ```
4. **Execução:** Execute a classe `br.com.fincore.Main` pela IDE ou via Maven:
   ```bash
   mvn compile exec:java -Dexec.mainClass="br.com.fincore.Main"
   ```