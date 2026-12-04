# Thiết kế các luồng backend còn lại — BlueMoon

Nov 8, 2026 · @KénChim

## Tổng quan

Còn 8 luồng; Charge là luồng khó nhất và phụ thuộc vào Fee/FeeRate, Household, Vehicle. Đã xong: hạ tầng chung (GlobalExceptionHandler, CORS), UserAccount (trừ đăng nhập), Apartment, Household.

| # | Luồng | Độ khó | Phụ thuộc | Người làm (đề xuất) |
| --- | --- | --- | --- | --- |
| 1 | Vehicle | Dễ | Household | A |
| 2 | Resident | Trung bình | Household | B |
| 3 | ResidentChangeLog | Trung bình | Resident | B |
| 4 | Fee + FeeRate | Trung bình | UserAccount | C |
| 5 | Đăng nhập | Khó | UserAccount | KénChim |
| 6 | Charge | Khó nhất | Fee/FeeRate, Household, Vehicle, Apartment | KénChim |
| 7 | Payment | Trung bình | Charge | C |
| 8 | Thống kê | Dễ | Charge, Payment, Household | A |

Thứ tự làm: (1), (2), (4), (5) chạy song song ngay; (3) sau (2); (6) sau (1) và (4); (7) sau (6); (8) sau (7).

**Quy ước chung cho mọi luồng** (giống Apartment, Household):

- Cấu trúc: `dto/<module>` → `service` → `controller`; entity và repository đã có sẵn.
- Lỗi: không tìm thấy → `NotFoundException` (404); vi phạm nghiệp vụ → `BusinessException` (409); `@Valid` sai → 400.
- Status do service gán, không nhận từ client; không có API xóa cho bảng đã bị bảng khác tham chiếu.
- Gọi sang bảng của người khác qua service của họ, không inject repository của họ. Service A inject service B thì B không được inject ngược A.
- Mỗi luồng có: test DTO (Validator), test service (Mockito), test controller (`@WebMvcTest` + `@MockitoBean`), một script curl chạy với MySQL thật.
- Chỉ KénChim sửa file dùng chung: `GlobalExceptionHandler`, `pom.xml`, cấu hình security, file SQL.

## 1. Vehicle

Vehicle cung cấp số xe đang gửi của từng hộ để Charge tính phí gửi xe hằng tháng.

### Trích đề bài

- **Phí gửi xe (v2.0):** "Phí gửi xe ở chung cư: thu từng tháng theo thông tin phương tiện đăng ký của người dân".
- **Mức phí:** "phí gửi xe máy hàng tháng là 70.000/xe/một tháng và phí gửi ô tô là 1.200.000 nghìn đồng/xe/một tháng".
- **Yêu cầu chung:** "tra cứu, tìm kiếm và một số thông tin thống kê cơ bản".

### Chức năng

| # | Chức năng | Căn cứ |
| --- | --- | --- |
| 1 | Đăng ký xe cho hộ (biển số, loại, hãng, ngày đăng ký) | "phương tiện đăng ký của người dân" |
| 2 | Xem chi tiết xe theo id hoặc biển số | "tra cứu, tìm kiếm" |
| 3 | Xem danh sách xe của một hộ, lọc theo trạng thái | "tra cứu" |
| 4 | Sửa thông tin xe (hãng) | Quản lý thông tin |
| 5 | Hủy đăng ký xe | Xe không gửi nữa thì không thu phí |
| 6 | Đếm xe đang gửi của hộ theo loại (cho Charge) | "thu từng tháng theo thông tin phương tiện đăng ký" |
| 7 | Hủy toàn bộ xe của hộ khi hộ chuyển đi (cho Household) | Suy ra từ luồng chuyển đi |

### Quy tắc nghiệp vụ

| # | Quy tắc | Khi vi phạm |
| --- | --- | --- |
| 1 | Hộ phải tồn tại và đang `ACTIVE` | 404 / 409 |
| 2 | Biển số không trùng với xe đang ACTIVE; trùng với xe đã CANCELLED thì kích hoạt lại bản ghi đó | 409 |
| 3 | `vehicleType` chỉ `MOTORBIKE` hoặc `CAR` | 400 |
| 4 | Xe mới luôn `ACTIVE`; chỉ xe `ACTIVE` mới hủy được | 409 |
| 5 | Không có API xóa xe; hủy = đổi sang `CANCELLED` | Không tạo endpoint |

Đã chốt: đăng ký lại một biển số đã `CANCELLED` thì kích hoạt lại bản ghi cũ và gán hộ mới, vì cột `plate_number` là UNIQUE. Đề bài không yêu cầu điểm này; đây là lựa chọn thiết kế để xe đổi chủ hoặc gửi lại không bị chặn.

### DTO (`dto/vehicle`)

| DTO | Field và validation |
| --- | --- |
| `AddVehicleRequest` | `householdId` (`@NotNull`), `plateNumber` (`@NotBlank`, `@Size(max = 20)`), `vehicleType` (`@NotBlank`, `@Pattern` MOTORBIKE/CAR), `brand` (`@Size(max = 30)`), `registeredDate` (`@PastOrPresent`) |
| `UpdateVehicleRequest` | `brand` (`@Size(max = 30)`) |
| `VehicleResponse` | Các field của xe, kèm `householdId`, `householdCode` |

### Service (`VehicleService`)

| Hàm | `@Transactional` | Repository dùng |
| --- | --- | --- |
| `add(AddVehicleRequest)` | Có | `existsByPlateNumber`, `save`; lấy hộ qua `HouseholdService` |
| `getById(int)`, `getByPlate(String)` | `readOnly` | `findById`, `findByPlateNumber` |
| `getByHousehold(int householdId, String status)` | `readOnly` | `findByHousehold_HouseholdIdAndVehicleStatus` |
| `update(int, UpdateVehicleRequest)` | Có | `findById` |
| `cancel(int)` | Có | `findById` |
| `countActive(int householdId, String type)` (public, cho Charge) | `readOnly` | `countByHousehold_HouseholdIdAndVehicleTypeAndVehicleStatus` |
| `cancelByHousehold(int householdId)` (public, cho Household) | Có | `findByHousehold_HouseholdIdAndVehicleStatus` |

