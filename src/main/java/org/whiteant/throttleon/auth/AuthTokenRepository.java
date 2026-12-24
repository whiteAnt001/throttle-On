package org.whiteant.throttleon.auth;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;

public interface AuthTokenRepository extends JpaRepository<AuthToken, String> {

    @Modifying
    @Query("delete from AuthToken t where t.expiresAt <= :now")
    void deleteExpired(LocalDateTime now);

    @Modifying
    @Query("delete from AuthToken t where t.memberId = :memberId")
    void deleteByMemberId(Long memberId);
}
