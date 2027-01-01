package com.bookloop.entity.membership;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.Nationalized;

import java.math.BigDecimal;

@Entity
@Table(name = "goi_hoi_vien")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MembershipPlan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ma_goi")
    private Integer maGoi;

    @Nationalized
    @Column(name = "ten_goi", nullable = false, length = 100)
    private String ten;

    @Column(name = "so_thang", nullable = false, unique = true)
    private Integer soThang;

    @Column(name = "gia", nullable = false, precision = 15, scale = 2)
    private BigDecimal gia;

    @Column(name = "dang_ban", nullable = false)
    private boolean dangBan;
}
