#!/usr/bin/env bash
# Test luồng Resident và ResidentChangeLog qua API. Chạy trong Git Bash khi backend đang chạy
# và đã tạo CSDL bằng các file trong database_setup/:
#   bash src/test/TestResident.sh
# Đổi địa chỉ server nếu cần:  BASE=http://localhost:8081 bash src/test/TestResident.sh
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

check()    { [ "$CODE" = "$2" ] && ok "$1" || bad "$1 (cần $2, nhận $CODE)"; }
contains() { echo "$BODY" | grep -q "$2" && ok "$1" || bad "$1 (body thiếu $2)"; }
field()    { echo "$BODY" | grep -o "\"$1\":[0-9]*" | head -1 | cut -d: -f2; }

CC="CC${S}01"
echo "== Test Resident + ResidentChangeLog, hậu tố $S =="

# ---------------------------------------------------------------------------
# Chuẩn bị: một căn hộ và một hộ đang ở
# ---------------------------------------------------------------------------
req POST /api/apartments \
  "{\"apartmentCode\":\"RA$S\",\"apartmentFloor\":6,\"apartmentArea\":60.00,\"apartmentType\":\"RESIDENTIAL\"}"
check "00 tạo căn hộ" 201
APT=$(field apartmentId)
[ -z "$APT" ] && { echo "Không tạo được căn hộ, dừng."; exit 1; }

req POST /api/households \
  "{\"apartmentId\":$APT,\"householdCode\":\"RH$S\",\"moveInDate\":\"2024-01-01\"}"
check "00 tạo hộ đang ở" 201
H=$(field householdId)
[ -z "$H" ] && { echo "Không tạo được hộ, dừng."; exit 1; }

# ---------------------------------------------------------------------------
# 01-06 Thêm nhân khẩu
# ---------------------------------------------------------------------------
req POST /api/residents \
  "{\"householdId\":$H,\"fullName\":\"Nguyen Van A\",\"dateOfBirth\":\"1990-05-20\",\"gender\":\"MALE\",\"idNumber\":\"$CC\",\"phoneNumber\":\"0901234567\",\"relationToOwner\":\"Chu ho\"}"
check    "01 thêm nhân khẩu hợp lệ" 201
contains "01 thiếu status thì mặc định PERMANENT" '"residentStatus":"PERMANENT"'
A=$(field residentId)
[ -z "$A" ] && { echo "Không tạo được nhân khẩu A, dừng."; exit 1; }

req POST /api/residents \
  "{\"householdId\":$H,\"fullName\":\"Nguyen Van B\",\"relationToOwner\":\"Con\",\"residentStatus\":\"ABSENT\"}"
check "02 thêm với status ABSENT" 400

req POST /api/residents \
  "{\"householdId\":$H,\"fullName\":\"Nguyen Van B\",\"dateOfBirth\":\"2999-01-01\",\"relationToOwner\":\"Con\"}"
check "03 ngày sinh ở tương lai" 400

req POST /api/residents \
  "{\"householdId\":$H,\"fullName\":\"Nguyen Van B\",\"relationToOwner\":\"Con\",\"idNumber\":\"$CC\"}"
check "04 trùng CCCD" 409

req POST /api/residents \
  "{\"householdId\":$H,\"fullName\":\"Be An\",\"relationToOwner\":\"Con\"}"
check "05 nhân khẩu chưa có CCCD" 201
B=$(field residentId)

req POST /api/residents \
  "{\"householdId\":$H,\"fullName\":\"Be Binh\",\"relationToOwner\":\"Con\"}"
check "06 người thứ hai cũng không CCCD" 201
C=$(field residentId)

req POST /api/residents \
  "{\"householdId\":$H,\"fullName\":\"Tran Thi D\",\"relationToOwner\":\"Khach\",\"residentStatus\":\"TEMPORARY\"}"
check    "06 thêm nhân khẩu tạm trú" 201
contains "06 status do client chọn TEMPORARY" '"residentStatus":"TEMPORARY"'
D=$(field residentId)

