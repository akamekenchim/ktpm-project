-- =====================================================================
-- DỮ LIỆU DEMO CỠ LỚN (08): bản mở rộng của 06_demo_data.sql, mỗi bảng gấp khoảng 5-6 lần.
-- Chạy THAY cho 06 (không chạy cả hai): 07_clear_data.sql rồi 08_demo_data_large.sql.
-- Giữ nguyên mọi bản ghi của 06 (cùng ID, cùng giá trị), nên các bước trong kịch bản demo vẫn làm được;
-- nhưng các con số tổng (dashboard, số khoản sinh ra, tỷ lệ thu...) sẽ khác kịch bản.
-- Số tiền các kỳ tương đối giả định đơn giá hiện hành (6.000/7.000/m2, 70.000/1.200.000/xe, vệ sinh 30.000,
-- cháy nổ 25.000), tức chạy từ tháng 08/2026 trở đi.
-- Chạy cả file một lần, sau 01 -> 05 và khi đã có tài khoản ADMIN.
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
(107, 'Quỹ vì người nghèo',   'VOLUNTARY',            'MANUAL',      'Đóng góp tự nguyện',                               '2025-01-01', null, 'ACTIVE', @admin_id),
-- thêm mới (file 08)
(108, 'Phí vệ sinh, thu gom rác', 'MANDATORY', 'FIXED', 'Thu gom rác sinh hoạt; cố định theo hộ', '2025-01-01', null, 'ACTIVE', @admin_id),
(109, 'Phí bảo hiểm cháy nổ', 'MANDATORY', 'FIXED', 'Bảo hiểm cháy nổ bắt buộc phần sở hữu chung; theo hộ', '2026-01-01', null, 'ACTIVE', @admin_id),
(110, 'Phí sửa chữa hầm xe 2025', 'MANDATORY', 'FIXED', 'Đợt thu sửa chữa, chống thấm hầm xe', '2025-06-01', '2025-09-30', 'CLOSED', @admin_id),
(111, 'Phí sơn lại hành lang 2025', 'MANDATORY', 'FIXED', 'Sơn lại hành lang các tầng ở', '2025-07-01', '2025-10-31', 'CLOSED', @admin_id),
(112, 'Phí thay camera an ninh', 'MANDATORY', 'FIXED', 'Thay hệ thống camera sảnh và hầm', '2025-09-01', '2025-11-30', 'CLOSED', @admin_id),
(113, 'Phí bảo dưỡng máy phát điện', 'MANDATORY', 'FIXED', 'Bảo dưỡng định kỳ máy phát dự phòng', '2025-10-01', '2026-01-31', 'CLOSED', @admin_id),
(114, 'Phí chống thấm sân thượng', 'MANDATORY', 'FIXED', 'Chống thấm sân thượng tầng 30', '2026-02-01', '2026-04-30', 'CLOSED', @admin_id),
(115, 'Phí lắp thẻ từ cửa ra vào', 'MANDATORY', 'FIXED', 'Lắp đặt khóa thẻ từ sảnh chính', '2026-03-01', '2026-05-31', 'CLOSED', @admin_id),
(116, 'Phí nâng cấp PCCC 2026', 'MANDATORY', 'FIXED', 'Nâng cấp hệ thống báo cháy theo yêu cầu kiểm tra', '2026-04-01', '2026-07-31', 'CLOSED', @admin_id),
(117, 'Phí vệ sinh bể nước 2026', 'MANDATORY', 'FIXED', 'Súc rửa bể nước sinh hoạt', '2026-06-01', '2026-08-31', 'CLOSED', @admin_id),
(118, 'Truyền hình cáp', 'COLLECTION_ON_BEHALF', 'MANUAL', 'Thu hộ nhà cung cấp truyền hình cáp', '2025-01-01', null, 'ACTIVE', @admin_id),
(119, 'Tiền gas', 'COLLECTION_ON_BEHALF', 'MANUAL', 'Thu hộ công ty gas cấp trung tâm', '2025-01-01', null, 'ACTIVE', @admin_id),
(120, 'Điện thoại cố định', 'COLLECTION_ON_BEHALF', 'MANUAL', 'Thu hộ nhà mạng điện thoại cố định', '2025-01-01', null, 'ACTIVE', @admin_id),
(121, 'Quỹ vì biển đảo Việt Nam', 'VOLUNTARY', 'MANUAL', 'Phối hợp tổ dân phố; đóng góp tự nguyện', '2025-01-01', null, 'ACTIVE', @admin_id),
(122, 'Quỹ tổ dân phố', 'VOLUNTARY', 'MANUAL', 'Hoạt động chung của tổ dân phố', '2025-01-01', null, 'ACTIVE', @admin_id),
(123, 'Quỹ vì trẻ thơ', 'VOLUNTARY', 'MANUAL', 'Đóng góp tự nguyện', '2025-01-01', null, 'ACTIVE', @admin_id),
(124, 'Quỹ nhân đạo, từ thiện', 'VOLUNTARY', 'MANUAL', 'Đóng góp tự nguyện', '2025-01-01', null, 'ACTIVE', @admin_id),
(125, 'Quỹ tình nghĩa', 'VOLUNTARY', 'MANUAL', 'Đóng góp tự nguyện', '2025-01-01', null, 'ACTIVE', @admin_id),
(126, 'Quỹ khuyến học', 'VOLUNTARY', 'MANUAL', 'Khen thưởng học sinh giỏi trong tòa nhà', '2025-01-01', null, 'ACTIVE', @admin_id),
(127, 'Quỹ người cao tuổi', 'VOLUNTARY', 'MANUAL', 'Đóng góp tự nguyện', '2025-01-01', null, 'ACTIVE', @admin_id),
(128, 'Quỹ đền ơn đáp nghĩa', 'VOLUNTARY', 'MANUAL', 'Phối hợp UBND phường; đóng góp tự nguyện', '2025-01-01', null, 'ACTIVE', @admin_id),
(129, 'Quỹ phòng chống thiên tai', 'VOLUNTARY', 'MANUAL', 'Phối hợp UBND phường; đóng góp tự nguyện', '2025-01-01', null, 'ACTIVE', @admin_id),
(130, 'Quỹ hỗ trợ người khuyết tật', 'VOLUNTARY', 'MANUAL', 'Đóng góp tự nguyện', '2025-01-01', null, 'ACTIVE', @admin_id),
(131, 'Quỹ nạn nhân chất độc da cam', 'VOLUNTARY', 'MANUAL', 'Đóng góp tự nguyện', '2025-01-01', null, 'ACTIVE', @admin_id),
(132, 'Quỹ an ninh trật tự', 'VOLUNTARY', 'MANUAL', 'Hỗ trợ tổ bảo vệ dân phố', '2025-01-01', null, 'ACTIVE', @admin_id),
(133, 'Quỹ ủng hộ đồng bào bão lũ', 'VOLUNTARY', 'MANUAL', 'Đợt vận động sau bão; đã kết thúc', '2025-09-15', '2025-11-30', 'CLOSED', @admin_id),
(134, 'Quỹ Tết thiếu nhi 2026', 'VOLUNTARY', 'MANUAL', 'Quà 1/6 cho trẻ em trong tòa nhà', '2026-05-15', '2026-06-05', 'CLOSED', @admin_id),
(135, 'Quỹ Tết Trung thu 2026', 'VOLUNTARY', 'MANUAL', 'Tổ chức Trung thu cho trẻ em', '2026-08-15', '2026-09-30', 'CLOSED', @admin_id),
(136, 'Quỹ xây dựng nhà văn hóa', 'VOLUNTARY', 'MANUAL', 'Phối hợp tổ dân phố; đóng góp tự nguyện', '2025-01-01', null, 'ACTIVE', @admin_id);

