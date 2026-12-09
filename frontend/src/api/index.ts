import { clearToken, http, setToken } from "@/api/http";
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
  type UndoMoveOutRequest,
  type UpdateAccountRequest,
  type UpdateApartmentRequest,
  type UpdateChargeRequest,
  type UpdateFeeRateRequest,
  type UpdateFeeRequest,
  type UpdateHouseholdRequest,
  type UpdateResidentRequest,
  type UpdateVehicleRequest,
  type UserAccountResponse,
  type VehicleResponse,
} from "@/types/api";

function compact<T extends object>(req: T): Partial<T> {
  const entries = Object.entries(req)
    .map(([key, value]) => [key, typeof value === "string" ? value.trim() : value])
    .filter(([, value]) => value != null && value !== "");
  return Object.fromEntries(entries) as Partial<T>;
}

function fold(text: string): string {
  return text.normalize("NFD").replace(/\p{M}/gu, "").replace(/đ/gi, "d").toLowerCase();
}

type HouseholdDto = Omit<HouseholdResponse, "apartmentCode">;

async function getApartmentCodes() {
  const apartments = await http.get<ApartmentResponse[]>("/api/apartments");
  return new Map(apartments.map((a) => [a.apartmentId, a.apartmentCode]));
}

async function getApartmentCodesByHousehold() {
  const households = await householdApi.getAll();
  return new Map(households.map((h) => [h.householdId, h.apartmentCode]));
}

function toHousehold(h: HouseholdDto, codes: Map<number, string>): HouseholdResponse {
  return { ...h, apartmentCode: codes.get(h.apartmentId) ?? "—" };
}

async function getHouseholds(path: string, status?: string): Promise<HouseholdResponse[]> {
  const [list, codes] = await Promise.all([
    http.get<HouseholdDto[]>(path, { status }),
    getApartmentCodes(),
  ]);
  return list.map((h) => toHousehold(h, codes));
}

async function getChargesWithApartment(path: string, period?: string): Promise<ChargeResponse[]> {
  const [list, codes] = await Promise.all([
    http.get<ChargeResponse[]>(path, { period }),
    getApartmentCodesByHousehold(),
  ]);
  return list.map((c) => ({ ...c, apartmentCode: codes.get(c.householdId) }));
}

export const authApi = {
  async login(req: LoginRequest): Promise<LoginResponse> {
    const res = await http.post<LoginResponse>("/api/auth/login", {
      username: req.username.trim(),
      password: req.password,
    });
    setToken(res.token);
    return res;
  },

  me: () => http.get<UserAccountResponse>("/api/auth/me"),

  logout: (): void => clearToken(),
};

export const userApi = {
  getAll: () => http.get<UserAccountResponse[]>("/api/users"),

  register: (req: RegisterRequest) =>
    http.post<UserAccountResponse>("/api/users", { ...compact(req), password: req.password }),

  updateMe: (req: UpdateAccountRequest) =>
    http.patch<UserAccountResponse>("/api/users/me", {
      fullName: req.fullName?.trim(),
      email: req.email?.trim(),
      phoneNumber: req.phoneNumber?.trim(),
    }),

  changeMyPassword: (req: ChangePasswordRequest) => http.put<void>("/api/users/me/password", req),

  setEnabled: (userId: number, enabled: boolean) =>
    http.post<UserAccountResponse>(`/api/users/${userId}/${enabled ? "enable" : "disable"}`),
};

export const apartmentApi = {
  async getAll(status?: string): Promise<ApartmentResponse[]> {
    const list = await http.get<ApartmentResponse[]>("/api/apartments", { status });
    return list.sort(
      (a, b) => a.apartmentFloor - b.apartmentFloor || a.apartmentCode.localeCompare(b.apartmentCode)
    );
  },

  add: (req: AddApartmentRequest) => http.post<ApartmentResponse>("/api/apartments", compact(req)),

  update: (apartmentId: number, req: UpdateApartmentRequest) =>
    http.patch<ApartmentResponse>(`/api/apartments/${apartmentId}`, { ...req, note: req.note?.trim() }),

  getHouseholds: (apartmentId: number) => getHouseholds(`/api/apartments/${apartmentId}/households`),

  /** Hộ đang ở; căn trống thì backend trả 404. */
  async getCurrentHousehold(apartmentId: number): Promise<HouseholdResponse> {
    const [h, codes] = await Promise.all([
      http.get<HouseholdDto>(`/api/apartments/${apartmentId}/households/current`),
      getApartmentCodes(),
    ]);
    return toHousehold(h, codes);
  },
};

