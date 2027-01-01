package com.bookloop.entity.membership;

import com.bookloop.entity.payment.Promotion;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "quyen_loi_hoi_vien",
        uniqueConstraints = @UniqueConstraint(name = "uk_quyen_loi_ky_thang", columnNames = {"ma_ky", "thang_thu"}))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MemberBenefit {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ma_ql")
    private Integer maQL;

    @Column(name = "ma_ky", nullable = false)
    private Integer maKy;

    @Column(name = "thang_thu", nullable = false)
    private Integer thangThu;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ma_km_freeship", referencedColumnName = "ma_km", nullable = false)
    private Promotion freeship;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ma_km_voucher", referencedColumnName = "ma_km", nullable = false)
    private Promotion voucher;

    @Column(name = "ngay_bat_dau", nullable = false)
    private LocalDateTime batDau;

    @Column(name = "ngay_ket_thuc", nullable = false)
    private LocalDateTime ketThuc;
}
