package com.example.demo;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Implementação de Transação Distribuída usando o padrão Outbox.
 * Salva a entidade e um evento na mesma transação local (H2),
 * e um processo separado (ou após o commit) sincroniza com o MongoDB.
 */
@Repository
@Qualifier("outbox")
@ConditionalOnProperty(name = "app.dao.impl", havingValue = "outbox")
public class UserOutboxDao implements UserDao {

    private final UserJdbcDao userJdbcDao;
    private final UserMongoDao userMongoDao;
    private final JdbcTemplate jdbcTemplate;

    public UserOutboxDao(UserJdbcDao userJdbcDao, UserMongoDao userMongoDao, JdbcTemplate jdbcTemplate) {
        this.userJdbcDao = userJdbcDao;
        this.userMongoDao = userMongoDao;
        this.jdbcTemplate = jdbcTemplate;

        // Criar tabela de outbox se não existir
        this.jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS outbox (id IDENTITY PRIMARY KEY, payload VARCHAR(255), status VARCHAR(20))");
    }

    @Override
    @Transactional
    public void save(UserEntity user) {
        // 1. Salva no banco local (H2)
        userJdbcDao.save(user);

        // 2. Salva na tabela de Outbox (mesma transação)
        String payload = "SAVE:" + user.getName() + ":" + user.getEmail() + ":" + user.getId();
        jdbcTemplate.update("INSERT INTO outbox (payload, status) VALUES (?, ?)", payload, "PENDING");

        System.out.println("[Outbox] Registro e evento salvos no H2. Sincronização pendente...");

        // 3. Simulação do Relay (em um cenário real seria assíncrono)
        relayEvents();
    }

    private void relayEvents() {
        List<Long> pendingIds = jdbcTemplate.queryForList("SELECT id FROM outbox WHERE status = 'PENDING'", Long.class);

        for (Long outboxId : pendingIds) {
            String payload = jdbcTemplate.queryForObject("SELECT payload FROM outbox WHERE id = ?", String.class, outboxId);
            try {
                // Parse payload e salva no Mongo
                String[] parts = payload.split(":");
                if (parts[0].equals("SAVE")) {
                    UserEntity user = new UserEntity(parts[1], parts[2]);
                    user.setId(Long.parseLong(parts[3]));
                    userMongoDao.save(user);
                }

                // Marca como processado
                jdbcTemplate.update("UPDATE outbox SET status = 'PROCESSED' WHERE id = ?", outboxId);
                System.out.println("[Outbox] Evento " + outboxId + " sincronizado com MongoDB.");
            } catch (Exception e) {
                System.err.println("[Outbox] Erro ao sincronizar evento " + outboxId + ": " + e.getMessage());
                jdbcTemplate.update("UPDATE outbox SET status = 'FAILED' WHERE id = ?", outboxId);
            }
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