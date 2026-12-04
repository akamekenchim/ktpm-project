# BlueMoon Frontend — Giao diện Quản lý Chung cư & Thu phí

Giao diện web cho hệ thống **BlueMoon** (Bài tập lớn môn Nhập môn Công nghệ phần mềm - IT3180), hỗ trợ đầy đủ 2 vai trò **Ban quản trị (`ADMIN`)** và **Cư dân (`RESIDENT`)**.

## Công nghệ sử dụng

- **Core**: React 19, TypeScript 6, Vite 8
- **UI & Styling**: Tailwind CSS v4, **shadcn/ui** (Radix UI + Lucide Icons, không dùng thư viện UI ngoài)
- **Biểu đồ & Thông báo**: Recharts (qua `ChartContainer` của shadcn), Sonner (`Toaster`)
- **Routing**: React Router v7

---

## Cài đặt & Chạy ứng dụng

```bash
cd frontend
npm install
npm run dev
```

Mặc định ứng dụng chạy tại `http://localhost:5173`.

### Kiểm tra chất lượng mã nguồn

```bash
npm run lint     # Kiểm tra ESLint
npm run build    # Kiểm tra TypeScript (tsc -b) & build production
```

---

## Kết nối backend

Giao diện gọi backend Spring Boot thật, mặc định ở `http://localhost:8080`. Muốn đổi địa chỉ thì tạo file `.env.local` trong `frontend/`:

```
VITE_API_URL=http://localhost:8080
```

Backend chỉ cho phép gọi từ địa chỉ khai báo trong `app.cors.allowed-origins` (mặc định `http://localhost:5173`). Đăng nhập bằng tài khoản quản trị khai báo ở `app.bootstrap-admin.*` trong `application.properties`, rồi tạo tài khoản cư dân ở màn hình Tài khoản.

---

## Cấu trúc thư mục (`frontend/src/`)

```text
src/
├── components/
│   ├── layout/          # AppSidebar, AppLayout (thanh điều hướng, breadcrumb, theme)
│   ├── shared/          # PaymentFormDialog, ReceiptDialog (dùng chung)
│   └── ui/              # Các component chuẩn của shadcn/ui
├── context/             # AuthContext, ThemeContext (Sáng/Tối)
├── hooks/               # Custom hooks (use-mobile)
├── lib/                 # utils.ts (cn), format.ts (tiền VNĐ, ngày, kỳ thu, nhãn)
├── pages/
│   ├── account/         # AccountPage (hồ sơ & đổi mật khẩu)
│   ├── admin/           # Dashboard, Stats, Apartments, Households, Residents, Vehicles, Fees, Charges, Payments, Users
│   ├── auth/            # LoginPage
│   └── resident/        # ResidentHomePage, ResidentChargesPage, ResidentPaymentsPage
├── types/               # api.ts (DTO request/response & ApiError)
├── App.tsx              # Định tuyến & phân quyền theo role
└── index.css            # Tailwind v4 & biến màu theme BlueMoon
```

---

## Hướng dẫn phát triển & Quy ước code

1. **Chỉ dùng component trong `@/components/ui/*`**:
   - Không viết thẻ `<button>`, `<input>`, `<select>`, `<textarea>`, `<table>` HTML thuần trong `src/pages/**` hay `src/components/layout/**`, `src/components/shared/**`.
   - Khi cần thêm component mới của shadcn, cài bằng CLI:
     ```bash
     npx shadcn@latest add <ten-component>
     ```
2. **Định dạng dữ liệu**:
   - Luôn dùng các hàm trong `src/lib/format.ts` (`formatVnd`, `formatArea`, `formatDate`, `formatDateTime`, `formatPeriod`) để hiển thị thống nhất.
3. **Gọi backend**:
   - Trang chỉ gọi các hàm trong `@/api`, không tự `fetch`. Lỗi luôn là `ApiError`, `message` hiển thị được cho người dùng.
   - Cư dân (`RESIDENT`) chỉ gọi được công nợ và phiếu thu của hộ mình.
4. **Ngày giờ**:
   - Backend dùng ngày giờ không múi giờ. Lấy ngày hôm nay bằng `toIsoDate()`, kỳ thu bằng `currentPeriod()`, không dùng `toISOString()`.
