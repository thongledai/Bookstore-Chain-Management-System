package com.bookloop.entity.game;

import com.bookloop.constant.game.TaskCondition;
import com.bookloop.constant.game.TaskLevel;
import jakarta.persistence.*;
import lombok.*;

import org.hibernate.annotations.Nationalized;

import java.time.LocalDateTime;

@Entity
@Table(name = "bingo_o", uniqueConstraints = @UniqueConstraint(
        name = "uk_bingo_o", columnNames = {"ma_bang", "vi_tri"}))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GameCell {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ma_o")
    private Integer maO;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ma_bang", referencedColumnName = "ma_bang", nullable = false)
    private GameBoard bang;

    @Column(name = "vi_tri", nullable = false)
    private Integer viTri;

    @Nationalized
    @Column(name = "tieu_de", nullable = false, length = 150)
    private String tieuDe;

    @Enumerated(EnumType.STRING)
    @Column(name = "loai_dieu_kien", nullable = false, length = 30)
    private TaskCondition loai;

    @Column(name = "gia_tri", nullable = false, length = 50)
    private String giaTri;

    @Enumerated(EnumType.STRING)
    @Column(name = "cap_do", nullable = false, length = 10)
    private TaskLevel cap;

    @Column(name = "da_mo", nullable = false)
    private boolean daMo;

    @Column(name = "da_xong", nullable = false)
    private boolean daXong;

    @Column(name = "dung_joker", nullable = false)
    private boolean dungJoker;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ma_sb", referencedColumnName = "ma_sb")
    private GameBook sach;

    @Column(name = "ngay_xong")
    private LocalDateTime ngayXong;
}
