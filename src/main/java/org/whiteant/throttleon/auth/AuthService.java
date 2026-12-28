package org.whiteant.throttleon.auth;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.whiteant.throttleon.member.Member;
import org.whiteant.throttleon.member.MemberRepository;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.Collection;
import java.util.Optional;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional
public class AuthService {

    private static final Duration CODE_TTL = Duration.ofMinutes(1);
    private static final Duration TOKEN_TTL = Duration.ofDays(30);

    private final SecureRandom random = new SecureRandom();
    private final LoginCodeRepository loginCodeRepository;
    private final AuthTokenRepository authTokenRepository;
    private final MemberRepository memberRepository;
    private final Clock clock;

    /** 처음 온 사람이면 가입시키고 일회용 코드를 만든다. */
    public String issueCode(String kakaoId, String challenge) {
        LocalDateTime now = LocalDateTime.now(clock);
        loginCodeRepository.deleteExpired(now);
        Member member = memberRepository.findByKakaoId(kakaoId)
                .orElseGet(() -> memberRepository.save(new Member(kakaoId)));

        String code = randomValue();
        loginCodeRepository.save(new LoginCode(hash(code), challenge, member.getId(), now.plus(CODE_TTL)));
        return code;
    }

    /** 틀린 verifier로 시도한 코드도 다시 쓸 수 없도록, 예외가 나도 삭제는 되돌리지 않는다. */
    @Transactional(noRollbackFor = ResponseStatusException.class)
    public String exchange(String code, String verifier) {
        LocalDateTime now = LocalDateTime.now(clock);
        LoginCode loginCode = loginCodeRepository.findById(hash(code)).orElseThrow(this::invalidCode);
        if (loginCodeRepository.deleteByCodeHash(loginCode.getCodeHash()) != 1
                || !loginCode.getExpiresAt().isAfter(now)
                || !loginCode.getChallenge().equals(hash(verifier))) {
            throw invalidCode();
        }
        if (memberRepository.findById(loginCode.getMemberId()).filter(Member::isSuspended).isPresent()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "이용이 정지된 계정이에요.");
        }

        authTokenRepository.deleteExpired(now);
        String token = randomValue();
        authTokenRepository.save(new AuthToken(hash(token), loginCode.getMemberId(), now.plus(TOKEN_TTL)));
        return token;
    }

    @Transactional(readOnly = true)
    public Optional<Long> findMemberId(String token) {
        return authTokenRepository.findById(hash(token))
                .filter(authToken -> authToken.getExpiresAt().isAfter(LocalDateTime.now(clock)))
                .map(AuthToken::getMemberId);
    }

    public void logout(String token) {
        authTokenRepository.deleteById(hash(token));
    }

    /** 모든 기기에서 로그아웃시킨다. 진행 중인 로그인도 끝낸다. */
    public void logoutAll(Long memberId) {
        loginCodeRepository.deleteByMemberId(memberId);
        authTokenRepository.deleteByMemberId(memberId);
    }

    /** 같은 기기에서 전에 로그인한 사람에게 갈 알림이 오지 않도록, 그 기기의 이전 연결은 끊는다. */
    public void registerPushToken(String token, String pushToken) {
        authTokenRepository.removePushToken(pushToken);
        authTokenRepository.updatePushToken(hash(token), pushToken);
    }

    @Transactional(readOnly = true)
    public Set<String> findPushTokens(Collection<Long> memberIds) {
        return authTokenRepository.findPushTokens(memberIds, LocalDateTime.now(clock));
    }

    public void removePushToken(String pushToken) {
        authTokenRepository.removePushToken(pushToken);
    }

    private String randomValue() {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    static String hash(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private ResponseStatusException invalidCode() {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, "로그인 시간이 지났어요. 다시 로그인해 주세요.");
    }
}
