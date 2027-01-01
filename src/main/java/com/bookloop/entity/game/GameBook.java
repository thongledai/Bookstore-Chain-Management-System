package com.bookloop.entity.game;

import com.bookloop.constant.game.GameBookStatus;
import com.bookloop.entity.order.OrderItem;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "bingo_sach")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GameBook {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ma_sb")
    private Integer maSB;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ma_bang", referencedColumnName = "ma_bang", nullable = false)
    private GameBoard bang;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ma_ctdh", referencedColumnName = "ma_ctdh", nullable = false, unique = true)
    private OrderItem chiTiet;

    @Enumerated(EnumType.STRING)
    @Column(name = "trang_thai", nullable = false, length = 20)
    private GameBookStatus trangThai;
}
