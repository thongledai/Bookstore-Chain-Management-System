package com.bookloop.entity.order;

import com.bookloop.entity.identity.User;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.Nationalized;

import java.time.LocalDateTime;

/** Yêu cầu trả hàng của khách cho một đơn hàng con đã giao. Mỗi đơn con chỉ được yêu cầu một lần. */
@Entity
@Table(name = "yeu_cau_tra_hang")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ReturnRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ma_yeu_cau")
    private Integer maYeuCau;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ma_dhch", referencedColumnName = "ma_dhch", unique = true, nullable = false)
    private StoreOrder donHangCuaHang;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ma_nd_yeu_cau", referencedColumnName = "ma_nd", nullable = false)
    private User nguoiDung;

    @Nationalized
    @Column(name = "ly_do", nullable = false, length = 1000)
    private String lyDo;

    // Ảnh minh chứng, mỗi dòng một đường dẫn (tối đa 5 ảnh)
    @Column(name = "hinh_anh_urls", length = 2600)
    private String hinhAnhUrls;

    // Tên của ReturnStatus
    @Column(name = "trang_thai", nullable = false, length = 30)
    private String trangThai;

    @Nationalized
    @Column(name = "phan_hoi_cua_hang", length = 1000)
    private String phanHoiCuaHang;

    @Nationalized
    @Column(name = "noi_dung_khieu_nai", length = 1000)
    private String noiDungKhieuNai;

    @Nationalized
    @Column(name = "phan_hoi_quan_ly", length = 1000)
    private String phanHoiQuanLy;

    @Column(name = "ngay_gui", nullable = false, updatable = false)
    private LocalDateTime ngayGui;

    // Lần đổi trạng thái gần nhất; dùng để tính hạn khiếu nại.
    @Column(name = "ngay_cap_nhat", nullable = false)
    private LocalDateTime ngayCapNhat;

    @PrePersist
    protected void onCreate() {
        this.ngayGui = LocalDateTime.now();
        this.ngayCapNhat = this.ngayGui;
    }
}