-- ĐƠN GIÁ (có lịch sử giá; khoản đã đóng vẫn giữ đơn giá cũ) --
insert into fee_rate (fee_rate_id, fee_id, applies_to, amount, effective_from, effective_to) values
(101, 101, 'ALL',       5000,    '2025-01-01', '2025-12-31'),
(102, 101, 'ALL',       6000,    '2026-01-01', null),
(103, 102, 'ALL',       7000,    '2025-01-01', null),
(104, 103, 'MOTORBIKE', 70000,   '2025-01-01', null),
(105, 103, 'CAR',       1200000, '2025-01-01', null),
-- thêm mới (file 08)
(106, 108, 'ALL', 25000, '2025-01-01', '2025-12-31'),
(107, 108, 'ALL', 30000, '2026-01-01', null),
(108, 109, 'ALL', 20000, '2026-01-01', '2026-06-30'),
(109, 109, 'ALL', 25000, '2026-07-01', null),
(110, 110, 'ALL', 150000, '2025-06-01', '2025-07-31'),
(111, 110, 'ALL', 180000, '2025-08-01', '2025-09-30'),
(112, 111, 'ALL', 100000, '2025-07-01', '2025-08-31'),
(113, 111, 'ALL', 120000, '2025-09-01', '2025-10-31'),
(114, 112, 'ALL', 80000, '2025-09-01', '2025-09-30'),
(115, 112, 'ALL', 90000, '2025-10-01', '2025-11-30'),
(116, 113, 'ALL', 40000, '2025-10-01', '2025-12-31'),
(117, 113, 'ALL', 45000, '2026-01-01', '2026-01-31'),
(118, 114, 'ALL', 200000, '2026-02-01', '2026-03-31'),
(119, 114, 'ALL', 220000, '2026-04-01', '2026-04-30'),
(120, 115, 'ALL', 60000, '2026-03-01', '2026-04-30'),
(121, 115, 'ALL', 65000, '2026-05-01', '2026-05-31'),
(122, 116, 'ALL', 150000, '2026-04-01', '2026-05-31'),
(123, 116, 'ALL', 160000, '2026-06-01', '2026-07-31'),
(124, 117, 'ALL', 50000, '2026-06-01', '2026-07-31'),
(125, 117, 'ALL', 55000, '2026-08-01', '2026-08-31');

