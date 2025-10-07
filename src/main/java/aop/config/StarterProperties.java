package aop.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "common.starter")
public class StarterProperties {
    private boolean enableCacheAspect = true;
    private boolean enableLogDatasourceAspect = true;
    private boolean enableKafka = true;
    private String kafkaTopic = "SERVICE_LOGS";
    private String serviceName;
    private long cacheLifetimeDuration = 1_000_000L;

    public boolean isEnableCacheAspect() { return enableCacheAspect; }
    public void setEnableCacheAspect(boolean enableCacheAspect) { this.enableCacheAspect = enableCacheAspect; }

    public boolean isEnableLogDatasourceAspect() { return enableLogDatasourceAspect; }
    public void setEnableLogDatasourceAspect(boolean enableLogDatasourceAspect) { this.enableLogDatasourceAspect = enableLogDatasourceAspect; }

    public boolean isEnableKafka() { return enableKafka; }
    public void setEnableKafka(boolean enableKafka) { this.enableKafka = enableKafka; }

    public String getKafkaTopic() { return kafkaTopic; }
    public void setKafkaTopic(String kafkaTopic) { this.kafkaTopic = kafkaTopic; }

    public String getServiceName() { return serviceName; }
    public void setServiceName(String serviceName) { this.serviceName = serviceName; }

    public long getCacheLifetimeDuration() { return cacheLifetimeDuration; }
    public void setCacheLifetimeDuration(long cacheLifetimeDuration) { this.cacheLifetimeDuration = cacheLifetimeDuration; }
}
