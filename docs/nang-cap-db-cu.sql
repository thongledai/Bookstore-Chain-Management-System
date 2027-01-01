-- Chỉ chạy khi dùng tiếp database của bản cũ. HÃY SAO LƯU TRƯỚC.
-- Các cột và bảng mới do Hibernate tự thêm khi khởi động (ddl-auto=update); file này đổi tên và bỏ cột không còn dùng.

-- Bỏ cột so_chi_nhanh cùng ràng buộc / chỉ mục unique gắn với nó (tên do Hibernate sinh nên phải tra).
DECLARE @sql NVARCHAR(MAX) = N'';

SELECT @sql += N'ALTER TABLE cua_hang DROP CONSTRAINT ' + QUOTENAME(i.name) + N';'
FROM sys.indexes i
JOIN sys.index_columns ic ON ic.object_id = i.object_id AND ic.index_id = i.index_id
JOIN sys.columns c ON c.object_id = ic.object_id AND c.column_id = ic.column_id
WHERE i.object_id = OBJECT_ID(N'cua_hang') AND c.name = N'so_chi_nhanh' AND i.is_unique_constraint = 1;

SELECT @sql += N'DROP INDEX ' + QUOTENAME(i.name) + N' ON cua_hang;'
FROM sys.indexes i
JOIN sys.index_columns ic ON ic.object_id = i.object_id AND ic.index_id = i.index_id
JOIN sys.columns c ON c.object_id = ic.object_id AND c.column_id = ic.column_id
WHERE i.object_id = OBJECT_ID(N'cua_hang') AND c.name = N'so_chi_nhanh' AND i.is_unique_constraint = 0;

EXEC sp_executesql @sql;

IF COL_LENGTH(N'cua_hang', N'so_chi_nhanh') IS NOT NULL
    ALTER TABLE cua_hang DROP COLUMN so_chi_nhanh;

-- Chuyển từ bán sách cũ sang bán sách thường: đổi tên cột giá, bỏ độ mới và tình trạng.
IF COL_LENGTH(N'sach', N'gia_ban_cu') IS NOT NULL AND COL_LENGTH(N'sach', N'gia_ban') IS NULL
    EXEC sp_rename N'sach.gia_ban_cu', N'gia_ban', N'COLUMN';
IF COL_LENGTH(N'sach', N'do_moi_percent') IS NOT NULL
    ALTER TABLE sach DROP COLUMN do_moi_percent;
IF COL_LENGTH(N'sach', N'tinh_trang_vat_ly') IS NOT NULL
    ALTER TABLE sach DROP COLUMN tinh_trang_vat_ly;

-- Sách đã đăng trước đây là sách cũ. Nên ngừng bán để cửa hàng tự rà lại rồi mới bật lại:
-- UPDATE sach SET trang_thai_ban = 'NGUNG_BAN';

-- Các cửa hàng cũ vẫn mang tên "Oldbook chi nhánh N". Chủ cửa hàng tự đổi tên trong trang cửa hàng,
-- hoặc sửa trực tiếp, ví dụ:
-- UPDATE cua_hang SET ten_cua_hang = N'Tiệm sách Góc Phố' WHERE ma_ch = 1;
