package com.bookloop.entity.payment;

import com.bookloop.entity.identity.User;
import com.bookloop.entity.order.Order;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.Length;
import org.hibernate.annotations.Nationalized;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Mỗi lần khách bấm chuyển khoản là một phiên. Lúc chờ thì sách đã trừ kho để giữ chỗ,
 * nhưng chưa có đơn và giỏ hàng vẫn còn nguyên. Tiền về mới tạo đơn từ nội dung đã lưu ở đây.
 */
@Entity
@Table(
        name = "phien_thanh_toan",
        indexes = {
                @Index(name = "ix_phien_tt_trang_thai_han", columnList = "trang_thai, het_han_luc")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PaymentSession {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ma_phien")
    private Integer maPhien;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ma_nd", referencedColumnName = "ma_nd", nullable = false)
    private User nguoiMua;

    // Nội dung khách phải ghi khi chuyển, ví dụ OB7K2M9QXA. Webhook dựa vào đây để tìm phiên.
    @Column(name = "ma_thanh_toan", nullable = false, unique = true, length = 20)
    private String maThanhToan;

    @Column(name = "so_tien", nullable = false, precision = 15, scale = 2)
    private BigDecimal soTien;

    // Tên của PaymentSessionStatus
    @Column(name = "trang_thai", nullable = false, length = 30)
    private String trangThai;

    @Column(name = "het_han_luc", nullable = false)
    private LocalDateTime hetHanLuc;

    // CreateOrderRequest dạng JSON, có ghi chú tiếng Việt nên cột phải là Unicode
    @Nationalized
    @Column(name = "yeu_cau_json", nullable = false, length = Length.LONG32)
    private String yeuCauJson;

    // Danh sách [{maSach, soLuong}] đang giữ, để trả đúng về kho
    @Column(name = "giu_hang_json", nullable = false, length = 4000)
    private String giuHangJson;

    // Đã trả kho chưa, để khỏi trả hai lần
    @Column(name = "da_tra_kho", nullable = false)
    private boolean daTraKho;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ma_dh", referencedColumnName = "ma_dh")
    private Order donHang;

    @Column(name = "so_tien_nhan", precision = 15, scale = 2)
    private BigDecimal soTienNhan;

    // Khách muốn nhận lại tiền vào đây, trống thì hoàn về tài khoản đã chuyển
    @Column(name = "hoan_ma_ngan_hang", length = 20)
    private String hoanMaNganHang;

    @Column(name = "hoan_so_tai_khoan", length = 50)
    private String hoanSoTaiKhoan;

    @org.hibernate.annotations.Nationalized
    @Column(name = "hoan_ten_chu_tai_khoan", length = 255)
    private String hoanTenChuTaiKhoan;


    @Column(name = "la_tui_mu")
    private Boolean laTuiMu;

    @Column(name = "ma_goi_hv")
    private Integer maGoiHoiVien;

    @Column(name = "ngay_tao", nullable = false, updatable = false)
    private LocalDateTime ngayTao;

    @Column(name = "ngay_cap_nhat")
    private LocalDateTime ngayCapNhat;

    @PrePersist
    protected void onCreate() {
        if (this.ngayTao == null) {
            this.ngayTao = LocalDateTime.now();
        }
    }

    @PreUpdate
    protected void onUpdate() {
        this.ngayCapNhat = LocalDateTime.now();
    }
}
