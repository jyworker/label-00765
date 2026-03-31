package com.excelimport.aop;

import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.springframework.stereotype.Component;

@Slf4j
@Aspect
@Component
public class OperationLogAspect {

    @Pointcut("execution(* com.excelimport.controller..*.*(..))")
    public void controllerPointcut() {}

    @Around("controllerPointcut()")
    public Object around(ProceedingJoinPoint point) throws Throwable {
        String className = point.getTarget().getClass().getSimpleName();
        String methodName = point.getSignature().getName();
        long start = System.currentTimeMillis();

        log.info("[API] {}.{} 开始执行", className, methodName);
        try {
            Object result = point.proceed();
            long elapsed = System.currentTimeMillis() - start;
            log.info("[API] {}.{} 执行完成, 耗时 {}ms", className, methodName, elapsed);
            return result;
        } catch (Exception e) {
            long elapsed = System.currentTimeMillis() - start;
            log.error("[API] {}.{} 执行失败, 耗时 {}ms, 错误: {}", className, methodName, elapsed, e.getMessage());
            throw e;
        }
    }
}