# ---------------------------------------------------------------------------
# 07-09 Tra cứu
# ---------------------------------------------------------------------------
req GET /api/residents/$A;               check "07 tìm theo id" 200
req GET /api/residents/id-number/$CC;    check "07 tìm theo CCCD" 200
req GET /api/residents/999999;           check "07 id không tồn tại" 404
req GET /api/residents/id-number/KHONGCO$S; check "07 CCCD không tồn tại" 404

req GET /api/households/$H/residents
check    "08 nhân khẩu của hộ" 200
contains "08 danh sách có A" '"fullName":"Nguyen Van A"'

req GET "/api/residents?name=Nguyen&status=PERMANENT"
check    "09 tìm theo tên + trạng thái" 200
contains "09 kết quả có A" '"fullName":"Nguyen Van A"'
req GET "/api/residents?status=TEMPORARY"
check    "09 lọc theo trạng thái" 200
contains "09 kết quả có D" '"fullName":"Tran Thi D"'
req GET "/api/residents?status=ABC";     check "09 trạng thái lọc sai" 409

# ---------------------------------------------------------------------------
# 10-13 Sửa thông tin
# ---------------------------------------------------------------------------
req PATCH /api/residents/$A '{"phoneNumber":"0912345678","relationToOwner":"Chu ho moi"}'
check    "10 sửa thông tin" 200
contains "10 số điện thoại mới" '"phoneNumber":"0912345678"'

req PATCH /api/residents/$A "{\"idNumber\":\"$CC\"}"
check "11 sửa CCCD thành CCCD của chính mình" 200

req PATCH /api/residents/$B "{\"idNumber\":\"$CC\"}"
check "12 sửa CCCD thành CCCD của người khác" 409

req PATCH /api/residents/$A '{"fullName":"   "}'
check "13 chuỗi trắng" 400

req PATCH /api/residents/999999 '{"fullName":"Nguyen Van X"}'
check "13 sửa nhân khẩu không tồn tại" 404

# ---------------------------------------------------------------------------
# 14-20 Ghi nhận tạm vắng
# ---------------------------------------------------------------------------
req POST /api/resident-changes \
  "{\"residentId\":$A,\"changeType\":\"TAM_VANG\",\"fromDate\":\"2024-06-01\",\"note\":\"Di cong tac\"}"
check "14 ghi nhận tạm vắng" 201
L1=$(field residentLogId)

req GET /api/residents/$A
contains "14 nhân khẩu thành ABSENT" '"residentStatus":"ABSENT"'

req POST /api/resident-changes \
  "{\"residentId\":$A,\"changeType\":\"TAM_VANG\",\"fromDate\":\"2024-07-01\"}"
check "15 mở tạm vắng mới khi lần trước chưa kết thúc" 409

req POST /api/resident-changes \
  "{\"residentId\":$D,\"changeType\":\"TAM_VANG\",\"fromDate\":\"2024-07-01\"}"
check "16 tạm vắng cho người không thường trú" 409

req POST /api/resident-changes \
  "{\"residentId\":$A,\"changeType\":\"CHUYEN_DEN\",\"fromDate\":\"2024-07-01\",\"toDate\":\"2024-06-01\"}"
check "17 ngày kết thúc trước ngày bắt đầu" 409

req POST /api/resident-changes \
  "{\"residentId\":$A,\"changeType\":\"TAM_BAY\",\"fromDate\":\"2024-07-01\"}"
check "18 loại biến đổi không hợp lệ" 400

req POST /api/resident-changes \
  "{\"residentId\":$A,\"changeType\":\"TAM_TRU\"}"
check "18 thiếu fromDate" 400

req POST /api/resident-changes \
  '{"residentId":999999,"changeType":"CHUYEN_DEN","fromDate":"2024-07-01"}'
check "19 nhân khẩu không tồn tại" 404

