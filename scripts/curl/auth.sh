#!/usr/bin/env bash
# Test Đăng nhập / phân quyền qua API: login, token, đổi mật khẩu, khóa tài khoản, quyền ADMIN và RESIDENT.
#   ADMIN_USER=... ADMIN_PASS=... bash scripts/curl/auth.sh
# Chưa chạy với MySQL thật; mới chỉ kiểm tra cú pháp bằng bash -n.

. "$(dirname "$0")/_common.sh"
echo "== Test Auth, hậu tố $S =="

# 01-05 Đăng nhập
req POST /api/auth/login "{\"username\":\"$ADMIN_USER\",\"password\":\"$ADMIN_PASS\"}"
check    "01 đăng nhập đúng" 200
contains "01 có token" '"token":"'
contains "01 có hạn token" '"expiresAt"'
contains "01 có thông tin người dùng" "\"username\":\"$ADMIN_USER\""
contains "01 vai trò ADMIN" '"role":"ADMIN"'
lacks    "01 không trả password hash" 'passwordHash'

req POST /api/auth/login "{\"username\":\"$ADMIN_USER\",\"password\":\"sai-mat-khau-$S\"}"
check "02 sai mật khẩu" 401
MSG_WRONG_PASS="$BODY"
req POST /api/auth/login "{\"username\":\"khong_co_$S\",\"password\":\"abcdefg\"}"
check "03 username không tồn tại" 401
[ "$(echo "$BODY" | grep -o '"message":"[^"]*"')" = "$(echo "$MSG_WRONG_PASS" | grep -o '"message":"[^"]*"')" ] \
  && ok "03 cùng một thông báo, không lộ username có tồn tại hay không" \
  || bad "03 thông báo sai mật khẩu và sai username phải giống nhau"
req POST /api/auth/login '{"username":"","password":""}'
check "04 thiếu username và password" 400

init_admin

# 06-08 Token
TOKEN_SAVE=$TOKEN; TOKEN=""
req GET /api/apartments
check "06 gọi API không token" 401
TOKEN="token.sai.hoan.toan"
req GET /api/apartments
check "07 token sai" 401
TOKEN=$TOKEN_SAVE
req GET /api/apartments
check "08 token đúng" 200
req GET /api/auth/me
check    "08 xem tài khoản của chính mình" 200
contains "08 đúng người đăng nhập" "\"username\":\"$ADMIN_USER\""

# 09-13 Tạo tài khoản ADMIN mới, đổi mật khẩu, khóa/mở
U="adm$S"; P1="matkhau-$S"; P2="matkhaumoi-$S"
req POST /api/users "{\"username\":\"$U\",\"password\":\"$P1\",\"fullName\":\"Admin Test\",\"role\":\"ADMIN\"}"
check "09 ADMIN tạo tài khoản mới" 201
UID_NEW=$(field userId)
req POST /api/users "{\"username\":\"$U\",\"password\":\"$P1\",\"role\":\"ADMIN\"}"
check "09 trùng username" 409
req POST /api/users "{\"username\":\"x$S\",\"password\":\"123\",\"role\":\"ADMIN\"}"
check "09 mật khẩu quá ngắn" 400

T_NEW=$(login_token "$U" "$P1")
[ -n "$T_NEW" ] && ok "10 tài khoản mới đăng nhập được" || bad "10 tài khoản mới đăng nhập được"

TOKEN=$T_NEW
req PUT /api/users/me/password "{\"oldPassword\":\"$P1\",\"newPassword\":\"$P2\"}"
check "11 đổi mật khẩu của chính mình" 204
req PUT /api/users/me/password "{\"oldPassword\":\"sai-$S-x\",\"newPassword\":\"$P1\"}"
check "11 mật khẩu cũ sai" 409
req PATCH /api/users/me '{"fullName":"Admin Test Moi"}'
check    "11 sửa thông tin của chính mình" 200
contains "11 tên mới" '"fullName":"Admin Test Moi"'
TOKEN=$TOKEN_SAVE

req POST /api/auth/login "{\"username\":\"$U\",\"password\":\"$P1\"}"
check "12 đăng nhập bằng mật khẩu cũ" 401
T_NEW=$(login_token "$U" "$P2")
[ -n "$T_NEW" ] && ok "12 đăng nhập bằng mật khẩu mới" || bad "12 đăng nhập bằng mật khẩu mới"

req POST /api/users/$UID_NEW/disable
check    "13 khóa tài khoản" 200
req POST /api/auth/login "{\"username\":\"$U\",\"password\":\"$P2\"}"
check "13 tài khoản bị khóa không đăng nhập được" 401
req POST /api/users/$UID_NEW/enable
check "13 mở lại tài khoản" 200
T_NEW=$(login_token "$U" "$P2")
[ -n "$T_NEW" ] && ok "13 đăng nhập lại sau khi mở" || bad "13 đăng nhập lại sau khi mở"

# 14-19 Tài khoản RESIDENT: chỉ xem charge/payment của hộ mình
make_household AU1 60.00
H_OWN=$H
make_household AU2 60.00
H_OTHER=$H
req POST /api/residents \
  "{\"householdId\":$H_OWN,\"fullName\":\"Cu Dan Test\",\"relationToOwner\":\"Chu ho\"}"
check "14 tạo nhân khẩu cho tài khoản RESIDENT" 201
RES=$(field residentId)
RU="res$S"; RP="cudan-$S"
req POST /api/users "{\"username\":\"$RU\",\"password\":\"$RP\",\"role\":\"RESIDENT\",\"residentId\":$RES}"
check "14 tạo tài khoản RESIDENT" 201
T_RES=$(login_token "$RU" "$RP")
[ -n "$T_RES" ] && ok "15 RESIDENT đăng nhập được" || bad "15 RESIDENT đăng nhập được"

TOKEN=$T_RES
req POST /api/users "{\"username\":\"y$S\",\"password\":\"matkhau-y\",\"role\":\"ADMIN\"}"
check "16 RESIDENT tạo tài khoản" 403
req GET /api/apartments
check "16 RESIDENT xem danh sách căn hộ" 403
req GET /api/stats/overview
check "16 RESIDENT xem thống kê" 403
req GET /api/auth/me
check "17 RESIDENT xem tài khoản của mình" 200
req GET /api/households/$H_OWN/charges
check "18 RESIDENT xem charge của hộ mình" 200
req GET /api/households/$H_OWN/payments
check "18 RESIDENT xem payment của hộ mình" 200
req GET /api/households/$H_OTHER/charges
check "19 RESIDENT xem charge của hộ khác" 403
req GET /api/households/$H_OTHER/payments
check "19 RESIDENT xem payment của hộ khác" 403
req POST /api/payments '{"chargeId":1,"amount":1,"method":"CASH"}'
check "19 RESIDENT ghi nhận thu phí" 403
TOKEN=$TOKEN_SAVE

summary
