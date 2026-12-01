import { expectedTypeForFloor } from "@/lib/format";
import {
  ApiError,
  type AddApartmentRequest,
  type AddChangeLogRequest,
  type AddFeeRateRequest,
  type AddFeeRequest,
  type AddHouseholdRequest,
  type AddManualChargeRequest,
  type AddPaymentRequest,
  type AddResidentRequest,
  type AddVehicleRequest,
  type ApartmentResponse,
  type ChangeLogResponse,
  type ChangePasswordRequest,
  type ChargeResponse,
  type CollectedBetweenResponse,
  type ContributionMatrixResponse,
  type EndChangeLogRequest,
  type FeeRateResponse,
  type FeeResponse,
  type FeeStatsResponse,
  type GenerateChargesRequest,
  type GenerateChargesResult,
  type HouseholdResponse,
  type LoginRequest,
  type LoginResponse,
  type MoveOutRequest,
  type OverviewStatsResponse,
  type PaymentResponse,
  type PeriodStatsResponse,
  type RegisterRequest,
  type ResidentResponse,
  type ResidentStatus,
  type UpdateAccountRequest,
  type UpdateApartmentRequest,
  type UpdateChargeRequest,
  type UpdateFeeRequest,
  type UpdateHouseholdRequest,
  type UpdateResidentRequest,
  type UpdateVehicleRequest,
  type UserAccountResponse,
  type VehicleResponse,
} from "@/types/api";
import { loadDb, loadSession, nextId, resetDb, saveDb, saveSession } from "./db";
import type { DbFeeRate, DbHousehold, DbResident, DbUserAccount, MockDatabase } from "./seed";

const delay = (ms = 80) => new Promise((resolve) => setTimeout(resolve, ms));

function requireAuth(db: MockDatabase, requiredRole?: "ADMIN"): DbUserAccount {
  const session = loadSession();
  if (!session) {
    throw new ApiError(401, "Vui lòng đăng nhập để tiếp tục");
  }
  const user = db.users.find((u) => u.userId === session.userId);
  if (!user || !user.enabled) {
    saveSession(null);
    throw new ApiError(401, "Phiên đăng nhập không hợp lệ hoặc tài khoản đã bị khóa");
  }
  if (requiredRole && user.role !== requiredRole) {
    throw new ApiError(403, "Bạn không có quyền thực hiện thao tác này");
  }
  return user;
}

function toUserResponse(u: DbUserAccount): UserAccountResponse {
  return {
    userId: u.userId,
    username: u.username,
    fullName: u.fullName,
    email: u.email,
    phoneNumber: u.phoneNumber,
    role: u.role,
    residentId: u.residentId,
    enabled: u.enabled,
    createdAt: u.createdAt,
  };
}

function toHouseholdResponse(db: MockDatabase, h: DbHousehold): HouseholdResponse {
  const apt = db.apartments.find((a) => a.apartmentId === h.apartmentId);
  return {
    householdId: h.householdId,
    apartmentId: h.apartmentId,
    apartmentCode: apt?.apartmentCode ?? "—",
    householdCode: h.householdCode,
    moveInDate: h.moveInDate,
    moveOutDate: h.moveOutDate,
    householdStatus: h.householdStatus,
  };
}

function toResidentResponse(db: MockDatabase, r: DbResident): ResidentResponse {
  const hh = db.households.find((h) => h.householdId === r.householdId);
  return {
    residentId: r.residentId,
    householdId: r.householdId,
    householdCode: hh?.householdCode ?? "—",
    fullName: r.fullName,
    dateOfBirth: r.dateOfBirth,
    gender: r.gender,
    idNumber: r.idNumber,
    phoneNumber: r.phoneNumber,
    relationToOwner: r.relationToOwner,
    residentStatus: r.residentStatus,
  };
}

function toChargeResponse(db: MockDatabase, c: MockDatabase["charges"][number]): ChargeResponse {
  const hh = db.households.find((h) => h.householdId === c.householdId);
  const apt = hh ? db.apartments.find((a) => a.apartmentId === hh.apartmentId) : undefined;
  const fee = db.fees.find((f) => f.feeId === c.feeId);
  const creator = db.users.find((u) => u.userId === c.createdBy);
  const paidAmount = db.payments
    .filter((p) => p.chargeId === c.chargeId)
    .reduce((sum, p) => sum + p.amount, 0);
  return {
    chargeId: c.chargeId,
    householdId: c.householdId,
    householdCode: hh?.householdCode ?? "—",
    apartmentCode: apt?.apartmentCode ?? "—",
    feeId: c.feeId,
    feeName: fee?.feeName ?? "—",
    feeCategory: fee?.feeCategory ?? "MANDATORY",
    calcMethod: fee?.calcMethod ?? "MANUAL",
    period: c.period,
    amountDue: c.amountDue,
    paidAmount,
    remaining: Math.max(0, c.amountDue - paidAmount),
    dueDate: c.dueDate,
    createdAt: c.createdAt,
    createdByUsername: creator?.username ?? "system",
  };
}

function toPaymentResponse(db: MockDatabase, p: MockDatabase["payments"][number]): PaymentResponse {
  const charge = db.charges.find((c) => c.chargeId === p.chargeId);
  const hh = charge ? db.households.find((h) => h.householdId === charge.householdId) : undefined;
  const fee = charge ? db.fees.find((f) => f.feeId === charge.feeId) : undefined;
  const collector = db.users.find((u) => u.userId === p.collectedBy);
  const totalPaidUpToNow = charge
    ? db.payments
        .filter((x) => x.chargeId === charge.chargeId && x.paymentId <= p.paymentId)
        .reduce((s, x) => s + x.amount, 0)
    : 0;
  return {
    paymentId: p.paymentId,
    chargeId: p.chargeId,
    householdId: hh?.householdId ?? 0,
    householdCode: hh?.householdCode ?? "—",
    feeId: fee?.feeId ?? 0,
    feeName: fee?.feeName ?? "—",
    period: charge?.period ?? "",
    amount: p.amount,
    remainingAfter: charge ? Math.max(0, charge.amountDue - totalPaidUpToNow) : 0,
    paidAt: p.paidAt,
    method: p.method,
    receiptNo: p.receiptNo,
    collectedByUsername: collector?.username ?? "admin",
    note: p.note,
  };
}

function getEffectiveRateOptional(
  db: MockDatabase,
  feeId: number,
  appliesTo: "ALL" | "MOTORBIKE" | "CAR",
  date: string
): number | null {
  const fee = db.fees.find((f) => f.feeId === feeId);
  if (!fee || fee.status !== "ACTIVE") return null;
  const matches = db.feeRates
    .filter(
      (fr) =>
        fr.feeId === feeId &&
        fr.appliesTo === appliesTo &&
        fr.effectiveFrom <= date &&
        (fr.effectiveTo === null || fr.effectiveTo >= date)
    )
    .sort((a, b) => b.effectiveFrom.localeCompare(a.effectiveFrom));
  return matches.length > 0 ? matches[0].amount : null;
}

