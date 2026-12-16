package br.com.fincore.repository;

import br.com.fincore.domain.StatusTransacao;
import br.com.fincore.domain.TipoTransacao;
import br.com.fincore.domain.Transacao;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;

import java.util.List;
import java.util.Optional;

/**
 * Implementação JPA/Hibernate do repositório de transações.
 * Isola o controle transacional e consultas JPQL da camada de serviço.
 */

public class TransacaoRepositoryImpl implements TransacaoRepository{

    private  final EntityManager em;

    public TransacaoRepositoryImpl(EntityManager em) {
        this.em = em;
    }

    @Override
    public Transacao salvar(Transacao transacao) {
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            if (transacao.getId() == null) {
                // Se ainda não tem ID, é um registro novo -> faz INSERT no banco.
                em.persist(transacao);
            } else {
                // Se já tem ID, já existe no banco -> faz UPDATE nos dados.
                transacao = em.merge(transacao);
            }
            tx.commit();
            return transacao;
        } catch (Exception e) {
            if (tx.isActive()) {
                tx.rollback();
            }
            throw e;
        }
    }

    @Override
    public Optional<Transacao> buscarPorId(Long id) {
        // Busca direta pela chave primária. Se não achar, retorna Optional.empty().
        Transacao encontrada = em.find(Transacao.class, id);
        return Optional.ofNullable(encontrada);
    }

    @Override
    public List<Transacao> listarTodas() {
        return em.createQuery("SELECT t FROM Transacao t ORDER BY t.id ASC", Transacao.class)
                .getResultList();
    }
    @Override
    public List<Transacao> listarTodasPorVencimento() {
        String jpql = "SELECT t FROM Transacao t ORDER BY t.dataVencimento ASC";
        return em.createQuery(jpql, Transacao.class)
                .getResultList();
    }

    @Override
    public List<Transacao> buscarPorTipoEStatus(TipoTransacao tipo, StatusTransacao status) {
        String jpql = "SELECT t FROM Transacao t WHERE t.tipo = :tipo AND t.status = :status ORDER BY t.dataVencimento ASC";
        return em.createQuery(jpql, Transacao.class)
                .setParameter("tipo", tipo)
                .setParameter("status", status)
                .getResultList();
    }

    @Override
    public boolean existePorRecorrenciaECompetencia(Long recorrenciaId, String competencia) {
        String jpql = "SELECT COUNT(t) FROM Transacao t WHERE t.recorrencia.id = :recorrenciaId AND t.competencia = :competencia";
        Long quantidade = em.createQuery(jpql, Long.class)
                .setParameter("recorrenciaId", recorrenciaId)
                .setParameter("competencia", competencia)
                .getSingleResult();
        return quantidade > 0;
    }
}
