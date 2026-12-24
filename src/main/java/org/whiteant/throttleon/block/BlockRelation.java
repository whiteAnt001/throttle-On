package org.whiteant.throttleon.block;

import org.whiteant.throttleon.ride.Ride;

import java.util.Set;

/**
 * 한 회원의 차단 관계로 벙을 보여줄지 정한다.
 *
 * @param blockedIds 내가 차단한 사람
 * @param blockerIds 나를 차단한 사람
 */
public record BlockRelation(Long memberId, Set<Long> blockedIds, Set<Long> blockerIds) {

    /**
     * 서로가 만든 벙과, 나를 차단한 사람이 먼저 참여한 벙은 숨긴다.
     * 이미 참여한 벙은 그대로 보여준다.
     */
    public boolean hides(Ride ride) {
        if (ride.isJoinedBy(memberId)) {
            return false;
        }
        return blockedIds.contains(ride.getHost().getId())
                || ride.getMemberIds().stream().anyMatch(blockerIds::contains);
    }

    /** 내가 차단한 사람이 참여 중인지 */
    public boolean hasBlockedMember(Ride ride) {
        return ride.getMemberIds().stream().anyMatch(blockedIds::contains);
    }
}
