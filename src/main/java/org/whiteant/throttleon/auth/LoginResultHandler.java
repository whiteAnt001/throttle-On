package org.whiteant.throttleon.auth;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

import java.io.IOException;

/** 카카오 로그인이 끝나면 세션을 버리고 앱으로 돌려보낸다. */
@Slf4j
@Component
@RequiredArgsConstructor
public class LoginResultHandler implements AuthenticationSuccessHandler, AuthenticationFailureHandler {

    private final AuthService authService;

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
                                        Authentication authentication) throws IOException {
        HttpSession session = request.getSession();
        String challenge = (String) session.getAttribute(LoginStartController.CHALLENGE);
        String code = challenge == null ? null : authService.issueCode(authentication.getName(), challenge);
        redirectToApp(session, response, "code", code);
    }

    @Override
    public void onAuthenticationFailure(HttpServletRequest request, HttpServletResponse response,
                                        AuthenticationException exception) throws IOException {
        log.warn("카카오 로그인 실패: {}", exception.getMessage());
        redirectToApp(request.getSession(), response, "error", "login_failed");
    }

    private void redirectToApp(HttpSession session, HttpServletResponse response, String name, String value)
            throws IOException {
        String redirectUri = (String) session.getAttribute(LoginStartController.REDIRECT_URI);
        session.invalidate();
        if (redirectUri == null || value == null) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST);
            return;
        }
        response.sendRedirect(UriComponentsBuilder.fromUriString(redirectUri).queryParam(name, value).toUriString());
    }
}
