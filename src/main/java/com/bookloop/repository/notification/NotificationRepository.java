package com.bookloop.repository.notification;

import com.bookloop.entity.identity.Account;
import com.bookloop.entity.notification.Notification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface NotificationRepository extends JpaRepository<Notification, Integer> {

    Page<Notification> findByTaiKhoanNhan_MaTKOrderByNgayTaoDescMaThongBaoDesc(
            Integer maTK,
            Pageable pageable
    );

    // Lần nhắc gần nhất, để khỏi nhắc dồn dập
    Optional<Notification> findFirstByLoaiAndTaiKhoanNhan_NguoiDung_MaNDOrderByNgayTaoDesc(String loai, Integer maND);

    long countByTaiKhoanNhan_MaTKAndDaDocFalse(Integer maTK);

    // Luôn kèm mã tài khoản để không đọc hay sửa của người khác
    Optional<Notification> findByMaThongBaoAndTaiKhoanNhan_MaTK(
            Integer maThongBao,
            Integer maTK
    );

    @Modifying
    @Query("""
            update Notification t
            set t.daDoc = true, t.ngayDoc = :luc
            where t.taiKhoanNhan.maTK = :maTK
              and t.daDoc = false
            """)
    int markAllRead(
            @Param("maTK") Integer maTK,
            @Param("luc") LocalDateTime luc
    );

    // Lấy người nhận theo vai trò, để ở đây cho đỡ đụng AccountRepository
    @Query("""
            select t
            from Account t
            where t.vaiTro = :vaiTro
              and t.trangThai = :trangThai
            """)
    List<Account> findAccountsByRoleAndStatus(
            @Param("vaiTro") String vaiTro,
            @Param("trangThai") String trangThai
    );
}
