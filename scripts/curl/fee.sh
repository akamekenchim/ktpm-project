#!/usr/bin/env bash
# Test luồng Fee + FeeRate qua API.
#   ADMIN_USER=... ADMIN_PASS=... bash scripts/curl/fee.sh
# Chưa chạy với MySQL thật; mới chỉ kiểm tra cú pháp bằng bash -n.

. "$(dirname "$0")/_common.sh"
init_admin
echo "== Test Fee + FeeRate, hậu tố $S =="

# 01-07 Tạo khoản thu và bảng ghép loại / cách tính
req POST /api/fees \
  "{\"feeName\":\"PDV$S\",\"feeCategory\":\"MANDATORY\",\"calcMethod\":\"PER_M2\",\"description\":\"Phi dich vu\",\"startDate\":\"2024-01-01\"}"
check    "01 tạo phí dịch vụ MANDATORY + PER_M2" 201
contains "01 khoản mới luôn ACTIVE" '"status":"ACTIVE"'
contains "01 created_by lấy từ token" "\"createdByUsername\":\"$ADMIN_USER\""
F1=$(field feeId)

req POST /api/fees \
  "{\"feeName\":\"GX$S\",\"feeCategory\":\"MANDATORY\",\"calcMethod\":\"PER_VEHICLE\",\"startDate\":\"2024-01-01\"}"
check "02 tạo phí gửi xe MANDATORY + PER_VEHICLE" 201
F2=$(field feeId)

req POST /api/fees \
  "{\"feeName\":\"QUY$S\",\"feeCategory\":\"VOLUNTARY\",\"calcMethod\":\"MANUAL\",\"startDate\":\"2024-01-01\"}"
check "03 tạo quỹ tự nguyện VOLUNTARY + MANUAL" 201
F3=$(field feeId)

req POST /api/fees \
  "{\"feeName\":\"DIEN$S\",\"feeCategory\":\"COLLECTION_ON_BEHALF\",\"calcMethod\":\"MANUAL\",\"startDate\":\"2024-01-01\"}"
check "04 tạo khoản thu hộ" 201

req POST /api/fees \
  "{\"feeName\":\"SAI$S\",\"feeCategory\":\"VOLUNTARY\",\"calcMethod\":\"PER_M2\",\"startDate\":\"2024-01-01\"}"
check "05 VOLUNTARY + PER_M2" 409

req POST /api/fees \
  "{\"feeName\":\"pdv$S\",\"feeCategory\":\"MANDATORY\",\"calcMethod\":\"PER_M2\",\"startDate\":\"2024-01-01\"}"
check "06 trùng tên (không phân biệt hoa thường)" 409

req POST /api/fees \
  "{\"feeName\":\"END$S\",\"feeCategory\":\"MANDATORY\",\"calcMethod\":\"FIXED\",\"startDate\":\"2024-06-01\",\"endDate\":\"2024-01-01\"}"
check "07 endDate trước startDate" 409

req POST /api/fees '{"feeName":"","feeCategory":"MANDATORY","calcMethod":"FIXED"}'
check "07 thiếu tên và ngày bắt đầu" 400

# 08-10 Tra cứu
req GET /api/fees/$F1;                     check "08 xem theo id" 200
req GET /api/fees/999999;                  check "08 khoản không tồn tại" 404
req GET "/api/fees?name=pdv$S"
check    "09 tìm theo tên (không phân biệt hoa thường)" 200
contains "09 có khoản vừa tạo" "PDV$S"
req GET "/api/fees?category=VOLUNTARY&status=ACTIVE"
check    "10 lọc theo loại và trạng thái" 200
contains "10 có quỹ tự nguyện" "QUY$S"

# 11-13 Đơn giá
req POST /api/fees/$F1/rates '{"appliesTo":"ALL","amount":7000,"effectiveFrom":"2024-01-01"}'
check "11 thêm đơn giá phí dịch vụ 7.000/m2" 201

