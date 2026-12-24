package org.whiteant.throttleon.auth;

import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.util.PatternMatchUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.whiteant.throttleon.config.AppProperties;

/** 앱이 브라우저로 여는 로그인 시작 주소 */
@Controller
@RequiredArgsConstructor
public class LoginStartController {

    static final String CHALLENGE = "login.challenge";
    static final String REDIRECT_URI = "login.redirectUri";

    private final AppProperties appProperties;

    @GetMapping("/login/start")
    public String start(@RequestParam String challenge, @RequestParam String redirectUri, HttpSession session) {
        if (!challenge.matches("[A-Za-z0-9_-]{43}") || !isAllowed(redirectUri)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        session.setAttribute(CHALLENGE, challenge);
        session.setAttribute(REDIRECT_URI, redirectUri);
        return "redirect:/oauth2/authorization/kakao";
    }

    private boolean isAllowed(String redirectUri) {
        return appProperties.loginRedirectUris().stream()
                .anyMatch(pattern -> PatternMatchUtils.simpleMatch(pattern, redirectUri));
    }
}
