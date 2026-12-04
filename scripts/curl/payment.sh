#!/usr/bin/env bash
# Test luồng Payment (thu phí) qua API.
#   ADMIN_USER=... ADMIN_PASS=... bash scripts/curl/payment.sh
# Chưa chạy với MySQL thật; mới chỉ kiểm tra cú pháp bằng bash -n.

. "$(dirname "$0")/_common.sh"
init_admin
echo "== Test Payment, hậu tố $S =="

PERIOD="2024-06-01"

make_household P1 60.00
H1=$H
make_household P2 70.00
H2=$H
make_fee "QUYP$S" VOLUNTARY MANUAL
F=$FEE

# Charge 420.000 cho hộ 1 và 100.000 cho hộ 2 (khoản tự nguyện nhập tay)
req POST /api/charges "{\"householdId\":$H1,\"feeId\":$F,\"period\":\"$PERIOD\",\"amountDue\":420000}"
check "00 charge 420.000 của hộ 1" 201
C1=$(field chargeId)
req POST /api/charges "{\"householdId\":$H2,\"feeId\":$F,\"period\":\"$PERIOD\",\"amountDue\":100000}"
check "00 charge 100.000 của hộ 2" 201
C2=$(field chargeId)

# 01-04 Nộp nhiều lần
req POST /api/payments "{\"chargeId\":$C1,\"amount\":200000,\"method\":\"CASH\",\"note\":\"Lan 1\"}"
check    "01 nộp 200.000" 201
contains "01 số biên lai mẫu PT + 8 chữ số" '"receiptNo":"PT[0-9]\{8\}"'
contains "01 còn lại 220.000" '"remainingAfter":220000'
contains "01 người thu lấy từ token" "\"collectedByUsername\":\"$ADMIN_USER\""
R1=$(echo "$BODY" | grep -o '"receiptNo":"[^"]*"' | cut -d'"' -f4)

req POST /api/payments "{\"chargeId\":$C1,\"amount\":220000,\"method\":\"BANK_TRANSFER\"}"
check    "02 nộp nốt 220.000" 201
contains "02 hết nợ" '"remainingAfter":0'
R2=$(echo "$BODY" | grep -o '"receiptNo":"[^"]*"' | cut -d'"' -f4)
[ -n "$R1" ] && [ "$R1" != "$R2" ] && ok "03 hai biên lai khác nhau ($R1, $R2)" || bad "03 hai biên lai phải khác nhau ($R1, $R2)"

req POST /api/payments "{\"chargeId\":$C1,\"amount\":1,\"method\":\"CASH\"}"
check "04 nộp thêm 1 đồng khi đã đủ" 409

# 05-10 Dữ liệu sai
req POST /api/payments "{\"chargeId\":$C2,\"amount\":100001,\"method\":\"CASH\"}"
check "05 nộp vượt số còn phải nộp" 409
req POST /api/payments "{\"chargeId\":$C2,\"amount\":0,\"method\":\"CASH\"}"
check "06 amount = 0" 400
req POST /api/payments "{\"chargeId\":$C2,\"amount\":-5,\"method\":\"CASH\"}"
check "06 amount âm" 400
req POST /api/payments "{\"chargeId\":$C2,\"amount\":1000,\"method\":\"QR\"}"
check "07 method = QR" 400
req POST /api/payments "{\"chargeId\":$C2,\"amount\":1000}"
check "07 thiếu method" 400
req POST /api/payments "{\"chargeId\":$C2,\"amount\":1000,\"method\":\"CASH\",\"paidAt\":\"2999-01-01T00:00:00\"}"
check "08 paidAt ở tương lai" 400
req POST /api/payments '{"chargeId":999999,"amount":1000,"method":"CASH"}'
check "09 charge không tồn tại" 404
req POST /api/payments '{"amount":1000,"method":"CASH"}'
check "09 thiếu chargeId" 400

# Ghi nhận ngày nộp cụ thể để kiểm tra lọc theo khoảng thời gian
req POST /api/payments "{\"chargeId\":$C2,\"amount\":30000,\"method\":\"CASH\",\"paidAt\":\"2024-06-30T23:59:59\"}"
check "10 nộp lúc 23:59:59 ngày 30/6" 201
RJUN=$(echo "$BODY" | grep -o '"receiptNo":"[^"]*"' | cut -d'"' -f4)
req POST /api/payments "{\"chargeId\":$C2,\"amount\":20000,\"method\":\"CASH\",\"paidAt\":\"2024-07-01T00:00:00\"}"
check "10 nộp lúc 00:00 ngày 1/7" 201
RJUL=$(echo "$BODY" | grep -o '"receiptNo":"[^"]*"' | cut -d'"' -f4)

# 11-16 Tra cứu
req GET /api/payments/receipt/$R1
check    "11 tra cứu theo biên lai" 200
contains "11 đúng biên lai" "\"receiptNo\":\"$R1\""
req GET /api/payments/receipt/PT99999999
check "11 biên lai không tồn tại" 404

req GET /api/charges/$C1/payments
check    "12 các lần nộp của charge" 200
contains "12 có biên lai 1" "$R1"
contains "12 có biên lai 2" "$R2"
req GET /api/charges/999999/payments
check "12 charge không tồn tại" 404

req GET /api/households/$H1/payments
check    "13 lịch sử nộp của hộ" 200
contains "13 có biên lai 1" "$R1"

req GET "/api/payments?from=2024-06-01T00:00:00&to=2024-07-01T00:00:00"
check    "14 lọc tháng 6" 200
contains "14 23:59:59 ngày 30/6 thuộc tháng 6" "$RJUN"
lacks    "14 00:00 ngày 1/7 không thuộc tháng 6" "$RJUL"
req GET "/api/payments?from=2024-07-01T00:00:00&to=2024-08-01T00:00:00"
check    "15 lọc tháng 7" 200
contains "15 00:00 ngày 1/7 thuộc tháng 7" "$RJUL"
lacks    "15 23:59:59 ngày 30/6 không thuộc tháng 7" "$RJUN"
req GET "/api/payments?from=2024-07-01T00:00:00&to=2024-07-01T00:00:00"
check "16 from = to" 400
req GET "/api/payments?from=2024-07-01T00:00:00"
check "16 thiếu to" 400

# 17 Không sửa, không xóa
req DELETE /api/payments/1;                check "17 không có API xóa payment" 404
req PATCH /api/payments/1 '{"amount":1}';  check "17 không có API sửa payment" 404

# 18 Quyền
TOKEN_SAVE=$TOKEN; TOKEN=""
req POST /api/payments "{\"chargeId\":$C2,\"amount\":1,\"method\":\"CASH\"}"
check "18 không token" 401
TOKEN=$TOKEN_SAVE

summary