function isFirstDayOfMonth(dateStr: string): boolean {
  return /^\d{4}-\d{2}-01$/.test(dateStr);
}

function endOfMonth(period: string): string {
  const [y, m] = period.split("-").map(Number);
  const lastDay = new Date(y, m, 0).getDate();
  return `${y}-${String(m).padStart(2, "0")}-${String(lastDay).padStart(2, "0")}`;
}

function prevDay(dateStr: string): string {
  const d = new Date(`${dateStr}T00:00:00`);
  d.setDate(d.getDate() - 1);
  return d.toISOString().slice(0, 10);
}

// =====================================================================
// AUTH & USERS
// =====================================================================
export const authApi = {
  async login(req: LoginRequest): Promise<LoginResponse> {
    await delay();
    const db = loadDb();
    const user = db.users.find((u) => u.username === req.username.trim());
    if (!user || user.password !== req.password || !user.enabled) {
      throw new ApiError(401, "Tên đăng nhập hoặc mật khẩu không đúng");
    }
    const expiresAt = new Date(Date.now() + 8 * 60 * 60 * 1000).toISOString();
    const token = `mock-jwt-${user.userId}-${Date.now()}`;
    saveSession({ token, userId: user.userId, expiresAt });
    return { token, expiresAt, user: toUserResponse(user) };
  },

  async me(): Promise<UserAccountResponse> {
    await delay(40);
    const db = loadDb();
    const user = requireAuth(db);
    return toUserResponse(user);
  },

  logout(): void {
    saveSession(null);
  },

  async resetDemoData(): Promise<void> {
    await delay(100);
    resetDb();
  },
};

export const userApi = {
  async getAll(): Promise<UserAccountResponse[]> {
    await delay();
    const db = loadDb();
    requireAuth(db, "ADMIN");
    return db.users.map(toUserResponse);
  },

  async register(req: RegisterRequest): Promise<UserAccountResponse> {
    await delay();
    const db = loadDb();
    requireAuth(db, "ADMIN");
    if (db.users.some((u) => u.username === req.username.trim())) {
      throw new ApiError(409, "Tên đăng nhập đã tồn tại");
    }
    if (req.email && db.users.some((u) => u.email === req.email?.trim())) {
      throw new ApiError(409, "Email đã được sử dụng");
    }
    if (req.role === "RESIDENT" && !req.residentId) {
      throw new ApiError(400, "Tài khoản cư dân phải gắn với một nhân khẩu");
    }
    if (req.residentId) {
      const resident = db.residents.find((r) => r.residentId === req.residentId);
      if (!resident) throw new ApiError(404, "Không tìm thấy nhân khẩu");
      if (db.users.some((u) => u.residentId === req.residentId)) {
        throw new ApiError(409, "Cư dân này đã có tài khoản");
      }
    }
    const created: DbUserAccount = {
      userId: nextId(db.users, (u) => u.userId),
      username: req.username.trim(),
      password: req.password,
      fullName: req.fullName?.trim() || null,
      email: req.email?.trim() || null,
      phoneNumber: req.phoneNumber?.trim() || null,
      role: req.role,
      residentId: req.residentId ?? null,
      enabled: true,
      createdAt: new Date().toISOString(),
    };
    db.users.push(created);
    saveDb(db);
    return toUserResponse(created);
  },

  async updateMe(req: UpdateAccountRequest): Promise<UserAccountResponse> {
    await delay();
    const db = loadDb();
    const user = requireAuth(db);
    if (req.email && req.email.trim() !== user.email) {
      if (db.users.some((u) => u.email === req.email?.trim() && u.userId !== user.userId)) {
        throw new ApiError(409, "Email đã được sử dụng bởi tài khoản khác");
      }
      user.email = req.email.trim();
    }
    if (req.fullName !== undefined) user.fullName = req.fullName.trim() || null;
    if (req.phoneNumber !== undefined) user.phoneNumber = req.phoneNumber.trim() || null;
    saveDb(db);
    return toUserResponse(user);
  },

  async changeMyPassword(req: ChangePasswordRequest): Promise<void> {
    await delay();
    const db = loadDb();
    const user = requireAuth(db);
    if (user.password !== req.oldPassword) {
      throw new ApiError(409, "Mật khẩu cũ không chính xác");
    }
    if (req.newPassword.length < 7 || req.newPassword.length > 72) {
      throw new ApiError(400, "Mật khẩu mới phải từ 7 đến 72 ký tự");
    }
    if (req.newPassword === req.oldPassword) {
      throw new ApiError(409, "Mật khẩu mới phải khác mật khẩu cũ");
    }
    user.password = req.newPassword;
    saveDb(db);
  },

  async setEnabled(userId: number, enabled: boolean): Promise<UserAccountResponse> {
    await delay();
    const db = loadDb();
    const admin = requireAuth(db, "ADMIN");
    const target = db.users.find((u) => u.userId === userId);
    if (!target) throw new ApiError(404, "Không tìm thấy tài khoản");
    if (target.userId === admin.userId && !enabled) {
      throw new ApiError(409, "Không thể tự khóa tài khoản đang đăng nhập");
    }
    target.enabled = enabled;
    saveDb(db);
    return toUserResponse(target);
  },
};

