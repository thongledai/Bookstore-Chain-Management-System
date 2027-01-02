package com.bookloop.entity.mystery;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "tui_mu_cau_hinh")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MysteryConfig {

    public static final int ID = 1;

    @Id
    @Column(name = "ma_ch_tm")
    private Integer maCauHinh;

    @Column(name = "dang_bat", nullable = false)
    private boolean dangBat;

    @Column(name = "gia_tui", nullable = false, precision = 15, scale = 2)
    private BigDecimal giaTui;

    @Column(name = "gia_tri_toi_thieu", nullable = false, precision = 15, scale = 2)
    private BigDecimal giaTriToiThieu;

    @Column(name = "gia_tri_toi_da", nullable = false, precision = 15, scale = 2)
    private BigDecimal giaTriToiDa;

    public BigDecimal getGiaTriToiThieu() {
        return giaTui == null || giaTriToiThieu == null ? giaTriToiThieu : giaTriToiThieu.max(giaTui);
    }
}