-- CĂN HỘ (24 căn có người ở, 16 căn trống) --
insert into apartment (apartment_id, apartment_code, apartment_floor, apartment_area, apartment_type, apartment_status, note) values
(101, 'P601',  6,  70.00,  'RESIDENTIAL', 'OCCUPIED', null),
(102, 'P802',  8,  85.50,  'RESIDENTIAL', 'OCCUPIED', null),
(103, 'P1203', 12, 60.00,  'RESIDENTIAL', 'OCCUPIED', null),
(104, 'P3001', 30, 180.00, 'PENTHOUSE',   'OCCUPIED', null),
(105, 'P905',  9,  65.00,  'RESIDENTIAL', 'VACANT',   'Hộ cũ đã chuyển đi'),
(106, 'P1506', 15, 75.50,  'RESIDENTIAL', 'VACANT',   null),
(107, 'K101',  1,  40.00,  'KIOT',        'VACANT',   'Kiot tầng 1'),
-- thêm mới (file 08)
(108, 'P602', 6, 72.00, 'RESIDENTIAL', 'OCCUPIED', null),
(109, 'P705', 7, 68.50, 'RESIDENTIAL', 'OCCUPIED', 'Hộ thứ hai ở căn này'),
(110, 'P710', 7, 90.00, 'RESIDENTIAL', 'OCCUPIED', null),
(111, 'P808', 8, 55.00, 'RESIDENTIAL', 'OCCUPIED', null),
(112, 'P912', 9, 80.00, 'RESIDENTIAL', 'OCCUPIED', null),
(113, 'P1001', 10, 100.00, 'RESIDENTIAL', 'OCCUPIED', 'Căn góc'),
(114, 'P1104', 11, 65.50, 'RESIDENTIAL', 'OCCUPIED', null),
(115, 'P1209', 12, 72.00, 'RESIDENTIAL', 'OCCUPIED', null),
(116, 'P1402', 14, 88.00, 'RESIDENTIAL', 'OCCUPIED', null),
(117, 'P1607', 16, 60.00, 'RESIDENTIAL', 'OCCUPIED', null),
(118, 'P1811', 18, 95.50, 'RESIDENTIAL', 'OCCUPIED', null),
(119, 'P2003', 20, 70.00, 'RESIDENTIAL', 'OCCUPIED', null),
(120, 'P2205', 22, 110.00, 'RESIDENTIAL', 'OCCUPIED', 'Căn góc'),
(121, 'P2508', 25, 64.00, 'RESIDENTIAL', 'OCCUPIED', null),
(122, 'P2810', 28, 85.00, 'RESIDENTIAL', 'OCCUPIED', null),
(123, 'P3002', 30, 200.00, 'PENTHOUSE', 'OCCUPIED', 'Penthouse'),
(124, 'P203', 3, 95.00, 'PODIUM', 'OCCUPIED', 'Tầng đế'),
(125, 'P405', 4, 110.00, 'PODIUM', 'OCCUPIED', 'Tầng đế'),
(126, 'K102', 1, 35.00, 'KIOT', 'OCCUPIED', 'Kiot tầng 1'),
(127, 'K103', 1, 45.00, 'KIOT', 'OCCUPIED', 'Kiot tầng 1'),
(128, 'P603', 6, 70.00, 'RESIDENTIAL', 'VACANT', null),
(129, 'P1105', 11, 65.50, 'RESIDENTIAL', 'VACANT', null),
(130, 'P1301', 13, 90.00, 'RESIDENTIAL', 'VACANT', 'Hộ cũ đã chuyển đi'),
(131, 'P1710', 17, 58.00, 'RESIDENTIAL', 'VACANT', null),
(132, 'P1912', 19, 75.00, 'RESIDENTIAL', 'VACANT', 'Đang sửa chữa'),
(133, 'P2106', 21, 82.00, 'RESIDENTIAL', 'VACANT', 'Hộ cũ đã chuyển đi'),
(134, 'P2401', 24, 100.00, 'RESIDENTIAL', 'VACANT', null),
(135, 'P2702', 27, 68.00, 'RESIDENTIAL', 'VACANT', null),
(136, 'P2909', 29, 77.50, 'RESIDENTIAL', 'VACANT', null),
(137, 'P302', 3, 100.00, 'PODIUM', 'VACANT', 'Tầng đế'),
(138, 'P501', 5, 130.00, 'PODIUM', 'VACANT', 'Tầng đế'),
(139, 'K104', 1, 50.00, 'KIOT', 'VACANT', 'Kiot tầng 1; hộ cũ đã chuyển đi'),
(140, 'K105', 1, 38.00, 'KIOT', 'VACANT', 'Kiot tầng 1');

-- HỘ GIA ĐÌNH (24 đang ở, 5 đã chuyển đi; căn P705 có hộ cũ và hộ mới) --
insert into household (household_id, apartment_id, household_code, move_in_date, move_out_date, household_status) values
(101, 101, 'HK-P601',  '2025-02-10', null,         'ACTIVE'),
(102, 102, 'HK-P802',  '2025-03-15', null,         'ACTIVE'),
(103, 103, 'HK-P1203', '2025-06-01', null,         'ACTIVE'),
(104, 104, 'HK-P3001', '2025-08-20', null,         'ACTIVE'),
(105, 105, 'HK-P905',  '2025-01-05', '2026-06-30', 'MOVED_OUT'),
-- thêm mới (file 08)
(106, 108, 'HK-P602', '2025-01-20', null, 'ACTIVE'),
(107, 109, 'HK-P705', '2026-02-01', null, 'ACTIVE'),
(108, 110, 'HK-P710', '2025-03-05', null, 'ACTIVE'),
(109, 111, 'HK-P808', '2025-04-12', null, 'ACTIVE'),
(110, 112, 'HK-P912', '2025-05-01', null, 'ACTIVE'),
(111, 113, 'HK-P1001', '2025-01-08', null, 'ACTIVE'),
(112, 114, 'HK-P1104', '2025-07-15', null, 'ACTIVE'),
(113, 115, 'HK-P1209', '2025-09-01', null, 'ACTIVE'),
(114, 116, 'HK-P1402', '2025-10-20', null, 'ACTIVE'),
(115, 117, 'HK-P1607', '2025-11-03', null, 'ACTIVE'),
(116, 118, 'HK-P1811', '2026-01-10', null, 'ACTIVE'),
(117, 119, 'HK-P2003', '2026-02-14', null, 'ACTIVE'),
(118, 120, 'HK-P2205', '2025-02-22', null, 'ACTIVE'),
(119, 121, 'HK-P2508', '2026-03-01', null, 'ACTIVE'),
(120, 122, 'HK-P2810', '2026-04-18', null, 'ACTIVE'),
(121, 123, 'HK-P3002', '2025-06-30', null, 'ACTIVE'),
(122, 124, 'HK-P203', '2025-08-08', null, 'ACTIVE'),
(123, 125, 'HK-P405', '2026-05-05', null, 'ACTIVE'),
(124, 126, 'HK-K102', '2025-03-15', null, 'ACTIVE'),
(125, 127, 'HK-K103', '2026-06-01', null, 'ACTIVE'),
(126, 109, 'HK-P705-01', '2025-01-15', '2025-12-31', 'MOVED_OUT'),
(127, 130, 'HK-P1301', '2025-04-01', LAST_DAY(@ky_truoc - INTERVAL 1 MONTH), 'MOVED_OUT'),
(128, 133, 'HK-P2106', '2025-05-10', '2026-08-31', 'MOVED_OUT'),
(129, 139, 'HK-K104', '2025-03-01', '2026-04-30', 'MOVED_OUT');

