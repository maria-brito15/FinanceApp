package com.financeapp.financeapp.security;

import org.springframework.session.FindByIndexNameSessionRepository;
import org.springframework.session.Session;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Ends sessions of a user on demand, for example after a password change or reset so that a
 * stolen session cannot outlive the old password.
 */
@Component
public class SessionRevoker {

    private final FindByIndexNameSessionRepository<? extends Session> sessions;

    public SessionRevoker(FindByIndexNameSessionRepository<? extends Session> sessions) {
        this.sessions = sessions;
    }

    /**
     * @param userId account whose sessions are revoked
     * @param keepSessionId session id to keep (the caller's own), or {@code null} to revoke all
     */
    public void revokeAll(Long userId, String keepSessionId) {
        Map<String, ? extends Session> found = sessions.findByPrincipalName(String.valueOf(userId));
        found.keySet().stream()
                .filter(id -> !id.equals(keepSessionId))
                .forEach(sessions::deleteById);
    }
}
