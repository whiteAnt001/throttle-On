package org.whiteant.throttleon.member;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.whiteant.throttleon.report.BannedWords;

import java.util.Collection;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MemberService {

    private final MemberRepository memberRepository;

    public MemberResponse find(Long id) {
        return MemberResponse.of(get(id));
    }

    public List<MemberResponse> findAll(Collection<Long> ids) {
        return memberRepository.findAllById(ids).stream().map(MemberResponse::of).toList();
    }

    /** 다른 회원의 프로필. 아직 프로필을 적지 않은 회원은 없는 것으로 본다. */
    public MemberResponse findProfile(Long id) {
        return memberRepository.findById(id)
                .filter(member -> member.hasProfile() && !member.isWithdrawn())
                .map(MemberResponse::of)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "찾으시는 분이 없어요."));
    }

    @Transactional
    public MemberResponse updateProfile(Long id, ProfileRequest request) {
        BannedWords.check(request.nickname(), request.bike(), request.intro());
        Member member = get(id);
        member.updateProfile(request.nickname().strip(), request.bike().strip(),
                request.intro() == null ? "" : request.intro().strip());
        return MemberResponse.of(member);
    }

    /** 벙을 만들거나 참여하려면 프로필이 있어야 한다. */
    public Member getWithProfile(Long id) {
        Member member = get(id);
        if (!member.hasProfile()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "닉네임과 바이크를 먼저 적어주세요.");
        }
        return member;
    }

    private Member get(Long id) {
        return memberRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }
}
