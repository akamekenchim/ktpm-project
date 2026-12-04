-- =====================================================================
-- DỮ LIỆU DEMO: chạy cả file một lần, sau 01 -> 05 và khi đã có tài khoản ADMIN.
-- Không thêm, sửa hay xóa gì trong user_account.
-- Kỳ thu tính theo ngày chạy file: "tháng trước" và "tháng này".
-- ID bắt đầu từ 101; chạy lại lần hai sẽ báo trùng khóa chứ không nhân đôi dữ liệu.
-- =====================================================================
use project_ktpm;
SET NAMES utf8mb4;

SET @admin_id  = (select min(user_id) from user_account where role = 'ADMIN' and enabled = 1);
SET @ky_nay    = DATE_FORMAT(CURDATE(), '%Y-%m-01');
SET @ky_truoc  = DATE_FORMAT(CURDATE() - INTERVAL 1 MONTH, '%Y-%m-01');

START TRANSACTION;

-- KHOẢN THU (báo lỗi created_by null ở đây nghĩa là chưa có tài khoản ADMIN) --
insert into fee (fee_id, fee_name, fee_category, calc_method, description, start_date, end_date, status, created_by) values
(101, 'Phí dịch vụ chung cư', 'MANDATORY',            'PER_M2',      'Vệ sinh, an ninh, cảnh quan; tính theo diện tích', '2025-01-01', null, 'ACTIVE', @admin_id),
(102, 'Phí quản lý chung cư', 'MANDATORY',            'PER_M2',      'Quản lý vận hành tòa nhà; tính theo diện tích',    '2025-01-01', null, 'ACTIVE', @admin_id),
(103, 'Phí gửi xe',           'MANDATORY',            'PER_VEHICLE', 'Tính theo số xe đang đăng ký',                     '2025-01-01', null, 'ACTIVE', @admin_id),
(104, 'Tiền điện',            'COLLECTION_ON_BEHALF', 'MANUAL',      'Thu hộ công ty điện lực',                          '2025-01-01', null, 'ACTIVE', @admin_id),
(105, 'Tiền nước',            'COLLECTION_ON_BEHALF', 'MANUAL',      'Thu hộ công ty nước sạch',                         '2025-01-01', null, 'ACTIVE', @admin_id),
(106, 'Tiền internet',        'COLLECTION_ON_BEHALF', 'MANUAL',      'Thu hộ nhà mạng',                                  '2025-01-01', null, 'ACTIVE', @admin_id),
(107, 'Quỹ vì người nghèo',   'VOLUNTARY',            'MANUAL',      'Đóng góp tự nguyện',                               '2025-01-01', null, 'ACTIVE', @admin_id);

-- ĐƠN GIÁ (phí dịch vụ có lịch sử tăng giá) --
insert into fee_rate (fee_rate_id, fee_id, applies_to, amount, effective_from, effective_to) values
(101, 101, 'ALL',       5000,    '2025-01-01', '2025-12-31'),
(102, 101, 'ALL',       6000,    '2026-01-01', null),
(103, 102, 'ALL',       7000,    '2025-01-01', null),
(104, 103, 'MOTORBIKE', 70000,   '2025-01-01', null),
(105, 103, 'CAR',       1200000, '2025-01-01', null);

-- CĂN HỘ (4 căn có người ở, 3 căn trống để demo thêm hộ) --
insert into apartment (apartment_id, apartment_code, apartment_floor, apartment_area, apartment_type, apartment_status, note) values
(101, 'P501',  5,  70.00,  'RESIDENTIAL', 'OCCUPIED', null),
(102, 'P802',  8,  85.50,  'RESIDENTIAL', 'OCCUPIED', null),
(103, 'P1203', 12, 60.00,  'RESIDENTIAL', 'OCCUPIED', null),
(104, 'P3001', 30, 180.00, 'PENTHOUSE',   'OCCUPIED', null),
(105, 'P905',  9,  65.00,  'RESIDENTIAL', 'VACANT',   'Hộ cũ đã chuyển đi'),
(106, 'P1506', 15, 75.50,  'RESIDENTIAL', 'VACANT',   null),
(107, 'K101',  1,  40.00,  'KIOT',        'VACANT',   'Kiot tầng 1');

-- HỘ GIA ĐÌNH --
insert into household (household_id, apartment_id, household_code, move_in_date, move_out_date, household_status) values
(101, 101, 'HK-P501',  '2025-02-10', null,         'ACTIVE'),
(102, 102, 'HK-P802',  '2025-03-15', null,         'ACTIVE'),
(103, 103, 'HK-P1203', '2025-06-01', null,         'ACTIVE'),
(104, 104, 'HK-P3001', '2025-08-20', null,         'ACTIVE'),
(105, 105, 'HK-P905',  '2025-01-05', '2026-06-30', 'MOVED_OUT');

