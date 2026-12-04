# Kế hoạch nối frontend với backend

Mục tiêu: chạy `./mvnw spring-boot:run` (cổng 8080) và `npm run dev` trong `frontend/` (cổng 5173) là dùng được toàn bộ, không còn dữ liệu mock.

## Nguyên tắc
- Giữ chữ ký hàm và kiểu trong `frontend/src/types/api.ts`; thay phần cài đặt `src/mocks/api.ts` bằng `src/api/` gọi `fetch`. Trang chỉ đổi dòng import.
- Địa chỉ backend: `VITE_API_URL`, mặc định `http://localhost:8080`.
- Token lưu ở `localStorage`, gắn vào mọi request; 401 (trừ lúc đăng nhập) thì xóa token và về trang đăng nhập.
- Dữ liệu thiếu thì ghép từ các endpoint có sẵn. Chỉ thêm API backend khi không ghép được (lý do ghi ở `docs/progress.md`).

## Màn hình và endpoint

| Màn hình | Quyền | Endpoint |
| --- | --- | --- |
| Đăng nhập | Tất cả | `POST /api/auth/login`, `GET /api/auth/me` |
| Hồ sơ, đổi mật khẩu | Đã đăng nhập | `PATCH /api/users/me`, `PUT /api/users/me/password` |
| Tài khoản | ADMIN | `GET /api/users` (mới), `POST /api/users`, `POST /api/users/{id}/disable`, `/enable` |
| Căn hộ | ADMIN | `GET/POST /api/apartments`, `PATCH /api/apartments/{id}`, `GET /api/apartments/{id}/households` |
| Hộ gia đình | ADMIN | `GET/POST /api/households`, `PATCH /api/households/{id}`, `POST .../move-out`, `GET .../residents`, `/vehicles`, `/charges`, `/payments` |
| Nhân khẩu, biến đổi nhân khẩu | ADMIN | `GET/POST /api/residents`, `PATCH /api/residents/{id}`, `GET .../changes`, `POST /api/resident-changes`, `POST .../end` |
| Xe | ADMIN | `GET /api/vehicles` (mới), `POST /api/vehicles`, `PATCH /api/vehicles/{id}`, `POST .../cancel` |
| Khoản thu, đơn giá | ADMIN | `GET/POST /api/fees`, `PATCH /api/fees/{id}`, `POST .../close`, `GET/POST .../rates` |
| Công nợ | ADMIN | `POST /api/charges/generate`, `POST /api/charges`, `PATCH /api/charges/{id}`, `GET /api/charges`, `/unpaid`, `/overdue` |
| Thu phí, biên lai | ADMIN | `POST /api/payments`, `GET /api/payments` |
| Tổng quan, thống kê, sổ đóng góp | ADMIN | `GET /api/stats/overview`, `/period`, `/fees/{id}`, `/contributions`, `/collected` |
| Trang chủ, công nợ, lịch sử nộp của cư dân | RESIDENT | `GET /api/households/{id}/charges`, `/payments` (hộ của mình) |

## Đối chiếu đề bài (phải chạy được hết ở bước kiểm tra cuối)

| # | Yêu cầu trong đề | Kịch bản kiểm tra |
| --- | --- | --- |
| 1 | Đăng ký tài khoản; chỉ dùng được sau khi đăng nhập | ADMIN tạo tài khoản; chưa đăng nhập thì 401 |
| 2 | Quản lý thông tin cá nhân, đổi mật khẩu | Sửa hồ sơ; đổi mật khẩu rồi đăng nhập lại |
| 3 | Căn hộ: kiot, tầng đế, nhà ở, penthouse | Thêm mỗi loại một căn; sai loại theo tầng bị từ chối |
| 4 | Người dân, nhân khẩu trong hộ | Thêm hộ, thêm nhân khẩu, tra cứu theo tên và CCCD |
| 5 | Biến đổi nhân khẩu, tạm vắng, tạm trú | Tạm vắng rồi kết thúc; tạm trú; chuyển đến; chuyển đi |
| 6 | Phí dịch vụ, phí quản lý theo m2 | Tạo khoản, đặt đơn giá, sinh công nợ đúng diện tích |
| 7 | Khoản đóng góp tự nguyện, theo từng đợt | Tạo quỹ, ghi nhận hộ đóng, đóng đợt |
| 8 | Phí gửi xe: 70.000 xe máy, 1.200.000 ô tô | Hộ 2 xe máy + 1 ô tô = 1.340.000 |
| 9 | Thu hộ điện, nước, internet | Nhập tay từng hộ theo thông báo |
| 10 | Lập danh sách phí hằng tháng, báo cho hộ | Sinh công nợ cả chung cư; in phiếu thông báo cho từng hộ; cư dân đăng nhập thấy nhắc nợ và khoản của mình |
| 11 | Thu phí | Nộp nhiều lần, không vượt số phải thu, có biên lai |
| 12 | Tra cứu, tìm kiếm | Mỗi màn hình danh sách có tìm/lọc chạy được |
| 13 | Thống kê, sổ đóng góp (Hình 1-1) | Tổng quan, theo kỳ, theo khoản, bảng hộ x khoản |

## Thứ tự làm
1. Backend: chặn khóa ADMIN cuối cùng, 3 bổ sung API.
2. Khung frontend: `src/api/`, đăng nhập, token, 401.
3. Các màn hình: bỏ ngày viết cứng và tài khoản demo, thêm sửa khoản thu, trang chủ cư dân theo đúng quyền.
4. Kiểm tra toàn bộ với backend thật trên một database thử riêng.
