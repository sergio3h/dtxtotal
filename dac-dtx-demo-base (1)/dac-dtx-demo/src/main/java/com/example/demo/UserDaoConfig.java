package com.example.demo;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Seleciona a implementação de UserDao baseado em app.dao.impl.
 *
 * Valores válidos:
 *   jpa    → UserJpaDao   (EntityManager, padrão)
 *   jdbc   → UserJdbcDao  (DataSource direto)
 *   mongo  → UserMongoDao (MongoDB driver)
 *   2pc    → User2pcDao   (Two-Phase Commit via XA)
 *   outbox → UserOutboxDao (padrão Outbox)
 *   saga   → UserSagaDao  (padrão SAGA com compensação)
 *
 * @author DAC
 * @version 1.0
 */
@Configuration
public class UserDaoConfig {

    @Value("${app.dao.impl:jpa}")
    private String daoImpl;

    @Bean
    public UserDao userDao(
            ObjectProvider<UserJpaDao>    jpaDao,
            ObjectProvider<UserJdbcDao>   jdbcDao,
            ObjectProvider<UserMongoDao>  mongoDao,
            ObjectProvider<User2pcDao>    user2pcDao,
            ObjectProvider<UserOutboxDao> userOutboxDao,
            ObjectProvider<UserSagaDao>   userSagaDao) {

        return switch (daoImpl) {
            case "jdbc"   -> jdbcDao.getObject();
            case "mongo"  -> mongoDao.getObject();
            case "2pc"    -> user2pcDao.getObject();
            case "outbox" -> userOutboxDao.getObject();
            case "saga"   -> userSagaDao.getObject();
            default       -> jpaDao.getObject(); // "jpa" e qualquer valor desconhecido
        };
    }
}