-- NHÂN KHẨU (đủ 4 trạng thái; thông tin hư cấu; trẻ em có thể không có CCCD) --
insert into resident (resident_id, household_id, full_name, date_of_birth, gender, id_number, phone_number, relation_to_owner, resident_status) values
(101, 101, 'Nguyễn Văn An',   '1985-04-12', 'MALE',   '001000000101', '0900000101', 'Chủ hộ',         'PERMANENT'),
(102, 101, 'Trần Thị Bình',   '1988-09-25', 'FEMALE', '001000000102', '0900000102', 'Vợ',             'PERMANENT'),
(103, 102, 'Lê Hoàng Cường',  '1990-01-30', 'MALE',   '001000000103', '0900000103', 'Chủ hộ',         'ABSENT'),
(104, 103, 'Phạm Thu Dung',   '1992-07-08', 'FEMALE', '001000000104', '0900000104', 'Chủ hộ',         'PERMANENT'),
(105, 103, 'Hoàng Minh Đức',  '2003-11-19', 'MALE',   '001000000105', '0900000105', 'Người thuê trọ', 'TEMPORARY'),
(106, 104, 'Vũ Quốc Hùng',    '1978-03-03', 'MALE',   '001000000106', '0900000106', 'Chủ hộ',         'PERMANENT'),
(107, 105, 'Đỗ Thị Lan',      '1982-12-15', 'FEMALE', '001000000107', '0900000107', 'Chủ hộ',         'MOVED_OUT'),
-- thêm mới (file 08)
(108, 106, 'Ngô Thanh Hải', '1980-05-21', 'MALE', '001000000108', '0900000108', 'Chủ hộ', 'PERMANENT'),
(109, 106, 'Bùi Thị Hạnh', '1983-08-14', 'FEMALE', '001000000109', '0900000109', 'Vợ', 'PERMANENT'),
(110, 106, 'Ngô Gia Huy', '2014-02-03', 'MALE', null, null, 'Con', 'PERMANENT'),
(111, 107, 'Đặng Văn Khoa', '1991-10-10', 'MALE', '001000000111', '0900000111', 'Chủ hộ', 'PERMANENT'),
(112, 108, 'Trịnh Thị Mai', '1975-12-01', 'FEMALE', '001000000112', '0900000112', 'Chủ hộ', 'PERMANENT'),
(113, 108, 'Lý Văn Nam', '1973-06-17', 'MALE', '001000000113', '0900000113', 'Chồng', 'ABSENT'),
(114, 109, 'Phan Quốc Bảo', '1995-03-29', 'MALE', '001000000114', '0900000114', 'Chủ hộ', 'PERMANENT'),
(115, 110, 'Hồ Thị Ngọc', '1987-07-07', 'FEMALE', '001000000115', '0900000115', 'Chủ hộ', 'PERMANENT'),
(116, 110, 'Hồ Minh Khang', '2010-09-15', 'MALE', null, null, 'Con', 'PERMANENT'),
(117, 111, 'Dương Văn Phúc', '1968-01-25', 'MALE', '001000000117', '0900000117', 'Chủ hộ', 'PERMANENT'),
(118, 111, 'Mai Thị Quyên', '1970-04-04', 'FEMALE', '001000000118', '0900000118', 'Vợ', 'PERMANENT'),
(119, 111, 'Dương Thu Trang', '1998-11-30', 'FEMALE', '001000000119', '0900000119', 'Con', 'ABSENT'),
(120, 112, 'Tạ Minh Sơn', '1989-02-18', 'MALE', '001000000120', '0900000120', 'Chủ hộ', 'PERMANENT'),
(121, 113, 'Châu Ngọc Thảo', '1993-05-09', 'FEMALE', '001000000121', '0900000121', 'Chủ hộ', 'PERMANENT'),
(122, 113, 'Lâm Văn Tài', '2001-08-22', 'MALE', '001000000122', '0900000122', 'Người thuê trọ', 'TEMPORARY'),
(123, 114, 'Kiều Văn Thắng', '1984-12-12', 'MALE', '001000000123', '0900000123', 'Chủ hộ', 'PERMANENT'),
(124, 115, 'Đinh Thị Uyên', '1979-03-03', 'FEMALE', '001000000124', '0900000124', 'Chủ hộ', 'PERMANENT'),
(125, 115, 'Đinh Văn Việt', '1950-06-06', 'MALE', '001000000125', '0900000125', 'Bố', 'PERMANENT'),
(126, 116, 'Lương Hoài Xuân', '1996-01-01', 'FEMALE', '001000000126', '0900000126', 'Chủ hộ', 'PERMANENT'),
(127, 117, 'Quách Văn Yên', '1986-09-09', 'MALE', '001000000127', '0900000127', 'Chủ hộ', 'PERMANENT'),
(128, 117, 'Quách Thị Hà', '2004-04-20', 'FEMALE', '001000000128', '0900000128', 'Em gái', 'TEMPORARY'),
(129, 118, 'Từ Minh Tuấn', '1977-11-11', 'MALE', '001000000129', '0900000129', 'Chủ hộ', 'PERMANENT'),
(130, 119, 'Cao Thị Hoa', '1990-02-28', 'FEMALE', '001000000130', '0900000130', 'Chủ hộ', 'PERMANENT'),
(131, 120, 'Võ Đình Long', '1982-07-19', 'MALE', '001000000131', '0900000131', 'Chủ hộ', 'PERMANENT'),
(132, 121, 'Trương Gia Bảo', '1965-10-05', 'MALE', '001000000132', '0900000132', 'Chủ hộ', 'PERMANENT'),
(133, 121, 'Trương Mỹ Linh', '1999-12-24', 'FEMALE', '001000000133', '0900000133', 'Con', 'MOVED_OUT'),
(134, 122, 'La Thị Kim', '1981-01-13', 'FEMALE', '001000000134', '0900000134', 'Chủ hộ', 'PERMANENT'),
(135, 123, 'Văn Đức Toàn', '1994-06-26', 'MALE', '001000000135', '0900000135', 'Chủ hộ', 'PERMANENT'),
(136, 124, 'Mạc Thị Sen', '1976-08-08', 'FEMALE', '001000000136', '0900000136', 'Chủ hộ', 'PERMANENT'),
(137, 124, 'Nông Văn Tú', '2002-03-14', 'MALE', '001000000137', '0900000137', 'Người làm thuê', 'TEMPORARY'),
(138, 125, 'Thân Văn Lợi', '1988-05-05', 'MALE', '001000000138', '0900000138', 'Chủ hộ', 'PERMANENT'),
(139, 126, 'Hà Văn Nghĩa', '1985-09-30', 'MALE', '001000000139', '0900000139', 'Chủ hộ', 'MOVED_OUT'),
(140, 127, 'Khúc Thị Oanh', '1979-11-02', 'FEMALE', '001000000140', '0900000140', 'Chủ hộ', 'MOVED_OUT'),
(141, 128, 'Âu Minh Quân', '1992-04-16', 'MALE', '001000000141', '0900000141', 'Chủ hộ', 'MOVED_OUT'),
(142, 129, 'Giang Thị Rạng', '1974-07-27', 'FEMALE', '001000000142', '0900000142', 'Chủ hộ', 'MOVED_OUT');

