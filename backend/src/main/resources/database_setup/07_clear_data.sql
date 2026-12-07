-- =====================================================================
-- XÓA TOÀN BỘ DỮ LIỆU, trừ tài khoản ADMIN. KHÔNG HOÀN TÁC ĐƯỢC.
-- Cấu trúc bảng giữ nguyên. Xóa xong có thể chạy lại 06_demo_data.sql.
-- =====================================================================
use project_ktpm;

SET @old_safe_updates = @@SQL_SAFE_UPDATES;
SET SQL_SAFE_UPDATES = 0; -- tránh bị Workbench chặn lệnh xóa hàng loạt

START TRANSACTION;

-- Xóa bảng con trước, bảng cha sau (where id > 0 luôn đúng, chỉ để khỏi bị hỏi xác nhận)
delete from payment where payment_id > 0;
delete from charge where charge_id > 0;
delete from fee_rate where fee_rate_id > 0;
delete from fee where fee_id > 0;
delete from vehicle where vehicle_id > 0;
delete from resident_change_log where resident_log_id > 0;

-- Xóa tài khoản cư dân, giữ tài khoản ADMIN (gỡ liên kết nhân khẩu nếu có)
delete from user_account where role = 'RESIDENT';
update user_account set resident_id = null where resident_id is not null;

delete from resident where resident_id > 0;
delete from household where household_id > 0;
delete from apartment where apartment_id > 0;

COMMIT;

SET SQL_SAFE_UPDATES = @old_safe_updates;
