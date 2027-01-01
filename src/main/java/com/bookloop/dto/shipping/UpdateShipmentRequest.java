package com.bookloop.dto.shipping;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/** Hãng cập nhật trạng thái. Số lần giao hỏng, tiền COD và hoàn kho thì code tự lo. */
@Getter
@Setter
public class UpdateShipmentRequest {
    /** Ví dụ DA_LAY_HANG, DANG_GIAO, DA_GIAO, GIAO_THAT_BAI. DA_HOAN_TRA không gửi được vì code tự chuyển. */
    @NotBlank
    @Size(max = 50)
    private String trangThai;

    @Size(max = 1000)
    private String ghiChu;
}
