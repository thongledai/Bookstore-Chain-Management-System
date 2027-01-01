package com.bookloop.entity.membership;

import com.bookloop.constant.membership.GiftSource;
import com.bookloop.constant.membership.GiftStatus;
import com.bookloop.entity.identity.User;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.Nationalized;

import java.time.LocalDateTime;

@Entity
@Table(name = "qua_hoi_vien",
        uniqueConstraints = @UniqueConstraint(name = "uk_qua_hoi_vien", columnNames = {"ma_nd", "khoa"}))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MemberGift {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ma_qua")
    private Integer maQua;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ma_nd", referencedColumnName = "ma_nd", nullable = false)
    private User nguoiNhan;

    @Enumerated(EnumType.STRING)
    @Column(name = "nguon", nullable = false, length = 20)
    private GiftSource nguon;

    @Column(name = "khoa", nullable = false, length = 30)
    private String khoa;

    @Column(name = "ma_moc")
    private Integer maMoc;

    @Column(name = "so_cuon")
    private Integer soCuon;

    @Nationalized
    @Column(name = "ten_qua", length = 200)
    private String tenQua;

    @Nationalized
    @Column(name = "mo_ta", length = 1000)
    private String moTa;

    @Column(name = "hinh_anh_url", length = 500)
    private String hinhAnhUrl;

    @Enumerated(EnumType.STRING)
    @Column(name = "trang_thai", nullable = false, length = 20)
    private GiftStatus trangThai;

    @Nationalized
    @Column(name = "ten_nguoi_nhan", length = 255)
    private String tenNguoiNhan;

    @Column(name = "so_dien_thoai", length = 20)
    private String soDienThoai;

    @Nationalized
    @Column(name = "dia_chi", length = 800)
    private String diaChi;

    @Nationalized
    @Column(name = "ma_van_don", length = 100)
    private String maVanDon;

    @Column(name = "ngay_tao", nullable = false)
    private LocalDateTime ngayTao;

    @Column(name = "ngay_gui")
    private LocalDateTime ngayGui;

    @Column(name = "ngay_giao")
    private LocalDateTime ngayGiao;
}
