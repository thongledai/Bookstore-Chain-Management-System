package com.bookloop.repository.order;

import com.bookloop.entity.order.ReturnRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface ReturnRequestRepository extends JpaRepository<ReturnRequest, Integer>, JpaSpecificationExecutor<ReturnRequest> {

    boolean existsByDonHangCuaHang_MaDHCH(Integer maDHCH);

    Optional<ReturnRequest> findByDonHangCuaHang_MaDHCH(Integer maDHCH);

    List<ReturnRequest> findAllByDonHangCuaHang_MaDHCHIn(Collection<Integer> maDHCHs);

    @Override
    @EntityGraph(attributePaths = {"donHangCuaHang", "donHangCuaHang.cuaHang", "nguoiDung"})
    Page<ReturnRequest> findAll(Specification<ReturnRequest> specification, Pageable pageable);
}
