# BlueMoon – Phần mềm quản lý thu phí chung cư

Bài tập lớn môn Nhập môn Công nghệ phần mềm (IT3180).
Ban quản trị chung cư BlueMoon dùng phần mềm này để quản lý căn hộ, hộ gia đình, nhân khẩu và các khoản thu phí.

## Công nghệ

| Thành phần | Công nghệ |
|---|---|
| Backend | Java, Spring Boot, Spring Data JPA |
| Frontend | ReactJS (dự kiến) |
| Cơ sở dữ liệu | MySQL |
| Build | Maven |

## Cấu trúc thư mục

```
ktpm-project/
├── backend/                             # Code backend (Spring Boot + Maven)
│   ├── src/main/java/.../               # Source code Java
│   ├── src/main/resources/
│   │   ├── database_setup/              # Script SQL tạo CSDL (chạy theo thứ tự)
│   │   ├── application.properties       # KHÔNG push (xem bên dưới)
│   │   └── application.properties.example
│   ├── src/test/                        # Test
│   └── mvnw, mvnw.cmd, pom.xml          # Maven wrapper & cấu hình build
├── frontend/                            # Giao diện React
├── scripts/curl/                        # Script thử API
├── docs/                                # Tài liệu & tiến độ
├── .gitignore
└── README.md
```

## Cài đặt và chạy

### 1. Yêu cầu

- JDK (phiên bản khớp với `pom.xml`)
- Maven (hoặc dùng `mvnw` đi kèm)
- MySQL Server

### 2. Tạo cơ sở dữ liệu

Tạo database `project_ktpm`, rồi chạy các script trong `backend/src/main/resources/database_setup/` **theo đúng thứ tự**:

1. `01_schema.sql` – tạo bảng (có `drop table` nên sẽ xóa dữ liệu cũ)
2. `02_constraints_primary_key.sql` – khóa chính, auto increment
3. `03_constraints_foreign_key.sql` – khóa ngoại
4. `04_constraints.sql` – UNIQUE, NOT NULL, CHECK
5. `05_trigger.sql` – trigger

### 3. Cấu hình kết nối

File `application.properties` chứa mật khẩu DB nên **không được đưa lên Git**. Thay vào đó:

```bash
cp bluemoon-backend/src/main/resources/application.properties.example \
   bluemoon-backend/src/main/resources/application.properties
```

Sau đó mở file vừa tạo, điền `spring.datasource.username` và `spring.datasource.password` của máy bạn.
Giữ `spring.jpa.hibernate.ddl-auto=none` vì schema do các file SQL quản lý.

### 4. Chạy ứng dụng

```bash
cd bluemoon-backend
mvn spring-boot:run
```

### 5. Chạy test

```bash
mvn test                                    # toàn bộ
mvn test -Dtest=ApartmentRepositoryTest     # một lớp test
```

Test repository chạy trên **MySQL thật** (`@AutoConfigureTestDatabase(replace = NONE)`), mỗi test được rollback sau khi chạy. Dữ liệu seed dùng tiền tố `TST-` để không lẫn với dữ liệu thật.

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
