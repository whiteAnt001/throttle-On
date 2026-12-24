package org.whiteant.throttleon.block;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.whiteant.throttleon.member.MemberResponse;

import java.util.List;

@RestController
@RequestMapping("/api/v1/me/blocks")
@RequiredArgsConstructor
public class BlockController {

    private final BlockService blockService;

    @GetMapping
    public List<MemberResponse> findBlocked(@AuthenticationPrincipal Long memberId) {
        return blockService.findBlocked(memberId);
    }

    @PutMapping("/{targetId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void block(@PathVariable Long targetId, @AuthenticationPrincipal Long memberId) {
        blockService.block(targetId, memberId);
    }

    @DeleteMapping("/{targetId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unblock(@PathVariable Long targetId, @AuthenticationPrincipal Long memberId) {
        blockService.unblock(targetId, memberId);
    }
}
