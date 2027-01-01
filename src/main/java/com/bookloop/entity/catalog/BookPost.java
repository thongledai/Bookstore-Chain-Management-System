package com.bookloop.entity.catalog;

import com.bookloop.constant.catalog.PostStyle;
import com.bookloop.constant.catalog.PostType;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.annotations.Nationalized;

import java.time.LocalDateTime;

/** Bài cửa hàng đăng về sách đang bán: video ngắn hoặc bài lật thử */
@Entity
@DynamicUpdate
@Table(name = "bai_dang")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BookPost {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ma_bai_dang")
    private Integer maBaiDang;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ma_sach", referencedColumnName = "ma_sach", nullable = false)
    private Book sach;

    @Enumerated(EnumType.STRING)
    @Column(name = "loai", nullable = false, length = 20)
    private PostType loai;

    @Enumerated(EnumType.STRING)
    @Column(name = "kieu", nullable = false, length = 20)
    private PostStyle kieu;

    @Nationalized
    @Column(name = "tieu_de", nullable = false, length = 120)
    private String tieuDe;

    @Nationalized
    @Column(name = "noi_dung", nullable = false, length = 3000)
    private String noiDung;

    @Column(name = "video_url", length = 500)
    private String videoUrl;

    @Column(name = "video_public_id", length = 255)
    private String videoPublicId;

    @Column(name = "trang_thai_duyet", nullable = false, length = 20)
    private String trangThaiDuyet;

    @Nationalized
    @Column(name = "ly_do_tu_choi", length = 500)
    private String lyDoTuChoi;

    // Hai số này chỉ cộng trừ bằng câu lệnh trong BookPostRepository, đừng set ở đây.
    // Có @DynamicUpdate nên sửa bài không ghi đè số đếm.
    @Column(name = "so_tim", nullable = false)
    private int soTim;

    @Column(name = "so_binh_luan", nullable = false)
    private int soBinhLuan;

    @Column(name = "ngay_tao", nullable = false, updatable = false)
    private LocalDateTime ngayTao;

    @PrePersist
    protected void onCreate() {
        this.ngayTao = LocalDateTime.now();
    }
}