-- BIẾN ĐỔI NHÂN KHẨU (khớp trạng thái ở trên) --
insert into resident_change_log (resident_log_id, resident_id, change_type, from_date, to_date, note) values
(101, 101, 'CHUYEN_DEN', '2025-02-10', null,         'Nhận nhà'),
(102, 102, 'TAM_VANG',   '2026-03-01', '2026-03-20', 'Về quê'),
(103, 103, 'TAM_VANG',   @ky_truoc,    null,         'Đi công tác'),
(104, 105, 'TAM_TRU',    '2026-02-01', null,         'Thuê trọ đi học'),
(105, 106, 'CHUYEN_DEN', '2025-08-20', null,         'Nhận nhà'),
(106, 107, 'CHUYEN_DI',  '2026-06-30', null,         'Chuyển nơi ở'),
-- thêm mới (file 08)
(107, 108, 'CHUYEN_DEN', '2025-01-20', null, 'Nhận nhà'),
(108, 111, 'CHUYEN_DEN', '2026-02-01', null, 'Nhận nhà'),
(109, 112, 'CHUYEN_DEN', '2025-03-05', null, 'Nhận nhà'),
(110, 114, 'CHUYEN_DEN', '2025-04-12', null, 'Nhận nhà'),
(111, 117, 'CHUYEN_DEN', '2025-01-08', null, 'Nhận nhà'),
(112, 120, 'CHUYEN_DEN', '2025-07-15', null, 'Nhận nhà'),
(113, 123, 'CHUYEN_DEN', '2025-10-20', null, 'Nhận nhà'),
(114, 126, 'CHUYEN_DEN', '2026-01-10', null, 'Nhận nhà'),
(115, 129, 'CHUYEN_DEN', '2025-02-22', null, 'Nhận nhà'),
(116, 131, 'CHUYEN_DEN', '2026-04-18', null, 'Nhận nhà'),
(117, 132, 'CHUYEN_DEN', '2025-06-30', null, 'Nhận nhà'),
(118, 135, 'CHUYEN_DEN', '2026-05-05', null, 'Nhận nhà'),
(119, 138, 'CHUYEN_DEN', '2026-06-01', null, 'Nhận nhà'),
(120, 113, 'TAM_VANG', @ky_truoc - INTERVAL 1 MONTH, null, 'Đi làm việc ở nước ngoài'),
(121, 119, 'TAM_VANG', @ky_nay, LAST_DAY(@ky_nay + INTERVAL 2 MONTH), 'Đi học xa'),
(122, 115, 'TAM_VANG', '2026-04-01', '2026-04-15', 'Về quê'),
(123, 118, 'TAM_VANG', '2026-07-10', '2026-08-10', 'Chăm người nhà ốm'),
(124, 125, 'TAM_VANG', '2026-02-01', '2026-02-20', 'Nghỉ Tết ở quê'),
(125, 122, 'TAM_TRU', '2026-03-01', null, 'Thuê trọ đi làm'),
(126, 128, 'TAM_TRU', '2026-09-01', '2027-06-30', 'Ở nhờ đi học'),
(127, 137, 'TAM_TRU', '2026-06-15', null, 'Làm thuê tại kiot'),
(128, 133, 'TAM_TRU', '2025-07-01', '2026-06-30', 'Về ở cùng chồng'),
(129, 139, 'CHUYEN_DEN', '2025-01-15', null, 'Nhận nhà'),
(130, 139, 'CHUYEN_DI', '2025-12-31', null, 'Bán căn hộ'),
(131, 140, 'CHUYEN_DI', LAST_DAY(@ky_truoc - INTERVAL 1 MONTH), null, 'Chuyển nơi ở'),
(132, 141, 'CHUYEN_DI', '2026-08-31', null, 'Hết hợp đồng thuê'),
(133, 142, 'CHUYEN_DI', '2026-04-30', null, 'Dừng kinh doanh kiot');

