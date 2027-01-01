package com.bookloop.entity.catalog;

import com.bookloop.entity.identity.User;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.Nationalized;

import java.time.LocalDateTime;

@Entity
@Table(name = "bai_dang_binh_luan")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BookPostComment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ma_binh_luan")
    private Integer maBinhLuan;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ma_bai_dang", referencedColumnName = "ma_bai_dang", nullable = false)
    private BookPost baiDang;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ma_nd", referencedColumnName = "ma_nd", nullable = false)
    private User nguoiDung;

    @Nationalized
    @Column(name = "noi_dung", nullable = false, length = 500)
    private String noiDung;

    /** Bình luận do chính cửa hàng đăng bài viết bằng tài khoản cửa hàng: hiện tên cửa hàng thay tên người. */
    @Column(name = "la_cua_hang", nullable = false)
    private boolean laCuaHang;

    @Column(name = "ngay_tao", nullable = false, updatable = false)
    private LocalDateTime ngayTao;

    @PrePersist
    protected void onCreate() {
        this.ngayTao = LocalDateTime.now();
    }
}
