package com.bookloop.service.payment;

import com.bookloop.constant.order.PaymentMethod;
import com.bookloop.constant.payment.ReconciliationResult;
import com.bookloop.dto.payment.BankAccountRequest;
import com.bookloop.entity.order.Order;
import com.bookloop.entity.payment.PaymentSession;
import com.bookloop.exception.common.BusinessException;
import com.bookloop.repository.order.OrderRepository;
import com.bookloop.repository.payment.BankTransactionRepository;
import com.bookloop.repository.payment.PaymentSessionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Khách hủy đơn chuyển khoản thì muốn nhận lại tiền vào đâu.
 *
 * Lưu ở phiên thanh toán nên hủy ngay hay gửi yêu cầu hủy đều dùng được. Lúc hoàn tiền TransferService sẽ đọc lại.
 */
@Service
@RequiredArgsConstructor
public class OrderRefundAccountService {

    private final OrderRepository orderRepository;
    private final PaymentSessionRepository paymentSessionRepository;
    private final BankTransactionRepository bankTransactionRepository;

    /** Cho hộp thoại hủy đơn: tài khoản khách đã chuyển và tài khoản đã chọn nhận lại (nếu có) */
    public record ThongTin(
            boolean chuyenKhoan,
            // Tài khoản khách đã chuyển, che bớt số
            String maNganHangDaChuyen,
            String soTaiKhoanDaChuyenRutGon,
            String tenNguoiChuyen,
            // Tài khoản khách chọn nhận lại tiền
            String maNganHangUuTien,
            String soTaiKhoanUuTien,
            String tenChuTaiKhoanUuTien
    ) {
    }

    @Transactional(readOnly = true)
    public ThongTin thongTin(Integer maND, Integer maDH) {
        Order donHang = donCuaKhach(maND, maDH);
        if (!PaymentMethod.isPrepaid(donHang.getPhuongThucTT())) {
            return new ThongTin(false, null, null, null, null, null, null);
        }
        PaymentSession phien = paymentSessionRepository.findFirstByDonHang_MaDH(maDH).orElse(null);
        if (phien == null) {
            return new ThongTin(true, null, null, null, null, null, null);
        }
        var giaoDich = bankTransactionRepository
                .findFirstByPhien_MaPhienAndKetQuaOrderByMaGiaoDichDesc(phien.getMaPhien(), ReconciliationResult.KHOP.name())
                .filter(g -> g.getSoTaiKhoanChuyen() != null && !g.getSoTaiKhoanChuyen().isBlank())
                .orElse(null);
        return new ThongTin(true,
                giaoDich == null ? null : giaoDich.getMaNganHangChuyen(),
                giaoDich == null ? null : rutGon(giaoDich.getSoTaiKhoanChuyen()),
                giaoDich == null ? null : giaoDich.getTenNguoiChuyen(),
                phien.getHoanMaNganHang(), phien.getHoanSoTaiKhoan(), phien.getHoanTenChuTaiKhoan());
    }

    @Transactional
    public ThongTin persist(Integer maND, Integer maDH, BankAccountRequest request) {
        Order donHang = donCuaKhach(maND, maDH);
        if (!PaymentMethod.isPrepaid(donHang.getPhuongThucTT())) {
            throw new BusinessException("Chỉ đơn chuyển khoản mới có khoản hoàn tiền");
        }
        PaymentSession phien = paymentSessionRepository.findFirstByDonHang_MaDH(maDH)
                .flatMap(p -> paymentSessionRepository.findByIdForUpdate(p.getMaPhien()))
                .orElseThrow(() -> new BusinessException("Không tìm thấy lần thanh toán của đơn này"));
        phien.setHoanMaNganHang(request.maNganHang().trim());
        phien.setHoanSoTaiKhoan(request.soTaiKhoan().trim());
        phien.setHoanTenChuTaiKhoan(request.tenChuTaiKhoan().trim());
        paymentSessionRepository.save(phien);
        return thongTin(maND, maDH);
    }

    private Order donCuaKhach(Integer maND, Integer maDH) {
        return orderRepository.findById(maDH)
                .filter(d -> d.getNguoiMua() != null && maND.equals(d.getNguoiMua().getMaND()))
                .orElseThrow(() -> new BusinessException("Đơn hàng không tồn tại"));
    }

    /** 1234567890 -> ***7890 */
    static String rutGon(String soTaiKhoan) {
        String so = soTaiKhoan.trim();
        return "***" + (so.length() <= 4 ? so : so.substring(so.length() - 4));
    }
}
