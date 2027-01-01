package com.bookloop.entity.order;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.bookloop.entity.identity.Address;
import com.bookloop.entity.identity.User;
import com.bookloop.entity.payment.Promotion;

@Entity
@Table(name = "don_hang")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ma_dh")
    private Integer maDH;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ma_nd_nguoi_mua", referencedColumnName = "ma_nd", nullable = false)
    private User nguoiMua;

    // Voucher của sàn
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "ma_km_san",
            referencedColumnName = "ma_km"
    )
    private Promotion khuyenMaiSan;

    @Column(name = "giam_gia_san", precision = 15, scale = 2)
    private BigDecimal giamGiaSan;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ma_km_ship", referencedColumnName = "ma_km")
    private Promotion khuyenMaiShip;

    @Column(name = "giam_gia_ship", precision = 15, scale = 2)
    private BigDecimal giamGiaShip;

    @Column(name = "tong_tien_hang", precision = 15, scale = 2)
    private BigDecimal tongTienHang;

    @Column(name = "tong_phi_ship", precision = 15, scale = 2)
    private BigDecimal tongPhiShip;

    @Column(name = "tong_giam_gia", precision = 15, scale = 2)
    private BigDecimal tongGiamGia;

    @Column(name = "tong_thanh_toan", precision = 15, scale = 2)
    private BigDecimal tongThanhToan;

    @Column(name = "phuong_thuc_tt", length = 50)
    private String phuongThucTT;

    @Column(name = "trang_thai_thanh_toan", length = 50)
    private String trangThaiThanhToan;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ma_dia_chi_giao", referencedColumnName = "ma_dia_chi")
    private Address diaChiGiao;

    // Chép lại địa chỉ lúc đặt, khách sửa sổ địa chỉ cũng không ảnh hưởng đơn cũ
    @Column(name = "ten_nguoi_nhan", length = 255)
    private String tenNguoiNhan;

    @Column(name = "so_dien_thoai_nhan", length = 20)
    private String soDienThoaiNhan;

    @Column(name = "tinh_thanh_giao", length = 100)
    private String tinhThanhGiao;

    @Column(name = "quan_huyen_giao", length = 100)
    private String quanHuyenGiao;

    @Column(name = "phuong_xa_giao", length = 100)
    private String phuongXaGiao;

    @Column(name = "dia_chi_giao_chi_tiet", length = 500)
    private String diaChiGiaoChiTiet;

    @Column(name = "ngay_tao", updatable = false)
    private LocalDateTime ngayTao;

    @PrePersist
    protected void onCreate() {
        this.ngayTao = LocalDateTime.now();
    }
}
