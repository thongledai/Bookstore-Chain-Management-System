package com.bookloop.entity.catalog;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.Nationalized;

import java.time.LocalDateTime;

import com.bookloop.entity.identity.User;
import com.bookloop.entity.location.PhuongXa;
import com.bookloop.entity.location.TinhThanh;

@Entity
@Table(name = "cua_hang")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Store {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ma_ch")
    private Integer maCH;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ma_nd_chu_shop", referencedColumnName = "ma_nd", unique = true, nullable = false)
    private User chuShop;

    // Do chủ cửa hàng tự đặt, không trùng với cửa hàng khác trên sàn.
    @Nationalized
    @Column(name = "ten_cua_hang", unique = true, nullable = false, length = 255)
    private String tenCuaHang;

    @Column(name = "mo_ta", length = 1000)
    private String moTa;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ma_tinh", referencedColumnName = "ma_tinh", nullable = false)
    private TinhThanh tinh;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ma_xa", referencedColumnName = "ma_xa", nullable = false)
    private PhuongXa xa;

    @Column(name = "dia_chi_chi_tiet", nullable = false, length = 500)
    private String diaChiChiTiet;

    @Column(name = "so_dien_thoai_ch", length = 20)
    private String soDienThoaiCH;

    // Tài khoản nhận tiền sàn chi cho các đơn khách đã chuyển khoản trước. Cửa hàng tạo từ trước có thể chưa khai.
    @Column(name = "ma_ngan_hang", length = 20)
    private String maNganHang;

    @Column(name = "so_tai_khoan", length = 50)
    private String soTaiKhoan;

    @Nationalized
    @Column(name = "ten_chu_tai_khoan", length = 255)
    private String tenChuTaiKhoan;

    @Column(name = "trang_thai_duyet", length = 50)
    private String trangThaiDuyet;

    // Chỉ có khi trạng thái là TAM_KHOA
    @Nationalized
    @Column(name = "ly_do_khoa", length = 500)
    private String lyDoKhoa;

    @Column(name = "ngay_tao", updatable = false)
    private LocalDateTime ngayTao;

    public String getDiaChiCH() {
        return diaChiChiTiet + ", " + xa.getTenXa() + ", " + tinh.getTenTinh();
    }

    @PrePersist
    protected void onCreate() {
        this.ngayTao = LocalDateTime.now();
    }
}