export const householdApi = {
  getAll: (status?: string) => getHouseholds("/api/households", status),

  async getById(householdId: number): Promise<HouseholdResponse> {
    const codes = await getApartmentCodes();
    return toHousehold(await http.get<HouseholdDto>(`/api/households/${householdId}`), codes);
  },

  async add(req: AddHouseholdRequest): Promise<HouseholdResponse> {
    const codes = await getApartmentCodes();
    return toHousehold(await http.post<HouseholdDto>("/api/households", compact(req)), codes);
  },

  async update(householdId: number, req: UpdateHouseholdRequest): Promise<HouseholdResponse> {
    const codes = await getApartmentCodes();
    return toHousehold(
      await http.patch<HouseholdDto>(`/api/households/${householdId}`, compact(req)),
      codes
    );
  },

  async moveOut(householdId: number, req: MoveOutRequest): Promise<HouseholdResponse> {
    const codes = await getApartmentCodes();
    return toHousehold(
      await http.post<HouseholdDto>(`/api/households/${householdId}/move-out`, req),
      codes
    );
  },

  async undoMoveOut(householdId: number, req: UndoMoveOutRequest): Promise<HouseholdResponse> {
    const codes = await getApartmentCodes();
    return toHousehold(
      await http.post<HouseholdDto>(`/api/households/${householdId}/undo-move-out`, req),
      codes
    );
  },
};

export const residentApi = {

  async search(name?: string, status?: string, householdId?: number): Promise<ResidentResponse[]> {
    const list = householdId
      ? await http.get<ResidentResponse[]>(`/api/households/${householdId}/residents`)
      : await http.get<ResidentResponse[]>("/api/residents", { status });
    const q = fold(name?.trim() ?? "");
    return list.filter(
      (r) =>
        (!status || r.residentStatus === status) &&
        (fold(r.fullName).includes(q) || fold(r.idNumber ?? "").includes(q))
    );
  },

  add: (req: AddResidentRequest) => http.post<ResidentResponse>("/api/residents", compact(req)),

  update: (residentId: number, req: UpdateResidentRequest) =>
    http.patch<ResidentResponse>(`/api/residents/${residentId}`, compact(req)),
};

export const changeLogApi = {
  getHistory: (residentId: number, type?: string) =>
    http.get<ChangeLogResponse[]>(`/api/residents/${residentId}/changes`, { type }),

  add: (req: AddChangeLogRequest) =>
    http.post<ChangeLogResponse>("/api/resident-changes", compact(req)),

  end: (logId: number, req: EndChangeLogRequest) =>
    http.post<ChangeLogResponse>(`/api/resident-changes/${logId}/end`, req),
};

export const vehicleApi = {
  async getAll(filters: { householdId?: number; status?: string; type?: string; plate?: string } = {}): Promise<
    VehicleResponse[]
  > {
    const { householdId, status, type } = filters;
    const plate = filters.plate?.trim().toUpperCase() ?? "";
    if (!householdId) return http.get<VehicleResponse[]>("/api/vehicles", { status, type, plate });

    const list = await http.get<VehicleResponse[]>(`/api/households/${householdId}/vehicles`, { status });
    return list.filter(
      (v) => (!type || v.vehicleType === type) && v.plateNumber.toUpperCase().includes(plate)
    );
  },

  add: (req: AddVehicleRequest) =>
    http.post<VehicleResponse>("/api/vehicles", compact({ ...req, plateNumber: req.plateNumber.trim().toUpperCase() })),

  update: (vehicleId: number, req: UpdateVehicleRequest) =>
    http.patch<VehicleResponse>(`/api/vehicles/${vehicleId}`, { brand: req.brand?.trim() }),

  cancel: (vehicleId: number) => http.post<VehicleResponse>(`/api/vehicles/${vehicleId}/cancel`),
};

