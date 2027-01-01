package com.bookloop.dto.order;

import com.bookloop.constant.mystery.BagIssue;
import com.bookloop.constant.order.ReturnStatus;
import com.bookloop.entity.order.ReturnRequest;
import com.bookloop.entity.order.StoreOrder;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** Dữ liệu gửi lên / trả về của chức năng trả hàng. */
public final class ReturnRequestDto {

    private ReturnRequestDto() {
    }

    public record TaoYeuCau(
            @NotBlank(message = "Vui lòng nhập lý do trả hàng")
            @Size(min = 20, max = 1000, message = "Lý do phải từ 20 đến 1000 ký tự") String lyDo,
            @Size(max = 5, message = "Tối đa 5 ảnh") List<@NotBlank @Size(max = 500) String> hinhAnhUrls,
            BagIssue loaiLoi
    ) {
    }

    public record NoiDung(
            @NotBlank(message = "Vui lòng nhập nội dung")
            @Size(min = 10, max = 1000, message = "Nội dung phải từ 10 đến 1000 ký tự") String noiDung
    ) {
    }

    public record AnhDaTai(String url) {
    }

    /** Phần hiển thị trong đơn hàng, cho cả khách và cửa hàng. */
    public record TomTat(
            Integer maYeuCau,
            String trangThai,
            String tenTrangThai,
            String lyDo,
            List<String> hinhAnhUrls,
            String phanHoiCuaHang,
            String noiDungKhieuNai,
            String phanHoiQuanLy,
            LocalDateTime ngayGui,
            LocalDateTime ngayCapNhat,
            boolean duocKhieuNai
    ) {
        public static TomTat from(ReturnRequest yc, boolean duocKhieuNai) {
            return new TomTat(yc.getMaYeuCau(), yc.getTrangThai(),
                    ReturnStatus.valueOf(yc.getTrangThai()).getDisplayName(),
                    yc.getLyDo(), anh(yc), yc.getPhanHoiCuaHang(), yc.getNoiDungKhieuNai(), yc.getPhanHoiQuanLy(),
                    yc.getNgayGui(), yc.getNgayCapNhat(), duocKhieuNai);
        }
    }

    /** Một dòng trong hàng đợi khiếu nại của Quản lý. */
    public record ChoQuanLy(
            Integer maDHCH,
            String tenCuaHang,
            String tenKhach,
            String soDienThoaiKhach,
            BigDecimal tongTien,
            TomTat yeuCau
    ) {
        public static ChoQuanLy from(ReturnRequest yc) {
            StoreOrder d = yc.getDonHangCuaHang();
            return new ChoQuanLy(d.getMaDHCH(), d.getCuaHang().getTenCuaHang(),
                    yc.getNguoiDung().getHoTen(), yc.getNguoiDung().getSoDienThoai(),
                    d.getTongTienShopOrder(), TomTat.from(yc, false));
        }
    }

    private static List<String> anh(ReturnRequest yc) {
        String urls = yc.getHinhAnhUrls();
        return urls == null || urls.isBlank() ? List.of() : List.of(urls.split("\n"));
    }
}
