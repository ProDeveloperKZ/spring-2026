package kz.kbtu.tasktracker.aop;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

// Logs how long each service method takes
@Aspect
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
class ExecutionTimeAspect {

    private static final Logger log = LoggerFactory.getLogger("timing");

    @Around("kz.kbtu.tasktracker.aop.Pointcuts.serviceLayer()")
    Object timeServiceCall(ProceedingJoinPoint pjp) throws Throwable {
        long startNanos = System.nanoTime();
        String outcome = "ok";
        try {
            return pjp.proceed();
        } catch (Throwable ex) {
            outcome = ex.getClass().getSimpleName();
            throw ex;
        } finally {
            long elapsedMs = (System.nanoTime() - startNanos) / 1_000_000;
            log.info("{} completed ({}) in {} ms", pjp.getSignature().toShortString(), outcome, elapsedMs);
        }
    }
}
