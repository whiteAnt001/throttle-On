package org.whiteant.throttleon.member;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class MemberController {

    private final MemberService memberService;

    @GetMapping("/me")
    public MemberResponse find(@AuthenticationPrincipal Long memberId) {
        return memberService.find(memberId);
    }

    @PutMapping("/me")
    public MemberResponse updateProfile(@AuthenticationPrincipal Long memberId,
                                        @Valid @RequestBody ProfileRequest request) {
        return memberService.updateProfile(memberId, request);
    }

    @GetMapping("/members/{id}")
    public MemberResponse findProfile(@PathVariable Long id) {
        return memberService.findProfile(id);
    }
}
