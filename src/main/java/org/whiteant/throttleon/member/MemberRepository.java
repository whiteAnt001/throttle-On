package org.whiteant.throttleon.member;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MemberRepository extends JpaRepository<Member, Long> {

    Optional<Member> findByKakaoId(String kakaoId);

    List<Member> findBySuspendedAtIsNotNullOrderBySuspendedAtDesc();
}
