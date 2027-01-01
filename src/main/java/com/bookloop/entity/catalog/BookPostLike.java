package com.bookloop.entity.catalog;

import com.bookloop.entity.identity.User;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "bai_dang_tim")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BookPostLike {

    @EmbeddedId
    private BookPostLikeKey id;

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("maND")
    @JoinColumn(name = "ma_nd")
    private User nguoiDung;

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("maBaiDang")
    @JoinColumn(name = "ma_bai_dang")
    private BookPost baiDang;

    @Column(name = "ngay_tao", updatable = false)
    private LocalDateTime ngayTao;

    @PrePersist
    protected void onCreate() {
        this.ngayTao = LocalDateTime.now();
    }
}
