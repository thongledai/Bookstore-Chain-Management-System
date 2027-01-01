package com.bookloop.dto.store;

import com.bookloop.entity.catalog.Store;
import com.bookloop.entity.location.PhuongXa;
import com.bookloop.entity.location.TinhThanh;

import java.time.LocalDateTime;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Thông tin cửa hàng. diaChiCH là địa chỉ ghép sẵn để hiện,
 * còn maTinh, maXa, diaChiChiTiet để điền lại vào form sửa.
 */
public record StoreResponse(
        Integer maCH,
        String tenCuaHang,
        String moTa,
        String diaChiCH,
        Integer maTinh,
        String tenTinh,
        Integer maXa,
        String tenXa,
        String diaChiChiTiet,
        String soDienThoaiCH,
        String trangThaiDuyet,
        LocalDateTime ngayTao,
        String lyDoTuChoi,
        String maNganHang,
        String soTaiKhoan,
        String tenChuTaiKhoan,
        String lyDoKhoa,
        // Thay đổi đang chờ duyệt hoặc bị từ chối, chỉ chủ cửa hàng thấy
        StoreChangeResponse thayDoi
) {
    public static StoreResponse from(Store store) {
        TinhThanh tinh = store.getTinh();
        PhuongXa xa = store.getXa();
        String tenTinh = tinh == null ? null : tinh.getTenTinh();
        String tenXa = xa == null ? null : xa.getTenXa();
        // Cửa hàng cũ có thể chưa có tỉnh/xã nên phải kiểm tra null
        String diaChiCH = Stream.of(store.getDiaChiChiTiet(), tenXa, tenTinh)
                .filter(Objects::nonNull)
                .filter(part -> !part.isBlank())
                .collect(Collectors.joining(", "));
        return new StoreResponse(store.getMaCH(), store.getTenCuaHang(), store.getMoTa(),
                diaChiCH.isEmpty() ? null : diaChiCH,
                tinh == null ? null : tinh.getMaTinh(), tenTinh,
                xa == null ? null : xa.getMaXa(), tenXa,
                store.getDiaChiChiTiet(), store.getSoDienThoaiCH(), store.getTrangThaiDuyet(),
                store.getNgayTao(), null,
                store.getMaNganHang(), store.getSoTaiKhoan(), store.getTenChuTaiKhoan(),
                store.getLyDoKhoa(), null);
    }

    public StoreResponse withLyDoTuChoi(String lyDo) {
        return new StoreResponse(maCH, tenCuaHang, moTa, diaChiCH, maTinh, tenTinh, maXa, tenXa,
                diaChiChiTiet, soDienThoaiCH, trangThaiDuyet, ngayTao, lyDo,
                maNganHang, soTaiKhoan, tenChuTaiKhoan, lyDoKhoa, thayDoi);
    }

    public StoreResponse withThayDoi(StoreChangeResponse thayDoiMoi) {
        return new StoreResponse(maCH, tenCuaHang, moTa, diaChiCH, maTinh, tenTinh, maXa, tenXa,
                diaChiChiTiet, soDienThoaiCH, trangThaiDuyet, ngayTao, lyDoTuChoi,
                maNganHang, soTaiKhoan, tenChuTaiKhoan, lyDoKhoa, thayDoiMoi);
    }
}
