# Tiến độ BlueMoon (cập nhật 2026-12-04)

`./mvnw test`: 573 pass, 0 fail, 0 skip. Trong đó `FullFlowIntegrationTest` và `BluemoonBackendApplicationTests` cần MySQL đang chạy.

## Vehicle, Fee + FeeRate, Charge, Payment, Thống kê — xong
- Endpoint: đúng mục 1, 4, 6, 7, 8 của tài liệu thiết kế.
- Test: DTO, service, controller cho từng luồng; luồng đầy đủ chạy với MySQL thật trong `FullFlowIntegrationTest` (tự rollback).
- Curl: `scripts/curl/*.sh` **chưa chạy** (cần tài khoản ADMIN; dữ liệu script tạo ra không tự xóa, `charge.sh` sinh charge cho mọi hộ đang ở).
- Lệch so với thiết kế: không.

## Resident, ResidentChangeLog, Household — xong
- Hộ chuyển đi: nhân khẩu thành MOVED_OUT và xe bị hủy trong cùng transaction.
- Curl: `src/test/TestResident.sh`, `src/test/TestHousehold.sh` đã thêm bước đăng nhập, **chưa chạy lại**.

## Đăng nhập (Spring Security + JWT) — xong
- Endpoint: `POST /api/auth/login`, `GET /api/auth/me`, `PUT /api/users/me/password`, `PATCH /api/users/me`, `POST /api/users`, `POST /api/users/{id}/disable|enable`.
- Lệch so với thiết kế:
  - Endpoint không nêu riêng chỉ cho ADMIN (thiết kế ghi "đã đăng nhập"), vì nếu không RESIDENT xem và sửa được mọi thứ.
  - Mỗi request có token đều kiểm tra lại tài khoản trong DB: bị khóa, bị xóa hoặc đổi vai trò thì 401 ngay.
- Chưa làm: chặn khóa ADMIN cuối cùng, thu hồi token khi đổi mật khẩu, giới hạn số lần đăng nhập sai.

## File dùng chung đã sửa
- `pom.xml`: thêm starter security, oauth2-resource-server, security-test; bỏ `spring-security-crypto` (đã có trong starter).
- `GlobalExceptionHandler`: lỗi phân quyền/xác thực trả 403/401 thay vì 500.
- `config/SecurityConfig`, `config/AuthConfig`: kiểm tra tài khoản theo DB; bỏ qua token cũ khi gọi login.
- `application.properties.example`: thêm `app.jwt.*`, `app.bootstrap-admin.*`.
- `02_constraints_primary_key.sql`, `03_constraints_foreign_key.sql`: sửa dòng chú thích `------` thành `-- ------`, vì MySQL báo lỗi cú pháp 1064. Không đổi câu lệnh SQL nào.

## Ghi chú cho frontend
- Frontend đang dùng dữ liệu mock (`frontend/src/mocks/api.ts`), chưa gọi backend.
- Backend chưa có API tương ứng cho: danh sách tài khoản, danh sách toàn bộ xe, thống kê mọi khoản thu một lần, lọc payment theo hộ/phương thức.
- RESIDENT không biết `householdId` của mình: `/api/auth/me` chỉ trả `residentId`, trong khi xem phí cần `householdId`.
- Trang chủ cư dân gọi nhân khẩu và xe của hộ; backend trả 403 vì thiết kế chỉ cho RESIDENT xem charge và payment.
- Tìm `"nguyen"` có khớp `"Nguyễn"` không: chưa kiểm tra.
