package com.bookloop.entity.membership;

import com.bookloop.constant.membership.HoldStatus;
import com.bookloop.entity.catalog.Book;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "giu_sach",
        indexes = {
                @Index(name = "ix_giu_sach_cho", columnList = "ma_sach, trang_thai"),
                @Index(name = "ix_giu_sach_nd", columnList = "ma_nd, trang_thai")
        })
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BookHold {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ma_giu")
    private Integer maGiu;

    @Column(name = "ma_nd", nullable = false)
    private Integer maND;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ma_sach", referencedColumnName = "ma_sach", nullable = false)
    private Book sach;

    @Enumerated(EnumType.STRING)
    @Column(name = "trang_thai", nullable = false, length = 20)
    private HoldStatus trangThai;

    @Column(name = "giu_den")
    private LocalDateTime giuDen;

    @Column(name = "ngay_tao", nullable = false)
    private LocalDateTime ngayTao;
}
