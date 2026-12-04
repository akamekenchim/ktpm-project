#!/usr/bin/env bash
# Test luồng Charge qua API: sinh theo kỳ, làm tròn, gửi xe, chạy lại không trùng, nhập tay, sửa.
#   ADMIN_USER=... ADMIN_PASS=... bash scripts/curl/charge.sh
# Chưa chạy với MySQL thật; mới chỉ kiểm tra cú pháp bằng bash -n.
#
# Lưu ý: lệnh sinh charge chạy cho MỌI hộ đang ở trong CSDL, nên các khoản thu tạo ở đây (tên có hậu tố $S)
# cũng sinh charge cho các hộ có sẵn. Script chỉ kiểm tra charge của các hộ do chính nó tạo.

. "$(dirname "$0")/_common.sh"
init_admin
echo "== Test Charge, hậu tố $S =="

PERIOD="2024-06-01"

# Chuẩn bị: hộ 1 (60 m2, 2 xe máy + 1 ô tô), hộ 2 (75,5 m2, không có xe)
make_household C1 60.00
H1=$H
make_household C2 75.50
H2=$H

for plate in "M1-$S" "M2-$S"; do
  req POST /api/vehicles "{\"householdId\":$H1,\"plateNumber\":\"$plate\",\"vehicleType\":\"MOTORBIKE\"}"
  check "00 đăng ký xe máy $plate" 201
done
req POST /api/vehicles "{\"householdId\":$H1,\"plateNumber\":\"C1-$S\",\"vehicleType\":\"CAR\"}"
check "00 đăng ký ô tô" 201

# Khoản thu: phí dịch vụ 7.000/m2, phí gửi xe 70.000 / 1.200.000, một khoản thiếu đơn giá, khoản nhập tay
make_fee "PDV$S" MANDATORY PER_M2;          F_PDV=$FEE
req POST /api/fees/$F_PDV/rates '{"appliesTo":"ALL","amount":7000,"effectiveFrom":"2024-01-01"}'
check "00 đơn giá phí dịch vụ" 201

make_fee "GX$S" MANDATORY PER_VEHICLE;      F_GX=$FEE
req POST /api/fees/$F_GX/rates '{"appliesTo":"MOTORBIKE","amount":70000,"effectiveFrom":"2024-01-01"}'
check "00 đơn giá xe máy" 201
req POST /api/fees/$F_GX/rates '{"appliesTo":"CAR","amount":1200000,"effectiveFrom":"2024-01-01"}'
check "00 đơn giá ô tô" 201

make_fee "THIEU$S" MANDATORY PER_M2;        F_THIEU=$FEE   # cố ý không thêm đơn giá
make_fee "DIEN$S" COLLECTION_ON_BEHALF MANUAL; F_DIEN=$FEE
make_fee "QUY$S" VOLUNTARY MANUAL;          F_QUY=$FEE

# 01-06 Sinh charge
req POST /api/charges/generate "{\"period\":\"$PERIOD\",\"dueDate\":\"2024-06-15\"}"
check    "01 sinh charge kỳ 2024-06" 200
contains "01 khoản thiếu đơn giá nằm trong skippedFees" "THIEU$S"

req GET /api/households/$H1/charges
check    "02 charge của hộ 1" 200
contains "02 phí dịch vụ 60 m2 x 7.000 = 420.000" '"amountDue":420000'
contains "02 gửi xe 2 xe máy + 1 ô tô = 1.340.000" '"amountDue":1340000'
lacks    "02 khoản thiếu đơn giá không có charge" "THIEU$S"

req GET /api/households/$H2/charges
check    "03 charge của hộ 2" 200
contains "03 phí dịch vụ 75,5 m2 x 7.000 = 528.500" '"amountDue":528500'
lacks    "03 hộ không có xe thì không có charge gửi xe" "GX$S"

req POST /api/charges/generate "{\"period\":\"$PERIOD\",\"dueDate\":\"2024-06-15\"}"
check    "04 sinh lại cùng kỳ" 200
contains "04 lần hai không tạo thêm" '"created":0'

req POST /api/charges/generate '{"period":"2024-06-15"}'
check "05 period không phải ngày 1" 400
req POST /api/charges/generate '{}'
check "05 thiếu period" 400
req POST /api/charges/generate '{"period":"2024-06-01","dueDate":"2024-05-01"}'
check "06 dueDate trước period" 409

