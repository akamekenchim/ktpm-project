#!/usr/bin/env bash
# Test luồng Household qua API. Chạy trong Git Bash khi backend đang chạy:
#   bash test-household.sh
# Đổi địa chỉ server nếu cần:  BASE=http://localhost:8081 bash test-household.sh
# Dữ liệu tạo ra KHÔNG tự xóa; mỗi lần chạy dùng hậu tố khác nhau nên không đụng nhau.

BASE=${BASE:-http://localhost:8080}
S=$(date +%s | tail -c 6 | tr -d '\n')   # 5 chữ số cuối của timestamp
PASS=0; FAIL=0

# Mọi API cần token ADMIN. Truyền tài khoản qua biến môi trường:
#   ADMIN_USER=... ADMIN_PASS=... bash <script>
TOKEN=$(curl -s -X POST "$BASE/api/auth/login" -H 'Content-Type: application/json'         -d "{\"username\":\"$ADMIN_USER\",\"password\":\"$ADMIN_PASS\"}"         | grep -o '"token":"[^"]*"' | cut -d'"' -f4)
[ -z "$TOKEN" ] && { echo "Đăng nhập thất bại, kiểm tra ADMIN_USER/ADMIN_PASS."; exit 1; }

# Gửi request, lưu mã HTTP vào CODE và nội dung vào BODY
req() {
  local method=$1 path=$2 data=$3 resp
  if [ -n "$data" ]; then
    resp=$(curl -s -w '\n%{http_code}' -X "$method" "$BASE$path" \
           -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' -d "$data")
  else
    resp=$(curl -s -w '\n%{http_code}' -X "$method" "$BASE$path" -H "Authorization: Bearer $TOKEN")
  fi
  CODE=$(echo "$resp" | tail -n1)
  BODY=$(echo "$resp" | sed '$d')
}

ok()   { echo "PASS  $1"; PASS=$((PASS+1)); }
bad()  { echo "FAIL  $1"; echo "      -> $CODE $BODY"; FAIL=$((FAIL+1)); }

# Kiểm tra mã HTTP
check()    { [ "$CODE" = "$2" ] && ok "$1" || bad "$1 (cần $2, nhận $CODE)"; }
# Kiểm tra body có chứa chuỗi
contains() { echo "$BODY" | grep -q "$2" && ok "$1" || bad "$1 (body thiếu $2)"; }
# Lấy giá trị số của một field trong JSON
field()    { echo "$BODY" | grep -o "\"$1\":[0-9]*" | head -1 | cut -d: -f2; }

A="THA$S"; B="THB$S"
echo "== Test Household, hậu tố $S =="

# --- Chuẩn bị: một căn hộ trống ---
req POST /api/apartments \
  "{\"apartmentCode\":\"TA$S\",\"apartmentFloor\":6,\"apartmentArea\":60.00,\"apartmentType\":\"RESIDENTIAL\"}"
check "00 tạo căn hộ" 201
APT=$(field apartmentId)
[ -z "$APT" ] && { echo "Không tạo được căn hộ, dừng."; exit 1; }

# --- Chuyển vào ---
req POST /api/households \
  "{\"apartmentId\":$APT,\"householdCode\":\"$A\",\"moveInDate\":\"2024-01-01\",\"householdStatus\":\"MOVED_OUT\"}"
check    "01 thêm hộ A" 201
contains "01 hộ A là ACTIVE dù client gửi MOVED_OUT" '"householdStatus":"ACTIVE"'
HA=$(field householdId)

req GET /api/apartments/$APT
contains "01 căn hộ thành OCCUPIED" '"apartmentStatus":"OCCUPIED"'

req POST /api/households "{\"apartmentId\":$APT,\"householdCode\":\"$B\",\"moveInDate\":\"2024-02-01\"}"
check "02 thêm hộ B vào căn đang có hộ" 409

req GET /api/apartments/$APT/households/current
check    "03 xem hộ đang ở" 200
contains "03 hộ đang ở là A" "\"householdCode\":\"$A\""

# --- Tra cứu ---
req GET /api/households/$HA;               check "04 tìm theo id" 200
req GET /api/households/code/$A;           check "04 tìm theo mã" 200
req GET /api/households/999999;            check "04 id không tồn tại" 404
req GET /api/households/code/KHONGCO$S;    check "04 mã không tồn tại" 404
req GET "/api/households?status=ACTIVE"
check    "04 lọc ACTIVE" 200
contains "04 lọc ACTIVE có hộ A" "\"householdCode\":\"$A\""
req GET "/api/households?status=ABC";      check "04 lọc status sai" 409

# --- Chuyển đi ---
req POST /api/households/$HA/move-out '{}'
check "05 chuyển đi thiếu ngày" 400

req POST /api/households/$HA/move-out '{"moveOutDate":"2023-12-31"}'
check "05 ngày ra trước ngày vào" 409

req POST /api/households/$HA/move-out '{"moveOutDate":"2024-06-30"}'
check    "06 chuyển đi hợp lệ" 200
contains "06 hộ A thành MOVED_OUT" '"householdStatus":"MOVED_OUT"'

req GET /api/apartments/$APT
contains "06 căn hộ thành VACANT" '"apartmentStatus":"VACANT"'

req POST /api/households/$HA/move-out '{"moveOutDate":"2024-06-30"}'
check "07 chuyển đi lần hai" 409

req GET /api/apartments/$APT/households/current
check "08 căn trống không có hộ đang ở" 404

# --- Hộ mới vào căn cũ ---
req POST /api/households "{\"apartmentId\":$APT,\"householdCode\":\"$B\",\"moveInDate\":\"2024-06-15\"}"
check "09 hộ B vào trước khi A ra" 409

req POST /api/households "{\"apartmentId\":$APT,\"householdCode\":\"$B\",\"moveInDate\":\"2024-07-15\"}"
check "10 hộ B vào hợp lệ" 201
HB=$(field householdId)

req GET /api/apartments/$APT/households
check "11 lịch sử căn hộ" 200
FIRST=$(echo "$BODY" | grep -o '"householdCode":"[^"]*"' | head -1)
[ "$FIRST" = "\"householdCode\":\"$B\"" ] && ok "11 lịch sử: B đứng trước A" \
                                         || bad "11 lịch sử: phần tử đầu là $FIRST, cần B"

# --- Sửa thông tin ---
req PATCH /api/households/$HB '{"moveInDate":"2024-06-15"}'
check "12 sửa ngày vào chồng hộ A" 409

req PATCH /api/households/$HB "{\"householdCode\":\"$B\"}"
check "13 sửa mã thành mã của chính nó" 200

req PATCH /api/households/$HB "{\"householdCode\":\"$A\"}"
check "14 sửa mã thành mã của hộ A" 409

req PATCH /api/households/$HB '{"householdCode":"   "}'
check "15 sửa mã thành chuỗi trắng" 400

req PATCH /api/households/$HB '{"moveInDate":"2024-08-01"}'
check "16 sửa ngày vào hợp lệ" 200

# --- Thống kê ---
req GET "/api/households/count?status=ACTIVE"; check "17 đếm ACTIVE" 200
req GET "/api/households/count?status=ABC";    check "17 đếm status sai" 409

# --- Lỗi đầu vào khi thêm ---
req POST /api/households "{\"apartmentId\":999999,\"householdCode\":\"THC$S\",\"moveInDate\":\"2024-01-01\"}"
check "18 căn hộ không tồn tại" 404

req POST /api/households "{\"apartmentId\":$APT,\"householdCode\":\"THC$S\"}"
check "19 thiếu ngày vào" 400

req POST /api/households "{\"apartmentId\":$APT,\"householdCode\":\"THC$S\",\"moveInDate\":\"2099-01-01\"}"
check "19 ngày vào ở tương lai" 400

req POST /api/apartments \
  "{\"apartmentCode\":\"TB$S\",\"apartmentFloor\":7,\"apartmentArea\":50.00,\"apartmentType\":\"RESIDENTIAL\"}"
APT2=$(field apartmentId)
req POST /api/households "{\"apartmentId\":$APT2,\"householdCode\":\"$A\",\"moveInDate\":\"2024-01-01\"}"
check "20 trùng mã hộ ở căn khác" 409

req GET /api/apartments/999999/households
check "21 lịch sử của căn không tồn tại" 404

echo "== Kết quả: $PASS pass, $FAIL fail =="