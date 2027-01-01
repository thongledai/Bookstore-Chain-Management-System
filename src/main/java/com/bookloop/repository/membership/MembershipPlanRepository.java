package com.bookloop.repository.membership;

import com.bookloop.entity.membership.MembershipPlan;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MembershipPlanRepository extends JpaRepository<MembershipPlan, Integer> {

    List<MembershipPlan> findAllByOrderBySoThangAsc();
}