// =====================================================================
// APARTMENT
// =====================================================================
export const apartmentApi = {
  async getAll(status?: string): Promise<ApartmentResponse[]> {
    await delay();
    const db = loadDb();
    requireAuth(db);
    const list = status
      ? db.apartments.filter((a) => a.apartmentStatus === status)
      : db.apartments;
    return [...list].sort((a, b) => a.apartmentFloor - b.apartmentFloor);
  },

  async add(req: AddApartmentRequest): Promise<ApartmentResponse> {
    await delay();
    const db = loadDb();
    requireAuth(db, "ADMIN");
    if (db.apartments.some((a) => a.apartmentCode.toLowerCase() === req.apartmentCode.trim().toLowerCase())) {
      throw new ApiError(409, "Mã căn hộ đã tồn tại");
    }
    const expected = expectedTypeForFloor(req.apartmentFloor);
    if (req.apartmentType !== expected) {
      throw new ApiError(409, `Tầng ${req.apartmentFloor} bắt buộc phải có loại căn hộ ${expected}`);
    }
    const created = {
      apartmentId: nextId(db.apartments, (a) => a.apartmentId),
      apartmentCode: req.apartmentCode.trim().toUpperCase(),
      apartmentFloor: req.apartmentFloor,
      apartmentArea: req.apartmentArea,
      apartmentType: req.apartmentType,
      apartmentStatus: "VACANT" as const,
      note: req.note?.trim() || null,
    };
    db.apartments.push(created);
    saveDb(db);
    return created;
  },

  async update(apartmentId: number, req: UpdateApartmentRequest): Promise<ApartmentResponse> {
    await delay();
    const db = loadDb();
    requireAuth(db, "ADMIN");
    const apt = db.apartments.find((a) => a.apartmentId === apartmentId);
    if (!apt) throw new ApiError(404, "Không tìm thấy căn hộ");
    if (req.apartmentType) {
      const expected = expectedTypeForFloor(apt.apartmentFloor);
      if (req.apartmentType !== expected) {
        throw new ApiError(409, `Tầng ${apt.apartmentFloor} bắt buộc phải có loại căn hộ ${expected}`);
      }
      apt.apartmentType = req.apartmentType;
    }
    if (req.apartmentArea !== undefined) apt.apartmentArea = req.apartmentArea;
    if (req.note !== undefined) apt.note = req.note.trim() || null;
    saveDb(db);
    return apt;
  },

  async getHouseholds(apartmentId: number): Promise<HouseholdResponse[]> {
    await delay();
    const db = loadDb();
    requireAuth(db);
    const apt = db.apartments.find((a) => a.apartmentId === apartmentId);
    if (!apt) throw new ApiError(404, "Không tìm thấy căn hộ");
    return db.households
      .filter((h) => h.apartmentId === apartmentId)
      .sort((a, b) => b.moveInDate.localeCompare(a.moveInDate))
      .map((h) => toHouseholdResponse(db, h));
  },
};

// =====================================================================
// HOUSEHOLD
// =====================================================================
export const householdApi = {
  async getAll(status?: string): Promise<HouseholdResponse[]> {
    await delay();
    const db = loadDb();
    requireAuth(db);
    const list = status
      ? db.households.filter((h) => h.householdStatus === status)
      : db.households;
    return list.map((h) => toHouseholdResponse(db, h));
  },

  async getById(householdId: number): Promise<HouseholdResponse> {
    await delay(40);
    const db = loadDb();
    requireAuth(db);
    const hh = db.households.find((h) => h.householdId === householdId);
    if (!hh) throw new ApiError(404, "Không tìm thấy hộ gia đình");
    return toHouseholdResponse(db, hh);
  },

  async add(req: AddHouseholdRequest): Promise<HouseholdResponse> {
    await delay();
    const db = loadDb();
    requireAuth(db, "ADMIN");
    const apt = db.apartments.find((a) => a.apartmentId === req.apartmentId);
    if (!apt) throw new ApiError(404, "Không tìm thấy căn hộ");
    if (db.households.some((h) => h.householdCode.toLowerCase() === req.householdCode.trim().toLowerCase())) {
      throw new ApiError(409, "Mã hộ gia đình đã tồn tại");
    }
    if (db.households.some((h) => h.apartmentId === req.apartmentId && h.householdStatus === "ACTIVE")) {
      throw new ApiError(409, "Căn hộ này đang có hộ gia đình sinh sống");
    }
    const prevHouseholds = db.households
      .filter((h) => h.apartmentId === req.apartmentId && h.moveOutDate)
      .sort((a, b) => b.moveInDate.localeCompare(a.moveInDate));
    if (prevHouseholds.length > 0 && req.moveInDate < (prevHouseholds[0].moveOutDate ?? "")) {
      throw new ApiError(409, "Ngày chuyển vào không được trước ngày chuyển đi của hộ trước");
    }
    const created: DbHousehold = {
      householdId: nextId(db.households, (h) => h.householdId),
      apartmentId: req.apartmentId,
      householdCode: req.householdCode.trim().toUpperCase(),
      moveInDate: req.moveInDate,
      moveOutDate: null,
      householdStatus: "ACTIVE",
    };
    db.households.push(created);
    apt.apartmentStatus = "OCCUPIED";
    saveDb(db);
    return toHouseholdResponse(db, created);
  },

  async update(householdId: number, req: UpdateHouseholdRequest): Promise<HouseholdResponse> {
    await delay();
    const db = loadDb();
    requireAuth(db, "ADMIN");
    const hh = db.households.find((h) => h.householdId === householdId);
    if (!hh) throw new ApiError(404, "Không tìm thấy hộ gia đình");
    if (req.householdCode && req.householdCode.trim() !== hh.householdCode) {
      if (db.households.some((h) => h.householdCode.toLowerCase() === req.householdCode!.trim().toLowerCase())) {
        throw new ApiError(409, "Mã hộ gia đình đã tồn tại");
      }
      hh.householdCode = req.householdCode.trim().toUpperCase();
    }
    if (req.moveInDate) {
      if (hh.moveOutDate && req.moveInDate > hh.moveOutDate) {
        throw new ApiError(409, "Ngày chuyển vào không được sau ngày chuyển đi");
      }
      hh.moveInDate = req.moveInDate;
    }
    saveDb(db);
    return toHouseholdResponse(db, hh);
  },

  async moveOut(householdId: number, req: MoveOutRequest): Promise<HouseholdResponse> {
    await delay();
    const db = loadDb();
    requireAuth(db, "ADMIN");
    const hh = db.households.find((h) => h.householdId === householdId);
    if (!hh) throw new ApiError(404, "Không tìm thấy hộ gia đình");
    if (hh.householdStatus !== "ACTIVE") {
      throw new ApiError(409, "Hộ gia đình này đã chuyển đi trước đó");
    }
    if (req.moveOutDate < hh.moveInDate) {
      throw new ApiError(409, "Ngày chuyển đi không được trước ngày chuyển vào");
    }
    hh.moveOutDate = req.moveOutDate;
    hh.householdStatus = "MOVED_OUT";
    const apt = db.apartments.find((a) => a.apartmentId === hh.apartmentId);
    if (apt) apt.apartmentStatus = "VACANT";
    db.residents.forEach((r) => {
      if (r.householdId === householdId && r.residentStatus !== "MOVED_OUT") {
        r.residentStatus = "MOVED_OUT";
      }
    });
    db.vehicles.forEach((v) => {
      if (v.householdId === householdId && v.vehicleStatus === "ACTIVE") {
        v.vehicleStatus = "CANCELLED";
      }
    });
    saveDb(db);
    return toHouseholdResponse(db, hh);
  },
};