VehicleService lấy hộ bằng `HouseholdRepository`, **không** inject `HouseholdService`, vì HouseholdService sẽ gọi `cancelByHousehold` khi hộ chuyển đi; inject hai chiều sẽ gây vòng phụ thuộc. Đây là ngoại lệ có chủ đích của quy ước "gọi qua service".

### Endpoint

| Endpoint | Gọi | Thành công |
| --- | --- | --- |
| `POST /api/vehicles` | `add` | 201 |
| `GET /api/vehicles/{id}` | `getById` | 200 |
| `GET /api/vehicles/plate/{plate}` | `getByPlate` | 200 |
| `GET /api/households/{id}/vehicles?status=` | `getByHousehold` | 200 |
| `PATCH /api/vehicles/{id}` | `update` | 200 |
| `POST /api/vehicles/{id}/cancel` | `cancel` | 200 |

### Test chính

| Trường hợp | Kỳ vọng |
| --- | --- |
| Đăng ký xe hợp lệ cho hộ ACTIVE | 201, status ACTIVE |
| Hộ đã MOVED\_OUT | 409 |
| Trùng biển số | 409 |
| `vehicleType = BICYCLE` | 400 |
| Hủy xe 2 lần | Lần 2 trả 409 |
| Hộ có 2 xe máy ACTIVE, 1 xe máy CANCELLED | `countActive(MOTORBIKE) = 2` |

## 2. Resident

Resident quản lý nhân khẩu trong từng hộ; trạng thái tạm vắng, tạm trú và chuyển đi do ResidentChangeLog và Household cập nhật, không sửa tay.

### Trích đề bài

- **Phạm vi:** "quản lý thông tin cơ bản về các căn hộ và người dân đang sinh sống tại BlueMoon".
- **Cung cấp thông tin:** "thông tin người dân, nhân khẩu trong hộ, các hoạt động biến đổi nhân khẩu, tạm vắng, tạm trú" cho cơ quan chức năng.
- **Yêu cầu chung:** "tra cứu, tìm kiếm và một số thông tin thống kê cơ bản".

### Chức năng

| # | Chức năng | Căn cứ |
| --- | --- | --- |
| 1 | Thêm nhân khẩu vào hộ | "nhân khẩu trong hộ" |
| 2 | Xem chi tiết theo id hoặc CCCD | "thông tin người dân" |
| 3 | Xem danh sách nhân khẩu của một hộ | "nhân khẩu trong hộ" |
| 4 | Lọc theo trạng thái; tìm theo tên (không phân biệt hoa thường) | "tra cứu, tìm kiếm" |
| 5 | Sửa thông tin cá nhân (tên, ngày sinh, giới tính, CCCD, SĐT, quan hệ) | Quản lý thông tin |
| 6 | Đổi trạng thái (cho ResidentChangeLog) | "biến đổi nhân khẩu, tạm vắng, tạm trú" |
| 7 | Chuyển toàn bộ nhân khẩu của hộ sang `MOVED_OUT` (cho Household) | Suy ra từ luồng chuyển đi |

Đã chốt: không làm chức năng tra cứu "chủ hộ" qua `relation_to_owner`; cột này chỉ là chữ mô tả.

### Quy tắc nghiệp vụ

| # | Quy tắc | Khi vi phạm |
| --- | --- | --- |
| 1 | Hộ phải tồn tại và đang `ACTIVE` | 404 / 409 |
| 2 | CCCD không trùng nếu có; được để trống (trẻ em chưa có CCCD) | 409 |
| 3 | Nhân khẩu mới chỉ nhận `PERMANENT` hoặc `TEMPORARY` (mặc định `PERMANENT`) | 400 |
| 4 | `ABSENT` và `MOVED_OUT` chỉ được gán qua ResidentChangeLog hoặc Household, không qua PATCH | Không có field trong DTO |
| 5 | `dateOfBirth` không ở tương lai | 400 |
| 6 | Không có API xóa (user\_account và change log tham chiếu tới) | Không tạo endpoint |

### DTO (`dto/resident`)

| DTO | Field và validation |
| --- | --- |
| `AddResidentRequest` | `householdId` (`@NotNull`), `fullName` (`@NotBlank`, `@Size(max = 50)`), `dateOfBirth` (`@Past`), `gender` (`@Pattern` MALE/FEMALE/OTHER), `idNumber` (`@Size(max = 17)`), `phoneNumber` (`@Size(max = 17)`), `relationToOwner` (`@NotBlank`, `@Size(max = 30)`), `residentStatus` (`@Pattern` PERMANENT/TEMPORARY, không bắt buộc) |
| `UpdateResidentRequest` | Như trên nhưng không có `householdId`, `residentStatus`; mọi field không bắt buộc, chuỗi có `@Pattern(".*\\S.*")` để chặn chuỗi trắng |
| `ResidentResponse` | Các field của nhân khẩu, kèm `householdId`, `householdCode` |

### Service (`ResidentService`)

| Hàm | `@Transactional` | Repository dùng |
| --- | --- | --- |
| `add(AddResidentRequest)` | Có | `existsByIdNumber`, `save`; lấy hộ qua `HouseholdRepository` |
| `getById(int)`, `getByIdNumber(String)` | `readOnly` | `findById`, `findByIdNumber` |
| `getByHousehold(int)` | `readOnly` | `findByHousehold_HouseholdId` |
| `search(String name, String status)` | `readOnly` | `findByFullNameContainingIgnoreCase`, `findByResidentStatus` |
| `update(int, UpdateResidentRequest)` | Có | `findById`, `existsByIdNumber` (chỉ khi CCCD đổi) |
| `Resident getEntityById(int)` (cho ChangeLog) | — | `findById` |
| `changeStatus(Resident, String)` (cho ChangeLog) | — | Không, dirty checking |
| `markMovedOutByHousehold(int)` (cho Household) | Có | `findByHousehold_HouseholdId` |

