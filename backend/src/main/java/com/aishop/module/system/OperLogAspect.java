package com.aishop.module.system;

import com.aishop.common.MaskUtils;
import com.aishop.config.AuthenticatedUser;
import com.aishop.module.system.entity.SysOperLog;
import com.aishop.module.system.mapper.SysOperLogMapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.LocalDateTime;

@Aspect
@Component
public class OperLogAspect {
    private static final Logger log = LoggerFactory.getLogger(OperLogAspect.class);
    private final SysOperLogMapper operLogMapper;
    private final ObjectMapper objectMapper;

    public OperLogAspect(SysOperLogMapper operLogMapper, ObjectMapper objectMapper) {
        this.operLogMapper = operLogMapper;
        this.objectMapper = objectMapper;
    }

    @Around("@annotation(operLog)")
    public Object around(ProceedingJoinPoint pjp, OperLog operLog) throws Throwable {
        long start = System.currentTimeMillis();
        SysOperLog entity = new SysOperLog();
        entity.setTitle(operLog.title());
        entity.setBusinessType(operLog.businessType());
        entity.setOperTime(LocalDateTime.now());

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof AuthenticatedUser user) {
            entity.setOperName(user.username());
        } else {
            entity.setOperName("anonymous");
        }

        ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attrs != null) {
            HttpServletRequest req = attrs.getRequest();
            entity.setOperIp(req.getRemoteAddr());
            entity.setRequestMethod(req.getMethod());
            entity.setOperUrl(req.getRequestURI());
        }

        try {
            String rawArgs = objectMapper.writeValueAsString(pjp.getArgs());
            entity.setOperParam(truncate(MaskUtils.redactJson(rawArgs), 1800));
        } catch (Exception ignored) {
            entity.setOperParam("");
        }

        try {
            Object result = pjp.proceed();
            entity.setStatus(1);
            try {
                String rawRes = objectMapper.writeValueAsString(result);
                entity.setJsonResult(truncate(MaskUtils.redactJson(rawRes), 1800));
            } catch (Exception ignored) {
                entity.setJsonResult("");
            }
            return result;
        } catch (Throwable ex) {
            entity.setStatus(0);
            entity.setErrorMsg(truncate(ex.getMessage(), 800));
            throw ex;
        } finally {
            entity.setCostTime(System.currentTimeMillis() - start);
            try {
                operLogMapper.insert(entity);
            } catch (Exception e) {
                log.warn("写入操作审计日志失败: {}", e.getMessage());
            }
        }
    }

    private String truncate(String s, int max) {
        if (s == null) return "";
        return s.length() <= max ? s : s.substring(0, max);
    }
}
