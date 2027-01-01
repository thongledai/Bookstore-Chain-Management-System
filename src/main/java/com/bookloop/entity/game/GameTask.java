package com.bookloop.entity.game;

import com.bookloop.constant.game.TaskCondition;
import com.bookloop.constant.game.TaskLevel;
import jakarta.persistence.*;
import lombok.*;

import org.hibernate.annotations.Nationalized;

@Entity
@Table(name = "bingo_nhiem_vu", uniqueConstraints = @UniqueConstraint(
        name = "uk_bingo_nhiem_vu", columnNames = {"loai_dieu_kien", "gia_tri"}))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GameTask {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ma_nv")
    private Integer maNV;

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

    @Column(name = "dang_dung", nullable = false)
    private boolean dangDung;
}
