package com.example.demo;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Implementação de Transação Distribuída usando o padrão SAGA (Coreografia).
 * Executa uma série de transações locais. Se uma falhar, executa ações de compensação.
 */
@Repository
@Qualifier("saga")
@ConditionalOnProperty(name = "app.dao.impl", havingValue = "saga")
public class UserSagaDao implements UserDao {

    private final UserJdbcDao userJdbcDao;
    private final UserMongoDao userMongoDao;

    public UserSagaDao(UserJdbcDao userJdbcDao, UserMongoDao userMongoDao) {
        this.userJdbcDao = userJdbcDao;
        this.userMongoDao = userMongoDao;
    }

    @Override
    public void save(UserEntity user) {
        System.out.println("[SAGA] Iniciando sequência de transações...");

        // Passo 1: Salvar no H2
        try {
            userJdbcDao.save(user);
            System.out.println("[SAGA] Passo 1: Sucesso no H2.");
        } catch (Exception e) {
            System.err.println("[SAGA] Falha no Passo 1. Abortando.");
            throw new RuntimeException("Falha no H2", e);
        }

        // Passo 2: Salvar no MongoDB
        try {
            // Simulação de erro para teste de compensação (opcional)
            // if (user.getName().equals("fail")) throw new RuntimeException("Simulated Mongo Failure");

            userMongoDao.save(user);
            System.out.println("[SAGA] Passo 2: Sucesso no MongoDB.");
        } catch (Exception e) {
            System.err.println("[SAGA] Falha no Passo 2. Iniciando compensação...");
            compensateH2(user.getId());
            throw new RuntimeException("Falha no MongoDB, compensação executada no H2", e);
        }

        System.out.println("[SAGA] Transação completa.");
    }

    private void compensateH2(Long id) {
        try {
            userJdbcDao.delete(id);
            System.out.println("[SAGA] Compensação: Registro removido do H2.");
        } catch (Exception e) {
            System.err.println("[SAGA] CRÍTICO: Falha na compensação do H2!");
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
        // Implementação similar
    }

    @Override
    public void delete(Long id) {
        // Implementação similar
    }
}