-- NHÂN KHẨU (đủ 4 trạng thái; thông tin hư cấu) --
insert into resident (resident_id, household_id, full_name, date_of_birth, gender, id_number, phone_number, relation_to_owner, resident_status) values
(101, 101, 'Nguyễn Văn An',   '1985-04-12', 'MALE',   '001000000101', '0900000101', 'Chủ hộ',         'PERMANENT'),
(102, 101, 'Trần Thị Bình',   '1988-09-25', 'FEMALE', '001000000102', '0900000102', 'Vợ',             'PERMANENT'),
(103, 102, 'Lê Hoàng Cường',  '1990-01-30', 'MALE',   '001000000103', '0900000103', 'Chủ hộ',         'ABSENT'),
(104, 103, 'Phạm Thu Dung',   '1992-07-08', 'FEMALE', '001000000104', '0900000104', 'Chủ hộ',         'PERMANENT'),
(105, 103, 'Hoàng Minh Đức',  '2003-11-19', 'MALE',   '001000000105', '0900000105', 'Người thuê trọ', 'TEMPORARY'),
(106, 104, 'Vũ Quốc Hùng',    '1978-03-03', 'MALE',   '001000000106', '0900000106', 'Chủ hộ',         'PERMANENT'),
(107, 105, 'Đỗ Thị Lan',      '1982-12-15', 'FEMALE', '001000000107', '0900000107', 'Chủ hộ',         'MOVED_OUT');

-- BIẾN ĐỔI NHÂN KHẨU (khớp trạng thái ở trên) --
insert into resident_change_log (resident_log_id, resident_id, change_type, from_date, to_date, note) values
(101, 101, 'CHUYEN_DEN', '2025-02-10', null,         'Nhận nhà'),
(102, 102, 'TAM_VANG',   '2026-03-01', '2026-03-20', 'Về quê'),
(103, 103, 'TAM_VANG',   @ky_truoc,    null,         'Đi công tác'),
(104, 105, 'TAM_TRU',    '2026-02-01', null,         'Thuê trọ đi học'),
(105, 106, 'CHUYEN_DEN', '2025-08-20', null,         'Nhận nhà'),
(106, 107, 'CHUYEN_DI',  '2026-06-30', null,         'Chuyển nơi ở');

-- XE --
insert into vehicle (vehicle_id, household_id, plate_number, vehicle_type, brand, registered_date, vehicle_status) values
(101, 101, '29A1-00101', 'MOTORBIKE', 'Honda Vision',  '2025-02-15', 'ACTIVE'),
(102, 101, '29A1-00102', 'MOTORBIKE', 'Yamaha Sirius', '2025-02-15', 'ACTIVE'),
(103, 101, '30A-00103',  'CAR',       'Toyota Vios',   '2025-03-01', 'ACTIVE'),
(104, 103, '29B1-00104', 'MOTORBIKE', 'Honda Wave',    '2025-06-05', 'ACTIVE'),
(105, 104, '30A-00105',  'CAR',       'Mazda CX-5',    '2025-08-25', 'ACTIVE'),
(106, 105, '29C1-00106', 'MOTORBIKE', 'Honda Lead',    '2025-01-10', 'CANCELLED');

-- CÔNG NỢ --
-- Tháng này chưa có khoản bắt buộc nào, để demo nút sinh công nợ hàng loạt.
insert into charge (charge_id, household_id, fee_id, period, amount_due, due_date, created_at, created_by) values
(101, 101, 101, @ky_truoc, 420000,  @ky_truoc + INTERVAL 14 DAY, @ky_truoc, @admin_id), -- 70 m2 x 6.000: nộp đủ
(102, 101, 103, @ky_truoc, 1340000, @ky_truoc + INTERVAL 14 DAY, @ky_truoc, @admin_id), -- 2 xe máy + 1 ô tô: còn nợ 340.000
(103, 102, 101, @ky_truoc, 513000,  @ky_truoc + INTERVAL 14 DAY, @ky_truoc, @admin_id), -- 85,5 m2 x 6.000: quá hạn, chưa nộp
(104, 103, 102, @ky_truoc, 420000,  @ky_truoc + INTERVAL 14 DAY, @ky_truoc, @admin_id), -- 60 m2 x 7.000: nộp đủ, 2 lần
(105, 104, 102, @ky_truoc, 1260000, @ky_truoc + INTERVAL 14 DAY, @ky_truoc, @admin_id), -- 180 m2 x 7.000: nộp đủ
(106, 101, 104, @ky_nay,   650000,  LAST_DAY(@ky_nay),           @ky_nay,   @admin_id), -- tiền điện: chưa nộp, còn hạn
(107, 102, 107, @ky_nay,   200000,  null,                        @ky_nay,   @admin_id); -- đóng góp tự nguyện: đã nộp

-- PHIẾU THU (số biên lai = PT + payment_id 8 chữ số, giống backend) --
insert into payment (payment_id, charge_id, amount, paid_at, method, receipt_no, collected_by, note) values
(101, 101, 420000,  @ky_truoc + INTERVAL '4 09:15' DAY_MINUTE,  'BANK_TRANSFER', 'PT00000101', @admin_id, null),
(102, 102, 1000000, @ky_truoc + INTERVAL '4 09:20' DAY_MINUTE,  'CASH',          'PT00000102', @admin_id, 'Nộp trước một phần'),
(103, 104, 200000,  @ky_truoc + INTERVAL '6 14:00' DAY_MINUTE,  'CASH',          'PT00000103', @admin_id, 'Nộp lần 1'),
(104, 104, 220000,  @ky_truoc + INTERVAL '11 16:30' DAY_MINUTE, 'CASH',          'PT00000104', @admin_id, 'Nộp lần 2'),
(105, 105, 1260000, @ky_truoc + INTERVAL '8 10:45' DAY_MINUTE,  'BANK_TRANSFER', 'PT00000105', @admin_id, null),
(106, 107, 200000,  NOW(),                                      'CASH',          'PT00000106', @admin_id, 'Ủng hộ quỹ');

COMMIT;
