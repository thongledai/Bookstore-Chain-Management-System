package com.bookloop.config.order;

import com.bookloop.constant.order.OrderStatus;
import com.bookloop.constant.order.ReturnStatus;
import com.bookloop.entity.order.ReturnRequest;
import com.bookloop.entity.order.StoreOrder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * Các mốc thời gian của việc trả hàng, dùng chung cho nơi nhận yêu cầu và nơi nhả tiền cho cửa hàng:
 * tiền của đơn được giữ đúng bằng thời hạn khách còn được trả hàng, nên không bao giờ chi trước khi hết hạn.
 */
@Component
public class ReturnPolicy {

    private final int soNgayTraHang;
    private final int soGioKhieuNai;

    public ReturnPolicy(
            @Value("${marketplace.return.window-days:3}") int soNgayTraHang,
            @Value("${marketplace.return.escalate-hours:48}") int soGioKhieuNai
    ) {
        this.soNgayTraHang = Math.max(0, soNgayTraHang);
        this.soGioKhieuNai = Math.max(1, soGioKhieuNai);
    }

    public int soNgayTraHang() {
        return soNgayTraHang;
    }

    public LocalDateTime hanTraHang(LocalDateTime ngayGiao) {
        return ngayGiao == null ? null : ngayGiao.plusDays(soNgayTraHang);
    }

    public boolean conHanTraHang(StoreOrder order) {
        LocalDateTime han = hanTraHang(order.getNgayGiao());
        return OrderStatus.DA_GIAO.name().equals(order.getTrangThaiDonHang())
                && han != null && LocalDateTime.now().isBefore(han);
    }

    /** Khách khiếu nại được khi cửa hàng từ chối (trong 48 giờ), hoặc khi cửa hàng im lặng quá 48 giờ. */
    public boolean duocKhieuNai(ReturnRequest yc) {
        boolean quaHan = LocalDateTime.now().isAfter(yc.getNgayCapNhat().plusHours(soGioKhieuNai));
        if (ReturnStatus.CUA_HANG_TU_CHOI.name().equals(yc.getTrangThai())) {
            return !quaHan;
        }
        return ReturnStatus.CHO_CUA_HANG.name().equals(yc.getTrangThai()) && quaHan;
    }

    /** Yêu cầu còn đang xử lý thì sàn chưa được chi tiền của đơn cho cửa hàng. */
    public boolean dangXuLy(ReturnRequest yc) {
        return switch (ReturnStatus.valueOf(yc.getTrangThai())) {
            case CHO_CUA_HANG, KHIEU_NAI, CHAP_NHAN -> true;
            case CUA_HANG_TU_CHOI -> duocKhieuNai(yc);
            case HOAN_TAT, TU_CHOI -> false;
        };
    }
}
