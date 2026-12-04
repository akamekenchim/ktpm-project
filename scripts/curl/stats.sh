#!/usr/bin/env bash
# Test luồng Thống kê qua API. CSDL có thể đã có dữ liệu khác nên chỉ so sánh chênh lệch trước/sau
# hoặc kiểm tra tồn tại field; riêng bảng đóng góp dùng kỳ riêng 2031-02-01 để các số khớp chính xác.
#   ADMIN_USER=... ADMIN_PASS=... bash scripts/curl/stats.sh
# Chưa chạy với MySQL thật; mới chỉ kiểm tra cú pháp bằng bash -n.

. "$(dirname "$0")/_common.sh"
init_admin
echo "== Test Thống kê, hậu tố $S =="

# 01-02 Tổng quan: thêm 1 căn trống thì vacantApartments tăng đúng 1
req GET /api/stats/overview
check    "01 tổng quan" 200
contains "01 có số căn trống" '"vacantApartments":'
contains "01 có số hộ đang ở" '"activeHouseholds":'
contains "01 có số nhân khẩu thường trú" '"permanentResidents":'
BEFORE=$(field vacantApartments)

req POST /api/apartments \
  "{\"apartmentCode\":\"AS$S\",\"apartmentFloor\":7,\"apartmentArea\":50.00,\"apartmentType\":\"RESIDENTIAL\"}"
check "02 thêm một căn trống" 201
req GET /api/stats/overview
AFTER=$(field vacantApartments)
[ -n "$BEFORE" ] && [ "$AFTER" = "$((BEFORE+1))" ] && ok "02 vacantApartments tăng đúng 1 ($BEFORE -> $AFTER)" \
  || bad "02 vacantApartments phải tăng 1 (trước=$BEFORE, sau=$AFTER)"

# Dữ liệu cho các mục sau: kỳ 2031-02-01 chưa ai dùng, nên tổng phải thu = 420.000 + 300.000
PERIOD="2031-02-01"
req POST /api/apartments \
  "{\"apartmentCode\":\"AT$S\",\"apartmentFloor\":8,\"apartmentArea\":60.00,\"apartmentType\":\"RESIDENTIAL\"}"
APT1=$(field apartmentId)
req POST /api/households "{\"apartmentId\":$APT1,\"householdCode\":\"HT$S\",\"moveInDate\":\"2024-01-01\"}"
H1=$(field householdId)
req POST /api/apartments \
  "{\"apartmentCode\":\"AU$S\",\"apartmentFloor\":9,\"apartmentArea\":60.00,\"apartmentType\":\"RESIDENTIAL\"}"
APT2=$(field apartmentId)
req POST /api/households "{\"apartmentId\":$APT2,\"householdCode\":\"HU$S\",\"moveInDate\":\"2024-01-01\"}"
H2=$(field householdId)
[ -z "$H1" ] || [ -z "$H2" ] && { echo "Không tạo được hộ, dừng."; exit 1; }
make_fee "QUYS$S" VOLUNTARY MANUAL
F=$FEE

req POST /api/charges "{\"householdId\":$H1,\"feeId\":$F,\"period\":\"$PERIOD\",\"amountDue\":420000}"
check "03 charge 420.000" 201
C1=$(field chargeId)
req POST /api/charges "{\"householdId\":$H2,\"feeId\":$F,\"period\":\"$PERIOD\",\"amountDue\":300000}"
check "03 charge 300.000" 201
C2=$(field chargeId)
req POST /api/payments "{\"chargeId\":$C1,\"amount\":420000,\"method\":\"CASH\"}"
check "03 thu đủ 420.000" 201
req POST /api/payments "{\"chargeId\":$C2,\"amount\":99999,\"method\":\"CASH\"}"
check "03 thu một phần 99.999 của charge 300.000" 201

# 04-06 Theo kỳ
req GET "/api/stats/period?period=$PERIOD"
check    "04 thống kê kỳ 2031-02" 200
contains "04 phải thu 720.000" '"totalDue":720000'
contains "04 đã thu 519.999" '"totalPaid":519999'
contains "04 tỷ lệ thu" '"collectionRate":0.72'
contains "04 một charge chưa đóng đủ" '"unpaidCount":1'
req GET "/api/stats/period?period=2031-03-01"
check    "05 kỳ chưa có charge: không lỗi chia 0" 200
contains "05 phải thu 0" '"totalDue":0'
contains "05 tỷ lệ 0" '"collectionRate":0'
req GET "/api/stats/period?period=2031-02-15"
check "06 period không phải ngày 1" 400
req GET "/api/stats/period"
check "06 thiếu period" 400

# 07-09 Theo khoản thu
req GET "/api/stats/fees/$F"
check    "07 tổng đã thu của khoản (mọi kỳ)" 200
contains "07 tổng 519.999" '"totalPaid":519999'
req GET "/api/stats/fees/$F?period=$PERIOD"
check    "08 theo kỳ" 200
contains "08 tổng 519.999" '"totalPaid":519999'
req GET "/api/stats/fees/$F?period=2031-03-01"
contains "08 kỳ khác thì bằng 0" '"totalPaid":0'
req GET "/api/stats/fees/999999"
check "09 khoản không tồn tại" 404
req GET "/api/stats/fees/$F?period=2031-02-15"
check "09 period không phải ngày 1" 400

# 10-11 Bảng đóng góp
req GET "/api/stats/contributions?period=$PERIOD"
check    "10 bảng đóng góp" 200
contains "10 có cột khoản thu" "QUYS$S"
contains "10 có dòng hộ 1" "HT$S"
contains "10 có dòng hộ 2" "HU$S"
contains "10 tổng cộng 519.999" '"grandTotal":519999'
req GET "/api/stats/contributions?period=2031-02-15"
check "11 period không phải ngày 1" 400

# 12-14 Thực thu trong khoảng thời gian
FROM=$(date -d "yesterday" +%Y-%m-%d)T00:00:00
TO=$(date -d "tomorrow" +%Y-%m-%d)T00:00:00
req GET "/api/stats/collected?from=$FROM&to=$TO"
check    "12 tổng thực thu trong khoảng" 200
contains "12 có field total" '"total":'
req GET "/api/stats/collected?from=$TO&to=$FROM"
check "13 from sau to" 400
req GET "/api/stats/collected?from=$FROM"
check "14 thiếu to" 400

# 15 Quyền
TOKEN_SAVE=$TOKEN; TOKEN=""
req GET /api/stats/overview
check "15 không token" 401
TOKEN=$TOKEN_SAVE

summary