req POST /api/resident-changes/$L1/end '{"toDate":"2024-06-30"}'
check "20 kết thúc tạm vắng" 200
req GET /api/residents/$A
contains "20 nhân khẩu về PERMANENT" '"residentStatus":"PERMANENT"'

req POST /api/resident-changes/$L1/end '{"toDate":"2024-06-30"}'
check "20 kết thúc lần hai" 409

# ---------------------------------------------------------------------------
# 21-23 Tạm trú, chuyển đến, chuyển đi
# ---------------------------------------------------------------------------
req POST /api/resident-changes \
  "{\"residentId\":$B,\"changeType\":\"TAM_TRU\",\"fromDate\":\"2024-07-01\"}"
check "21 ghi nhận tạm trú" 201
L2=$(field residentLogId)
req GET /api/residents/$B
contains "21 nhân khẩu thành TEMPORARY" '"residentStatus":"TEMPORARY"'

req POST /api/resident-changes/$L2/end '{"toDate":"2024-07-31"}'
check "21 kết thúc tạm trú" 200
req GET /api/residents/$B
contains "21 hết tạm trú thì chuyển đi" '"residentStatus":"MOVED_OUT"'

req POST /api/resident-changes \
  "{\"residentId\":$C,\"changeType\":\"CHUYEN_DI\",\"fromDate\":\"2024-08-01\"}"
check "22 ghi nhận chuyển đi" 201
L3=$(field residentLogId)
req GET /api/residents/$C
contains "22 nhân khẩu thành MOVED_OUT" '"residentStatus":"MOVED_OUT"'

req POST /api/resident-changes/$L3/end '{"toDate":"2024-08-15"}'
check "23 không kết thúc được bản ghi chuyển đi" 409

req POST /api/resident-changes \
  "{\"residentId\":$C,\"changeType\":\"CHUYEN_DEN\",\"fromDate\":\"2024-09-01\"}"
check "23 không ghi nhận biến đổi cho người đã chuyển đi" 409

req POST /api/resident-changes \
  "{\"residentId\":$D,\"changeType\":\"CHUYEN_DEN\",\"fromDate\":\"2024-08-01\"}"
check    "23 ghi nhận chuyển đến" 201
req GET /api/residents/$D
contains "23 nhân khẩu thành PERMANENT" '"residentStatus":"PERMANENT"'

# ---------------------------------------------------------------------------
# 24 Lịch sử biến đổi
# ---------------------------------------------------------------------------
req GET /api/residents/$A/changes
check    "24 lịch sử của A" 200
FIRST=$(echo "$BODY" | grep -o '"changeType":"[^"]*"' | head -1)
[ "$FIRST" = '"changeType":"TAM_VANG"' ] && ok "24 lịch sử: bản ghi mới nhất đứng trước" \
                                        || bad "24 lịch sử: phần tử đầu là $FIRST, cần TAM_VANG"

req GET "/api/residents/$A/changes?type=TAM_VANG"
check    "24 lọc lịch sử theo loại" 200
contains "24 lọc đúng loại" '"changeType":"TAM_VANG"'

req GET "/api/residents/$A/changes?type=TAM_BAY"; check "24 lọc loại sai" 409
req GET /api/residents/999999/changes;           check "24 lịch sử của người không tồn tại" 404

# ---------------------------------------------------------------------------
# 25-26 Hộ chuyển đi thì nhân khẩu chuyển đi theo
# ---------------------------------------------------------------------------
req POST /api/households/$H/move-out '{"moveOutDate":"2024-12-31"}'
check "25 hộ chuyển đi" 200

req GET /api/households/$H/residents
check    "25 xem nhân khẩu của hộ đã chuyển đi" 200
contains "25 nhân khẩu thành MOVED_OUT" '"residentStatus":"MOVED_OUT"'

req POST /api/residents \
  "{\"householdId\":$H,\"fullName\":\"Nguyen Van E\",\"relationToOwner\":\"Con\"}"
check "26 thêm nhân khẩu vào hộ đã chuyển đi" 409

echo "== Kết quả: $PASS pass, $FAIL fail =="
