package com.bookloop.repository.store;

import com.bookloop.entity.catalog.StoreChangeRequest;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface StoreChangeRequestRepository extends JpaRepository<StoreChangeRequest, Integer> {

    Optional<StoreChangeRequest> findByCuaHang_MaCH(Integer maCH);

    List<StoreChangeRequest> findAllByTrangThaiOrderByNgayGuiAsc(String trangThai);

    /** Tên đang được một cửa hàng khác xin đổi sang. */
    boolean existsByTenCuaHangIgnoreCaseAndTrangThaiAndCuaHang_MaCHNot(String tenCuaHang, String trangThai, Integer maCH);

    boolean existsByTenCuaHangIgnoreCaseAndTrangThai(String tenCuaHang, String trangThai);
}
