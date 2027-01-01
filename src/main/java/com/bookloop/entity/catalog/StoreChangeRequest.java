package com.bookloop.entity.catalog;

import com.bookloop.entity.location.PhuongXa;
import com.bookloop.entity.location.TinhThanh;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.Nationalized;

import java.time.LocalDateTime;

/**
 * Cửa hàng đang bán mà muốn đổi thông tin thì nằm chờ ở đây.
 * Khách vẫn thấy thông tin cũ, duyệt xong mới chép sang cua_hang. Mỗi cửa hàng một bản, gửi lại thì ghi đè.
 */
@Entity
@Table(name = "yeu_cau_sua_cua_hang")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StoreChangeRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ma_yeu_cau")
    private Integer maYeuCau;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ma_ch", referencedColumnName = "ma_ch", unique = true, nullable = false)
    private Store cuaHang;

    @Nationalized
    @Column(name = "ten_cua_hang", nullable = false, length = 255)
    private String tenCuaHang;

    @Nationalized
    @Column(name = "mo_ta", length = 1000)
    private String moTa;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ma_tinh", referencedColumnName = "ma_tinh", nullable = false)
    private TinhThanh tinh;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ma_xa", referencedColumnName = "ma_xa", nullable = false)
    private PhuongXa xa;

    @Nationalized
    @Column(name = "dia_chi_chi_tiet", nullable = false, length = 500)
    private String diaChiChiTiet;

    @Column(name = "so_dien_thoai_ch", length = 20)
    private String soDienThoaiCH;

    // CHO_DUYET hoặc TU_CHOI. Duyệt xong thì xóa luôn dòng này.
    @Column(name = "trang_thai", nullable = false, length = 20)
    private String trangThai;

    @Nationalized
    @Column(name = "ly_do_tu_choi", length = 500)
    private String lyDoTuChoi;

    @Column(name = "ngay_gui", nullable = false)
    private LocalDateTime ngayGui;

    public String getDiaChiCH() {
        return diaChiChiTiet + ", " + xa.getTenXa() + ", " + tinh.getTenTinh();
    }
}
