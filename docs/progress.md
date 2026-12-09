# Tiến độ BlueMoon (cập nhật 2026-12-04)

`./mvnw test`: 635 pass, 0 fail, 0 skip. Trong đó `FullFlowIntegrationTest` và `BluemoonBackendApplicationTests` cần MySQL đang chạy.

## Vehicle, Fee + FeeRate, Charge, Payment, Thống kê — xong
- Endpoint: đúng mục 1, 4, 6, 7, 8 của tài liệu thiết kế.
- Test: DTO, service, controller cho từng luồng; luồng đầy đủ chạy với MySQL thật trong `FullFlowIntegrationTest` (tự rollback).
- Curl: `scripts/curl/*.sh` đã chạy, tất cả pass (trên database thử). Dữ liệu script tạo ra không tự xóa, `charge.sh` sinh charge cho mọi hộ đang ở.
- Lệch so với thiết kế: không.

## Resident, ResidentChangeLog, Household — xong
- Hộ chuyển đi: nhân khẩu thành MOVED_OUT và xe bị hủy trong cùng transaction.
- Curl: `src/test/TestResident.sh`, `src/test/TestHousehold.sh` đã thêm bước đăng nhập và đã chạy lại (trên database thử).

## Đăng nhập (Spring Security + JWT) — xong
- Endpoint: `POST /api/auth/login`, `GET /api/auth/me`, `PUT /api/users/me/password`, `PATCH /api/users/me`, `POST /api/users`, `POST /api/users/{id}/disable|enable`.
- Lệch so với thiết kế:
  - Endpoint không nêu riêng chỉ cho ADMIN (thiết kế ghi "đã đăng nhập"), vì nếu không RESIDENT xem và sửa được mọi thứ.
  - Mỗi request có token đều kiểm tra lại tài khoản trong DB: bị khóa, bị xóa hoặc đổi vai trò thì 401 ngay.
- Không khóa được ADMIN đang hoạt động cuối cùng (409).
- Chưa làm: thu hồi token khi đổi mật khẩu, giới hạn số lần đăng nhập sai.

## File dùng chung đã sửa
- `pom.xml`: thêm starter security, oauth2-resource-server, security-test; bỏ `spring-security-crypto` (đã có trong starter).
- `GlobalExceptionHandler`: lỗi phân quyền/xác thực trả 403/401 thay vì 500.
- `config/SecurityConfig`, `config/AuthConfig`: kiểm tra tài khoản theo DB; bỏ qua token cũ khi gọi login.
- `application.properties.example`: thêm `app.jwt.*`, `app.bootstrap-admin.*`.
- `02_constraints_primary_key.sql`, `03_constraints_foreign_key.sql`: sửa dòng chú thích `------` thành `-- ------`, vì MySQL báo lỗi cú pháp 1064. Không đổi câu lệnh SQL nào.

## Frontend — xong, đã nối backend
- Mọi màn hình gọi API thật qua `frontend/src/api/`; đã bỏ dữ liệu mock.
- Đã kiểm tra trên database thử riêng: 58 bước phủ 13 yêu cầu của đề (bảng trong `docs/frontend-plan.md`) chạy qua `frontend/src/api` với backend và MySQL thật. 15 trang render không lỗi.
- Chưa kiểm tra: bấm thử từng nút trên trình duyệt thật.
- Lệch so với thiết kế: tạm vắng/tạm trú không nhập sẵn ngày kết thúc (backend chỉ cho kết thúc bản ghi chưa có ngày này); ngày dự kiến ghi ở Ghi chú.
- Cư dân chỉ xem công nợ và lịch sử nộp của hộ mình, đúng quyết định đã chốt.
- Hiện/ẩn mật khẩu: component `PasswordInput` (`frontend/src/components/ui/password-input.tsx`), nút con mắt ở 5 ô mật khẩu (đăng nhập, tạo tài khoản, 3 ô ở Hồ sơ). Chỉ sửa frontend; `tsc -b`, `lint`, `build` đều đạt; chưa bấm thử trên trình duyệt.
- Căn hộ → con mắt: căn có người ở hiện thêm mục "Hộ đang ở" (mã hộ, chủ hộ, số nhân khẩu, số xe, còn nợ/quá hạn, danh sách nhân khẩu) và nút "Xem đầy đủ" mở khung chi tiết hộ. Khung chi tiết hộ tách thành `components/shared/HouseholdDetailSheet.tsx` + hook `hooks/useHouseholdDetail.ts`, dùng chung với màn hình Hộ gia đình. Dùng endpoint có sẵn `GET /api/apartments/{id}/households/current`, không đổi backend. `tsc -b`, `lint`, `build` đạt; chưa bấm thử trên trình duyệt.

## Bổ sung sau khi đối chiếu đề
- Mở lại khoản thu đã đóng: `POST /api/fees/{id}/reopen` (ADMIN) và nút mở khóa ở màn hình Khoản thu. Ngoài thiết kế, làm theo yêu cầu người dùng.
- Hoàn tác hộ chuyển đi: `POST /api/households/{id}/undo-move-out` (ADMIN), người dùng chọn nhân khẩu và xe cần khôi phục. Từ chối (409) nếu căn hộ đã có hộ khác vào sau. Ngoài thiết kế. `ResidentService` đọc `ResidentChangeLogRepository` để tránh vòng phụ thuộc.
- Sửa đơn giá nhập sai: `PATCH /api/fees/{feeId}/rates/{rateId}` (ADMIN), chỉ khi chưa có công nợ dùng giá đó. Ngoài thiết kế. `FeeRateService` đọc `ChargeRepository` để tránh vòng phụ thuộc.
- Người đã chuyển đi quay lại hoặc sang căn khác: thêm nhân khẩu bằng CCCD cũ thì hồ sơ cũ được kích hoạt lại và gán hộ mới (lệch thiết kế: trước đây trả 409). CCCD của người đang ở vẫn 409. Lịch sử biến đổi cũ được giữ; bản ghi tạm vắng/tạm trú chưa kết thúc từ trước vẫn còn mở.
- Thông báo lỗi của backend đã chuyển hết sang tiếng Việt.
- Thông báo thu tiền: phiếu in được cho từng hộ theo kỳ ở màn hình Công nợ; cư dân thấy nhắc nợ ở trang chủ. Không gửi email/tin nhắn.

## Thay đổi API backend để nối frontend (lý do)
- `GET /api/users` (ADMIN): màn hình Tài khoản cần danh sách để khóa/mở; không có endpoint nào ghép ra được.
- `GET /api/vehicles?status=&type=&plate=` (ADMIN): nếu không có, màn hình Xe phải gọi một request cho mỗi hộ. Đề bài cũng yêu cầu tra cứu, tìm kiếm.
- `UserAccountResponse` thêm `householdId`, `householdCode`, `apartmentCode`: cư dân cần mã hộ của mình để gọi API xem phí.
- `POST /api/users/{id}/disable`: từ chối (409) nếu đó là ADMIN đang hoạt động cuối cùng.
