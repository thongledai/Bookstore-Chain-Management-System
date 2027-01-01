package com.bookloop.entity.membership;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.Nationalized;

@Entity
@Table(name = "moc_qua")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GiftMilestone {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ma_moc")
    private Integer maMoc;

    @Column(name = "so_cuon", nullable = false, unique = true)
    private Integer soCuon;

    @Nationalized
    @Column(name = "ten_qua", length = 200)
    private String tenQua;

    @Nationalized
    @Column(name = "mo_ta", length = 1000)
    private String moTa;

    @Column(name = "hinh_anh_url", length = 500)
    private String hinhAnhUrl;

    @Column(name = "so_luong_ton", nullable = false)
    private Integer soLuongTon;

    @Column(name = "dang_dung", nullable = false)
    private boolean dangDung;
}