Cũng như Vehicle, ResidentService dùng `HouseholdRepository` thay vì inject HouseholdService.

### Endpoint

| Endpoint | Gọi | Thành công |
| --- | --- | --- |
| `POST /api/residents` | `add` | 201 |
| `GET /api/residents/{id}` | `getById` | 200 |
| `GET /api/residents/id-number/{idNumber}` | `getByIdNumber` | 200 |
| `GET /api/residents?name=&status=` | `search` | 200 |
| `GET /api/households/{id}/residents` | `getByHousehold` | 200 |
| `PATCH /api/residents/{id}` | `update` | 200 |

### Test chính

| Trường hợp | Kỳ vọng |
| --- | --- |
| Thêm nhân khẩu hợp lệ, không gửi status | 201, `PERMANENT` |
| Gửi `residentStatus = ABSENT` khi thêm | 400 |
| Hộ đã chuyển đi | 409 |
| Trùng CCCD; hai người cùng để trống CCCD | 409; cả hai 201 |
| Sửa CCCD thành CCCD của chính mình | 200 |
| Tìm `"nguyen"` khớp `"Nguyễn"`? | Phụ thuộc collation của MySQL; chạy thử rồi ghi kết quả cho frontend |

## 3. ResidentChangeLog

Mỗi lần tạm vắng, tạm trú, chuyển đến, chuyển đi là một bản ghi; tạo bản ghi đồng thời cập nhật trạng thái nhân khẩu trong cùng transaction.

### Trích đề bài

- **Cung cấp thông tin:** "các hoạt động biến đổi nhân khẩu, tạm vắng, tạm trú,..." cho cơ quan chức năng "khi được yêu cầu".

### Chức năng

| # | Chức năng | Căn cứ |
| --- | --- | --- |
| 1 | Ghi nhận tạm vắng (từ ngày, đến ngày dự kiến, ghi chú) | "tạm vắng" |
| 2 | Ghi nhận tạm trú | "tạm trú" |
| 3 | Ghi nhận chuyển đến, chuyển đi | "biến đổi nhân khẩu" |
| 4 | Kết thúc tạm vắng/tạm trú (gán `toDate`) | Suy ra: người về thì trạng thái phải đổi lại |
| 5 | Xem lịch sử biến đổi của một nhân khẩu, lọc theo loại | "cung cấp thông tin... khi được yêu cầu" |

### Ảnh hưởng tới trạng thái nhân khẩu

| `changeType` | Khi tạo bản ghi | Khi kết thúc (`toDate`) |
| --- | --- | --- |
| `TAM_VANG` | Nhân khẩu → `ABSENT` | → `PERMANENT` |
| `TAM_TRU` | Nhân khẩu → `TEMPORARY` | → `MOVED_OUT` |
| `CHUYEN_DEN` | Nhân khẩu → `PERMANENT` | Không áp dụng |
| `CHUYEN_DI` | Nhân khẩu → `MOVED_OUT` | Không áp dụng |

### Quy tắc nghiệp vụ

| # | Quy tắc | Khi vi phạm |
| --- | --- | --- |
| 1 | Nhân khẩu phải tồn tại và chưa `MOVED_OUT` | 404 / 409 |
| 2 | `changeType` thuộc 4 giá trị trên (đã có CHECK trong `04_constraints.sql`) | 400 |
| 3 | `fromDate` bắt buộc; `toDate`, nếu có, không trước `fromDate` | 400 / 409 |
| 4 | `TAM_VANG` chỉ cho người `PERMANENT`; không mở tạm vắng mới khi đang có tạm vắng chưa kết thúc | 409 |
| 5 | Chỉ kết thúc được bản ghi `TAM_VANG`/`TAM_TRU` chưa có `toDate` | 409 |
| 6 | Không sửa, không xóa bản ghi lịch sử | Không tạo endpoint |

Cần sửa entity trước khi làm: `ResidentChangeLog.fromDate` đang thiếu `nullable = false` trong khi DB đã `NOT NULL`.

### DTO (`dto/residentchangelog`)

| DTO | Field và validation |
| --- | --- |
| `AddChangeLogRequest` | `residentId` (`@NotNull`), `changeType` (`@NotBlank`, `@Pattern` 4 giá trị), `fromDate` (`@NotNull`), `toDate`, `note` (`@Size(max = 30)`) |
| `EndChangeLogRequest` | `toDate` (`@NotNull`) |
| `ChangeLogResponse` | Các field của bản ghi, kèm `residentId`, `residentName` |

### Service (`ResidentChangeLogService`)

Inject `ResidentChangeLogRepository` và `ResidentService` (một chiều, ResidentService không inject ngược lại).

| Hàm | `@Transactional` | Dùng |
| --- | --- | --- |
| `add(AddChangeLogRequest)` | Có | `residentService.getEntityById`, `changeStatus`, `save` |
| `end(int logId, EndChangeLogRequest)` | Có | `findById`, `residentService.changeStatus` |
| `getHistory(int residentId, String type)` | `readOnly` | `findByResident_ResidentIdOrderByFromDateDesc`, `findByResident_ResidentIdAndChangeType` |

Repository cần thêm 1 hàm cho quy tắc 4: kiểm tra nhân khẩu đang có bản ghi `TAM_VANG` với `toDate` null, ví dụ `existsByResident_ResidentIdAndChangeTypeAndToDateIsNull`.

### Endpoint

| Endpoint | Gọi | Thành công |
| --- | --- | --- |
| `POST /api/resident-changes` | `add` | 201 |
| `POST /api/resident-changes/{id}/end` | `end` | 200 |
| `GET /api/residents/{id}/changes?type=` | `getHistory` | 200 |

### Test chính

| Trường hợp | Kỳ vọng |
| --- | --- |
| Tạm vắng cho người PERMANENT | 201, nhân khẩu thành ABSENT |
| Tạm vắng lần 2 khi chưa kết thúc lần 1 | 409 |
| Kết thúc tạm vắng | 200, nhân khẩu về PERMANENT |
| `toDate` trước `fromDate` | 409 |
| Lịch sử | Mới nhất trước, không lẫn người khác |

