package br.com.painel.core.configuration;

import org.neo4j.driver.AuthTokens;
import org.neo4j.driver.Config;
import org.neo4j.driver.Driver;
import org.neo4j.driver.GraphDatabase;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.TimeUnit;

@Configuration
public class ConfiguracaoNeo4j {

    @Bean(destroyMethod = "close")
    Driver neo4jDriver(
            @Value("${painel.grafo.uri}") String uri,
            @Value("${painel.grafo.usuario}") String usuario,
            @Value("${painel.grafo.senha}") String senha) {
        var config = Config.builder()
                .withConnectionTimeout(2, TimeUnit.SECONDS)
                .withMaxTransactionRetryTime(0, TimeUnit.SECONDS)
                .build();
        return GraphDatabase.driver(uri, AuthTokens.basic(usuario, senha), config);
    }
}
