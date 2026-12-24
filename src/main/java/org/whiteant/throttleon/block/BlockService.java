package org.whiteant.throttleon.block;

import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.whiteant.throttleon.member.MemberResponse;
import org.whiteant.throttleon.member.MemberService;

import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class BlockService {

    private final BlockRepository blockRepository;
    private final MemberService memberService;

    public List<MemberResponse> findBlocked(Long memberId) {
        return memberService.findAll(blockRepository.findBlockedIds(memberId));
    }

    public void block(Long targetId, Long memberId) {
        if (targetId.equals(memberId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "나를 차단할 수는 없어요.");
        }
        memberService.findProfile(targetId);
        if (blockRepository.existsByBlockerIdAndBlockedId(memberId, targetId)) {
            return;
        }
        try {
            blockRepository.save(new Block(memberId, targetId));
        } catch (DataIntegrityViolationException e) {
            // 동시에 두 번 눌러 이미 차단된 경우라 그대로 둔다.
        }
    }

    @Transactional
    public void unblock(Long targetId, Long memberId) {
        blockRepository.delete(memberId, targetId);
    }

    /** 로그인하지 않았으면 아무 관계도 없는 것으로 본다. */
    public BlockRelation findRelation(Long memberId) {
        if (memberId == null) {
            return new BlockRelation(null, Set.of(), Set.of());
        }
        return new BlockRelation(memberId, blockRepository.findBlockedIds(memberId),
                blockRepository.findBlockerIds(memberId));
    }
}