// =====================================================================
// RESIDENT & CHANGE LOG
// =====================================================================
export const residentApi = {
  async search(name?: string, status?: string, householdId?: number): Promise<ResidentResponse[]> {
    await delay();
    const db = loadDb();
    requireAuth(db);
    let list = db.residents;
    if (householdId) {
      list = list.filter((r) => r.householdId === householdId);
    }
    if (status) {
      list = list.filter((r) => r.residentStatus === status);
    }
    if (name && name.trim()) {
      const q = name.trim().toLowerCase();
      list = list.filter(
        (r) => r.fullName.toLowerCase().includes(q) || (r.idNumber ?? "").includes(q)
      );
    }
    return list.map((r) => toResidentResponse(db, r));
  },

  async add(req: AddResidentRequest): Promise<ResidentResponse> {
    await delay();
    const db = loadDb();
    requireAuth(db, "ADMIN");
    const hh = db.households.find((h) => h.householdId === req.householdId);
    if (!hh) throw new ApiError(404, "Không tìm thấy hộ gia đình");
    if (hh.householdStatus !== "ACTIVE") {
      throw new ApiError(409, "Hộ gia đình đã chuyển đi, không thể thêm nhân khẩu");
    }
    const idNumber = req.idNumber?.trim() || null;
    if (idNumber && db.residents.some((r) => r.idNumber === idNumber)) {
      throw new ApiError(409, "Số CCCD đã tồn tại");
    }
    const created: DbResident = {
      residentId: nextId(db.residents, (r) => r.residentId),
      householdId: req.householdId,
      fullName: req.fullName.trim(),
      dateOfBirth: req.dateOfBirth || null,
      gender: req.gender ?? null,
      idNumber,
      phoneNumber: req.phoneNumber?.trim() || null,
      relationToOwner: req.relationToOwner.trim(),
      residentStatus: req.residentStatus ?? "PERMANENT",
    };
    db.residents.push(created);
    saveDb(db);
    return toResidentResponse(db, created);
  },

  async update(residentId: number, req: UpdateResidentRequest): Promise<ResidentResponse> {
    await delay();
    const db = loadDb();
    requireAuth(db, "ADMIN");
    const res = db.residents.find((r) => r.residentId === residentId);
    if (!res) throw new ApiError(404, "Không tìm thấy nhân khẩu");
    if (req.idNumber !== undefined) {
      const nextIdNum = req.idNumber?.trim() || null;
      if (nextIdNum && nextIdNum !== res.idNumber && db.residents.some((r) => r.idNumber === nextIdNum)) {
        throw new ApiError(409, "Số CCCD đã tồn tại");
      }
      res.idNumber = nextIdNum;
    }
    if (req.fullName !== undefined) res.fullName = req.fullName.trim();
    if (req.dateOfBirth !== undefined) res.dateOfBirth = req.dateOfBirth || null;
    if (req.gender !== undefined) res.gender = req.gender ?? null;
    if (req.phoneNumber !== undefined) res.phoneNumber = req.phoneNumber?.trim() || null;
    if (req.relationToOwner !== undefined) res.relationToOwner = req.relationToOwner.trim();
    saveDb(db);
    return toResidentResponse(db, res);
  },
};

export const changeLogApi = {
  async getHistory(residentId: number, type?: string): Promise<ChangeLogResponse[]> {
    await delay();
    const db = loadDb();
    requireAuth(db);
    const resident = db.residents.find((r) => r.residentId === residentId);
    if (!resident) throw new ApiError(404, "Không tìm thấy nhân khẩu");
    return db.changeLogs
      .filter((l) => l.residentId === residentId && (!type || l.changeType === type))
      .sort((a, b) => b.fromDate.localeCompare(a.fromDate) || b.residentLogId - a.residentLogId)
      .map((l) => ({
        ...l,
        residentName: resident.fullName,
      }));
  },

  async add(req: AddChangeLogRequest): Promise<ChangeLogResponse> {
    await delay();
    const db = loadDb();
    requireAuth(db, "ADMIN");
    const resident = db.residents.find((r) => r.residentId === req.residentId);
    if (!resident) throw new ApiError(404, "Không tìm thấy nhân khẩu");
    if (resident.residentStatus === "MOVED_OUT") {
      throw new ApiError(409, "Nhân khẩu đã chuyển đi, không thể ghi nhận biến đổi");
    }
    if (req.toDate && req.toDate < req.fromDate) {
      throw new ApiError(409, "Ngày kết thúc không được trước ngày bắt đầu");
    }
    if (req.changeType === "TAM_VANG") {
      if (resident.residentStatus !== "PERMANENT") {
        throw new ApiError(409, "Chỉ nhân khẩu thường trú mới được ghi nhận tạm vắng");
      }
      if (db.changeLogs.some((l) => l.residentId === req.residentId && l.changeType === "TAM_VANG" && l.toDate === null)) {
        throw new ApiError(409, "Nhân khẩu đang có tạm vắng chưa kết thúc");
      }
    }
    const created = {
      residentLogId: nextId(db.changeLogs, (l) => l.residentLogId),
      residentId: req.residentId,
      changeType: req.changeType,
      fromDate: req.fromDate,
      toDate: req.toDate || null,
      note: req.note?.trim() || null,
    };
    const nextStatusMap: Record<AddChangeLogRequest["changeType"], ResidentStatus> = {
      TAM_VANG: "ABSENT",
      TAM_TRU: "TEMPORARY",
      CHUYEN_DEN: "PERMANENT",
      CHUYEN_DI: "MOVED_OUT",
    };
    resident.residentStatus = nextStatusMap[req.changeType];
    db.changeLogs.push(created);
    saveDb(db);
    return { ...created, residentName: resident.fullName };
  },

  async end(logId: number, req: EndChangeLogRequest): Promise<ChangeLogResponse> {
    await delay();
    const db = loadDb();
    requireAuth(db, "ADMIN");
    const log = db.changeLogs.find((l) => l.residentLogId === logId);
    if (!log) throw new ApiError(404, "Không tìm thấy bản ghi biến đổi nhân khẩu");
    if (log.changeType !== "TAM_VANG" && log.changeType !== "TAM_TRU") {
      throw new ApiError(409, "Chỉ có thể kết thúc bản ghi tạm vắng hoặc tạm trú");
    }
    if (log.toDate !== null) {
      throw new ApiError(409, "Bản ghi này đã được kết thúc");
    }
    if (req.toDate < log.fromDate) {
      throw new ApiError(409, "Ngày kết thúc không được trước ngày bắt đầu");
    }
    const resident = db.residents.find((r) => r.residentId === log.residentId);
    if (!resident || resident.residentStatus === "MOVED_OUT") {
      throw new ApiError(409, "Nhân khẩu đã chuyển đi, không thể kết thúc biến đổi");
    }
    log.toDate = req.toDate;
    resident.residentStatus = log.changeType === "TAM_VANG" ? "PERMANENT" : "MOVED_OUT";
    saveDb(db);
    return { ...log, residentName: resident.fullName };
  },
};