## 4. Fee + FeeRate

Fee là danh mục khoản thu, FeeRate là đơn giá theo thời gian; Charge đọc cả hai để tính tiền, nên phải chốt cách ghép `fee_category` với `calc_method` ngay từ đầu.

### Trích đề bài

- **Luồng nghiệp vụ:** "2. Tạo khoản thu"; v1.0 cần "quản lý thông tin các khoản thu phí đóng góp".
- **Phí dịch vụ:** "loại phí bắt buộc nộp theo tháng", "tính theo diện tích căn hộ sở hữu, hiện nay dao động từ 2.500 đồng tới 16.500 đồng/m2/tháng".
- **Phí quản lý:** "chi phí bắt buộc nộp theo tháng", "Với chung cư BlueMoon phí quản lý ở mức từ 7.000 đồng/m2".
- **Đóng góp:** "thu theo từng đợt, không bắt buộc và thu theo tinh thần tự nguyện".
- **Phí gửi xe (v2.0):** "70.000/xe/một tháng" (xe máy), "1.200.000" (ô tô).
- **Thu hộ (v2.0):** điện, nước, internet là "các khoản phí mà Ban quản trị thu hộ từng tháng theo thông báo từ các công ty cung cấp dịch vụ".

### Ghép loại khoản thu với cách tính

| Khoản thu | `fee_category` | `calc_method` | `applies_to` của FeeRate |
| --- | --- | --- | --- |
| Phí dịch vụ, phí quản lý | `MANDATORY` | `PER_M2` | `ALL` |
| Phí gửi xe | `MANDATORY` | `PER_VEHICLE` | `MOTORBIKE`, `CAR` |
| Khoản cố định khác | `MANDATORY` | `FIXED` | `ALL` |
| Quỹ tự nguyện | `VOLUNTARY` | `MANUAL` | Không có rate |
| Điện, nước, internet | `COLLECTION_ON_BEHALF` | `MANUAL` | Không có rate |

### Chức năng

| # | Chức năng | Căn cứ |
| --- | --- | --- |
| 1 | Tạo khoản thu (tên, loại, cách tính, mô tả, ngày bắt đầu, ngày kết thúc) | "Tạo khoản thu" |
| 2 | Xem chi tiết; danh sách lọc theo loại, trạng thái; tìm theo tên | "tra cứu, tìm kiếm" |
| 3 | Sửa tên, mô tả, ngày kết thúc | "quản lý thông tin các khoản thu" |
| 4 | Đóng khoản thu (`CLOSED`) | Đợt đóng góp kết thúc |
| 5 | Thêm mức giá mới có hiệu lực từ một ngày | Đơn giá "dao động", có thể đổi |
| 6 | Xem lịch sử mức giá; lấy mức giá hiệu lực tại một ngày (cho Charge) | Tính tiền đúng kỳ |

### Quy tắc nghiệp vụ

| # | Quy tắc | Khi vi phạm |
| --- | --- | --- |
| 1 | Tên khoản thu không trùng (không phân biệt hoa thường) | 409 |
| 2 | Cặp category/method phải nằm trong bảng ghép ở trên | 409 |
| 3 | `endDate`, nếu có, không trước `startDate` | 409 |
| 4 | Khoản thu mới luôn `ACTIVE`; `created_by` lấy từ người đăng nhập (trước khi có đăng nhập: tạm nhận `createdBy` trong request) | — |
| 5 | Không thêm rate cho khoản `MANUAL`; `applies_to` phải đúng với `calc_method` | 409 |
| 6 | Thêm rate mới tự đóng rate đang mở cùng `applies_to` (gán `effectiveTo` = ngày trước `effectiveFrom` mới); rate mới không được bắt đầu trước rate đang mở | 409 |
| 7 | `amount` ≥ 0, đơn vị đồng (BIGINT) | 400 |
| 8 | Không xóa khoản thu hay rate; khoản đã đóng không sinh charge mới | Không tạo endpoint |

### DTO (`dto/fee`)

| DTO | Field và validation |
| --- | --- |
| `AddFeeRequest` | `feeName` (`@NotBlank`, `@Size(max = 50)`), `feeCategory`, `calcMethod` (`@NotBlank`, `@Pattern`), `description` (`@Size(max = 128)`), `startDate` (`@NotNull`), `endDate` |
| `UpdateFeeRequest` | `feeName`, `description`, `endDate`, đều không bắt buộc |
| `AddFeeRateRequest` | `appliesTo` (`@Pattern` ALL/MOTORBIKE/CAR), `amount` (`@NotNull`, `@PositiveOrZero`), `effectiveFrom` (`@NotNull`) |
| `FeeResponse`, `FeeRateResponse` | Các field, `FeeResponse` kèm `createdByUsername` |

### Service

| Hàm | `@Transactional` | Repository dùng |
| --- | --- | --- |
| `FeeService.add`, `update`, `close` | Có | `existsByFeeNameIgnoreCase`, `findById`, `save` |
| `FeeService.getById`, `search(name, category, status)` | `readOnly` | `findByFeeNameContainingIgnoreCase`, `findByFeeCategoryAndStatus`… |
| `FeeService.findActiveBetween(start, end)` (cho Charge) | `readOnly` | `findActiveBetween` |
| `FeeRateService.addRate(feeId, req)` | Có | `findEffectiveRates`, `save` |
| `FeeRateService.getRates(feeId)` | `readOnly` | `findByFee_FeeId` |
| `FeeRateService.getEffectiveAmount(feeId, appliesTo, date)` (cho Charge) | `readOnly` | `findEffectiveRates`, lấy phần tử đầu; rỗng thì `BusinessException` |

### Endpoint