req POST /api/fees/$F2/rates '{"appliesTo":"MOTORBIKE","amount":70000,"effectiveFrom":"2024-01-01"}'
check "12 rate xe máy 70.000 từ 2024-01-01" 201
req POST /api/fees/$F2/rates '{"appliesTo":"MOTORBIKE","amount":80000,"effectiveFrom":"2025-01-01"}'
check "12 rate xe máy 80.000 từ 2025-01-01" 201
req GET /api/fees/$F2/rates
check    "12 lịch sử đơn giá" 200
contains "12 rate cũ được đóng ngày 2024-12-31" '"effectiveTo":"2024-12-31"'
contains "12 có đơn giá mới 80.000" '"amount":80000'

req POST /api/fees/$F2/rates '{"appliesTo":"MOTORBIKE","amount":1,"effectiveFrom":"2024-06-01"}'
check "13 rate mới bắt đầu trước rate đang mở" 409
req POST /api/fees/$F2/rates '{"appliesTo":"CAR","amount":1200000,"effectiveFrom":"2024-01-01"}'
check "13 rate ô tô cho khoản PER_VEHICLE" 201
req POST /api/fees/$F1/rates '{"appliesTo":"CAR","amount":1,"effectiveFrom":"2024-01-01"}'
check "14 rate CAR cho khoản PER_M2" 409
req POST /api/fees/$F2/rates '{"appliesTo":"ALL","amount":1,"effectiveFrom":"2024-01-01"}'
check "14 rate ALL cho khoản PER_VEHICLE" 409
req POST /api/fees/$F3/rates '{"appliesTo":"ALL","amount":1,"effectiveFrom":"2024-01-01"}'
check "15 rate cho khoản MANUAL" 409
req POST /api/fees/$F1/rates '{"appliesTo":"ALL","amount":-1,"effectiveFrom":"2025-01-01"}'
check "16 đơn giá âm" 400
req POST /api/fees/$F1/rates '{"appliesTo":"ALL","effectiveFrom":"2025-01-01"}'
check "16 thiếu amount" 400
req POST /api/fees/999999/rates '{"appliesTo":"ALL","amount":1,"effectiveFrom":"2025-01-01"}'
check "16 khoản không tồn tại" 404
req GET /api/fees/999999/rates;            check "16 xem rate của khoản không tồn tại" 404

# 17-19 Sửa
req PATCH /api/fees/$F1 '{"description":"Mo ta moi","endDate":"2030-12-31"}'
check    "17 sửa mô tả và ngày kết thúc" 200
contains "17 mô tả mới" '"description":"Mo ta moi"'
req PATCH /api/fees/$F1 '{"endDate":"2023-01-01"}'
check "18 endDate trước startDate" 409
req PATCH /api/fees/$F1 "{\"feeName\":\"QUY$S\"}"
check "18 đổi tên thành tên của khoản khác" 409
req PATCH /api/fees/$F1 "{\"feeName\":\"PDV$S\"}"
check "18 đổi tên thành chính tên mình" 200
req PATCH /api/fees/999999 '{"description":"x"}'
check "19 sửa khoản không tồn tại" 404

# 20-22 Đóng khoản
req POST /api/fees/$F3/close
check    "20 đóng khoản thu" 200
contains "20 trạng thái CLOSED" '"status":"CLOSED"'
req POST /api/fees/$F3/close;              check "21 đóng lần hai" 409
req POST /api/fees/999999/close;           check "21 đóng khoản không tồn tại" 404
req POST /api/fees/$F3/rates '{"appliesTo":"ALL","amount":1,"effectiveFrom":"2024-01-01"}'
check "22 thêm rate cho khoản đã đóng" 409

# 23 Không có API xóa
req DELETE /api/fees/$F1;                  check "23 không có API xóa khoản thu" 405

# 24 Quyền
TOKEN_SAVE=$TOKEN; TOKEN=""
req GET /api/fees
check "24 không token" 401
TOKEN=$TOKEN_SAVE

summary
