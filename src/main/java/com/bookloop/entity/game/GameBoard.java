package com.bookloop.entity.game;

import com.bookloop.entity.identity.User;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "bingo_bang", uniqueConstraints = @UniqueConstraint(
        name = "uk_bingo_bang", columnNames = {"ma_nd", "ma_mua"}))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GameBoard {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ma_bang")
    private Integer maBang;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ma_nd", referencedColumnName = "ma_nd", nullable = false)
    private User nguoiChoi;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ma_mua", referencedColumnName = "ma_mua", nullable = false)
    private GameSeason mua;

    @Column(name = "ngay_tao", nullable = false)
    private LocalDateTime ngayTao;
}
