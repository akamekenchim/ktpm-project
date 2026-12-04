#!/usr/bin/env bash
# Test luồng Vehicle qua API (kể cả việc hủy xe khi hộ chuyển đi).
#   ADMIN_USER=... ADMIN_PASS=... bash scripts/curl/vehicle.sh
# Chưa chạy với MySQL thật; mới chỉ kiểm tra cú pháp bằng bash -n.

. "$(dirname "$0")/_common.sh"
init_admin
echo "== Test Vehicle, hậu tố $S =="

make_household V1 60.00
H1=$H
make_household V2 70.00
H2=$H

P1="59A-$S"; P2="60B-$S"; P3="61C-$S"

# 01-05 Đăng ký xe
req POST /api/vehicles \
  "{\"householdId\":$H1,\"plateNumber\":\"$P1\",\"vehicleType\":\"MOTORBIKE\",\"brand\":\"Honda\",\"registeredDate\":\"2024-01-01\"}"
check    "01 đăng ký xe máy cho hộ đang ở" 201
contains "01 xe mới luôn ACTIVE" '"vehicleStatus":"ACTIVE"'
V1=$(field vehicleId)

req POST /api/vehicles "{\"householdId\":$H1,\"plateNumber\":\"$P2\",\"vehicleType\":\"CAR\"}"
check "02 đăng ký ô tô, không gửi brand và ngày" 201
V2=$(field vehicleId)

req POST /api/vehicles "{\"householdId\":$H2,\"plateNumber\":\"$P1\",\"vehicleType\":\"MOTORBIKE\"}"
check "03 trùng biển số xe đang ACTIVE" 409

req POST /api/vehicles "{\"householdId\":$H1,\"plateNumber\":\"X$S\",\"vehicleType\":\"BICYCLE\"}"
check "04 vehicleType = BICYCLE" 400

req POST /api/vehicles "{\"plateNumber\":\"X$S\",\"vehicleType\":\"CAR\"}"
check "05 thiếu householdId" 400

req POST /api/vehicles "{\"householdId\":999999,\"plateNumber\":\"X$S\",\"vehicleType\":\"CAR\"}"
check "05 hộ không tồn tại" 404

req POST /api/vehicles \
  "{\"householdId\":$H1,\"plateNumber\":\"X$S\",\"vehicleType\":\"CAR\",\"registeredDate\":\"2999-01-01\"}"
check "05 ngày đăng ký ở tương lai" 400

# 06-09 Tra cứu
req GET /api/vehicles/$V1;                 check "06 xem theo id" 200
req GET /api/vehicles/999999;              check "06 id không tồn tại" 404
req GET /api/vehicles/plate/$P1;           check "07 xem theo biển số" 200
req GET /api/vehicles/plate/KHONGCO$S;     check "07 biển số không tồn tại" 404

req GET /api/households/$H1/vehicles
check    "08 xe của hộ" 200
contains "08 có xe máy" "$P1"
contains "08 có ô tô" "$P2"
req GET "/api/households/$H1/vehicles?status=ACTIVE";    check "09 lọc ACTIVE" 200
req GET "/api/households/999999/vehicles";               check "09 hộ không tồn tại" 404

# 10 Sửa thông tin
req PATCH /api/vehicles/$V1 '{"brand":"Yamaha"}'
check    "10 sửa hãng xe" 200
contains "10 hãng mới" '"brand":"Yamaha"'
req PATCH /api/vehicles/$V1 "{\"brand\":\"$(printf 'b%.0s' $(seq 1 31))\"}"
check "10 hãng dài quá 30 ký tự" 400

# 11-13 Hủy xe
req POST /api/vehicles/$V2/cancel
check    "11 hủy xe" 200
contains "11 trạng thái CANCELLED" '"vehicleStatus":"CANCELLED"'
req POST /api/vehicles/$V2/cancel;         check "12 hủy lần hai" 409
req POST /api/vehicles/999999/cancel;      check "12 hủy xe không tồn tại" 404

req GET "/api/households/$H1/vehicles?status=CANCELLED"
contains "13 lọc CANCELLED thấy xe đã hủy" "$P2"

# 14 Đăng ký lại biển số đã hủy cho hộ khác: kích hoạt lại bản ghi cũ
req POST /api/vehicles "{\"householdId\":$H2,\"plateNumber\":\"$P2\",\"vehicleType\":\"CAR\"}"
check    "14 đăng ký lại biển số đã CANCELLED cho hộ khác" 201
contains "14 dùng lại đúng bản ghi cũ" "\"vehicleId\":$V2"
contains "14 chuyển sang hộ mới" "\"householdId\":$H2"
contains "14 ACTIVE trở lại" '"vehicleStatus":"ACTIVE"'

# 15 Không có API xóa
req DELETE /api/vehicles/$V1;              check "15 không có API xóa xe" 405

# 16-18 Hộ chuyển đi
req POST /api/vehicles "{\"householdId\":$H1,\"plateNumber\":\"$P3\",\"vehicleType\":\"MOTORBIKE\"}"
check "16 xe thứ ba của hộ 1" 201
TODAY=$(date +%Y-%m-%d)
req POST /api/households/$H1/move-out "{\"moveOutDate\":\"$TODAY\"}"
check "17 hộ 1 chuyển đi" 200
req GET "/api/households/$H1/vehicles?status=ACTIVE"
lacks "17 hộ chuyển đi thì không còn xe ACTIVE" '"vehicleStatus":"ACTIVE"'
req POST /api/vehicles "{\"householdId\":$H1,\"plateNumber\":\"N$S\",\"vehicleType\":\"CAR\"}"
check "18 đăng ký xe cho hộ đã chuyển đi" 409

# 19 Quyền
TOKEN_SAVE=$TOKEN; TOKEN=""
req GET /api/vehicles/$V1
check "19 không token" 401
TOKEN=$TOKEN_SAVE

summary
