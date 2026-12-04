# PhoneStoreDB — Backend RESTful API

Backend hệ thống **Quản lý bán điện thoại** xây dựng bằng **Spring Boot 3.3.4**, **Spring Data JPA**, **Spring Security + JWT** và **MySQL (`PhoneStoreDB`)**.

## Yêu cầu môi trường
- **JDK 17+** (khuyến nghị JDK 17 hoặc JDK 21)
- **MySQL 8.x / MariaDB (XAMPP)** chạy tại cổng `3306`

## Cài đặt & Khởi chạy nhanh

1. **Khởi tạo Database MySQL**:
   Import lần lượt 2 file SQL vào MySQL (qua phpMyAdmin hoặc `mysql` CLI):
   - `database/schema.sql` — Tạo database `PhoneStoreDB` và 11 bảng (`VaiTro`, `TaiKhoan`, `KhachHang`, `DanhMuc`, `ThuongHieu`, `SanPham`, `GioHang`, `ChiTietGioHang`, `DonHang`, `ChiTietDonHang`, `LichSuDonHang`).
   - `database/seed.sql` — Dữ liệu mẫu (vai trò `CUSTOMER`/`ADMIN`, tài khoản `admin` / `123456`, khách hàng mẫu, danh mục, thương hiệu, sản phẩm).

   > Lưu ý: Khi khởi chạy ứng dụng, `DataInitializer` cũng tự động đảm bảo 2 vai trò `CUSTOMER`, `ADMIN` và tài khoản mặc định `admin` / `123456` tồn tại.

2. **Cấu hình kết nối (tùy chọn)**:
   Mặc định `src/main/resources/application.yml` kết nối:
   - `DB_URL`: `jdbc:mysql://localhost:3306/PhoneStoreDB?...`
   - `DB_USER`: `root`
   - `DB_PASS`: *(rỗng)*
   - `JWT_SECRET`: Base64 secret ≥ 256-bit
   - `CORS_ALLOWED_ORIGINS`: `http://localhost:3000,http://localhost:5173`

3. **Chạy kiểm thử tự động (Unit + Integration Test)**:
   ```powershell
   .\mvnw.cmd test
   ```

4. **Chạy Backend API**:
   ```powershell
   .\mvnw.cmd spring-boot:run
   ```
   - Base URL: `http://localhost:8080/api`
   - Swagger UI: `http://localhost:8080/swagger-ui.html`

## Kiểm thử bằng Postman

Bộ Postman Collection & Environment chuẩn v2.1 đã được tạo sẵn trong thư mục `postman/`:
- Collection: `postman/PhoneStoreDB.postman_collection.json` (8 thư mục, **65 request** bao phủ đủ **37 API endpoint** và các kịch bản kiểm tra lỗi/phân quyền RBAC).
- Environment: `postman/PhoneStoreDB.postman_environment.json`

### Cách chạy trên Postman Desktop
1. Mở Postman Desktop → chọn **Import** → chọn cả 2 file trong `postman/`.
2. Ở góc trên bên phải, chọn Environment **PhoneStoreDB Local** (kiểm tra biến `today` đúng ngày hiện tại `YYYY-MM-DD` và `currentMonth` đúng `YYYY-MM`).
3. Nhấn chuột phải vào Collection **PhoneStoreDB Backend API (37 Endpoints)** → chọn **Run collection** → nhấn **Run PhoneStoreDB Backend API**.
   - Các test script (`pm.test`) sẽ tự động lưu JWT token (`adminToken`, `customerToken`, `customer2Token`) và ID (`categoryId`, `brandId`, `productId`, `cartItemId`, `order1Id`, `order2Id`, `customerId`) giữa các bước.

### Chạy bằng Newman CLI (nếu đã cài `newman`)
```powershell
newman run postman/PhoneStoreDB.postman_collection.json -e postman/PhoneStoreDB.postman_environment.json
```
