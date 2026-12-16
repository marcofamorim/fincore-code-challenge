package br.com.fincore.repository;

import br.com.fincore.domain.RecorrenciaMensal;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;

import java.util.List;
import java.util.Optional;

/**
 * Implementação JPA/Hibernate do repositório de recorrências mensais.
 */

public class RecorrenciaRepositoryImpl implements RecorrenciaRepository{

    private final EntityManager em;

    public RecorrenciaRepositoryImpl(EntityManager em) {
        this.em = em;
    }

    @Override
    public RecorrenciaMensal salvar(RecorrenciaMensal recorrencia) {
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            if (recorrencia.getId() == null){
                em.persist(recorrencia);
            } else {
                recorrencia = em.merge(recorrencia);
            }
            tx.commit();
            return recorrencia;
        } catch (Exception e) {
            if (tx.isActive()) {
                tx.rollback();
                }
            throw e;
        }
    }

    @Override
    public Optional<RecorrenciaMensal> buscarPorId(long id) {
        RecorrenciaMensal encontrada = em.find(RecorrenciaMensal.class, id);
        return Optional.ofNullable(encontrada);
    }

    @Override
    public List<RecorrenciaMensal> listarTodas() {
        String jpql = "SELECT r FROM RecorrenciaMensal r ORDER BY r.diaVencimento ASC";
        return em.createQuery(jpql, RecorrenciaMensal.class).getResultList();
    }

    @Override
    public List<RecorrenciaMensal> listarAtivas() {
        String jpql = "SELECT r FROM RecorrenciaMensal r WHERE r.ativa = true ORDER BY r.diaVencimento ASC";
        return em.createQuery(jpql, RecorrenciaMensal.class).getResultList();
    }
}