export const feeApi = {
  search: (filters: { name?: string; category?: string; status?: string } = {}) =>
    http.get<FeeResponse[]>("/api/fees", { ...filters, name: filters.name?.trim() }),

  add: (req: AddFeeRequest) => http.post<FeeResponse>("/api/fees", compact(req)),

  update: (feeId: number, req: UpdateFeeRequest) =>
    http.patch<FeeResponse>(`/api/fees/${feeId}`, {
      feeName: req.feeName?.trim() || undefined,
      description: req.description === undefined ? undefined : req.description?.trim() || null,
      endDate: req.endDate === undefined ? undefined : req.endDate || null,
    }),

  close: (feeId: number) => http.post<FeeResponse>(`/api/fees/${feeId}/close`),

  reopen: (feeId: number) => http.post<FeeResponse>(`/api/fees/${feeId}/reopen`),

  getRates: (feeId: number) => http.get<FeeRateResponse[]>(`/api/fees/${feeId}/rates`),

  addRate: (feeId: number, req: AddFeeRateRequest) =>
    http.post<FeeRateResponse>(`/api/fees/${feeId}/rates`, req),

  updateRate: (feeId: number, rateId: number, req: UpdateFeeRateRequest) =>
    http.patch<FeeRateResponse>(`/api/fees/${feeId}/rates/${rateId}`, req),
};

export const chargeApi = {
  getByPeriod: (period: string) => getChargesWithApartment("/api/charges", period),

  getUnpaid: (period: string) => getChargesWithApartment("/api/charges/unpaid", period),

  getOverdue: () => getChargesWithApartment("/api/charges/overdue"),

  getByHousehold: (householdId: number) =>
    http.get<ChargeResponse[]>(`/api/households/${householdId}/charges`),

  generate: (req: GenerateChargesRequest) =>
    http.post<GenerateChargesResult>("/api/charges/generate", compact(req)),

  addManual: (req: AddManualChargeRequest) => http.post<ChargeResponse>("/api/charges", compact(req)),

  update: (chargeId: number, req: UpdateChargeRequest) =>
    http.patch<ChargeResponse>(`/api/charges/${chargeId}`, compact(req)),
};

export const paymentApi = {
  add: (req: AddPaymentRequest) => http.post<PaymentResponse>("/api/payments", compact(req)),

  async getAll(
    filters: { receiptNo?: string; householdId?: number; method?: string; from?: string; to?: string } = {}
  ): Promise<PaymentResponse[]> {
    const { householdId, method, from = "2000-01-01T00:00:00", to = "2100-01-01T00:00:00" } = filters;
    const list = householdId
      ? await http.get<PaymentResponse[]>(`/api/households/${householdId}/payments`)
      : await http.get<PaymentResponse[]>("/api/payments", { from, to });
    const receiptNo = filters.receiptNo?.trim().toUpperCase() ?? "";
    return list
      .filter(
        (p) =>
          (!method || p.method === method) &&
          p.receiptNo.toUpperCase().includes(receiptNo) &&
          p.paidAt >= from &&
          p.paidAt < to
      )
      .sort((a, b) => b.paidAt.localeCompare(a.paidAt) || b.paymentId - a.paymentId);
  },

  getByCharge: (chargeId: number) => http.get<PaymentResponse[]>(`/api/charges/${chargeId}/payments`),
};

interface OverviewDto {
  vacantApartments: number;
  occupiedApartments: number;
  activeHouseholds: number;
  movedOutHouseholds: number;
  permanentResidents: number;
  temporaryResidents: number;
  absentResidents: number;
  movedOutResidents: number;
}

interface PeriodStatsDto {
  period: string;
  totalDue: number;
  totalPaid: number;
  collectionRate: number;
  unpaidCount: number;
}

interface FeeStatsDto {
  totalPaid: number;
}

interface ContributionTableDto {
  period: string;
  fees: Array<{ feeId: number; feeName: string }>;
  rows: Array<{
    householdId: number;
    householdCode: string;
    paid: Array<number | null>;
  }>;
}

