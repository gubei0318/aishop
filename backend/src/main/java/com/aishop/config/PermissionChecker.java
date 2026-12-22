package com.aishop.config;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component("ss")
public class PermissionChecker {
    public boolean hasPermi(String perm) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof AuthenticatedUser user)) {
            return false;
        }
        return JwtTokenProvider.REALM_ADMIN.equals(user.realm()) && user.hasPermission(perm);
    }
}
