package com.bookloop.entity.mystery;

import com.bookloop.entity.order.StoreOrder;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.Nationalized;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "tui_mu_don")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MysteryBag {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ma_tui")
    private Integer maTui;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ma_dhch", referencedColumnName = "ma_dhch", nullable = false, unique = true)
    private StoreOrder donHangCuaHang;

    @Nationalized
    @Column(name = "the_loai", length = 255)
    private String theLoai;

    @Column(name = "gia_tui", nullable = false, precision = 15, scale = 2)
    private BigDecimal giaTui;

    @Column(name = "gia_tri_cam_ket", nullable = false, precision = 15, scale = 2)
    private BigDecimal giaTriCamKet;

    @Column(name = "tong_gia_tri", nullable = false, precision = 15, scale = 2)
    private BigDecimal tongGiaTri;

    @Column(name = "ngay_mo")
    private LocalDateTime ngayMo;

    @Column(name = "ngay_tao", nullable = false)
    private LocalDateTime ngayTao;
}
