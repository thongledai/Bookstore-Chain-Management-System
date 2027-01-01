package com.bookloop.entity.game;

import com.bookloop.constant.game.RewardStatus;
import com.bookloop.constant.game.RewardType;
import com.bookloop.entity.catalog.Book;
import com.bookloop.entity.payment.Promotion;
import jakarta.persistence.*;
import lombok.*;

import org.hibernate.annotations.Nationalized;

import java.math.BigDecimal;

@Entity
@Table(name = "bingo_phan_thuong", uniqueConstraints = @UniqueConstraint(
        name = "uk_bingo_phan_thuong", columnNames = {"ma_bang", "duong"}))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GameReward {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ma_pt")
    private Integer maPT;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ma_bang", referencedColumnName = "ma_bang", nullable = false)
    private GameBoard bang;

    @Column(name = "duong", nullable = false)
    private Integer duong;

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

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ma_km", referencedColumnName = "ma_km")
    private Promotion khuyenMai;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ma_sach", referencedColumnName = "ma_sach")
    private Book sach;

    @Enumerated(EnumType.STRING)
    @Column(name = "trang_thai", nullable = false, length = 20)
    private RewardStatus trangThai;
}
