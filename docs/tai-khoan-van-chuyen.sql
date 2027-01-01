SET QUOTED_IDENTIFIER ON;
SET NOCOUNT ON;
SET XACT_ABORT ON;

DECLARE @mat_khau NVARCHAR(255) = N'$2a$10$AssItQK7PQROIQldV25j2OmKDS5Aeq3pW5bF0B8FJrn7A.ZNrM2dS';

BEGIN TRANSACTION;

INSERT INTO nguoi_dung (email, mat_khau, ho_ten, ngay_tao)
SELECT LOWER(d.ma_code) + N'@bookloop.vn', @mat_khau, d.ten_don_vi, SYSDATETIME()
FROM don_vi_van_chuyen d
WHERE d.ma_code IN (N'GHN', N'GHTK', N'VTP', N'JT')
  AND NOT EXISTS (SELECT 1 FROM tai_khoan t WHERE t.ma_dvvc = d.ma_dvvc AND t.vai_tro = N'DON_VI_VAN_CHUYEN')
  AND NOT EXISTS (SELECT 1 FROM nguoi_dung n WHERE n.email = LOWER(d.ma_code) + N'@bookloop.vn');

INSERT INTO tai_khoan (vai_tro, trang_thai, ma_nd, ma_dvvc, ngay_tao)
SELECT N'DON_VI_VAN_CHUYEN', N'HOAT_DONG', n.ma_nd, d.ma_dvvc, SYSDATETIME()
FROM don_vi_van_chuyen d
JOIN nguoi_dung n ON n.email = LOWER(d.ma_code) + N'@bookloop.vn'
WHERE d.ma_code IN (N'GHN', N'GHTK', N'VTP', N'JT')
  AND NOT EXISTS (SELECT 1 FROM tai_khoan t WHERE t.ma_nd = n.ma_nd);

COMMIT TRANSACTION;

SELECT d.ma_code, d.ten_don_vi, n.email, t.trang_thai
FROM tai_khoan t
JOIN nguoi_dung n ON n.ma_nd = t.ma_nd
JOIN don_vi_van_chuyen d ON d.ma_dvvc = t.ma_dvvc
WHERE t.vai_tro = N'DON_VI_VAN_CHUYEN'
ORDER BY d.ma_dvvc;
