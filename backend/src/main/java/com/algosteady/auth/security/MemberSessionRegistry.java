package com.algosteady.auth.security;

import org.springframework.security.core.session.SessionInformation;
import org.springframework.security.core.session.SessionRegistryImpl;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 회원 ID를 기준으로 로그인 세션 관리
 *
 * @author Joo
 * @since 2026.12
 */
@Component
public class MemberSessionRegistry extends SessionRegistryImpl {

    @Override
    public void registerNewSession(String sessionId, Object principal) {
        super.registerNewSession(sessionId, sessionKey(principal));
    }

    @Override
    public List<SessionInformation> getAllSessions(Object principal, boolean includeExpiredSessions) {
        return super.getAllSessions(sessionKey(principal), includeExpiredSessions);
    }

    private Object sessionKey(Object principal) {
        // 토큰과 프로필은 로그인마다 달라져도 AuthService가 지정한 회원 ID는 유지
        return principal instanceof OAuth2User user ? user.getName() : principal;
    }
}
