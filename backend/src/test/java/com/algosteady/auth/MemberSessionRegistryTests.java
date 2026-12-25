package com.algosteady.auth;

import com.algosteady.auth.security.MemberSessionRegistry;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.oauth2.core.oidc.OidcIdToken;
import org.springframework.security.oauth2.core.oidc.user.DefaultOidcUser;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.web.authentication.session.ConcurrentSessionControlAuthenticationStrategy;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 재로그인 시 회원별 세션 만료 검증
 *
 * @author Joo
 * @since 2026.12
 */
class MemberSessionRegistryTests {

    @Test
    @DisplayName("로그인 토큰과 프로필이 바뀌어도 같은 회원의 이전 세션만 만료합니다.")
    void expiresOnlyPreviousSessionForSameMember() {
        // given
        SessionRegistry registry = new MemberSessionRegistry();
        registry.registerNewSession("previous", member("member-a", "old-token", "이전 이름"));
        registry.registerNewSession("other", member("member-b", "other-token", "변경된 이름"));
        ConcurrentSessionControlAuthenticationStrategy strategy = new ConcurrentSessionControlAuthenticationStrategy(registry);
        strategy.setMaximumSessions(1);

        // when
        OidcUser returning = member("member-a", "new-token", "변경된 이름");
        strategy.onAuthentication(new TestingAuthenticationToken(returning, null),
                new MockHttpServletRequest(), new MockHttpServletResponse());

        // then
        assertTrue(registry.getSessionInformation("previous").isExpired());
        assertFalse(registry.getSessionInformation("other").isExpired());
    }

    private OidcUser member(String id, String token, String name) {
        Instant now = Instant.now();
        OidcIdToken idToken = new OidcIdToken(token, now, now.plusSeconds(60), Map.of("sub", id, "member_id", id, "name", name));
        return new DefaultOidcUser(List.of(new SimpleGrantedAuthority("OIDC_USER")), idToken, "member_id");
    }
}
