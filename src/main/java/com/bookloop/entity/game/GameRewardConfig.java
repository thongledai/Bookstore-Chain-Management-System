package com.bookloop.entity.game;

import com.bookloop.constant.game.RewardType;
import jakarta.persistence.*;
import lombok.*;

import org.hibernate.annotations.Nationalized;

import java.math.BigDecimal;

@Entity
@Table(name = "bingo_cau_hinh_thuong")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GameRewardConfig {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ma_cht")
    private Integer maCHT;

    @Column(name = "so_o_kho", nullable = false)
    private Integer soOKho;

    @Enumerated(EnumType.STRING)
    @Column(name = "loai_thuong", nullable = false, length = 20)
    private RewardType loai;

    @Nationalized
    @Column(name = "ten_thuong", nullable = false, length = 150)
    private String ten;

    @Column(name = "gia_tri", nullable = false, precision = 15, scale = 2)
    private BigDecimal giaTri;

    @Column(name = "don_toi_thieu", nullable = false, precision = 15, scale = 2)
    private BigDecimal donToiThieu;

    @Column(name = "so_ngay_han", nullable = false)
    private Integer soNgayHan;

    @Column(name = "dang_dung", nullable = false)
    private boolean dangDung;
}