| Endpoint | Gọi | Thành công |
| --- | --- | --- |
| `POST /api/fees` | `add` | 201 |
| `GET /api/fees/{id}`, `GET /api/fees?name=&category=&status=` | `getById`, `search` | 200 |
| `PATCH /api/fees/{id}` | `update` | 200 |
| `POST /api/fees/{id}/close` | `close` | 200 |
| `POST /api/fees/{id}/rates` | `addRate` | 201 |
| `GET /api/fees/{id}/rates` | `getRates` | 200 |

### Test chính

| Trường hợp | Kỳ vọng |
| --- | --- |
| Tạo phí dịch vụ `MANDATORY` + `PER_M2` | 201 |
| `VOLUNTARY` + `PER_M2` | 409 |
| Thêm rate cho khoản `MANUAL` | 409 |
| Rate xe máy 70.000 từ 2024-01-01, rồi 80.000 từ 2025-01-01 | Rate cũ có `effectiveTo` 2024-12-31 |
| `getEffectiveAmount(..., 2024-12-31)` / `(..., 2025-01-01)` | 70.000 / 80.000 |
| Rate `CAR` cho khoản `PER_M2` | 409 |

## 5. Đăng nhập (Spring Security)

Đề xuất dùng token JWT không trạng thái, vì frontend React chạy riêng ở `localhost:5173`; mọi API trừ đăng nhập đều yêu cầu token.

### Trích đề bài

- **Phân quyền:** "Các chức năng này chỉ truy cập được sau khi Ban quản trị đăng nhập thành công với tài khoản đã cung cấp".
- **Tài khoản cá nhân:** "Ban quản trị cũng có thể quản lý các thông tin cá nhân và thay đổi mật khẩu đăng nhập".
- **Luồng nghiệp vụ:** "1. Đăng kí tài khoản".

### Chức năng

| # | Chức năng | Căn cứ |
| --- | --- | --- |
| 1 | Đăng nhập bằng username và mật khẩu, nhận token | "đăng nhập thành công" |
| 2 | Chặn mọi API khi chưa đăng nhập | "chỉ truy cập được sau khi... đăng nhập" |
| 3 | Xem tài khoản của chính mình | "quản lý các thông tin cá nhân" |
| 4 | Đổi mật khẩu, sửa thông tin của chính mình | "thay đổi mật khẩu đăng nhập" |
| 5 | Chỉ ADMIN tạo được tài khoản mới | "tài khoản đã cung cấp" |
| 6 | Khóa/mở tài khoản (`enabled`) | Suy ra: tài khoản bị khóa không đăng nhập được |

### Quy tắc

| # | Quy tắc | Khi vi phạm |
| --- | --- | --- |
| 1 | Sai username/mật khẩu, hoặc tài khoản bị khóa | 401, cùng một thông báo (không lộ username có tồn tại hay không) |
| 2 | Thiếu token, token sai hoặc hết hạn | 401 |
| 3 | Đúng token nhưng không đủ quyền | 403 |
| 4 | Đổi mật khẩu/sửa thông tin chỉ cho chính mình: lấy user từ token, không từ `{id}` trên URL | — |
| 5 | Mật khẩu chỉ lưu dạng BCrypt (đã có `PasswordEncoder`) | — |

### Thành phần cần làm

| Bước | Việc | API / thư viện |
| --- | --- | --- |
| 1 | Thêm dependency | `spring-boot-starter-security`, `spring-boot-starter-oauth2-resource-server` (có sẵn `JwtEncoder`, `JwtDecoder`, không cần thư viện JWT ngoài) |
| 2 | `SecurityConfig` | `SecurityFilterChain`: tắt CSRF, `STATELESS`, `permitAll` cho `/api/auth/login`, còn lại `authenticated()`; `/api/users` POST chỉ `hasRole("ADMIN")`; gắn CORS đã có |
| 3 | Nạp user từ DB | `UserDetailsService` dùng `findByUsernameAndEnabledTrue`; role → `ROLE_ADMIN`/`ROLE_RESIDENT` |
| 4 | Đăng nhập | `AuthenticationManager.authenticate(...)`, rồi `JwtEncoder` tạo token chứa `sub` = username, `role`, hạn 8 giờ |
| 5 | Lấy người đang đăng nhập | `@AuthenticationPrincipal Jwt jwt` trong controller; `UserAccountService.getByUsername` |
| 6 | Trả lỗi 401/403 dạng `ErrorResponse` | `AuthenticationEntryPoint`, `AccessDeniedHandler` |

### Endpoint

| Endpoint | Quyền | Thành công |
| --- | --- | --- |
| `POST /api/auth/login` | Ai cũng gọi được | 200, `{token, expiresAt, user}` |
| `GET /api/auth/me` | Đã đăng nhập | 200 |
| `PUT /api/users/me/password` | Đã đăng nhập | 204 (thay cho `/api/users/{id}/password`) |
| `PATCH /api/users/me` | Đã đăng nhập | 200 |
| `POST /api/users` | ADMIN | 201 |
| `POST /api/users/{id}/disable`, `/enable` | ADMIN | 200 |

### Ảnh hưởng tới cả nhóm

- **Test controller của mọi người sẽ trả 401** sau khi bật security. Cần sửa chung: thêm `@Import(SecurityConfig.class)` và `@WithMockUser(roles = "ADMIN")` vào từng class test. KénChim viết sẵn một ví dụ trước khi merge.
- **Script curl** phải gọi đăng nhập trước rồi gửi `Authorization: Bearer <token>`.
- **Fee.created\_by** đổi từ nhận trong request sang lấy từ token.
- Nên merge đăng nhập **sau khi** các luồng CRUD đã xong và test xanh, để lỗi 401 không lẫn với lỗi nghiệp vụ.

### Test chính

| Trường hợp | Kỳ vọng |
| --- | --- |
| Đăng nhập đúng | 200, có token |
| Sai mật khẩu; tài khoản bị khóa; username không tồn tại | 401, cùng thông báo |
| Gọi `GET /api/apartments` không token | 401 |
| Gọi với token RESIDENT vào `POST /api/users` | 403 |
| Token hết hạn | 401 |
| Đổi mật khẩu rồi đăng nhập bằng mật khẩu cũ | 401 |

