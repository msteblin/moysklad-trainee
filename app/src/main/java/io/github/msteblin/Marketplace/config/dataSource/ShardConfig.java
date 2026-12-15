package io.github.msteblin.Marketplace.config.dataSource;

import com.zaxxer.hikari.HikariDataSource;
import io.github.msteblin.Marketplace.sharding.ShardRoutingDataSource;
import jakarta.persistence.EntityManagerFactory;
import org.flywaydb.core.Flyway;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.jdbc.autoconfigure.DataSourceProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.DependsOn;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.orm.jpa.LocalContainerEntityManagerFactoryBean;
import org.springframework.orm.jpa.vendor.HibernateJpaVendorAdapter;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import javax.sql.DataSource;
import java.util.Map;

@Configuration
@EnableJpaRepositories(
        basePackages = {
                "io.github.msteblin.Marketplace.entity.cartGood"
        },
        entityManagerFactoryRef = "shardEntityManagerFactory",
        transactionManagerRef = "shardTransactionManager"
)
public class ShardConfig {
    @Bean
    @ConfigurationProperties("spring.datasource.shard-0")
    public DataSourceProperties shard0DataSourceProperties() {
        return new DataSourceProperties();
    }

    @Bean
    public DataSource shard0DataSource() {
        return shard0DataSourceProperties()
                .initializeDataSourceBuilder()
                .type(HikariDataSource.class)
                .build();
    }

    @Bean(initMethod = "migrate")
    public Flyway shard0Flyway(@Qualifier("shard0DataSource") DataSource dataSource) {
        return Flyway.configure()
                .dataSource(dataSource)
                .locations("classpath:db/migration/shard")
                .lockRetryCount(120)
                .load();
    }

    @Bean
    @ConfigurationProperties("spring.datasource.shard-1")
    public DataSourceProperties shard1DataSourceProperties() {
        return new DataSourceProperties();
    }

    @Bean
    public DataSource shard1DataSource() {
        return shard1DataSourceProperties()
                .initializeDataSourceBuilder()
                .type(HikariDataSource.class)
                .build();
    }

    @Bean(initMethod = "migrate")
    public Flyway shard1Flyway(@Qualifier("shard1DataSource") DataSource dataSource) {
        return Flyway.configure()
                .dataSource(dataSource)
                .locations("classpath:db/migration/shard")
                .lockRetryCount(120)
                .load();
    }

    @Bean
    public DataSource shardRoutingDataSource(
            @Qualifier("shard0DataSource") DataSource shard0,
            @Qualifier("shard1DataSource") DataSource shard1
    ) {
        ShardRoutingDataSource routing = new ShardRoutingDataSource();
        routing.setTargetDataSources(Map.of(0, shard0, 1, shard1));
        routing.setDefaultTargetDataSource(shard0);
        routing.afterPropertiesSet();
        return routing;
    }

    @Bean
    @DependsOn({"shard0Flyway", "shard1Flyway"})
    public LocalContainerEntityManagerFactoryBean shardEntityManagerFactory(
            @Qualifier("shardRoutingDataSource") DataSource routingDataSource
    ) {
        LocalContainerEntityManagerFactoryBean em = new LocalContainerEntityManagerFactoryBean();
        em.setDataSource(routingDataSource);
        em.setPackagesToScan("io.github.msteblin.Marketplace.entity.cartGood");
        em.setJpaVendorAdapter(new HibernateJpaVendorAdapter());
        em.setJpaPropertyMap(Map.of("hibernate.hbm2ddl.auto", "validate"));
        em.setPersistenceUnitName("shard");
        return em;
    }

    @Bean
    public PlatformTransactionManager shardTransactionManager(
            @Qualifier("shardEntityManagerFactory") EntityManagerFactory emf
    ) {
        return new JpaTransactionManager(emf);
    }

    @Bean
    public TransactionTemplate shardTransactionTemplate(
            @Qualifier("shardTransactionManager") PlatformTransactionManager shardTxManager
    ) {
        return new TransactionTemplate(shardTxManager);
    }
}
