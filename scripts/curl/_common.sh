#!/usr/bin/env bash
# Hàm dùng chung cho các script curl trong thư mục này. Không chạy trực tiếp; các script khác "source" file này.
#
# Cách chạy một script (Git Bash, backend đang chạy, đã tạo CSDL bằng database_setup/*.sql):
#   ADMIN_USER=... ADMIN_PASS=... bash scripts/curl/vehicle.sh
# Đổi địa chỉ server:  BASE=http://localhost:8081 ADMIN_USER=... ADMIN_PASS=... bash scripts/curl/vehicle.sh
# Dữ liệu tạo ra KHÔNG tự xóa; mỗi lần chạy dùng hậu tố S khác nhau nên không đụng nhau.

BASE=${BASE:-http://localhost:8080}
S=$(date +%s | tail -c 6 | tr -d '\n')   # 5 chữ số cuối của timestamp
PASS=0; FAIL=0
CODE=""; BODY=""

# Đăng nhập ADMIN (mọi API cần token). Truyền tài khoản qua biến môi trường ADMIN_USER / ADMIN_PASS.
login_token() {   # login_token <user> <pass> -> in ra token (rỗng nếu thất bại)
  curl -s -X POST "$BASE/api/auth/login" -H 'Content-Type: application/json' \
       -d "{\"username\":\"$1\",\"password\":\"$2\"}" | grep -o '"token":"[^"]*"' | cut -d'"' -f4
}

init_admin() {
  TOKEN=$(login_token "$ADMIN_USER" "$ADMIN_PASS")
  [ -z "$TOKEN" ] && { echo "Đăng nhập thất bại, kiểm tra ADMIN_USER/ADMIN_PASS."; exit 1; }
}

# Gửi request bằng token hiện tại ($TOKEN), lưu mã HTTP vào CODE và nội dung vào BODY.
# Bỏ trống token (TOKEN="") để gửi không kèm Authorization.
req() {
  local method=$1 path=$2 data=$3 resp
  local auth=()
  [ -n "$TOKEN" ] && auth=(-H "Authorization: Bearer $TOKEN")
  if [ -n "$data" ]; then
    resp=$(curl -s -w '\n%{http_code}' -X "$method" "$BASE$path" "${auth[@]}" \
           -H 'Content-Type: application/json' -d "$data")
  else
    resp=$(curl -s -w '\n%{http_code}' -X "$method" "$BASE$path" "${auth[@]}")
  fi
  CODE=$(echo "$resp" | tail -n1)
  BODY=$(echo "$resp" | sed '$d')
}

ok()   { echo "PASS  $1"; PASS=$((PASS+1)); }
bad()  { echo "FAIL  $1"; echo "      -> $CODE $BODY"; FAIL=$((FAIL+1)); }

check()    { [ "$CODE" = "$2" ] && ok "$1" || bad "$1 (cần $2, nhận $CODE)"; }
contains() { echo "$BODY" | grep -q "$2" && ok "$1" || bad "$1 (body thiếu $2)"; }
lacks()    { echo "$BODY" | grep -q "$2" && bad "$1 (body không được chứa $2)" || ok "$1"; }
field()    { echo "$BODY" | grep -o "\"$1\":[0-9]*" | head -1 | cut -d: -f2; }

# Tạo một căn hộ và một hộ đang ở. Đặt biến APT và H (truyền hậu tố mã và diện tích).
#   make_household <hậu tố mã> <diện tích, ví dụ 60.00>
make_household() {
  local tag=$1 area=$2
  req POST /api/apartments \
    "{\"apartmentCode\":\"A$tag$S\",\"apartmentFloor\":6,\"apartmentArea\":$area,\"apartmentType\":\"RESIDENTIAL\"}"
  check "00 tạo căn hộ $tag" 201
  APT=$(field apartmentId)
  [ -z "$APT" ] && { echo "Không tạo được căn hộ, dừng."; exit 1; }
  req POST /api/households \
    "{\"apartmentId\":$APT,\"householdCode\":\"H$tag$S\",\"moveInDate\":\"2024-01-01\"}"
  check "00 tạo hộ $tag đang ở" 201
  H=$(field householdId)
  [ -z "$H" ] && { echo "Không tạo được hộ, dừng."; exit 1; }
}

# Tạo khoản thu. Đặt biến FEE là id.
#   make_fee <tên> <category> <method>
make_fee() {
  req POST /api/fees \
    "{\"feeName\":\"$1\",\"feeCategory\":\"$2\",\"calcMethod\":\"$3\",\"startDate\":\"2024-01-01\"}"
  check "00 tạo khoản thu $1" 201
  FEE=$(field feeId)
  [ -z "$FEE" ] && { echo "Không tạo được khoản thu, dừng."; exit 1; }
}

summary() {
  echo
  echo "== Kết quả: $PASS pass, $FAIL fail =="
  [ "$FAIL" -eq 0 ]
}
