package com.bookloop.entity.membership;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.Nationalized;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "ky_hoi_vien",
        indexes = @Index(name = "ix_ky_hoi_vien_nd", columnList = "ma_nd, ngay_ket_thuc"))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MembershipPeriod {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ma_ky")
    private Integer maKy;

    @Column(name = "ma_nd", nullable = false)
    private Integer maND;

    @Nationalized
    @Column(name = "ten_goi", nullable = false, length = 100)
    private String tenGoi;

    @Column(name = "so_thang", nullable = false)
    private Integer soThang;

    @Column(name = "gia", nullable = false, precision = 15, scale = 2)
    private BigDecimal gia;

    @Column(name = "ngay_bat_dau", nullable = false)
    private LocalDateTime batDau;

    @Column(name = "ngay_ket_thuc", nullable = false)
    private LocalDateTime ketThuc;

    @Column(name = "ma_phien")
    private Integer maPhien;

    @Column(name = "ma_giao_dich_cong", length = 255)
    private String maGiaoDichCong;

    @Column(name = "ngay_tao", nullable = false)
    private LocalDateTime ngayTao;
}
