package com.bookloop.entity.mystery;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "tui_mu_sach")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MysteryBook {

    @Id
    @Column(name = "ma_sach")
    private Integer maSach;

    @Column(name = "so_luong", nullable = false)
    private Integer soLuong;
}
