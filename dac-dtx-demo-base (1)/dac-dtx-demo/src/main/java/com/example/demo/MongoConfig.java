package com.example.demo;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configura o MongoClient a partir da URI definida em application.properties.
 *
 * Carregado quando app.dao.impl for: mongo, 2pc, outbox ou saga.
 * Evita falha de startup quando app.mongo.uri não está configurado (ex.: modo jpa/jdbc).
 *
 * Em produção, use variável de ambiente:
 *   export APP_MONGO_URI=mongodb+srv://user:pass@host/...
 *   app.mongo.uri=${APP_MONGO_URI}
 */
@Configuration
@ConditionalOnExpression(
    "'${app.dao.impl:jpa}'.equals('mongo') or " +
    "'${app.dao.impl:jpa}'.equals('2pc')   or " +
    "'${app.dao.impl:jpa}'.equals('outbox') or " +
    "'${app.dao.impl:jpa}'.equals('saga')"
)
public class MongoConfig {

    @Value("${app.mongo.uri}")
    private String uri;

    @Bean
    public MongoClient mongoClient() {
        return MongoClients.create(uri);
    }
}
