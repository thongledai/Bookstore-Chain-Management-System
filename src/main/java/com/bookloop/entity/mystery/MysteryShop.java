package com.bookloop.entity.mystery;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "tui_mu_cua_hang")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MysteryShop {

    @Id
    @Column(name = "ma_ch")
    private Integer maCH;

    @Column(name = "dang_tham_gia", nullable = false)
    private boolean dangThamGia;

    @Column(name = "gia_tui", nullable = false, precision = 15, scale = 2)
    private BigDecimal giaTui;

    @Column(name = "gia_tri_toi_thieu", nullable = false, precision = 15, scale = 2)
    private BigDecimal giaTriToiThieu;

    @Column(name = "gia_tri_toi_da", nullable = false, precision = 15, scale = 2)
    private BigDecimal giaTriToiDa;

    @Column(name = "dong_y_luc", nullable = false)
    private LocalDateTime dongYLuc;

    public boolean agreesWith(MysteryConfig config) {
        return dangThamGia
                && giaTui.compareTo(config.getGiaTui()) == 0
                && giaTriToiThieu.compareTo(config.getGiaTriToiThieu()) == 0
                && giaTriToiDa.compareTo(config.getGiaTriToiDa()) == 0;
    }
}
