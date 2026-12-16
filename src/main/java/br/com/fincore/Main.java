package br.com.fincore;

import br.com.fincore.repository.RecorrenciaRepository;
import br.com.fincore.repository.RecorrenciaRepositoryImpl;
import br.com.fincore.repository.TransacaoRepository;
import br.com.fincore.repository.TransacaoRepositoryImpl;
import br.com.fincore.service.FluxoCaixaService;
import br.com.fincore.service.RecorrenciaService;
import br.com.fincore.service.TransacaoService;
import br.com.fincore.ui.ConsoleUI;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;

/**
 * Classe principal da aplicação FinCore.
 * Responsável por inicializar a conexão JPA, montar o grafo de dependências entre
 * repositórios, serviços e interface de usuário, e garantir o fechamento seguro dos recursos.
 */

public class Main {
    public static void main(String[] args) {
        EntityManagerFactory emf = null;
        EntityManager em = null;

        try {
            emf = Persistence.createEntityManagerFactory("fincore-pu");
            em = emf.createEntityManager();

            // 1. Camada de Persistência (Repositories)
            TransacaoRepository transacaoRepository = new TransacaoRepositoryImpl(em);
            RecorrenciaRepository recorrenciaRepository = new RecorrenciaRepositoryImpl(em);

            // 2. Camada de Negócio (Services)
            TransacaoService transacaoService = new TransacaoService(transacaoRepository);
            RecorrenciaService recorrenciaService = new RecorrenciaService(recorrenciaRepository, transacaoRepository);
            FluxoCaixaService fluxoCaixaService = new FluxoCaixaService(transacaoRepository);

            // 3. Camada de Interface (Console UI)
            ConsoleUI ui = new ConsoleUI(transacaoService, recorrenciaService, fluxoCaixaService);
            ui.iniciar();

        } catch (Exception e) {
            System.out.println("Erro ao iniciar o sistema FinCore:");
            e.printStackTrace();
        } finally {
            // Libera as conexões abertas com o PostgreSQL ao encerrar o sistema
            if (em != null && em.isOpen()) {
                em.close();
            }
            if (emf != null && emf.isOpen()) {
                emf.close();
            }
        }
    }
}