// =====================================================================
// VEHICLE
// =====================================================================
export const vehicleApi = {
  async getAll(filters?: { householdId?: number; status?: string; type?: string; plate?: string }): Promise<VehicleResponse[]> {
    await delay();
    const db = loadDb();
    requireAuth(db);
    let list = db.vehicles;
    if (filters?.householdId) list = list.filter((v) => v.householdId === filters.householdId);
    if (filters?.status) list = list.filter((v) => v.vehicleStatus === filters.status);
    if (filters?.type) list = list.filter((v) => v.vehicleType === filters.type);
    if (filters?.plate?.trim()) {
      const q = filters.plate.trim().toLowerCase();
      list = list.filter((v) => v.plateNumber.toLowerCase().includes(q));
    }
    return list.map((v) => {
      const hh = db.households.find((h) => h.householdId === v.householdId);
      return { ...v, householdCode: hh?.householdCode ?? "—" };
    });
  },

  async add(req: AddVehicleRequest): Promise<{ vehicle: VehicleResponse; reactivated: boolean }> {
    await delay();
    const db = loadDb();
    requireAuth(db, "ADMIN");
    const hh = db.households.find((h) => h.householdId === req.householdId);
    if (!hh) throw new ApiError(404, "Không tìm thấy hộ gia đình");
    if (hh.householdStatus !== "ACTIVE") {
      throw new ApiError(409, "Hộ gia đình đã chuyển đi, không thể đăng ký xe");
    }
    const plate = req.plateNumber.trim().toUpperCase();
    const existing = db.vehicles.find((v) => v.plateNumber.toUpperCase() === plate);
    if (existing) {
      if (existing.vehicleStatus === "ACTIVE") {
        throw new ApiError(409, "Biển số xe đã được đăng ký và đang hoạt động");
      }
      // Kích hoạt lại bản ghi đã CANCELLED
      existing.householdId = req.householdId;
      existing.vehicleType = req.vehicleType;
      existing.brand = req.brand?.trim() || null;
      existing.registeredDate = req.registeredDate || new Date().toISOString().slice(0, 10);
      existing.vehicleStatus = "ACTIVE";
      saveDb(db);
      return { vehicle: { ...existing, householdCode: hh.householdCode }, reactivated: true };
    }
    const created = {
      vehicleId: nextId(db.vehicles, (v) => v.vehicleId),
      householdId: req.householdId,
      plateNumber: plate,
      vehicleType: req.vehicleType,
      brand: req.brand?.trim() || null,
      registeredDate: req.registeredDate || new Date().toISOString().slice(0, 10),
      vehicleStatus: "ACTIVE" as const,
    };
    db.vehicles.push(created);
    saveDb(db);
    return { vehicle: { ...created, householdCode: hh.householdCode }, reactivated: false };
  },

  async update(vehicleId: number, req: UpdateVehicleRequest): Promise<VehicleResponse> {
    await delay();
    const db = loadDb();
    requireAuth(db, "ADMIN");
    const v = db.vehicles.find((x) => x.vehicleId === vehicleId);
    if (!v) throw new ApiError(404, "Không tìm thấy phương tiện");
    if (req.brand !== undefined) v.brand = req.brand?.trim() || null;
    saveDb(db);
    const hh = db.households.find((h) => h.householdId === v.householdId);
    return { ...v, householdCode: hh?.householdCode ?? "—" };
  },

  async cancel(vehicleId: number): Promise<VehicleResponse> {
    await delay();
    const db = loadDb();
    requireAuth(db, "ADMIN");
    const v = db.vehicles.find((x) => x.vehicleId === vehicleId);
    if (!v) throw new ApiError(404, "Không tìm thấy phương tiện");
    if (v.vehicleStatus !== "ACTIVE") {
      throw new ApiError(409, "Phương tiện này đã hủy đăng ký trước đó");
    }
    v.vehicleStatus = "CANCELLED";
    saveDb(db);
    const hh = db.households.find((h) => h.householdId === v.householdId);
    return { ...v, householdCode: hh?.householdCode ?? "—" };
  },
};

