package com.elcrack.shop.identity.adapter.out.security;

import com.elcrack.shop.identity.application.port.out.SecurityAudit;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
class LoggingSecurityAudit implements SecurityAudit {

    private static final Logger LOG = LoggerFactory.getLogger("SECURITY_AUDIT");

    @Override
    public void record(Event event, UUID userId) {
        boolean suspicious = event == Event.LOGIN_FAILED || event == Event.ACCOUNT_LOCKED
                || event == Event.REFRESH_REUSE_DETECTED || event == Event.MFA_FAILED;
        LOG.atLevel(suspicious ? org.slf4j.event.Level.WARN : org.slf4j.event.Level.INFO)
                .addKeyValue("event", event)
                .addKeyValue("userId", userId)
                .log("{} user={}", event, userId);
    }
}
