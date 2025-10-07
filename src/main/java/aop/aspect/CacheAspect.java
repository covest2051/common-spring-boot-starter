package aop.aspect;

import aop.config.StarterProperties;
import aop.util.SimpleCache;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;

import java.util.Arrays;
import java.util.Objects;

@Aspect
@Slf4j
public class CacheAspect {
    private final SimpleCache simpleCache;

    public CacheAspect(StarterProperties props) {
        this.simpleCache = new SimpleCache(props.getCacheLifetimeDuration());
    }

    @Around("@annotation(aop.annotation.Cached)")
    public Object around(ProceedingJoinPoint pjp) throws Throwable {
        Object[] args = pjp.getArgs();
        String methodSignature = pjp.getSignature().toLongString();
        int key = Objects.hash(methodSignature, Arrays.deepHashCode(args));

        Object cachedValue = simpleCache.get(key);
        if (cachedValue != null) {
            log.info("Returning cached result for key {}", key);
            return cachedValue;
        }

        Object result = pjp.proceed();

        simpleCache.put(key, result);
        return result;
    }
}