// =====================================================================
// FEE & FEE RATE
// =====================================================================
export const feeApi = {
  async search(filters?: { name?: string; category?: string; status?: string }): Promise<FeeResponse[]> {
    await delay();
    const db = loadDb();
    requireAuth(db);
    let list = db.fees;
    if (filters?.category) list = list.filter((f) => f.feeCategory === filters.category);
    if (filters?.status) list = list.filter((f) => f.status === filters.status);
    if (filters?.name?.trim()) {
      const q = filters.name.trim().toLowerCase();
      list = list.filter((f) => f.feeName.toLowerCase().includes(q));
    }
    return list.map((f) => {
      const creator = db.users.find((u) => u.userId === f.createdBy);
      return { ...f, createdByUsername: creator?.username ?? "admin" };
    });
  },

  async add(req: AddFeeRequest): Promise<FeeResponse> {
    await delay();
    const db = loadDb();
    const admin = requireAuth(db, "ADMIN");
    if (db.fees.some((f) => f.feeName.toLowerCase() === req.feeName.trim().toLowerCase())) {
      throw new ApiError(409, "Tên khoản thu đã tồn tại");
    }
    const validPair =
      (req.feeCategory === "MANDATORY" && ["PER_M2", "PER_VEHICLE", "FIXED"].includes(req.calcMethod)) ||
      ((req.feeCategory === "VOLUNTARY" || req.feeCategory === "COLLECTION_ON_BEHALF") &&
        req.calcMethod === "MANUAL");
    if (!validPair) {
      throw new ApiError(409, "Cặp loại khoản thu và cách tính không hợp lệ");
    }
    if (req.endDate && req.endDate < req.startDate) {
      throw new ApiError(409, "Ngày kết thúc không được trước ngày bắt đầu");
    }
    const created = {
      feeId: nextId(db.fees, (f) => f.feeId),
      feeName: req.feeName.trim(),
      feeCategory: req.feeCategory,
      calcMethod: req.calcMethod,
      description: req.description?.trim() || null,
      startDate: req.startDate,
      endDate: req.endDate || null,
      status: "ACTIVE" as const,
      createdBy: admin.userId,
    };
    db.fees.push(created);
    saveDb(db);
    return { ...created, createdByUsername: admin.username };
  },

  async update(feeId: number, req: UpdateFeeRequest): Promise<FeeResponse> {
    await delay();
    const db = loadDb();
    requireAuth(db, "ADMIN");
    const fee = db.fees.find((f) => f.feeId === feeId);
    if (!fee) throw new ApiError(404, "Không tìm thấy khoản thu");
    if (req.feeName && req.feeName.trim().toLowerCase() !== fee.feeName.toLowerCase()) {
      if (db.fees.some((f) => f.feeName.toLowerCase() === req.feeName!.trim().toLowerCase())) {
        throw new ApiError(409, "Tên khoản thu đã tồn tại");
      }
      fee.feeName = req.feeName.trim();
    }
    if (req.description !== undefined) fee.description = req.description?.trim() || null;
    if (req.endDate !== undefined) {
      if (req.endDate && req.endDate < fee.startDate) {
        throw new ApiError(409, "Ngày kết thúc không được trước ngày bắt đầu");
      }
      fee.endDate = req.endDate || null;
    }
    saveDb(db);
    const creator = db.users.find((u) => u.userId === fee.createdBy);
    return { ...fee, createdByUsername: creator?.username ?? "admin" };
  },

  async close(feeId: number): Promise<FeeResponse> {
    await delay();
    const db = loadDb();
    requireAuth(db, "ADMIN");
    const fee = db.fees.find((f) => f.feeId === feeId);
    if (!fee) throw new ApiError(404, "Không tìm thấy khoản thu");
    if (fee.status === "CLOSED") throw new ApiError(409, "Khoản thu đã đóng trước đó");
    fee.status = "CLOSED";
    saveDb(db);
    const creator = db.users.find((u) => u.userId === fee.createdBy);
    return { ...fee, createdByUsername: creator?.username ?? "admin" };
  },

  async getRates(feeId: number): Promise<FeeRateResponse[]> {
    await delay();
    const db = loadDb();
    requireAuth(db);
    return db.feeRates
      .filter((r) => r.feeId === feeId)
      .sort((a, b) => b.effectiveFrom.localeCompare(a.effectiveFrom));
  },

  async addRate(feeId: number, req: AddFeeRateRequest): Promise<FeeRateResponse> {
    await delay();
    const db = loadDb();
    requireAuth(db, "ADMIN");
    const fee = db.fees.find((f) => f.feeId === feeId);
    if (!fee) throw new ApiError(404, "Không tìm thấy khoản thu");
    if (fee.calcMethod === "MANUAL") {
      throw new ApiError(409, "Không thể thêm đơn giá cho khoản thu nhập tay (MANUAL)");
    }
    if ((fee.calcMethod === "PER_M2" || fee.calcMethod === "FIXED") && req.appliesTo !== "ALL") {
      throw new ApiError(409, "Khoản thu này chỉ áp dụng cho đối tượng ALL");
    }
    if (fee.calcMethod === "PER_VEHICLE" && req.appliesTo !== "MOTORBIKE" && req.appliesTo !== "CAR") {
      throw new ApiError(409, "Phí gửi xe chỉ áp dụng cho MOTORBIKE hoặc CAR");
    }
    if (req.amount < 0) {
      throw new ApiError(400, "Đơn giá không được âm");
    }
    const openRate = db.feeRates.find(
      (r) => r.feeId === feeId && r.appliesTo === req.appliesTo && r.effectiveTo === null
    );
    if (openRate) {
      if (req.effectiveFrom <= openRate.effectiveFrom) {
        throw new ApiError(409, "Ngày hiệu lực mới phải sau ngày hiệu lực của mức giá đang mở");
      }
      openRate.effectiveTo = prevDay(req.effectiveFrom);
    }
    const created: DbFeeRate = {
      feeRateId: nextId(db.feeRates, (r) => r.feeRateId),
      feeId,
      appliesTo: req.appliesTo,
      amount: req.amount,
      effectiveFrom: req.effectiveFrom,
      effectiveTo: null,
    };
    db.feeRates.push(created);
    saveDb(db);
    return created;
  },
};

