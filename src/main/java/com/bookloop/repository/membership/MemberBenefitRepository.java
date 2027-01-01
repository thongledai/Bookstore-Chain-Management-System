package com.bookloop.repository.membership;

import com.bookloop.entity.membership.MemberBenefit;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface MemberBenefitRepository extends JpaRepository<MemberBenefit, Integer> {

    Optional<MemberBenefit> findByMaKyAndThangThu(Integer maKy, Integer thangThu);
}
