package aop.config;

import aop.aspect.CacheAspect;
import aop.aspect.LogDatasourceErrorAspect;
import aop.kafka.KafkaProducerService;
import aop.repository.ErrorLogRepository;
import aop.service.ErrorLogService;
import aop.util.SimpleCache;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.*;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.*;
import org.springframework.core.env.Environment;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.scheduling.annotation.EnableAsync;

@Configuration
@EnableConfigurationProperties(StarterProperties.class)
@EnableAspectJAutoProxy(proxyTargetClass = true)
@EnableAsync
public class CommonAutoConfiguration {

    @Bean
    public SimpleCache simpleCache(StarterProperties props) {
        return new SimpleCache(props.getCacheLifetimeDuration());
    }

    @Bean
    @ConditionalOnProperty(prefix = "common.starter", name = "enable-cache-aspect", havingValue = "true", matchIfMissing = true)
    @ConditionalOnBean(SimpleCache.class)
    public CacheAspect cacheAspect(StarterProperties props) {
        return new CacheAspect(props);
    }

    @Configuration
    @ConditionalOnClass(name = "org.springframework.kafka.core.KafkaTemplate")
    static class KafkaConfiguration {
        @Bean
        @ConditionalOnProperty(prefix = "common.starter", name = "enable-kafka", havingValue = "true", matchIfMissing = true)
        @ConditionalOnBean(org.springframework.kafka.core.KafkaTemplate.class)
        public KafkaProducerService kafkaProducerService(org.springframework.kafka.core.KafkaTemplate<String, String> kafkaTemplate) {
            return new KafkaProducerService(kafkaTemplate);
        }
    }

    @Configuration
    @ConditionalOnClass(name = "org.springframework.data.jpa.repository.JpaRepository")
    @ConditionalOnProperty(prefix = "common.starter", name = "enable-db-fallback", havingValue = "true", matchIfMissing = true)
    @EnableJpaRepositories(basePackages = "aop.repository")
    @EntityScan(basePackages = "aop.dto")
    static class JpaConfiguration {
        @Bean
        @ConditionalOnBean(ErrorLogRepository.class)
        public ErrorLogService errorLogService(ErrorLogRepository repo) {
            return new ErrorLogService(repo);
        }
    }

    @Bean
    @ConditionalOnProperty(prefix = "common.starter", name = "enable-log-datasource-aspect", havingValue = "true", matchIfMissing = true)
    public LogDatasourceErrorAspect logDatasourceErrorAspect(Environment environment,
                                                             StarterProperties props,
                                                             @Autowired(required = false) KafkaProducerService kafkaProducerService,
                                                             @Autowired(required = false) ErrorLogService errorLogService) {
        String topic = props.getKafkaTopic();
        return new LogDatasourceErrorAspect(kafkaProducerService, environment, errorLogService, topic);
    }
}
