package org.whiteant.throttleon.member;

public record MemberResponse(Long id, String nickname, String bike, String intro) {

    public static MemberResponse of(Member member) {
        return new MemberResponse(member.getId(), member.getNickname(), member.getBike(),
                member.getIntro() == null ? "" : member.getIntro());
    }
}
