package com.bookloop.entity.game;

import jakarta.persistence.*;
import lombok.*;

import org.hibernate.annotations.Nationalized;

import java.time.LocalDateTime;

@Entity
@Table(name = "bingo_mua")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GameSeason {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ma_mua")
    private Integer maMua;

    @Nationalized
    @Column(name = "ten_mua", nullable = false, length = 100)
    private String tenMua;

    @Column(name = "ngay_bat_dau", nullable = false, unique = true)
    private LocalDateTime ngayBatDau;

    @Column(name = "ngay_ket_thuc", nullable = false)
    private LocalDateTime ngayKetThuc;
}
