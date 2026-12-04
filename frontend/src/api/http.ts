import { ApiError, type ErrorResponse } from "@/types/api";

const env: Record<string, string | undefined> = import.meta.env;
const BASE_URL = (env.VITE_API_URL ?? "http://localhost:8080").replace(/\/+$/, "");
const TOKEN_KEY = "bluemoon_token";
const LOGIN_PATH = "/api/auth/login";

export const getToken = () => localStorage.getItem(TOKEN_KEY);
export const setToken = (token: string) => localStorage.setItem(TOKEN_KEY, token);
export const clearToken = () => localStorage.removeItem(TOKEN_KEY);

let unauthorizedHandler: () => void = () => {};

/** AuthContext đăng ký: gọi khi token hết hạn hoặc tài khoản bị khóa, để quay về trang đăng nhập. */
export function onUnauthorized(handler: () => void) {
  unauthorizedHandler = handler;
}

const FIELD_LABEL: Record<string, string> = {
  username: "Tên đăng nhập",
  password: "Mật khẩu",
  oldPassword: "Mật khẩu hiện tại",
  newPassword: "Mật khẩu mới",
  fullName: "Họ tên",
  email: "Email",
  phoneNumber: "Số điện thoại",
  role: "Vai trò",
  residentId: "Nhân khẩu",
  apartmentId: "Căn hộ",
  apartmentCode: "Mã căn hộ",
  apartmentFloor: "Tầng",
  apartmentArea: "Diện tích",
  apartmentType: "Loại căn hộ",
  note: "Ghi chú",
  householdId: "Hộ gia đình",
  householdCode: "Mã hộ",
  moveInDate: "Ngày chuyển vào",
  moveOutDate: "Ngày chuyển đi",
  dateOfBirth: "Ngày sinh",
  gender: "Giới tính",
  idNumber: "Số CCCD",
  relationToOwner: "Quan hệ với chủ hộ",
  residentStatus: "Trạng thái",
  changeType: "Loại biến đổi",
  fromDate: "Từ ngày",
  toDate: "Đến ngày",
  plateNumber: "Biển số",
  vehicleType: "Loại xe",
  brand: "Hãng xe",
  registeredDate: "Ngày đăng ký",
  feeId: "Khoản thu",
  feeName: "Tên khoản thu",
  feeCategory: "Phân loại",
  calcMethod: "Cách tính",
  description: "Mô tả",
  startDate: "Ngày bắt đầu",
  endDate: "Ngày kết thúc",
  appliesTo: "Đối tượng áp dụng",
  effectiveFrom: "Ngày hiệu lực",
  period: "Kỳ thu",
  periodFirstDayOfMonth: "Kỳ thu",
  amount: "Số tiền",
  amountDue: "Số tiền phải thu",
  dueDate: "Hạn nộp",
  chargeId: "Công nợ",
  method: "Phương thức",
  paidAt: "Thời gian nộp",
};

/** Thông báo mặc định của Bean Validation là tiếng Anh. */
const VALIDATION_TEXT: Array<[RegExp, string]> = [
  [/^must not be (null|blank|empty)$/, "không được để trống"],
  [/^size must be between 0 and (\d+)$/, "tối đa $1 ký tự"],
  [/^size must be between (\d+) and (\d+)$/, "phải từ $1 đến $2 ký tự"],
  [/^must be greater than or equal to (\d+)$/, "phải từ $1 trở lên"],
  [/^must be greater than (\d+)$/, "phải lớn hơn $1"],
  [/^must be less than or equal to (\d+)$/, "không được lớn hơn $1"],
  [/^must be a past date$/, "phải là ngày trong quá khứ"],
  [/^must be a date in the past or in the present$/, "không được ở tương lai"],
  [/^must be a well-formed email address$/, "không đúng định dạng"],
  [/^numeric value out of bounds.*$/, "có quá nhiều chữ số"],
  [/^must match .*$/, "không hợp lệ"],
];

function translateValidation(message: string): string {
  const rule = VALIDATION_TEXT.find(([pattern]) => pattern.test(message));
  return rule ? message.replace(rule[0], rule[1]) : message;
}

function toApiError(status: number, text: string): ApiError {
  let body: Partial<ErrorResponse>;
  try {
    body = JSON.parse(text) as Partial<ErrorResponse>;
  } catch {
    body = {};
  }
  const message = body.message ?? `Máy chủ trả về lỗi ${status}`;
  const fieldErrors = body.fieldErrors ?? null;
  if (!fieldErrors) return new ApiError(status, message);

  const details = Object.entries(fieldErrors).map(([field, error]) => {
    const texts = error.split("; ").map(translateValidation);
    return `${FIELD_LABEL[field] ?? field} ${[...new Set(texts)].join(", ")}`;
  });
  return new ApiError(status, `${message}: ${details.join("; ")}`, fieldErrors);
}

export type Query = Record<string, string | number | null | undefined>;

async function request<T>(method: string, path: string, body?: unknown, query: Query = {}): Promise<T> {
  const params = new URLSearchParams();
  for (const [key, value] of Object.entries(query)) {
    if (value != null && value !== "") params.set(key, String(value));
  }
  const url = `${BASE_URL}${path}${params.size > 0 ? `?${params}` : ""}`;

  const isLogin = path === LOGIN_PATH;
  const token = isLogin ? null : getToken();
  const headers: Record<string, string> = {};
  if (token) headers.Authorization = `Bearer ${token}`;
  if (body !== undefined) headers["Content-Type"] = "application/json";

  let res: Response;
  let text: string;
  try {
    res = await fetch(url, { method, headers, body: JSON.stringify(body) });
    text = await res.text();
  } catch {
    throw new ApiError(0, "Không kết nối được máy chủ. Vui lòng kiểm tra mạng hoặc thử lại sau.");
  }

  if (!res.ok) {
    // So với token hiện tại: phản hồi 401 trễ của phiên cũ không được đăng xuất phiên vừa đăng nhập
    if (res.status === 401 && !isLogin && getToken() === token) {
      clearToken();
      unauthorizedHandler();
    }
    throw toApiError(res.status, text);
  }

  if (!text) return undefined as T; // 204
  try {
    return JSON.parse(text) as T;
  } catch {
    throw new ApiError(res.status, "Phản hồi của máy chủ không hợp lệ. Kiểm tra lại VITE_API_URL.");
  }
}

export const http = {
  get: <T>(path: string, query?: Query) => request<T>("GET", path, undefined, query),
  post: <T>(path: string, body?: unknown) => request<T>("POST", path, body),
  put: <T>(path: string, body?: unknown) => request<T>("PUT", path, body),
  patch: <T>(path: string, body?: unknown) => request<T>("PATCH", path, body),
};
