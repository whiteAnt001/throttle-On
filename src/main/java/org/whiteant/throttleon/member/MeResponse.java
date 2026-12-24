package org.whiteant.throttleon.member;

public record MeResponse(Long id, String nickname, String bike, String intro, boolean isAdmin) {

    public static MeResponse of(MemberResponse member, boolean isAdmin) {
        return new MeResponse(member.id(), member.nickname(), member.bike(), member.intro(), isAdmin);
    }
}
