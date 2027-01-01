package com.bookloop.entity.catalog;

import org.hibernate.annotations.Nationalized;
import com.bookloop.constant.catalog.ApprovalStatus;
import com.bookloop.constant.catalog.ReadingLevel;
import com.bookloop.constant.catalog.ReadingPurpose;
import com.bookloop.constant.catalog.SaleStatus;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

@Entity
@Table(name = "tua_sach")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BookTitle {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ma_tua_sach")
    private Integer maTuaSach;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ma_dm", referencedColumnName = "ma_dm", nullable = false)
    private Category danhMuc;

    @Column(name = "ten_sach", nullable = false, length = 255)
    private String tenSach;

    @Column(name = "tac_gia", length = 255)
    private String tacGia;

    @Column(name = "nha_xuat_ban", length = 255)
    private String nhaXuatBan;

    @Column(name = "nam_xuat_ban")
    private Integer namXuatBan;

    @Column(name = "gia_goc", nullable = false, precision = 15, scale = 2)
    private BigDecimal giaGoc;

    // Ba nhãn dùng cho "Tìm sách theo nhu cầu"; trống ở dữ liệu cũ chưa được gắn nhãn.
    // Mục đích lưu dạng "HOC_TAP,CONG_VIEC".
    @Column(name = "nhan_muc_dich", length = 100)
    private String nhanMucDich;

    @Enumerated(EnumType.STRING)
    @Column(name = "nhan_trinh_do", length = 20)
    private ReadingLevel trinhDo;

    @Column(name = "so_trang")
    private Integer soTrang;

    @Column(name = "mo_ta_chi_tiet", columnDefinition = "TEXT")
    private String moTaChiTiet;

    @Column(name = "hinh_anh_url", length = 500)
    private String hinhAnhUrl;

    @Builder.Default
    @Column(name = "trang_thai_ban", nullable = false, length = 20,
            columnDefinition = "VARCHAR(20) DEFAULT 'DANG_BAN'")
    private String trangThaiBan = SaleStatus.DANG_BAN.name();

    // Trống (dữ liệu cũ) hoặc DA_DUYET: dùng được. CHO_DUYET / TU_CHOI: tựa do người bán đề xuất, chưa dùng được
    // và luôn ở trạng thái NGUNG_BAN cho tới khi được duyệt.
    @Column(name = "trang_thai_duyet", length = 20)
    private String trangThaiDuyet;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ma_ch_de_xuat", referencedColumnName = "ma_ch")
    private Store cuaHangDeXuat;

    @Nationalized
    @Column(name = "ly_do_tu_choi", length = 500)
    private String lyDoTuChoi;

    @Column(name = "ngay_tao", updatable = false)
    private LocalDateTime ngayTao;

    public boolean daDuyet() {
        return trangThaiDuyet == null || ApprovalStatus.DA_DUYET.name().equals(trangThaiDuyet);
    }

    public Set<ReadingPurpose> mucDichDoc() {
        if (nhanMucDich == null || nhanMucDich.isBlank()) {
            return Set.of();
        }
        return Arrays.stream(nhanMucDich.split(",")).map(ReadingPurpose::valueOf).collect(Collectors.toSet());
    }

    public boolean daGanNhan() {
        return nhanMucDich != null && trinhDo != null && soTrang != null;
    }

    @PrePersist
    protected void onCreate() {
        this.ngayTao = LocalDateTime.now();
    }
}
