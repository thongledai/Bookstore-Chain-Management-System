package com.bookloop.repository.shipping;

import com.bookloop.entity.shipping.ShippingCarrier;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ShippingCarrierRepository extends JpaRepository<ShippingCarrier, Integer> {

    List<ShippingCarrier> findAllByTrangThaiOrderByTenDonViAsc(String trangThai);

    List<ShippingCarrier> findAllByOrderByMaDVVCAsc();

    Optional<ShippingCarrier> findByMaDVVCAndTrangThai(Integer maDVVC, String trangThai);

    // ma_code là mã công khai, dùng trong /shipping/{maCode} và /api/shipping/{maCode}/...
    // Luôn lưu viết hoa (xem ShippingCarrierResolver.normalize)
    Optional<ShippingCarrier> findByMaCode(String maCode);

    boolean existsByMaCode(String maCode);

}
