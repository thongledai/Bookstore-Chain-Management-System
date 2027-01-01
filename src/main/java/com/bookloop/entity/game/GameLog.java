package com.bookloop.entity.game;

import com.bookloop.constant.game.LogType;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.Nationalized;

import java.time.LocalDateTime;

@Entity
@Table(name = "bingo_lich_su", indexes = @Index(name = "ix_bingo_lich_su_bang", columnList = "ma_bang"))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GameLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ma_ls")
    private Integer maLS;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ma_bang", referencedColumnName = "ma_bang", nullable = false)
    private GameBoard bang;

    @Enumerated(EnumType.STRING)
    @Column(name = "loai", nullable = false, length = 20)
    private LogType loai;

    @Nationalized
    @Column(name = "noi_dung", nullable = false, length = 600)
    private String noiDung;

    @Column(name = "thoi_gian", nullable = false)
    private LocalDateTime thoiGian;
}
