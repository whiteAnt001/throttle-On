package org.whiteant.throttleon.auth;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth/token")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping
    public TokenResponse exchange(@Valid @RequestBody TokenRequest request) {
        return new TokenResponse(authService.exchange(request.code(), request.verifier()));
    }

    /** 지금 로그인한 기기로 푸시를 받는다. */
    @PutMapping("/push")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void registerPush(@Valid @RequestBody PushTokenRequest request, Authentication authentication) {
        authService.registerPushToken((String) authentication.getCredentials(), request.pushToken());
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(Authentication authentication) {
        authService.logout((String) authentication.getCredentials());
    }
}
