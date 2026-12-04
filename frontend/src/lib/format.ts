import type {
  ApartmentType,
  CalcMethod,
  ChangeType,
  FeeCategory,
  Gender,
  PaymentMethod,
  ResidentStatus,
  VehicleType,
} from "@/types/api";

export function formatVnd(amount: number | null | undefined): string {
  if (amount == null || Number.isNaN(amount)) return "0 ₫";
  return `${amount.toLocaleString("vi-VN")} ₫`;
}

export function formatArea(area: number | null | undefined): string {
  if (area == null) return "—";
  return `${area.toLocaleString("vi-VN", { maximumFractionDigits: 2 })} m²`;
}

export function formatDate(isoDate: string | null | undefined): string {
  if (!isoDate) return "—";
  const parts = isoDate.slice(0, 10).split("-");
  if (parts.length !== 3) return isoDate;
  return `${parts[2]}/${parts[1]}/${parts[0]}`;
}

export function formatDateTime(isoDateTime: string | null | undefined): string {
  if (!isoDateTime) return "—";
  const d = new Date(isoDateTime);
  if (Number.isNaN(d.getTime())) return isoDateTime;
  const hh = String(d.getHours()).padStart(2, "0");
  const mm = String(d.getMinutes()).padStart(2, "0");
  const dd = String(d.getDate()).padStart(2, "0");
  const mo = String(d.getMonth() + 1).padStart(2, "0");
  const yyyy = d.getFullYear();
  return `${hh}:${mm} ${dd}/${mo}/${yyyy}`;
}

export function formatPeriod(period: string | null | undefined): string {
  if (!period) return "—";
  const parts = period.slice(0, 10).split("-");
  if (parts.length < 2) return period;
  return `Tháng ${parts[1]}/${parts[0]}`;
}

/** Ngày theo múi giờ của máy (toISOString() là giờ UTC, lệch một ngày trước 7h sáng ở Việt Nam). */
export function toIsoDate(date: Date = new Date()): string {
  const mm = String(date.getMonth() + 1).padStart(2, "0");
  const dd = String(date.getDate()).padStart(2, "0");
  return `${date.getFullYear()}-${mm}-${dd}`;
}

/** Kỳ thu (ngày 1) của tháng này; offset -1 = tháng trước. */
export function currentPeriod(offset = 0): string {
  const now = new Date();
  return toIsoDate(new Date(now.getFullYear(), now.getMonth() + offset, 1));
}

/** Hạn nộp mặc định: ngày `day` của tháng thuộc kỳ (luôn không trước kỳ). */
export function defaultDueDate(period: string, day = 15): string {
  return `${period.slice(0, 7)}-${String(day).padStart(2, "0")}`;
}

export function monthInputToPeriod(monthValue: string): string {
  if (!monthValue) return currentPeriod();
  return `${monthValue.slice(0, 7)}-01`;
}

export function periodToMonthInput(period: string): string {
  return period.slice(0, 7);
}

export function expectedTypeForFloor(floor: number): ApartmentType {
  if (floor === 1) return "KIOT";
  if (floor <= 5) return "PODIUM";
  if (floor <= 29) return "RESIDENTIAL";
  return "PENTHOUSE";
}

export const APARTMENT_TYPE_LABEL: Record<ApartmentType, string> = {
  KIOT: "Kiot (Tầng 1)",
  PODIUM: "Tầng đế (2–5)",
  RESIDENTIAL: "Căn hộ ở (6–29)",
  PENTHOUSE: "Penthouse (Tầng 30)",
};

export const GENDER_LABEL: Record<Gender, string> = {
  MALE: "Nam",
  FEMALE: "Nữ",
  OTHER: "Khác",
};

export const RESIDENT_STATUS_LABEL: Record<ResidentStatus, string> = {
  PERMANENT: "Thường trú",
  TEMPORARY: "Tạm trú",
  ABSENT: "Tạm vắng",
  MOVED_OUT: "Đã chuyển đi",
};

export const CHANGE_TYPE_LABEL: Record<ChangeType, string> = {
  TAM_VANG: "Tạm vắng",
  TAM_TRU: "Tạm trú",
  CHUYEN_DEN: "Chuyển đến",
  CHUYEN_DI: "Chuyển đi",
};

export const VEHICLE_TYPE_LABEL: Record<VehicleType, string> = {
  MOTORBIKE: "Xe máy",
  CAR: "Ô tô",
};

export const FEE_CATEGORY_LABEL: Record<FeeCategory, string> = {
  MANDATORY: "Bắt buộc",
  VOLUNTARY: "Tự nguyện",
  COLLECTION_ON_BEHALF: "Thu hộ",
};

export const CALC_METHOD_LABEL: Record<CalcMethod, string> = {
  PER_M2: "Theo diện tích (m²)",
  PER_VEHICLE: "Theo phương tiện",
  FIXED: "Cố định theo hộ",
  MANUAL: "Nhập tay từng hộ",
};

export const PAYMENT_METHOD_LABEL: Record<PaymentMethod, string> = {
  CASH: "Tiền mặt",
  BANK_TRANSFER: "Chuyển khoản",
};

export const ALLOWED_FEE_COMBINATIONS: Record<FeeCategory, CalcMethod[]> = {
  MANDATORY: ["PER_M2", "PER_VEHICLE", "FIXED"],
  VOLUNTARY: ["MANUAL"],
  COLLECTION_ON_BEHALF: ["MANUAL"],
};
