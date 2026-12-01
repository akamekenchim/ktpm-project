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

## Tài khoản dùng thử & Dữ liệu Mock

Hiện tại toàn bộ API được mock trực tiếp tại `src/mocks/api.ts` và lưu trạng thái trên `localStorage` (`bluemoon_mock_db_v1`). Bạn có thể bấm nút **"Khôi phục mẫu"** trên thanh topbar bất kỳ lúc nào để đặt lại dữ liệu về trạng thái ban đầu.

| Vai trò | Tên đăng nhập | Mật khẩu | Ghi chú |
|---|---|---|---|
| `ADMIN` | `admin` | `admin123` | Toàn quyền quản trị & thống kê |
| `RESIDENT` | `cudan.p601` | `cudan123` | Cư dân căn P601 (hộ `HK-P601`) |
| `RESIDENT` | `cudan.p1202` | `cudan123` | Cư dân căn P1202 (hộ `HK-P1202`) |
| `RESIDENT` | `cudan.khoa` | `cudan123` | Tài khoản bị khóa (test lỗi `401`) |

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
├── mocks/               # seed.ts, db.ts, api.ts (Mock DB + 9 phân hệ API)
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
3. **Chuyển sang gọi Backend thật**:
   - Khi backend Spring Boot hoàn thiện các endpoint và Spring Security (JWT), chỉ cần thay phần cài đặt các hàm trong `src/mocks/api.ts` bằng `fetch` / `axios` gọi tới `http://localhost:8080/api/...` kèm header `Authorization: Bearer <token>` (giữ nguyên chữ ký hàm và kiểu trả về trong `src/types/api.ts`).
