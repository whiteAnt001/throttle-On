package org.whiteant.throttleon.auth;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.whiteant.throttleon.member.Member;
import org.whiteant.throttleon.member.MemberRepository;

import java.util.UUID;

/** 카카오 없이 테스트 회원 1~5로 로그인한다. 로컬에서만 쓴다. */
@RestController
@Profile("local")
@RequestMapping("/api/dev/login")
@RequiredArgsConstructor
public class DevLoginController {

    private static final int TEST_MEMBER_COUNT = 5;

    private final AuthService authService;
    private final MemberRepository memberRepository;

    @PostMapping("/{number}")
    public TokenResponse login(@PathVariable int number) {
        if (number < 1 || number > TEST_MEMBER_COUNT) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "테스트 회원은 1~5번만 있어요.");
        }

        // 카카오 회원번호는 숫자라서 겹치지 않는다.
        String testId = "test-" + number;
        String verifier = UUID.randomUUID().toString();
        String code = authService.issueCode(testId, AuthService.hash(verifier));
        fillProfile(testId, number);
        return new TokenResponse(authService.exchange(code, verifier));
    }

    private void fillProfile(String testId, int number) {
        Member member = memberRepository.findByKakaoId(testId).orElseThrow();
        if (!member.hasProfile()) {
            member.updateProfile("테스트" + number, "테스트 바이크", "");
            memberRepository.save(member);
        }
    }
}
