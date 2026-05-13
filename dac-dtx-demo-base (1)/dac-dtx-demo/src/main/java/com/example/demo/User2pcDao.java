package com.example.demo;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Implementação de Transação Distribuída usando Two-Phase Commit (2PC).
 * Coordena a persistência entre H2 (via UserXaDao) e MongoDB.
 *
 * Nota: O MongoDB suporta transações multi-documento desde a v4.0,
 * mas aqui simulamos a coordenação manual.
 */
@Repository
@Qualifier("2pc")
@ConditionalOnProperty(name = "app.dao.impl", havingValue = "2pc")
public class User2pcDao implements UserDao {

    private final UserXaDao userXaDao;
    private final UserJdbcDao userJdbcDao;
    private final UserMongoDao userMongoDao;
    private final XATransactionCoordinator coordinator;

    public User2pcDao(UserXaDao userXaDao, UserJdbcDao userJdbcDao, UserMongoDao userMongoDao, XATransactionCoordinator coordinator) {
        this.userXaDao = userXaDao;
        this.userJdbcDao = userJdbcDao;
        this.userMongoDao = userMongoDao;
        this.coordinator = coordinator;
    }

    @Override
    public void save(UserEntity user) {
        try {
            coordinator.begin();

            // Fase de Escrita (dentro da transação XA para o H2)
            userXaDao.save(user);

            // Para o MongoDB, como não estamos usando um driver XA nativo aqui,
            // simulamos a participação no 2PC.
            userMongoDao.save(user);

            // Fase 1: Prepare
            boolean canCommit = coordinator.prepare();

            if (canCommit) {
                // Fase 2: Commit
                coordinator.commit();
                System.out.println("[2PC] Transação finalizada com sucesso em ambos os bancos.");
            } else {
                // Fase 2: Rollback
                coordinator.rollback();
                // No caso do Mongo, teríamos que remover manualmente se o prepare falhasse
                userMongoDao.delete(user.getId());
                System.err.println("[2PC] Transação abortada. Rollback executado.");
            }
        } catch (Exception e) {
            try {
                coordinator.rollback();
                if (user.getId() != null) {
                    userMongoDao.delete(user.getId());
                }
            } catch (Exception ex) {
                ex.printStackTrace();
            }
            throw new RuntimeException("Erro na transação 2PC", e);
        }
    }

    @Override
    public UserEntity findById(Long id) {
        return userJdbcDao.findById(id);
    }

    @Override
    public List<UserEntity> findAll() {
        return userJdbcDao.findAll();
    }

    @Override
    public void update(UserEntity user) {
        // Implementação similar ao save para 2PC
    }

    @Override
    public void delete(Long id) {
        // Implementação similar ao save para 2PC
    }
}