-- XE --
insert into vehicle (vehicle_id, household_id, plate_number, vehicle_type, brand, registered_date, vehicle_status) values
(101, 101, '29A1-00101', 'MOTORBIKE', 'Honda Vision',  '2025-02-15', 'ACTIVE'),
(102, 101, '29A1-00102', 'MOTORBIKE', 'Yamaha Sirius', '2025-02-15', 'ACTIVE'),
(103, 101, '30A-00103',  'CAR',       'Toyota Vios',   '2025-03-01', 'ACTIVE'),
(104, 103, '29B1-00104', 'MOTORBIKE', 'Honda Wave',    '2025-06-05', 'ACTIVE'),
(105, 104, '30A-00105',  'CAR',       'Mazda CX-5',    '2025-08-25', 'ACTIVE'),
(106, 105, '29C1-00106', 'MOTORBIKE', 'Honda Lead',    '2025-01-10', 'CANCELLED'),
-- thêm mới (file 08)
(107, 106, '29B1-20107', 'MOTORBIKE', 'Honda SH Mode', '2025-01-25', 'ACTIVE'),
(108, 106, '30E-20108', 'CAR', 'Kia Morning', '2025-02-01', 'ACTIVE'),
(109, 107, '29E1-20109', 'MOTORBIKE', 'Yamaha Exciter', '2026-02-03', 'ACTIVE'),
(110, 108, '29F1-20110', 'MOTORBIKE', 'Honda Air Blade', '2025-03-10', 'ACTIVE'),
(111, 108, '29F1-20111', 'MOTORBIKE', 'Honda Wave Alpha', '2025-03-10', 'ACTIVE'),
(112, 109, '29G1-20112', 'MOTORBIKE', 'Suzuki Raider', '2025-04-15', 'ACTIVE'),
(113, 110, '30F-20113', 'CAR', 'Hyundai Accent', '2025-05-05', 'ACTIVE'),
(114, 111, '30G-20114', 'CAR', 'Toyota Camry', '2025-01-10', 'ACTIVE'),
(115, 111, '29H1-20115', 'MOTORBIKE', 'Honda Lead', '2025-01-10', 'ACTIVE'),
(116, 111, '29H1-20116', 'MOTORBIKE', 'VinFast Klara', '2025-06-01', 'CANCELLED'),
(117, 112, '29K1-20117', 'MOTORBIKE', 'Yamaha Janus', '2025-07-20', 'ACTIVE'),
(118, 113, '29L1-20118', 'MOTORBIKE', 'Honda Vision', '2025-09-05', 'ACTIVE'),
(119, 113, '29L1-20119', 'MOTORBIKE', 'Honda Future', '2026-03-05', 'ACTIVE'),
(120, 114, '30H-20120', 'CAR', 'Mitsubishi Xpander', '2025-10-25', 'ACTIVE'),
(121, 115, '29M1-20121', 'MOTORBIKE', 'Piaggio Liberty', '2025-11-10', 'ACTIVE'),
(122, 116, '29N1-20122', 'MOTORBIKE', 'Honda Vario', '2026-01-15', 'ACTIVE'),
(123, 118, '30K-20123', 'CAR', 'Ford Ranger', '2025-03-01', 'ACTIVE'),
(124, 118, '30K-20124', 'CAR', 'VinFast VF 8', '2025-12-01', 'ACTIVE'),
(125, 118, '29P1-20125', 'MOTORBIKE', 'Honda SH 160i', '2025-03-01', 'ACTIVE'),
(126, 119, '29S1-20126', 'MOTORBIKE', 'Yamaha Grande', '2026-03-05', 'ACTIVE'),
(127, 120, '30L-20127', 'CAR', 'Honda City', '2026-04-20', 'ACTIVE'),
(128, 121, '30M-20128', 'CAR', 'Mercedes GLC 300', '2025-07-02', 'ACTIVE'),
(129, 121, '30M-20129', 'CAR', 'Lexus RX 350', '2025-07-02', 'ACTIVE'),
(130, 122, '29T1-20130', 'MOTORBIKE', 'Honda Wave RSX', '2025-08-10', 'ACTIVE'),
(131, 124, '29U1-20131', 'MOTORBIKE', 'Honda Winner X', '2025-03-20', 'ACTIVE'),
(132, 124, '29U1-20132', 'MOTORBIKE', 'Yamaha Sirius', '2025-03-20', 'ACTIVE'),
(133, 126, '29V1-20133', 'MOTORBIKE', 'Honda Vision', '2025-01-20', 'CANCELLED'),
(134, 127, '30N-20134', 'CAR', 'Toyota Innova', '2025-04-05', 'CANCELLED'),
(135, 128, '29X1-20135', 'MOTORBIKE', 'Yamaha NVX', '2025-05-15', 'CANCELLED'),
(136, 129, '29Y1-20136', 'MOTORBIKE', 'Honda Wave', '2025-03-05', 'CANCELLED');

