package com.aishop.config;

import java.util.Set;

public record AuthenticatedUser(Long id, String username, String realm, String jti, long expiresAtEpochSec, Set<String> permissions) {
    public boolean hasPermission(String perm) {
        if (permissions == null || permissions.isEmpty()) return false;
        return permissions.contains("*:*:*") || permissions.contains(perm);
    }
}
