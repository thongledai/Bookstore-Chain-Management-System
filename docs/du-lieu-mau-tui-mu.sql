SET NOCOUNT ON;
SET XACT_ABORT ON;

IF OBJECT_ID(N'tui_mu_cau_hinh') IS NULL OR OBJECT_ID(N'tui_mu_cua_hang') IS NULL OR OBJECT_ID(N'tui_mu_sach') IS NULL
    THROW 50001, N'Hãy chạy ứng dụng BookLoop một lần để tạo bảng rồi chạy lại file này.', 1;

BEGIN TRANSACTION;

INSERT INTO tui_mu_cau_hinh (ma_ch_tm, dang_bat, gia_tui, gia_tri_toi_thieu, gia_tri_toi_da)
SELECT 1, 1, 100000, 100000, 150000
WHERE NOT EXISTS (SELECT 1 FROM tui_mu_cau_hinh WHERE ma_ch_tm = 1);

UPDATE tui_mu_cau_hinh
SET gia_tri_toi_thieu = gia_tui,
    gia_tri_toi_da = CASE WHEN gia_tri_toi_da < gia_tui * 1.5 THEN gia_tui * 1.5 ELSE gia_tri_toi_da END
WHERE ma_ch_tm = 1 AND gia_tri_toi_thieu < gia_tui;

UPDATE t
SET gia_tui = k.gia_tui, gia_tri_toi_thieu = k.gia_tri_toi_thieu, gia_tri_toi_da = k.gia_tri_toi_da, dong_y_luc = SYSDATETIME()
FROM tui_mu_cua_hang t CROSS JOIN tui_mu_cau_hinh k
WHERE k.ma_ch_tm = 1 AND t.dang_tham_gia = 1
  AND (t.gia_tui <> k.gia_tui OR t.gia_tri_toi_thieu <> k.gia_tri_toi_thieu OR t.gia_tri_toi_da <> k.gia_tri_toi_da);

INSERT INTO tui_mu_cua_hang (ma_ch, dang_tham_gia, gia_tui, gia_tri_toi_thieu, gia_tri_toi_da, dong_y_luc)
SELECT c.ma_ch, 1, k.gia_tui, k.gia_tri_toi_thieu, k.gia_tri_toi_da, SYSDATETIME()
FROM cua_hang c CROSS JOIN tui_mu_cau_hinh k
WHERE k.ma_ch_tm = 1
  AND c.trang_thai_duyet = 'DA_DUYET'
  AND NOT EXISTS (SELECT 1 FROM tui_mu_cua_hang t WHERE t.ma_ch = c.ma_ch);

INSERT INTO tui_mu_sach (ma_sach, so_luong)
SELECT s.ma_sach, CASE WHEN s.so_luong_ton < 5 THEN s.so_luong_ton ELSE 5 END
FROM sach s
JOIN tui_mu_cua_hang t ON t.ma_ch = s.ma_ch
CROSS JOIN tui_mu_cau_hinh k
WHERE k.ma_ch_tm = 1
  AND s.trang_thai_duyet = 'DA_DUYET'
  AND s.trang_thai_ban = 'DANG_BAN'
  AND s.so_luong_ton > 0
  AND s.gia_ban <= k.gia_tri_toi_da
  AND NOT EXISTS (SELECT 1 FROM tui_mu_sach m WHERE m.ma_sach = s.ma_sach);

COMMIT TRANSACTION;

SELECT c.ten_cua_hang, COUNT(*) AS so_dau_sach, SUM(m.so_luong) AS so_cuon
FROM tui_mu_sach m
JOIN sach s ON s.ma_sach = m.ma_sach
JOIN cua_hang c ON c.ma_ch = s.ma_ch
GROUP BY c.ten_cua_hang;