// =====================================================================
// CHARGE
// =====================================================================
export const chargeApi = {
  async getByPeriod(period: string): Promise<ChargeResponse[]> {
    await delay();
    const db = loadDb();
    requireAuth(db);
    if (!isFirstDayOfMonth(period)) {
      throw new ApiError(400, "Kỳ thu phải là ngày đầu tiên của tháng (YYYY-MM-01)");
    }
    return db.charges
      .filter((c) => c.period === period)
      .map((c) => toChargeResponse(db, c));
  },

  async getUnpaid(period: string): Promise<ChargeResponse[]> {
    await delay();
    const db = loadDb();
    requireAuth(db);
    if (!isFirstDayOfMonth(period)) {
      throw new ApiError(400, "Kỳ thu phải là ngày đầu tiên của tháng (YYYY-MM-01)");
    }
    return db.charges
      .filter((c) => c.period === period)
      .map((c) => toChargeResponse(db, c))
      .filter((c) => c.remaining > 0);
  },

  async getOverdue(today = new Date().toISOString().slice(0, 10)): Promise<ChargeResponse[]> {
    await delay();
    const db = loadDb();
    requireAuth(db);
    return db.charges
      .map((c) => toChargeResponse(db, c))
      .filter((c) => c.remaining > 0 && c.dueDate !== null && c.dueDate < today);
  },

  async getByHousehold(householdId: number): Promise<ChargeResponse[]> {
    await delay();
    const db = loadDb();
    const user = requireAuth(db);
    if (user.role === "RESIDENT") {
      const resident = db.residents.find((r) => r.residentId === user.residentId);
      if (!resident || resident.householdId !== householdId) {
        throw new ApiError(403, "Bạn chỉ được xem công nợ của hộ gia đình mình");
      }
    }
    return db.charges
      .filter((c) => c.householdId === householdId)
      .sort((a, b) => b.period.localeCompare(a.period) || b.chargeId - a.chargeId)
      .map((c) => toChargeResponse(db, c));
  },

  async generate(req: GenerateChargesRequest): Promise<GenerateChargesResult> {
    await delay(140);
    const db = loadDb();
    const admin = requireAuth(db, "ADMIN");
    if (!isFirstDayOfMonth(req.period)) {
      throw new ApiError(400, "Kỳ thu phải là ngày 1 của tháng");
    }
    if (req.dueDate && req.dueDate < req.period) {
      throw new ApiError(409, "Hạn nộp không được trước ngày đầu kỳ");
    }
    const end = endOfMonth(req.period);
    const activeFees = db.fees.filter(
      (f) =>
        f.status === "ACTIVE" &&
        f.feeCategory === "MANDATORY" &&
        f.calcMethod !== "MANUAL" &&
        f.startDate <= end &&
        (f.endDate === null || f.endDate >= req.period)
    );
    const residingHouseholds = db.households.filter(
      (h) => h.moveInDate <= end && (h.moveOutDate === null || h.moveOutDate >= req.period)
    );

    let created = 0;
    let skippedExisting = 0;
    const skippedFees: string[] = [];

    for (const fee of activeFees) {
      let rateAll: number | null = null;
      let rateMoto: number | null = null;
      let rateCar: number | null = null;

      if (fee.calcMethod === "PER_M2" || fee.calcMethod === "FIXED") {
        rateAll = getEffectiveRateOptional(db, fee.feeId, "ALL", req.period);
        if (rateAll === null) {
          skippedFees.push(fee.feeName);
          continue;
        }
      } else if (fee.calcMethod === "PER_VEHICLE") {
        rateMoto = getEffectiveRateOptional(db, fee.feeId, "MOTORBIKE", req.period);
        rateCar = getEffectiveRateOptional(db, fee.feeId, "CAR", req.period);
        if (rateMoto === null || rateCar === null) {
          skippedFees.push(fee.feeName);
          continue;
        }
      }

      for (const hh of residingHouseholds) {
        const exists = db.charges.some(
          (c) => c.householdId === hh.householdId && c.feeId === fee.feeId && c.period === req.period
        );
        if (exists) {
          skippedExisting++;
          continue;
        }

        let amountDue = 0;
        if (fee.calcMethod === "PER_M2") {
          const apt = db.apartments.find((a) => a.apartmentId === hh.apartmentId);
          amountDue = Math.round((apt?.apartmentArea ?? 0) * (rateAll ?? 0));
        } else if (fee.calcMethod === "FIXED") {
          amountDue = rateAll ?? 0;
        } else if (fee.calcMethod === "PER_VEHICLE") {
          const motoCount = db.vehicles.filter(
            (v) => v.householdId === hh.householdId && v.vehicleType === "MOTORBIKE" && v.vehicleStatus === "ACTIVE"
          ).length;
          const carCount = db.vehicles.filter(
            (v) => v.householdId === hh.householdId && v.vehicleType === "CAR" && v.vehicleStatus === "ACTIVE"
          ).length;
          amountDue = motoCount * (rateMoto ?? 0) + carCount * (rateCar ?? 0);
          if (amountDue === 0) continue;
        }

        db.charges.push({
          chargeId: nextId(db.charges, (c) => c.chargeId),
          householdId: hh.householdId,
          feeId: fee.feeId,
          period: req.period,
          amountDue,
          dueDate: req.dueDate || null,
          createdAt: new Date().toISOString(),
          createdBy: admin.userId,
        });
        created++;
      }
    }

    saveDb(db);
    return { period: req.period, created, skippedExisting, skippedFees };
  },

  async addManual(req: AddManualChargeRequest): Promise<ChargeResponse> {
    await delay();
    const db = loadDb();
    const admin = requireAuth(db, "ADMIN");
    if (!isFirstDayOfMonth(req.period)) {
      throw new ApiError(400, "Kỳ thu phải là ngày 1 của tháng");
    }
    const hh = db.households.find((h) => h.householdId === req.householdId);
    if (!hh) throw new ApiError(404, "Không tìm thấy hộ gia đình");
    const fee = db.fees.find((f) => f.feeId === req.feeId);
    if (!fee) throw new ApiError(404, "Không tìm thấy khoản thu");
    if (fee.status !== "ACTIVE" || fee.calcMethod !== "MANUAL") {
      throw new ApiError(409, "Chỉ được nhập tay cho khoản thu MANUAL đang hoạt động");
    }
    if (req.amountDue < 0) throw new ApiError(400, "Số tiền phải thu không được âm");
    if (req.dueDate && req.dueDate < req.period) {
      throw new ApiError(409, "Hạn nộp không được trước ngày đầu kỳ");
    }
    if (db.charges.some((c) => c.householdId === req.householdId && c.feeId === req.feeId && c.period === req.period)) {
      throw new ApiError(409, "Hộ này đã có công nợ cho khoản thu và kỳ này");
    }
    const created = {
      chargeId: nextId(db.charges, (c) => c.chargeId),
      householdId: req.householdId,
      feeId: req.feeId,
      period: req.period,
      amountDue: req.amountDue,
      dueDate: req.dueDate || null,
      createdAt: new Date().toISOString(),
      createdBy: admin.userId,
    };
    db.charges.push(created);
    saveDb(db);
    return toChargeResponse(db, created);
  },

  async update(chargeId: number, req: UpdateChargeRequest): Promise<ChargeResponse> {
    await delay();
    const db = loadDb();
    requireAuth(db, "ADMIN");
    const charge = db.charges.find((c) => c.chargeId === chargeId);
    if (!charge) throw new ApiError(404, "Không tìm thấy công nợ");
    const paid = db.payments.filter((p) => p.chargeId === chargeId).reduce((s, p) => s + p.amount, 0);
    if (paid > 0) {
      throw new ApiError(409, "Không thể sửa công nợ đã có lần nộp tiền");
    }
    if (req.amountDue !== undefined) {
      if (req.amountDue < 0) throw new ApiError(400, "Số tiền không được âm");
      charge.amountDue = req.amountDue;
    }
    if (req.dueDate !== undefined) {
      if (req.dueDate && req.dueDate < charge.period) {
        throw new ApiError(409, "Hạn nộp không được trước ngày đầu kỳ");
      }
      charge.dueDate = req.dueDate || null;
    }
    saveDb(db);
    return toChargeResponse(db, charge);
  },
};

// =====================================================================
// PAYMENT
// =====================================================================
export const paymentApi = {
  async add(req: AddPaymentRequest): Promise<PaymentResponse> {
    await delay();
    const db = loadDb();
    const admin = requireAuth(db, "ADMIN");
    const charge = db.charges.find((c) => c.chargeId === req.chargeId);
    if (!charge) throw new ApiError(404, "Không tìm thấy công nợ");
    if (req.amount <= 0) throw new ApiError(400, "Số tiền nộp phải lớn hơn 0");
    const paid = db.payments.filter((p) => p.chargeId === charge.chargeId).reduce((s, p) => s + p.amount, 0);
    if (paid + req.amount > charge.amountDue) {
      throw new ApiError(409, "Tổng tiền nộp vượt quá công nợ phải thu");
    }
    const id = nextId(db.payments, (p) => p.paymentId);
    const created = {
      paymentId: id,
      chargeId: req.chargeId,
      amount: req.amount,
      paidAt: req.paidAt || new Date().toISOString(),
      method: req.method,
      receiptNo: `PT${String(id).padStart(8, "0")}`,
      collectedBy: admin.userId,
      note: req.note?.trim() || null,
    };
    db.payments.push(created);
    saveDb(db);
    return toPaymentResponse(db, created);
  },

  async getAll(filters?: { receiptNo?: string; householdId?: number; method?: string; from?: string; to?: string }): Promise<PaymentResponse[]> {
    await delay();
    const db = loadDb();
    const user = requireAuth(db);
    let list = db.payments.map((p) => toPaymentResponse(db, p));
    if (user.role === "RESIDENT") {
      const resident = db.residents.find((r) => r.residentId === user.residentId);
      list = resident ? list.filter((p) => p.householdId === resident.householdId) : [];
    }
    if (filters?.householdId) list = list.filter((p) => p.householdId === filters.householdId);
    if (filters?.method) list = list.filter((p) => p.method === filters.method);
    if (filters?.receiptNo?.trim()) {
      const q = filters.receiptNo.trim().toLowerCase();
      list = list.filter((p) => p.receiptNo.toLowerCase().includes(q));
    }
    if (filters?.from) list = list.filter((p) => p.paidAt >= filters.from!);
    if (filters?.to) list = list.filter((p) => p.paidAt < filters.to!);
    return list.sort((a, b) => b.paidAt.localeCompare(a.paidAt));
  },

  async getByCharge(chargeId: number): Promise<PaymentResponse[]> {
    await delay(40);
    const db = loadDb();
    requireAuth(db);
    return db.payments
      .filter((p) => p.chargeId === chargeId)
      .sort((a, b) => b.paidAt.localeCompare(a.paidAt))
      .map((p) => toPaymentResponse(db, p));
  },
};