-- CÔNG NỢ
-- Tháng này vẫn chưa có khoản bắt buộc nào, để demo nút sinh công nợ hàng loạt. --
insert into charge (charge_id, household_id, fee_id, period, amount_due, due_date, created_at, created_by) values
(101, 101, 101, @ky_truoc, 420000,  @ky_truoc + INTERVAL 14 DAY, @ky_truoc, @admin_id), -- 70 m2 x 6.000: nộp đủ
(102, 101, 103, @ky_truoc, 1340000, @ky_truoc + INTERVAL 14 DAY, @ky_truoc, @admin_id), -- 2 xe máy + 1 ô tô: còn nợ 340.000
(103, 102, 101, @ky_truoc, 513000,  @ky_truoc + INTERVAL 14 DAY, @ky_truoc, @admin_id), -- 85,5 m2 x 6.000: quá hạn, chưa nộp
(104, 103, 102, @ky_truoc, 420000,  @ky_truoc + INTERVAL 14 DAY, @ky_truoc, @admin_id), -- 60 m2 x 7.000: nộp đủ, 2 lần
(105, 104, 102, @ky_truoc, 1260000, @ky_truoc + INTERVAL 14 DAY, @ky_truoc, @admin_id), -- 180 m2 x 7.000: nộp đủ
(106, 101, 104, @ky_nay,   650000,  LAST_DAY(@ky_nay),           @ky_nay,   @admin_id), -- tiền điện: chưa nộp, còn hạn
(107, 102, 107, @ky_nay,   200000,  null,                        @ky_nay,   @admin_id), -- đóng góp tự nguyện: đã nộp
-- thêm mới (file 08)
(108, 106, 101, @ky_truoc, 432000, @ky_truoc + INTERVAL 14 DAY, @ky_truoc, @admin_id), -- 72.00 m2 x 6.000: nộp đủ
(109, 106, 103, @ky_truoc, 1270000, @ky_truoc + INTERVAL 14 DAY, @ky_truoc, @admin_id), -- 1 xe máy + 1 ô tô: nộp đủ
(110, 108, 102, @ky_truoc, 630000, @ky_truoc + INTERVAL 14 DAY, @ky_truoc, @admin_id), -- 90.00 m2 x 7.000: quá hạn, chưa nộp
(111, 108, 103, @ky_truoc, 140000, @ky_truoc + INTERVAL 14 DAY, @ky_truoc, @admin_id), -- 2 xe máy: còn nợ 70.000
(112, 111, 101, @ky_truoc, 600000, @ky_truoc + INTERVAL 14 DAY, @ky_truoc, @admin_id), -- 100 m2 x 6.000: nộp đủ
(113, 111, 102, @ky_truoc, 700000, @ky_truoc + INTERVAL 14 DAY, @ky_truoc, @admin_id), -- 100 m2 x 7.000: nộp đủ
(114, 111, 103, @ky_truoc, 1270000, @ky_truoc + INTERVAL 14 DAY, @ky_truoc, @admin_id), -- 1 xe máy + 1 ô tô (1 xe đã hủy): nộp đủ
(115, 113, 101, @ky_truoc, 432000, @ky_truoc + INTERVAL 14 DAY, @ky_truoc, @admin_id), -- 72 m2 x 6.000: nộp đủ, 2 lần
(116, 113, 108, @ky_truoc, 30000, @ky_truoc + INTERVAL 14 DAY, @ky_truoc, @admin_id), -- vệ sinh 30.000: nộp đủ
(117, 118, 101, @ky_truoc, 660000, @ky_truoc + INTERVAL 14 DAY, @ky_truoc, @admin_id), -- 110 m2 x 6.000: nộp đủ
(118, 118, 103, @ky_truoc, 2470000, @ky_truoc + INTERVAL 14 DAY, @ky_truoc, @admin_id), -- 1 xe máy + 2 ô tô: còn nợ
(119, 121, 102, @ky_truoc, 1400000, @ky_truoc + INTERVAL 14 DAY, @ky_truoc, @admin_id), -- 200 m2 x 7.000: nộp đủ
(120, 121, 103, @ky_truoc, 2400000, @ky_truoc + INTERVAL 14 DAY, @ky_truoc, @admin_id), -- 2 ô tô: nộp đủ
(121, 124, 101, @ky_truoc, 210000, @ky_truoc + INTERVAL 14 DAY, @ky_truoc, @admin_id), -- kiot 35 m2 x 6.000: quá hạn, chưa nộp
(122, 124, 109, @ky_truoc, 25000, @ky_truoc + INTERVAL 14 DAY, @ky_truoc, @admin_id), -- bảo hiểm cháy nổ: nộp đủ
(123, 122, 101, @ky_truoc, 570000, @ky_truoc + INTERVAL 14 DAY, @ky_truoc, @admin_id), -- tầng đế 95 m2 x 6.000: nộp đủ
(124, 110, 101, @ky_truoc - INTERVAL 1 MONTH, 480000, @ky_truoc - INTERVAL 1 MONTH + INTERVAL 14 DAY, @ky_truoc - INTERVAL 1 MONTH, @admin_id), -- 80 m2 x 6.000: nộp đủ
(125, 110, 103, @ky_truoc - INTERVAL 1 MONTH, 1200000, @ky_truoc - INTERVAL 1 MONTH + INTERVAL 14 DAY, @ky_truoc - INTERVAL 1 MONTH, @admin_id), -- 1 ô tô: nộp đủ
(126, 127, 101, @ky_truoc - INTERVAL 1 MONTH, 540000, @ky_truoc - INTERVAL 1 MONTH + INTERVAL 14 DAY, @ky_truoc - INTERVAL 1 MONTH, @admin_id), -- hộ đã chuyển đi, còn nợ
(127, 127, 103, @ky_truoc - INTERVAL 1 MONTH, 1200000, @ky_truoc - INTERVAL 1 MONTH + INTERVAL 14 DAY, @ky_truoc - INTERVAL 1 MONTH, @admin_id), -- hộ đã chuyển đi, còn nợ 600.000
(128, 114, 102, @ky_truoc - INTERVAL 1 MONTH, 616000, @ky_truoc - INTERVAL 1 MONTH + INTERVAL 14 DAY, @ky_truoc - INTERVAL 1 MONTH, @admin_id), -- 88 m2 x 7.000: nộp đủ
(129, 106, 104, @ky_nay, 820000, LAST_DAY(@ky_nay), @ky_nay, @admin_id), -- tiền điện: đã nộp
(130, 106, 105, @ky_nay, 165000, LAST_DAY(@ky_nay), @ky_nay, @admin_id), -- tiền nước: chưa nộp, còn hạn
(131, 111, 104, @ky_nay, 1150000, LAST_DAY(@ky_nay), @ky_nay, @admin_id), -- tiền điện: chưa nộp, còn hạn
(132, 111, 106, @ky_nay, 250000, LAST_DAY(@ky_nay), @ky_nay, @admin_id), -- internet: đã nộp
(133, 118, 118, @ky_nay, 180000, LAST_DAY(@ky_nay), @ky_nay, @admin_id), -- truyền hình cáp: chưa nộp
(134, 121, 119, @ky_nay, 320000, LAST_DAY(@ky_nay), @ky_nay, @admin_id), -- tiền gas: đã nộp
(135, 113, 105, @ky_nay, 140000, LAST_DAY(@ky_nay), @ky_nay, @admin_id), -- tiền nước: chưa nộp
(136, 106, 107, @ky_nay, 100000, null, @ky_nay, @admin_id), -- quỹ vì người nghèo
(137, 111, 121, @ky_nay, 200000, null, @ky_nay, @admin_id), -- quỹ biển đảo
(138, 121, 126, @ky_nay, 500000, null, @ky_nay, @admin_id), -- quỹ khuyến học
(139, 118, 107, @ky_truoc, 150000, null, @ky_truoc, @admin_id), -- quỹ vì người nghèo kỳ trước
(140, 124, 122, @ky_truoc, 50000, null, @ky_truoc, @admin_id), -- quỹ tổ dân phố kỳ trước
(141, 122, 135, '2026-09-01', 100000, null, '2026-09-01', @admin_id), -- Trung thu 2026
(142, 110, 134, '2026-05-01', 50000, null, '2026-05-01', @admin_id), -- Tết thiếu nhi 2026
(143, 111, 116, '2026-05-01', 150000, '2026-05-31', '2026-05-01', @admin_id), -- nâng cấp PCCC, đơn giá 150.000
(144, 118, 114, '2026-03-01', 200000, '2026-03-31', '2026-03-01', @admin_id); -- chống thấm sân thượng

