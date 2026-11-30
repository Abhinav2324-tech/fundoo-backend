/*
 * Measures how long service calls take and logs their duration while leaving
 * their results unchanged.
 */
package com.bridgelabz.fundoonotes.config;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Aspect
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class ServiceTimingAspect {
    private static final Logger LOG = LoggerFactory.getLogger(ServiceTimingAspect.class);

    @Around("execution(public * com.bridgelabz.fundoonotes.service.*Service.*(..))")
    public Object measure(ProceedingJoinPoint invocation) throws Throwable {
        // Take a timestamp before calling the service so the elapsed time can be logged afterward.
        if (!LOG.isDebugEnabled()) {
            return invocation.proceed();
        }
        long started = System.nanoTime();
        try {
            return invocation.proceed();
        } finally {
            LOG.debug("{} took {} ms", invocation.getSignature().toShortString(),
                    (System.nanoTime() - started) / 1_000_000);
        }
    }
}
