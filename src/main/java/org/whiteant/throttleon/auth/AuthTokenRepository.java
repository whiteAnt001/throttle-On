package org.whiteant.throttleon.auth;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Set;

public interface AuthTokenRepository extends JpaRepository<AuthToken, String> {

    @Modifying
    @Query("delete from AuthToken t where t.expiresAt <= :now")
    void deleteExpired(LocalDateTime now);

    @Modifying
    @Query("delete from AuthToken t where t.memberId = :memberId")
    void deleteByMemberId(Long memberId);

    @Query("select t.pushToken from AuthToken t where t.memberId in :memberIds and t.pushToken is not null and t.expiresAt > :now")
    Set<String> findPushTokens(Collection<Long> memberIds, LocalDateTime now);

    @Modifying
    @Query("update AuthToken t set t.pushToken = :pushToken where t.tokenHash = :tokenHash")
    void updatePushToken(String tokenHash, String pushToken);

    @Modifying
    @Query("update AuthToken t set t.pushToken = null where t.pushToken = :pushToken")
    void removePushToken(String pushToken);
}
