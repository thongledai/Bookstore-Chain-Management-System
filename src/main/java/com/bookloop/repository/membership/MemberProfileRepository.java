package com.bookloop.repository.membership;

import com.bookloop.entity.membership.MemberProfile;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface MemberProfileRepository extends JpaRepository<MemberProfile, Integer> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select h from MemberProfile h where h.maND = :maND")
    Optional<MemberProfile> findByIdForUpdate(@Param("maND") Integer maND);
}