// =====================================================================
// STATS
// =====================================================================
export const statsApi = {
  async overview(): Promise<OverviewStatsResponse> {
    await delay();
    const db = loadDb();
    requireAuth(db, "ADMIN");
    const residentsByStatus: Record<ResidentStatus, number> = {
      PERMANENT: 0,
      TEMPORARY: 0,
      ABSENT: 0,
      MOVED_OUT: 0,
    };
    db.residents.forEach((r) => {
      residentsByStatus[r.residentStatus]++;
    });
    return {
      totalApartments: db.apartments.length,
      vacantApartments: db.apartments.filter((a) => a.apartmentStatus === "VACANT").length,
      occupiedApartments: db.apartments.filter((a) => a.apartmentStatus === "OCCUPIED").length,
      activeHouseholds: db.households.filter((h) => h.householdStatus === "ACTIVE").length,
      movedOutHouseholds: db.households.filter((h) => h.householdStatus === "MOVED_OUT").length,
      residentsByStatus,
      activeVehicles: {
        MOTORBIKE: db.vehicles.filter((v) => v.vehicleStatus === "ACTIVE" && v.vehicleType === "MOTORBIKE").length,
        CAR: db.vehicles.filter((v) => v.vehicleStatus === "ACTIVE" && v.vehicleType === "CAR").length,
      },
    };
  },

  async period(period: string): Promise<PeriodStatsResponse> {
    await delay();
    const db = loadDb();
    requireAuth(db, "ADMIN");
    if (!isFirstDayOfMonth(period)) throw new ApiError(400, "Kỳ thu phải là ngày 1 của tháng");
    const charges = db.charges.filter((c) => c.period === period).map((c) => toChargeResponse(db, c));
    const totalDue = charges.reduce((s, c) => s + c.amountDue, 0);
    const totalCollected = charges.reduce((s, c) => s + c.paidAmount, 0);
    const collectionRate = totalDue === 0 ? 0 : Math.round((totalCollected / totalDue) * 1000) / 10;
    const unpaidChargeCount = charges.filter((c) => c.remaining > 0).length;
    return {
      period,
      totalDue,
      totalCollected,
      collectionRate,
      unpaidChargeCount,
      totalChargeCount: charges.length,
    };
  },

  async fees(period?: string): Promise<FeeStatsResponse[]> {
    await delay();
    const db = loadDb();
    requireAuth(db, "ADMIN");
    return db.fees.map((fee) => {
      const allCharges = db.charges.filter((c) => c.feeId === fee.feeId);
      const totalCollectedAllTime = db.payments
        .filter((p) => allCharges.some((c) => c.chargeId === p.chargeId))
        .reduce((s, p) => s + p.amount, 0);
      let totalCollectedInPeriod: number | null = null;
      if (period) {
        const periodCharges = allCharges.filter((c) => c.period === period);
        totalCollectedInPeriod = db.payments
          .filter((p) => periodCharges.some((c) => c.chargeId === p.chargeId))
          .reduce((s, p) => s + p.amount, 0);
      }
      return {
        feeId: fee.feeId,
        feeName: fee.feeName,
        feeCategory: fee.feeCategory,
        totalCollectedAllTime,
        totalCollectedInPeriod,
      };
    });
  },

  async contributions(period: string, onlyVoluntary = false): Promise<ContributionMatrixResponse> {
    await delay();
    const db = loadDb();
    requireAuth(db, "ADMIN");
    if (!isFirstDayOfMonth(period)) throw new ApiError(400, "Kỳ thu phải là ngày 1 của tháng");
    const periodCharges = db.charges.filter((c) => c.period === period);
    const feeIdsInPeriod = new Set(periodCharges.map((c) => c.feeId));
    const fees = db.fees
      .filter((f) => feeIdsInPeriod.has(f.feeId) && (!onlyVoluntary || f.feeCategory === "VOLUNTARY"))
      .map((f) => ({ feeId: f.feeId, feeName: f.feeName, feeCategory: f.feeCategory }));

    const totalsByFeeId: Record<number, number> = {};
    fees.forEach((f) => {
      totalsByFeeId[f.feeId] = 0;
    });

    const rows = db.households
      .filter((h) => h.householdStatus === "ACTIVE" || periodCharges.some((c) => c.householdId === h.householdId))
      .map((hh) => {
        const apt = db.apartments.find((a) => a.apartmentId === hh.apartmentId);
        const amountsByFeeId: Record<number, number> = {};
        let total = 0;
        fees.forEach((f) => {
          const charge = periodCharges.find((c) => c.householdId === hh.householdId && c.feeId === f.feeId);
          const paid = charge
            ? db.payments.filter((p) => p.chargeId === charge.chargeId).reduce((s, p) => s + p.amount, 0)
            : 0;
          amountsByFeeId[f.feeId] = paid;
          totalsByFeeId[f.feeId] += paid;
          total += paid;
        });
        return {
          householdId: hh.householdId,
          householdCode: hh.householdCode,
          apartmentCode: apt?.apartmentCode ?? "—",
          amountsByFeeId,
          total,
        };
      });

    const grandTotal = Object.values(totalsByFeeId).reduce((s, v) => s + v, 0);
    return { period, fees, rows, totalsByFeeId, grandTotal };
  },

  async collectedBetween(from: string, to: string): Promise<CollectedBetweenResponse> {
    await delay();
    const db = loadDb();
    requireAuth(db, "ADMIN");
    if (from >= to) throw new ApiError(400, "Thời gian bắt đầu phải trước thời gian kết thúc");
    const payments = db.payments
      .filter((p) => p.paidAt >= from && p.paidAt < to)
      .sort((a, b) => a.paidAt.localeCompare(b.paidAt))
      .map((p) => toPaymentResponse(db, p));
    const totalCollected = payments.reduce((s, p) => s + p.amount, 0);
    return { from, to, totalCollected, paymentCount: payments.length, payments };
  },
};
