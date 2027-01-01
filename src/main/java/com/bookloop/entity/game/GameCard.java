package com.bookloop.entity.game;

import com.bookloop.constant.game.CardStatus;
import com.bookloop.constant.game.CardType;
import com.bookloop.entity.identity.User;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "bingo_the", uniqueConstraints = @UniqueConstraint(
        name = "uk_bingo_the", columnNames = {"ma_bang_goc", "moc"}))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GameCard {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ma_the")
    private Integer maThe;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ma_bang_goc", referencedColumnName = "ma_bang", nullable = false)
    private GameBoard bangGoc;

    @Column(name = "moc", nullable = false)
    private Integer moc;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ma_nd", referencedColumnName = "ma_nd", nullable = false)
    private User chuThe;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ma_nd_tang", referencedColumnName = "ma_nd")
    private User nguoiTang;

    @Enumerated(EnumType.STRING)
    @Column(name = "loai_the", nullable = false, length = 10)
    private CardType loai;

    @Enumerated(EnumType.STRING)
    @Column(name = "trang_thai", nullable = false, length = 20)
    private CardStatus trangThai;
}
