package com.eldercare.common;

import java.util.Set;

public record AuthPrincipal(String userId, String username, String displayName, String roleKey, String staffId, Set<String> communityIds) {
    public boolean hasOrganizationScope() { return communityIds.contains("*"); }
}
