package com.bookloop.entity.shipping;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/** Mỗi lần hãng cập nhật là một dòng */
@Entity
@Table(
        name = "lich_su_van_chuyen",
        indexes = @Index(name = "idx_lich_su_vc_van_chuyen", columnList = "ma_van_chuyen")
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ShipmentHistory {

    /** Dòng do code tự ghi, ví dụ lúc cửa hàng xác nhận */
    public static final String SOURCE_SYSTEM = "HE_THONG";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ma_lich_su")
    private Integer maLichSu;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ma_van_chuyen", referencedColumnName = "ma_van_chuyen", nullable = false)
    private Shipment vanChuyen;

    @Column(name = "trang_thai", length = 50, nullable = false)
    private String trangThai;

    // Mã gốc của hãng, giữ lại để đối chiếu
    @Column(name = "trang_thai_goc", length = 100)
    private String trangThaiGoc;

    @Column(name = "ghi_chu", length = 1000)
    private String ghiChu;

    // POLLING (gọi API) | DOI_TAC (trang /shipping/{maCode}) | HE_THONG
    @Column(name = "nguon", length = 30)
    private String nguon;

    // Giờ hãng báo, không có thì lấy giờ nhận
    @Column(name = "thoi_gian")
    private LocalDateTime thoiGian;

    @PrePersist
    protected void onCreate() {
        if (this.thoiGian == null) {
            this.thoiGian = LocalDateTime.now();
        }
    }
}