-- PHIẾU THU (số biên lai = PT + payment_id 8 chữ số, giống backend) --
insert into payment (payment_id, charge_id, amount, paid_at, method, receipt_no, collected_by, note) values
(101, 101, 420000,  @ky_truoc + INTERVAL '4 09:15' DAY_MINUTE,  'BANK_TRANSFER', 'PT00000101', @admin_id, null),
(102, 102, 1000000, @ky_truoc + INTERVAL '4 09:20' DAY_MINUTE,  'CASH',          'PT00000102', @admin_id, 'Nộp trước một phần'),
(103, 104, 200000,  @ky_truoc + INTERVAL '6 14:00' DAY_MINUTE,  'CASH',          'PT00000103', @admin_id, 'Nộp lần 1'),
(104, 104, 220000,  @ky_truoc + INTERVAL '11 16:30' DAY_MINUTE, 'CASH',          'PT00000104', @admin_id, 'Nộp lần 2'),
(105, 105, 1260000, @ky_truoc + INTERVAL '8 10:45' DAY_MINUTE,  'BANK_TRANSFER', 'PT00000105', @admin_id, null),
(106, 107, 200000,  NOW(),                                      'CASH',          'PT00000106', @admin_id, 'Ủng hộ quỹ'),
-- thêm mới (file 08)
(107, 108, 432000, @ky_truoc + INTERVAL '3 08:30' DAY_MINUTE, 'BANK_TRANSFER', 'PT00000107', @admin_id, null),
(108, 109, 1270000, @ky_truoc + INTERVAL '3 08:35' DAY_MINUTE, 'BANK_TRANSFER', 'PT00000108', @admin_id, null),
(109, 111, 70000, @ky_truoc + INTERVAL '9 17:10' DAY_MINUTE, 'CASH', 'PT00000109', @admin_id, 'Nộp trước 1 xe'),
(110, 112, 600000, @ky_truoc + INTERVAL '2 10:00' DAY_MINUTE, 'BANK_TRANSFER', 'PT00000110', @admin_id, null),
(111, 113, 700000, @ky_truoc + INTERVAL '2 10:05' DAY_MINUTE, 'BANK_TRANSFER', 'PT00000111', @admin_id, null),
(112, 114, 1270000, @ky_truoc + INTERVAL '2 10:10' DAY_MINUTE, 'BANK_TRANSFER', 'PT00000112', @admin_id, null),
(113, 115, 200000, @ky_truoc + INTERVAL '5 19:00' DAY_MINUTE, 'CASH', 'PT00000113', @admin_id, 'Nộp lần 1'),
(114, 115, 232000, @ky_truoc + INTERVAL '12 19:30' DAY_MINUTE, 'CASH', 'PT00000114', @admin_id, 'Nộp lần 2'),
(115, 116, 30000, @ky_truoc + INTERVAL '5 19:02' DAY_MINUTE, 'CASH', 'PT00000115', @admin_id, null),
(116, 117, 660000, @ky_truoc + INTERVAL '6 09:00' DAY_MINUTE, 'BANK_TRANSFER', 'PT00000116', @admin_id, null),
(117, 118, 1500000, @ky_truoc + INTERVAL '6 09:05' DAY_MINUTE, 'BANK_TRANSFER', 'PT00000117', @admin_id, 'Chuyển khoản một phần'),
(118, 119, 1400000, @ky_truoc + INTERVAL '1 15:20' DAY_MINUTE, 'BANK_TRANSFER', 'PT00000118', @admin_id, null),
(119, 120, 2400000, @ky_truoc + INTERVAL '1 15:25' DAY_MINUTE, 'BANK_TRANSFER', 'PT00000119', @admin_id, null),
(120, 122, 25000, @ky_truoc + INTERVAL '10 11:00' DAY_MINUTE, 'CASH', 'PT00000120', @admin_id, null),
(121, 123, 570000, @ky_truoc + INTERVAL '8 16:45' DAY_MINUTE, 'CASH', 'PT00000121', @admin_id, null),
(122, 124, 480000, @ky_truoc - INTERVAL 1 MONTH + INTERVAL '4 09:30' DAY_MINUTE, 'BANK_TRANSFER', 'PT00000122', @admin_id, null),
(123, 125, 1200000, @ky_truoc - INTERVAL 1 MONTH + INTERVAL '4 09:35' DAY_MINUTE, 'BANK_TRANSFER', 'PT00000123', @admin_id, null),
(124, 127, 600000, @ky_truoc - INTERVAL 1 MONTH + INTERVAL '7 14:00' DAY_MINUTE, 'CASH', 'PT00000124', @admin_id, 'Nộp một nửa'),
(125, 128, 616000, @ky_truoc - INTERVAL 1 MONTH + INTERVAL '11 18:20' DAY_MINUTE, 'CASH', 'PT00000125', @admin_id, null),
(126, 129, 820000, LEAST(@ky_nay + INTERVAL '1 08:00' DAY_MINUTE, NOW()), 'BANK_TRANSFER', 'PT00000126', @admin_id, null),
(127, 132, 250000, LEAST(@ky_nay + INTERVAL '2 20:15' DAY_MINUTE, NOW()), 'BANK_TRANSFER', 'PT00000127', @admin_id, null),
(128, 134, 320000, LEAST(@ky_nay + INTERVAL '1 10:30' DAY_MINUTE, NOW()), 'CASH', 'PT00000128', @admin_id, null),
(129, 136, 100000, LEAST(@ky_nay + INTERVAL '1 09:00' DAY_MINUTE, NOW()), 'CASH', 'PT00000129', @admin_id, 'Ủng hộ quỹ'),
(130, 137, 200000, LEAST(@ky_nay + INTERVAL '2 09:10' DAY_MINUTE, NOW()), 'CASH', 'PT00000130', @admin_id, 'Ủng hộ quỹ'),
(131, 138, 500000, LEAST(@ky_nay + INTERVAL '1 15:00' DAY_MINUTE, NOW()), 'BANK_TRANSFER', 'PT00000131', @admin_id, 'Ủng hộ quỹ khuyến học'),
(132, 139, 150000, @ky_truoc + INTERVAL '15 10:00' DAY_MINUTE, 'CASH', 'PT00000132', @admin_id, null),
(133, 140, 50000, @ky_truoc + INTERVAL '20 08:15' DAY_MINUTE, 'CASH', 'PT00000133', @admin_id, null),
(134, 141, 100000, '2026-09-10 18:00:00', 'CASH', 'PT00000134', @admin_id, null),
(135, 142, 50000, '2026-05-25 19:00:00', 'CASH', 'PT00000135', @admin_id, null),
(136, 143, 150000, '2026-05-12 09:00:00', 'BANK_TRANSFER', 'PT00000136', @admin_id, null),
(137, 144, 200000, '2026-03-15 10:00:00', 'BANK_TRANSFER', 'PT00000137', @admin_id, null);

COMMIT;