## 6. Charge (sinh danh sách thu hàng tháng)

Mỗi tháng, một lệnh sinh tự tạo charge cho mọi hộ đang ở và mọi khoản bắt buộc có đơn giá; khoản `MANUAL` (điện, nước, internet) được nhập tay từng hộ. Lệnh sinh chạy lại nhiều lần vẫn không tạo trùng.

### Trích đề bài

- **Lập danh sách:** "Hàng tháng Ban quản trị chung cư lập danh sách các khoản phí cần đóng với mỗi hộ gia đình và gửi thông báo thu tiền".
- **Cách tính:** phí dịch vụ "tính theo diện tích căn hộ sở hữu"; phí gửi xe "thu từng tháng theo thông tin phương tiện đăng ký".
- **Thu hộ:** điện, nước, internet thu "theo thông báo từ các công ty cung cấp dịch vụ tương ứng".
- **Mục tiêu:** "nắm được hiện trạng các khoản thu".

### Chức năng

| # | Chức năng | Căn cứ |
| --- | --- | --- |
| 1 | Sinh charge cho cả chung cư theo kỳ (tháng) | "Hàng tháng... lập danh sách các khoản phí cần đóng với mỗi hộ" |
| 2 | Nhập tay charge cho một hộ (khoản `MANUAL`: điện, nước, internet; khoản tự nguyện khi hộ đóng) | "theo thông báo từ các công ty cung cấp dịch vụ" |
| 3 | Xem danh sách charge của một hộ, của một kỳ | "gửi thông báo thu tiền" |
| 4 | Xem charge chưa đóng đủ trong kỳ; charge quá hạn | "nắm được hiện trạng các khoản thu" |
| 5 | Sửa số tiền hoặc hạn nộp khi chưa có lần nộp nào | Sửa sai sót |

### Cách tính khi sinh

Kỳ `period` luôn là ngày 1 của tháng; đơn giá lấy theo ngày 1 đó.

| `calc_method` | Số tiền |
| --- | --- |
| `PER_M2` | diện tích căn hộ × đơn giá `ALL`, làm tròn tới đồng (`BigDecimal.setScale(0, RoundingMode.HALF_UP)`) |
| `PER_VEHICLE` | số xe máy `ACTIVE` × đơn giá `MOTORBIKE` + số ô tô `ACTIVE` × đơn giá `CAR`; tổng bằng 0 thì không tạo charge |
| `FIXED` | đơn giá `ALL` |
| `MANUAL` | Không sinh tự động |

Hộ được chọn: `findResidingBetween(ngày 1, ngày cuối tháng)`. Khoản được chọn: `findActiveBetween(ngày 1, ngày cuối tháng)` với category `MANDATORY`.

### Quy tắc nghiệp vụ

| # | Quy tắc | Khi vi phạm |
| --- | --- | --- |
| 1 | `period` phải là ngày 1 của tháng | 400 |
| 2 | Một hộ, một khoản, một kỳ chỉ một charge (UNIQUE sẵn trong DB); lệnh sinh bỏ qua cặp đã có | Nhập tay trùng: 409 |
| 3 | Khoản thiếu đơn giá tại kỳ đó: bỏ qua khoản đó và ghi vào báo cáo, không làm hỏng cả lệnh sinh | Báo trong kết quả |
| 4 | Nhập tay chỉ cho khoản `MANUAL` đang `ACTIVE`, hộ có ở trong kỳ | 409 |
| 5 | `amountDue` ≥ 0; `dueDate`, nếu có, không trước `period` | 400 / 409 |
| 6 | Chỉ sửa charge chưa có payment; không xóa charge | 409 |
| 7 | `created_by` lấy từ người đăng nhập | — |

### Bẫy cần tránh

- **Exception trong service khác làm hỏng cả transaction.** Nếu `ChargeService.generate` gọi một hàm `@Transactional` của FeeRateService và hàm đó ném exception, transaction bị đánh dấu rollback dù đã `catch`. Vì vậy FeeRateService cần thêm biến thể không ném lỗi, trả `Optional<Long>`, để lệnh sinh dùng.
- **Số xe là số hiện tại**, không phải số xe tại kỳ đó; sinh lại kỳ cũ sẽ dùng số xe hôm nay. Chấp nhận với phạm vi bài tập, ghi rõ trong báo cáo.
- **Hộ ở không trọn tháng** vẫn tính cả tháng (đã chốt).

### Phụ thuộc

`ChargeService` inject: `ChargeRepository`, `FeeService`, `FeeRateService`, `VehicleService`, `HouseholdRepository` (truy vấn hộ đang ở), `PaymentRepository` (chỉ đọc tổng đã nộp). Không inject `PaymentService`, vì PaymentService sẽ inject ChargeService.

### DTO (`dto/charge`)

| DTO | Field và validation |
| --- | --- |
| `GenerateChargesRequest` | `period` (`@NotNull`), `dueDate` |
| `GenerateChargesResult` | `period`, `created`, `skippedExisting`, `skippedFees` (danh sách tên khoản thiếu đơn giá) |
| `AddManualChargeRequest` | `householdId`, `feeId`, `period` (`@NotNull`), `amountDue` (`@NotNull`, `@PositiveOrZero`), `dueDate` |
| `UpdateChargeRequest` | `amountDue` (`@PositiveOrZero`), `dueDate` |
| `ChargeResponse` | Các field, kèm `householdCode`, `feeName`, `paidAmount`, `remaining` |

### Service (`ChargeService`)

