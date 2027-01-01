package com.bookloop.repository.order;

import com.bookloop.entity.order.ReturnRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface ReturnRequestRepository extends JpaRepository<ReturnRequest, Integer> {

    boolean existsByDonHangCuaHang_MaDHCH(Integer maDHCH);

    Optional<ReturnRequest> findByDonHangCuaHang_MaDHCH(Integer maDHCH);

    List<ReturnRequest> findAllByDonHangCuaHang_MaDHCHIn(Collection<Integer> maDHCHs);

    List<ReturnRequest> findAllByTrangThaiInOrderByNgayCapNhatAsc(Collection<String> trangThais);
}
