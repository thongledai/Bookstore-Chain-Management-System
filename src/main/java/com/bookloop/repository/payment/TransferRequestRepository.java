package com.bookloop.repository.payment;

import java.time.LocalDateTime;
import com.bookloop.entity.payment.TransferRequest;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface TransferRequestRepository extends JpaRepository<TransferRequest, Integer> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select y from TransferRequest y where y.maYeuCau = :maYeuCau")
    Optional<TransferRequest> findByIdForUpdate(@Param("maYeuCau") Integer maYeuCau);

    // Mỗi đơn hàng con chỉ có một khoản hoàn và một khoản chi.
    boolean existsByLoaiAndDonHangCuaHang_MaDHCH(String loai, Integer maDHCH);

    Optional<TransferRequest> findFirstByLoaiAndDonHangCuaHang_MaDHCH(String loai, Integer maDHCH);

    /** Mã đơn con của các khoản chi đã hết thời gian tạm giữ. */
    @Query("""
            select y.donHangCuaHang.maDHCH from TransferRequest y
            where y.trangThai = 'TAM_GIU' and y.giuDen <= :now
            order by y.giuDen
            """)
    List<Integer> timDonHetHanGiu(@Param("now") LocalDateTime now);

    boolean existsByGiaoDichNganHang_MaGiaoDich(Integer maGiaoDich);

    List<TransferRequest> findAllByLoaiAndNguoiNhan_MaNDOrderByMaYeuCauDesc(String loai, Integer maND);

    @Query("""
            select y from TransferRequest y
            where y.loai = :loai and (:trangThai is null or y.trangThai = :trangThai)
            order by y.maYeuCau desc
            """)
    Page<TransferRequest> timTheoLoai(
            @Param("loai") String loai, @Param("trangThai") String trangThai, Pageable pageable);

    /** Như timTheoLoai, thêm lọc từ khóa: mã đơn, tên / SĐT / email người nhận. tuKhoa rỗng thì không lọc. */
    @Query("""
            select y from TransferRequest y
              join y.nguoiNhan n
              left join y.donHangCuaHang d
              left join d.donHang dh
            where y.loai = :loai and (:trangThai is null or y.trangThai = :trangThai)
              and (:tuKhoa = ''
                   or lower(n.hoTen) like :mau or lower(n.email) like :mau or coalesce(n.soDienThoai, '') like :mau
                   or cast(d.maDHCH as string) = :tuKhoa or cast(dh.maDH as string) = :tuKhoa)
            order by y.maYeuCau desc
            """)
    Page<TransferRequest> timTheoLoaiVaTuKhoa(
            @Param("loai") String loai, @Param("trangThai") String trangThai,
            @Param("tuKhoa") String tuKhoa, @Param("mau") String mau, Pageable pageable);

    /** Mọi khoản chi cho cửa hàng ở một trạng thái, kèm đơn con và cửa hàng để gom nhóm. */
    @Query("""
            select y from TransferRequest y
              join fetch y.donHangCuaHang d
              join fetch d.cuaHang c
              join fetch c.chuShop
              join fetch d.donHang
            where y.loai = :loai and y.trangThai = :trangThai
            order by c.maCH, d.ngayGiao, y.maYeuCau
            """)
    List<TransferRequest> timChiTheoTrangThai(@Param("loai") String loai, @Param("trangThai") String trangThai);

    @Query("""
            select y from TransferRequest y
              left join fetch y.donHangCuaHang d
              left join fetch d.cuaHang
            where y.maYeuCau in :ids
            order by y.maYeuCau
            """)
    List<TransferRequest> timChiTheoMa(@Param("ids") List<Integer> ids);
}