| Hàm | `@Transactional` | Dùng |
| --- | --- | --- |
| `generate(GenerateChargesRequest)` | Có | `findActiveBetween`, `findResidingBetween`, `countActive`, đơn giá dạng `Optional`, `existsByHousehold_HouseholdIdAndFee_FeeIdAndPeriod`, `saveAll` |
| `addManual(AddManualChargeRequest)` | Có | `existsBy…AndPeriod`, `save` |
| `update(int, UpdateChargeRequest)` | Có | `findById`, `sumPaidByCharge` |
| `getByHousehold(int)`, `getByPeriod(LocalDate)` | `readOnly` | `findByHousehold_HouseholdIdOrderByPeriodDesc`, `findByPeriod` |
| `getUnpaid(LocalDate period)`, `getOverdue(LocalDate today)` | `readOnly` | `findUnpaidByPeriod`, `findOverdueUnpaid` |
| `Charge getEntityById(int)` (cho Payment) | — | `findById` |

### Endpoint

| Endpoint | Gọi | Thành công |
| --- | --- | --- |
| `POST /api/charges/generate` | `generate` | 200, trả `GenerateChargesResult` |
| `POST /api/charges` | `addManual` | 201 |
| `PATCH /api/charges/{id}` | `update` | 200 |
| `GET /api/charges?period=` | `getByPeriod` | 200 |
| `GET /api/charges/unpaid?period=`, `GET /api/charges/overdue` | `getUnpaid`, `getOverdue` | 200 |
| `GET /api/households/{id}/charges` | `getByHousehold` | 200 |

### Test chính

| Trường hợp | Kỳ vọng |
| --- | --- |
| Căn 60 m², phí dịch vụ 7.000/m² | charge 420.000 |
| Căn 75,5 m², 7.000/m² | 528.500 |
| Hộ 2 xe máy + 1 ô tô, 70.000 và 1.200.000 | 1.340.000 |
| Hộ không có xe | Không có charge gửi xe |
| Chạy `generate` hai lần cùng kỳ | Lần 2: `created = 0` |
| Một khoản thiếu đơn giá | Các khoản khác vẫn được tạo; khoản đó nằm trong `skippedFees` |
| Hộ chuyển đi trước ngày 1 | Không có charge |
| `period = 2024-06-15` | 400 |
| Sửa charge đã có payment | 409 |

## 7. Payment (thu phí)

Mỗi lần hộ nộp tiền cho một charge là một payment; một charge có thể nộp nhiều lần nhưng tổng không vượt số phải thu. Đã bỏ thanh toán QR, nên chỉ còn `CASH` và `BANK_TRANSFER` ghi tay.

### Trích đề bài

- **Luồng nghiệp vụ:** "3. Thu phí".
- **Phạm vi v1.0:** "quản lý thu phí của các hộ gia đình".
- **Mục tiêu:** "giúp Ban quản trị nắm được hiện trạng các khoản thu".

### Chức năng

| # | Chức năng | Căn cứ |
| --- | --- | --- |
| 1 | Ghi nhận một lần nộp cho một charge (số tiền, phương thức, ghi chú) | "Thu phí" |
| 2 | Tự sinh số biên lai | Thay sổ thu tay |
| 3 | Xem các lần nộp của một charge; lịch sử nộp của một hộ | "quản lý thu phí của các hộ" |
| 4 | Tra cứu theo số biên lai | "tra cứu" |
| 5 | Xem các khoản đã thu trong một khoảng thời gian | "nắm được hiện trạng các khoản thu" |

### Quy tắc nghiệp vụ

| # | Quy tắc | Khi vi phạm |
| --- | --- | --- |
| 1 | Charge phải tồn tại | 404 |
| 2 | `amount` > 0 và không vượt số còn phải nộp (`amountDue` − `sumPaidByCharge`) | 409 |
| 3 | Trigger `trg_payment_check_overpay` là lớp chặn cuối khi hai người thu cùng lúc; lỗi trigger đã được map về 409 | 409 |
| 4 | `method` chỉ `CASH` hoặc `BANK_TRANSFER` | 400 |
| 5 | `paidAt` mặc định là lúc ghi; nếu nhập, không ở tương lai | 400 |
| 6 | Số biên lai tự sinh sau khi lưu: `String.format("PT%08d", paymentId)`, không nhận từ client | — |
| 7 | `collected_by` lấy từ người đăng nhập | — |
| 8 | Không sửa, không xóa payment (đã chốt) | Không tạo endpoint |

### DTO (`dto/payment`)

| DTO | Field và validation |
| --- | --- |
| `AddPaymentRequest` | `chargeId` (`@NotNull`), `amount` (`@NotNull`, `@Positive`), `method` (`@NotBlank`, `@Pattern`), `paidAt` (`@PastOrPresent`), `note` (`@Size(max = 50)`) |
| `PaymentResponse` | Các field, kèm `householdCode`, `feeName`, `period`, `remainingAfter`, `collectedByUsername` |

### Service (`PaymentService`)

Inject `PaymentRepository` và `ChargeService` (một chiều).

| Hàm | `@Transactional` | Repository dùng |
| --- | --- | --- |
| `add(AddPaymentRequest)` | Có | `chargeService.getEntityById`, `sumPaidByCharge`, `save`, rồi gán `receiptNo` |
| `getByCharge(int)`, `getByHousehold(int)` | `readOnly` | `findByCharge_ChargeIdOrderByPaidAtDesc`, `findByCharge_Household_HouseholdIdOrderByPaidAtDesc` |
| `getByReceipt(String)` | `readOnly` | `findByReceiptNo` |
| `getBetween(LocalDateTime from, LocalDateTime to)` | `readOnly` | `findByPaidAtGreaterThanEqualAndPaidAtLessThanOrderByPaidAtAsc` (nửa mở `[from, to)`) |

### Endpoint

| Endpoint | Gọi | Thành công |
| --- | --- | --- |
| `POST /api/payments` | `add` | 201 |
| `GET /api/payments/receipt/{no}` | `getByReceipt` | 200 |
| `GET /api/payments?from=&to=` | `getBetween` | 200 |
| `GET /api/charges/{id}/payments` | `getByCharge` | 200 |
| `GET /api/households/{id}/payments` | `getByHousehold` | 200 |

### Test chính

