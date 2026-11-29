package com.tenantflow.identity.repository;

import com.tenantflow.identity.entity.RefreshToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, UUID> {

    Optional<RefreshToken> findByTokenHash(String tokenHash);

    @Modifying
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    @Query("""
    update RefreshToken t
    set t.revokedAt = :now
    where t.familyId = :familyId
      and t.revokedAt is null
    """)
    int revokeTokenFamily(
            @Param("familyId") UUID familyId,
            @Param("now") Instant now
    );


}