# 07-12 Nhập tay
req POST /api/charges \
  "{\"householdId\":$H1,\"feeId\":$F_DIEN,\"period\":\"$PERIOD\",\"amountDue\":350000,\"dueDate\":\"2024-06-20\"}"
check "07 nhập tay tiền điện" 201
CH_DIEN=$(field chargeId)
req POST /api/charges \
  "{\"householdId\":$H1,\"feeId\":$F_DIEN,\"period\":\"$PERIOD\",\"amountDue\":1}"
check "08 nhập tay trùng hộ, khoản, kỳ" 409
req POST /api/charges \
  "{\"householdId\":$H1,\"feeId\":$F_PDV,\"period\":\"$PERIOD\",\"amountDue\":1}"
check "09 nhập tay cho khoản không phải MANUAL" 409
req POST /api/charges \
  "{\"householdId\":$H1,\"feeId\":$F_QUY,\"period\":\"2024-06-10\",\"amountDue\":1}"
check "10 nhập tay với period không phải ngày 1" 400
req POST /api/charges \
  "{\"householdId\":$H1,\"feeId\":$F_QUY,\"period\":\"$PERIOD\",\"amountDue\":-5}"
check "10 số tiền âm" 400
req POST /api/charges \
  "{\"householdId\":999999,\"feeId\":$F_QUY,\"period\":\"$PERIOD\",\"amountDue\":1}"
check "11 hộ không tồn tại" 404
req POST /api/charges \
  "{\"householdId\":$H1,\"feeId\":999999,\"period\":\"$PERIOD\",\"amountDue\":1}"
check "11 khoản thu không tồn tại" 404
req POST /api/charges \
  "{\"householdId\":$H1,\"feeId\":$F_QUY,\"period\":\"2023-01-01\",\"amountDue\":1}"
check "12 hộ chưa ở trong kỳ (trước ngày chuyển đến)" 409
req POST /api/charges \
  "{\"householdId\":$H2,\"feeId\":$F_QUY,\"period\":\"$PERIOD\",\"amountDue\":200000,\"dueDate\":\"2024-05-01\"}"
check "12 dueDate trước period" 409
req POST /api/charges \
  "{\"householdId\":$H2,\"feeId\":$F_QUY,\"period\":\"$PERIOD\",\"amountDue\":200000}"
check "12 khoản tự nguyện: tạo charge khi hộ đóng" 201

# 13-16 Sửa
req PATCH /api/charges/$CH_DIEN '{"amountDue":360000,"dueDate":"2024-06-25"}'
check    "13 sửa charge chưa có payment" 200
contains "13 số tiền mới" '"amountDue":360000'
req PATCH /api/charges/$CH_DIEN '{"amountDue":-1}'
check "14 số tiền âm" 400
req PATCH /api/charges/999999 '{"amountDue":1}'
check "14 charge không tồn tại" 404

req POST /api/payments "{\"chargeId\":$CH_DIEN,\"amount\":100000,\"method\":\"CASH\"}"
check "15 nộp một phần để khóa charge" 201
req PATCH /api/charges/$CH_DIEN '{"amountDue":500000}'
check "16 sửa charge đã có payment" 409

# 17-20 Truy vấn
req GET "/api/charges?period=$PERIOD"
check    "17 charge theo kỳ" 200
contains "17 có charge của hộ 1" "\"householdId\":$H1"
req GET "/api/charges?period=2024-06-15"
check "17 kỳ không phải ngày 1" 400
req GET "/api/charges"
check "17 thiếu period" 400
req GET "/api/charges/unpaid?period=$PERIOD"
check    "18 charge chưa đóng đủ" 200
contains "18 charge điện còn nợ" "\"chargeId\":$CH_DIEN"
req GET "/api/charges/unpaid?period=2024-06-15"
check "18 kỳ sai" 400
req GET /api/charges/overdue
check    "19 charge quá hạn" 200
contains "19 hạn 2024-06-25 đã qua nên charge điện quá hạn" "\"chargeId\":$CH_DIEN"
req GET /api/households/999999/charges
check "20 hộ không tồn tại" 404

# 21 Không có API xóa; quyền
req DELETE /api/charges/$CH_DIEN;          check "21 không có API xóa charge" 405
TOKEN_SAVE=$TOKEN; TOKEN=""
req GET "/api/charges?period=$PERIOD"
check "21 không token" 401
TOKEN=$TOKEN_SAVE

summary