| Trường hợp | Kỳ vọng |
| --- | --- |
| Charge 420.000, nộp 200.000 rồi 220.000 | Cả hai 201; charge hết nợ |
| Nộp thêm 1 đồng | 409 |
| `amount = 0` | 400 |
| Hai payment liên tiếp | Số biên lai khác nhau, đúng mẫu `PT…` |
| Payment lúc 23:59:59 ngày 30/6 và 00:00 ngày 1/7 | Lần lượt thuộc tháng 6 và tháng 7 khi lọc |
| `method = QR` | 400 |

## 8. Thống kê

Thống kê chỉ đọc, ghép các hàm đếm và tính tổng đã có ở repository thành vài endpoint tổng hợp; không tạo bảng mới.

### Trích đề bài

- **Luồng nghiệp vụ:** "4. Thống kê các khoản đóng góp".
- **Yêu cầu chung:** "một số thông tin thống kê cơ bản giúp Ban quản trị nắm được hiện trạng các khoản thu".
- **Mẫu sổ hiện tại:** "Ví dụ một mẫu sổ quản lý thu các khoản đóng góp" (Hình 1-1: mỗi hộ một dòng, mỗi quỹ một cột).

### Chức năng

| # | Chức năng | Căn cứ |
| --- | --- | --- |
| 1 | Tổng quan: số căn trống/có người, số hộ đang ở, số nhân khẩu theo trạng thái | "thông tin thống kê cơ bản" |
| 2 | Theo kỳ: tổng phải thu, tổng đã thu, tỷ lệ thu, số charge chưa đóng đủ | "hiện trạng các khoản thu" |
| 3 | Theo khoản thu: tổng đã thu mọi kỳ và theo từng kỳ | "Thống kê các khoản đóng góp" |
| 4 | Bảng đóng góp: mỗi hộ một dòng, mỗi khoản một cột, ô là số đã nộp | Mẫu sổ Hình 1-1 |
| 5 | Tổng tiền thực thu trong khoảng thời gian | "hiện trạng các khoản thu" |

### Hàm có sẵn để dùng

| Số liệu | Hàm |
| --- | --- |
| Căn theo trạng thái | `ApartmentService.countByStatus` |
| Hộ theo trạng thái | `HouseholdService.countByStatus` |
| Tổng phải thu trong kỳ | `ChargeRepository.sumAmountDueByPeriod` |
| Charge chưa đóng đủ | `ChargeRepository.findUnpaidByPeriod` |
| Tổng đã thu theo khoản, theo khoản và kỳ | `PaymentRepository.sumPaidByFee`, `sumPaidByFeeAndPeriod` |
| Tổng thực thu trong khoảng thời gian | `PaymentRepository.sumPaidBetween` |

Cần thêm: đếm nhân khẩu theo trạng thái (`ResidentRepository.countByResidentStatus`) và tổng đã thu của các charge thuộc một kỳ (`PaymentRepository` truy vấn theo `p.charge.period`). Bảng đóng góp (chức năng 4) dựng trong service từ `findByPeriod` và `sumPaidByCharge`, hoặc một truy vấn `GROUP BY` household, fee.

### Quy tắc

- Tỷ lệ thu = đã thu / phải thu; phải thu bằng 0 thì trả 0, không chia.
- Tham số `period` phải là ngày 1 của tháng (400); `from` < `to` (400).
- `StatsService` chỉ inject service hoặc repository để đọc, toàn bộ hàm `readOnly`; không service nào inject ngược StatsService.

### Endpoint

| Endpoint | Trả về |
| --- | --- |
| `GET /api/stats/overview` | Số căn, số hộ, số nhân khẩu theo trạng thái |
| `GET /api/stats/period?period=` | Phải thu, đã thu, tỷ lệ, số charge chưa đóng đủ |
| `GET /api/stats/fees/{id}?period=` | Tổng đã thu của khoản, theo kỳ nếu có `period` |
| `GET /api/stats/contributions?period=` | Bảng hộ × khoản như mẫu sổ |
| `GET /api/stats/collected?from=&to=` | Tổng thực thu trong khoảng |

### Test chính

| Trường hợp | Kỳ vọng |
| --- | --- |
| Kỳ có charge 420.000 + 300.000, đã thu 420.000 + 100.000 | Phải thu 720.000, đã thu 520.000, tỷ lệ ≈ 72,2% |
| Kỳ chưa có charge | Phải thu 0, tỷ lệ 0, không lỗi chia 0 |
| Seed thêm 1 căn trống | `overview` tăng đúng 1 (so sánh chênh lệch trước/sau) |
| `period = 2024-06-15` | 400 |

## Quyết định đã chốt

Nhóm đã chốt 7 điểm đề bài không nói rõ; các phần ở trên đã sửa theo đó.

| Vấn đề | Quyết định | Ảnh hưởng tới luồng |
| --- | --- | --- |
| Khoản tự nguyện | Chỉ tạo charge khi hộ đóng, `amountDue` bằng đúng số tiền đóng; gọi `POST /api/charges` rồi `POST /api/payments` | Charge, Payment, Thống kê |
| Hộ ở không trọn tháng | Tính cả tháng | Charge |
| Hộ còn nợ chuyển đi | Cho chuyển đi; charge chưa đóng vẫn gắn với hộ cũ và vẫn hiện trong danh sách nợ | Household, Charge |
| Xe hủy rồi đăng ký lại cùng biển số | Kích hoạt lại bản ghi cũ (lựa chọn thiết kế, đề không yêu cầu) | Vehicle |
| Sai sót khi ghi payment | Không sửa, không xóa | Payment |
| Quyền của tài khoản RESIDENT | Chỉ xem charge và payment của hộ mình; làm sau cùng | Đăng nhập |
| Tạm trú hết hạn | Nhân khẩu chuyển sang `MOVED_OUT` | ResidentChangeLog |

Phạm vi v2.0 theo đề: phí gửi xe (xe máy 70.000, ô tô 1.200.000 mỗi xe mỗi tháng) **và** thu hộ điện, nước, internet. Cả hai đã nằm trong Vehicle, Fee + FeeRate và Charge; v2.0 không đổi cách ghi payment.