export const statsApi = {
  async overview(): Promise<OverviewStatsResponse> {
    const [o, vehicles] = await Promise.all([
      http.get<OverviewDto>("/api/stats/overview"),
      vehicleApi.getAll({ status: "ACTIVE" }),
    ]);
    const cars = vehicles.filter((v) => v.vehicleType === "CAR").length;
    return {
      totalApartments: o.vacantApartments + o.occupiedApartments,
      vacantApartments: o.vacantApartments,
      occupiedApartments: o.occupiedApartments,
      activeHouseholds: o.activeHouseholds,
      movedOutHouseholds: o.movedOutHouseholds,
      residentsByStatus: {
        PERMANENT: o.permanentResidents,
        TEMPORARY: o.temporaryResidents,
        ABSENT: o.absentResidents,
        MOVED_OUT: o.movedOutResidents,
      },
      activeVehicles: { MOTORBIKE: vehicles.length - cars, CAR: cars },
    };
  },

  async period(period: string): Promise<PeriodStatsResponse> {
    const [s, charges] = await Promise.all([
      http.get<PeriodStatsDto>("/api/stats/period", { period }),
      http.get<ChargeResponse[]>("/api/charges", { period }),
    ]);
    return {
      period: s.period,
      totalDue: s.totalDue,
      totalCollected: s.totalPaid,
      collectionRate: Math.round(s.collectionRate * 10000) / 100,
      unpaidChargeCount: s.unpaidCount,
      totalChargeCount: charges.length,
    };
  },

  async fees(period?: string): Promise<FeeStatsResponse[]> {
    const fees = await feeApi.search();
    return Promise.all(
      fees.map(async ({ feeId, feeName, feeCategory }) => {
        const path = `/api/stats/fees/${feeId}`;
        const [allTime, inPeriod] = await Promise.all([
          http.get<FeeStatsDto>(path),
          period ? http.get<FeeStatsDto>(path, { period }) : null,
        ]);
        return {
          feeId,
          feeName,
          feeCategory,
          totalCollectedAllTime: allTime.totalPaid,
          totalCollectedInPeriod: inPeriod?.totalPaid ?? null,
        };
      })
    );
  },

  async contributions(period: string, onlyVoluntary = false): Promise<ContributionMatrixResponse> {
    const [table, allFees, codes] = await Promise.all([
      http.get<ContributionTableDto>("/api/stats/contributions", { period }),
      feeApi.search(),
      getApartmentCodesByHousehold(),
    ]);
    const categories = new Map(allFees.map((f) => [f.feeId, f.feeCategory]));
    const columns = table.fees
      .map((f, index) => ({ ...f, index, feeCategory: categories.get(f.feeId) ?? "MANDATORY" }))
      .filter((f) => !onlyVoluntary || f.feeCategory === "VOLUNTARY");

    const totalsByFeeId: Record<number, number> = {};
    const rows = table.rows.map((row) => {
      const amountsByFeeId: Record<number, number> = {};
      let total = 0;
      for (const { feeId, index } of columns) {
        const paid = row.paid[index] ?? 0;
        amountsByFeeId[feeId] = paid;
        totalsByFeeId[feeId] = (totalsByFeeId[feeId] ?? 0) + paid;
        total += paid;
      }
      return {
        householdId: row.householdId,
        householdCode: row.householdCode,
        apartmentCode: codes.get(row.householdId) ?? "—",
        amountsByFeeId,
        total,
      };
    });

    return {
      period: table.period,
      fees: columns.map(({ feeId, feeName, feeCategory }) => ({ feeId, feeName, feeCategory })),
      rows,
      totalsByFeeId,
      grandTotal: rows.reduce((sum, row) => sum + row.total, 0),
    };
  },

  async collectedBetween(from: string, to: string): Promise<CollectedBetweenResponse> {
    if (!from || !to || from >= to) {
      throw new ApiError(400, "Thời gian bắt đầu phải trước thời gian kết thúc");
    }
    const [{ total }, payments] = await Promise.all([
      http.get<{ total: number }>("/api/stats/collected", { from, to }),
      http.get<PaymentResponse[]>("/api/payments", { from, to }),
    ]);
    return { from, to, totalCollected: total, paymentCount: payments.length, payments };
  },
};
