package aop.aspect;

import aop.annotation.LogDatasourceError;
import aop.kafka.KafkaProducerService;
import aop.service.ErrorLogService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.AfterThrowing;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.core.env.Environment;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@Aspect
public class LogDatasourceErrorAspect {
    private final KafkaProducerService producerService;
    private final Environment environment;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final ErrorLogService errorLogService;
    private final String topic;

    public LogDatasourceErrorAspect(KafkaProducerService producerService,
                                    Environment environment,
                                    ErrorLogService errorLogService,
                                    String topic) {
        this.producerService = producerService;
        this.environment = environment;
        this.errorLogService = errorLogService;
        this.topic = topic;
    }

    @Pointcut("@annotation(aop.annotation.LogDatasourceError)")
    public void annotatedMethods() { }

    @AfterThrowing(pointcut = "annotatedMethods()", throwing = "e")
    public void handleException(JoinPoint joinPoint, Exception e) {
        log.error("AFTER EXCEPTION {}", joinPoint.getSignature().toShortString());

        String microserviceName = environment.getProperty("spring.application.name", "unknown-service");

        String payload = buildMessage(joinPoint, e, microserviceName);

        Map<String, String> headers = new HashMap<>();

        LogDatasourceError annotation = ((MethodSignature) joinPoint.getSignature())
                .getMethod()
                .getAnnotation(LogDatasourceError.class);
        String level = (annotation != null) ? annotation.value() : "ERROR";

        headers.put("type", level);

        try {
            if (producerService != null) {
                producerService.sendMessageWithHeaders(topic, microserviceName, payload, headers);
            } else {
                throw new IllegalStateException("Kafka producer not available");
            }
        } catch (Exception ex) {
            log.error("Failed to send to Kafka topic {}, saving to DB fallback", topic, ex);
            if (errorLogService != null) {
                errorLogService.saveFallback(topic, microserviceName, payload, headers, microserviceName);
            } else {
                log.error("ErrorLogService not available; payload: {}", payload);
            }
        }

        log.error("Error occurred: ", e);
    }

    private String buildMessage(JoinPoint joinPoint, Exception e, String microserviceName) {
        Map<String, Object> map = new HashMap<>();
        map.put("service", microserviceName);
        map.put("timestamp", Instant.now().toString());
        map.put("signature", joinPoint.getSignature().toShortString());
        map.put("args", joinPoint.getArgs());
        map.put("exceptionClass", e.getClass().getName());
        map.put("message", e.getMessage());
        map.put("stacktrace", getStackTraceAsString(e));

        try {
            return objectMapper.writeValueAsString(map);
        } catch (JsonProcessingException jsonEx) {
            log.error("Failed to serialize error message", jsonEx);
            return String.format("{service: %s, error: %s}", microserviceName, e.toString());
        }
    }

    private String getStackTraceAsString(Throwable e) {
        StringWriter sw = new StringWriter();
        PrintWriter pw = new PrintWriter(sw);
        e.printStackTrace(pw);
        return sw.toString();
    }
}
