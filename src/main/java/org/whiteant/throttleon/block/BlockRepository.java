package org.whiteant.throttleon.block;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.Set;

public interface BlockRepository extends JpaRepository<Block, Long> {

    boolean existsByBlockerIdAndBlockedId(Long blockerId, Long blockedId);

    /** 내가 차단한 사람 */
    @Query("select b.blockedId from Block b where b.blockerId = :memberId")
    Set<Long> findBlockedIds(Long memberId);

    /** 나를 차단한 사람 */
    @Query("select b.blockerId from Block b where b.blockedId = :memberId")
    Set<Long> findBlockerIds(Long memberId);

    @Modifying
    @Query("delete from Block b where b.blockerId = :blockerId and b.blockedId = :blockedId")
    void delete(Long blockerId, Long blockedId);

    /** 내가 차단한 것과 나를 차단한 것을 모두 지운다. */
    @Modifying
    @Query("delete from Block b where b.blockerId = :memberId or b.blockedId = :memberId")
    void deleteAllOf(Long memberId);
}
