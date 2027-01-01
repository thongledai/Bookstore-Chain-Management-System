package com.bookloop.repository.payment;

import java.util.List;
import java.util.Collection;
import com.bookloop.entity.payment.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, Integer> {

    boolean existsByDonHangCuaHang_MaDHCHAndLoaiGiaoDich(Integer maDHCH, String loaiGiaoDich);

    List<Payment> findAllByDonHangCuaHang_MaDHCHAndLoaiGiaoDichIn(Integer maDHCH, Collection<String> loaiGiaoDich);

    boolean existsByMaGiaoDichCongAndLoaiGiaoDich(String maGiaoDichCong, String loaiGiaoDich);
}
