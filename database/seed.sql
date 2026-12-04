USE PhoneStoreDB;

INSERT IGNORE INTO VaiTro (TenVaiTro) VALUES ('CUSTOMER'), ('ADMIN');

INSERT IGNORE INTO TaiKhoan (VaiTroID, TenDangNhap, MatKhau, Email, TrangThai, NgayTao)
SELECT VaiTroID, 'admin', '123456', 'admin@phonestore.vn', 'HOAT_DONG', NOW()
FROM VaiTro
WHERE TenVaiTro = 'ADMIN';

INSERT IGNORE INTO TaiKhoan (VaiTroID, TenDangNhap, MatKhau, Email, TrangThai, NgayTao)
SELECT VaiTroID, 'nguyenvana', '123456', 'vana@gmail.com', 'HOAT_DONG', NOW()
FROM VaiTro
WHERE TenVaiTro = 'CUSTOMER';

INSERT IGNORE INTO KhachHang (TaiKhoanID, HoTen, SDT, DiaChi)
SELECT TaiKhoanID, 'Nguyễn Văn A', '0912345678', 'Cầu Giấy, Hà Nội'
FROM TaiKhoan
WHERE TenDangNhap = 'nguyenvana';

INSERT IGNORE INTO GioHang (KhachHangID)
SELECT k.KhachHangID
FROM KhachHang k
JOIN TaiKhoan t ON k.TaiKhoanID = t.TaiKhoanID
WHERE t.TenDangNhap = 'nguyenvana';

INSERT IGNORE INTO DanhMuc (TenDanhMuc, MoTa) VALUES
('Smartphone', 'Điện thoại thông minh'),
('Điện thoại phổ thông', 'Máy cơ bản, pin bền');

INSERT IGNORE INTO ThuongHieu (TenThuongHieu, Logo) VALUES
('Apple', 'apple.png'),
('Samsung', 'samsung.png'),
('Xiaomi', 'xiaomi.png'),
('OPPO', 'oppo.png');

INSERT INTO SanPham (DanhMucID, ThuongHieuID, TenSanPham, GiaBan, SoLuongTon, MoTa, HinhAnh, ThongSo, TrangThai, NgayTao)
SELECT d.DanhMucID, t.ThuongHieuID, 'iPhone 15 128GB', 19990000, 25,
       'Chip A16 Bionic, camera 48MP, màn hình Super Retina XDR 6.1 inch',
       'iphone15.jpg', 'RAM 6GB, 128GB, Đen', 'DANG_BAN', NOW()
FROM DanhMuc d, ThuongHieu t
WHERE d.TenDanhMuc = 'Smartphone' AND t.TenThuongHieu = 'Apple'
  AND NOT EXISTS (SELECT 1 FROM SanPham WHERE TenSanPham = 'iPhone 15 128GB');

INSERT INTO SanPham (DanhMucID, ThuongHieuID, TenSanPham, GiaBan, SoLuongTon, MoTa, HinhAnh, ThongSo, TrangThai, NgayTao)
SELECT d.DanhMucID, t.ThuongHieuID, 'Samsung Galaxy S24 256GB', 18490000, 20,
       'Galaxy AI thông minh, màn hình Dynamic AMOLED 2X 120Hz',
       'galaxy-s24.jpg', 'RAM 8GB, 256GB, Xám Titan', 'DANG_BAN', NOW()
FROM DanhMuc d, ThuongHieu t
WHERE d.TenDanhMuc = 'Smartphone' AND t.TenThuongHieu = 'Samsung'
  AND NOT EXISTS (SELECT 1 FROM SanPham WHERE TenSanPham = 'Samsung Galaxy S24 256GB');

INSERT INTO SanPham (DanhMucID, ThuongHieuID, TenSanPham, GiaBan, SoLuongTon, MoTa, HinhAnh, ThongSo, TrangThai, NgayTao)
SELECT d.DanhMucID, t.ThuongHieuID, 'Xiaomi 14 256GB', 15990000, 15,
       'Camera Leica thế hệ mới, Snapdragon 8 Gen 3 mạnh mẽ',
       'xiaomi14.jpg', 'RAM 12GB, 256GB, Xanh Ngọc', 'DANG_BAN', NOW()
FROM DanhMuc d, ThuongHieu t
WHERE d.TenDanhMuc = 'Smartphone' AND t.TenThuongHieu = 'Xiaomi'
  AND NOT EXISTS (SELECT 1 FROM SanPham WHERE TenSanPham = 'Xiaomi 14 256GB');
