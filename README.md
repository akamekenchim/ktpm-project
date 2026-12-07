# BlueMoon – Phần mềm quản lý thu phí chung cư

Bài tập lớn môn Nhập môn Công nghệ phần mềm (IT3180).
Ban quản trị chung cư BlueMoon dùng phần mềm này để quản lý căn hộ, hộ gia đình, nhân khẩu và các khoản thu phí.

## Công nghệ

| Thành phần | Công nghệ |
|---|---|
| Backend | Java, Spring Boot, Spring Data JPA, Spring Security (JWT) |
| Frontend | ReactJS, Vite |
| Cơ sở dữ liệu | MySQL |
| Build | Maven |

## Cấu trúc thư mục

```
ktpm-project/
├── backend/
│   ├── src/main/java/.../                   # Code backend
│   ├── src/main/resources/
│   │   ├── database_setup/                  # Script SQL tạo CSDL (chạy theo thứ tự)
│   │   ├── application.properties           # Cấu hình máy bạn, KHÔNG push
│   │   └── application.properties.example   # File mẫu để copy
│   └── src/test/                            # Test
├── frontend/                                # Giao diện React
├── scripts/curl/                            # Script thử API
└── docs/progress.md                         # Tiến độ, ghi chú cho frontend
```

## Cài đặt và chạy

Làm lần lượt bước 1 đến 5 ở lần đầu pull code. Các lệnh dưới đây mặc định chạy từ thư mục gốc của repo (trừ các bước ghi rõ `cd backend` hoặc `cd frontend`).

### 1. Yêu cầu

- JDK 25
- MySQL Server 8 trở lên
- Node.js (chỉ cần khi chạy giao diện)

Không cần cài Maven, dùng `mvnw` có sẵn.

### 2. Tạo cơ sở dữ liệu

> ⚠️ `01_schema.sql` **xóa toàn bộ bảng cũ**. Nếu máy bạn đã có dữ liệu thì không chạy lại bước này.

Mở MySQL bằng `mysql -u root -p --default-character-set=utf8mb4`, rồi chạy:

```sql
create database if not exists project_ktpm;
use project_ktpm;
source backend/src/main/resources/database_setup/01_schema.sql
source backend/src/main/resources/database_setup/02_constraints_primary_key.sql
source backend/src/main/resources/database_setup/03_constraints_foreign_key.sql
source backend/src/main/resources/database_setup/04_constraints.sql
source backend/src/main/resources/database_setup/05_trigger.sql
```

Dùng MySQL Workbench thì tạo database `project_ktpm`, chọn làm schema mặc định, rồi mở và chạy từng file **theo đúng thứ tự trên**.

### 3. Tạo file cấu hình

`application.properties` chứa mật khẩu nên **không được đưa lên Git**. Copy từ file mẫu:

```bash
cp backend/src/main/resources/application.properties.example backend/src/main/resources/application.properties
```

Mở file vừa tạo và điền:

| Dòng | Điền gì |
|---|---|
| `spring.datasource.username`, `spring.datasource.password` | Tài khoản MySQL của máy bạn |
| `app.jwt.secret` | Kết quả của lệnh `openssl rand -base64 32` (chạy trong Git Bash). Để trống vẫn chạy được, nhưng phải đăng nhập lại sau mỗi lần khởi động |
| `app.bootstrap-admin.username`, `app.bootstrap-admin.password` | Tài khoản ADMIN đầu tiên, tự đặt. Mật khẩu từ 7 đến 72 ký tự |

Tài khoản `bootstrap-admin` chỉ được tạo khi database chưa có ADMIN nào.

### 4. Chạy backend

```bash
cd backend
./mvnw spring-boot:run        # Git Bash
.\mvnw.cmd spring-boot:run    # PowerShell
sh mvnw spring-boot:run       # macOS / Linux
```

Backend chạy ở `http://localhost:8080`. Lần đầu, log sẽ báo `Đã tạo tài khoản ADMIN đầu tiên`.
Sau đó **để trống lại** hai dòng `app.bootstrap-admin.*`.

Thử đăng nhập (Git Bash), thành công thì nhận được `token`:

```bash
curl -X POST http://localhost:8080/api/auth/login -H 'Content-Type: application/json' -d '{"username":"admin","password":"mat-khau-cua-ban"}'
```

Các API khác cần gửi kèm header `Authorization: Bearer <token>`. Tài khoản khác do ADMIN tạo qua `POST /api/users`.

### 5. Chạy giao diện

```bash
cd frontend
npm install
npm run dev
```

Giữ backend (bước 4) đang chạy, mở `http://localhost:5173` và đăng nhập bằng tài khoản ADMIN ở bước 3. Cổng 5173 phải trống, vì backend chỉ cho phép giao diện gọi từ cổng này.

### Chạy test

```bash
cd backend
./mvnw test                              # toàn bộ
./mvnw test -Dtest=ChargeServiceTest     # một lớp test
```

Cần làm xong bước 2 và 3 trước, vì một số test chạy trên **MySQL thật**. Dữ liệu test được rollback sau khi chạy.

## Nghiệp vụ chính

1. Đăng ký tài khoản
2. Tạo khoản thu
3. Thu phí
4. Thống kê các khoản đóng góp

## Quy ước làm việc nhóm

- Không commit file chứa mật khẩu, khóa bí mật, hoặc dữ liệu cư dân thật (họ tên, CCCD, số điện thoại).
- Đặt tên nhánh theo dạng `feature/<ten-chuc-nang>`, `fix/<ten-loi>`.
- Viết test cho mỗi repository/service mới trước khi mở Pull Request.
- Khi sửa schema, sửa trực tiếp các file trong `database_setup/` và ghi rõ trong mô tả commit.
