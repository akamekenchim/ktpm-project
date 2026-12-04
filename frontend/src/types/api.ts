export interface ErrorResponse {
  status: number;
  message: string;
  fieldErrors: Record<string, string> | null;
  timestamp: string;
}

export class ApiError extends Error {
  status: number;
  fieldErrors: Record<string, string> | null;

  constructor(status: number, message: string, fieldErrors: Record<string, string> | null = null) {
    super(message);
    this.name = "ApiError";
    this.status = status;
    this.fieldErrors = fieldErrors;
  }
}

// ---------------- Auth & UserAccount ----------------
export type UserRole = "ADMIN" | "RESIDENT";

export interface UserAccountResponse {
  userId: number;
  username: string;
  fullName: string | null;
  email: string | null;
  phoneNumber: string | null;
  role: UserRole;
  residentId: number | null;
  // null nếu tài khoản không gắn nhân khẩu
  householdId: number | null;
  householdCode: string | null;
  apartmentCode: string | null;
  enabled: boolean;
  createdAt: string;
}

export interface LoginRequest {
  username: string;
  password: string;
}

export interface LoginResponse {
  token: string;
  expiresAt: string;
  user: UserAccountResponse;
}

export interface RegisterRequest {
  username: string;
  password: string;
  fullName?: string;
  email?: string;
  phoneNumber?: string;
  role: UserRole;
  residentId?: number | null;
}

export interface UpdateAccountRequest {
  fullName?: string;
  email?: string;
  phoneNumber?: string;
}

export interface ChangePasswordRequest {
  oldPassword: string;
  newPassword: string;
}

// ---------------- Apartment ----------------
export type ApartmentType = "KIOT" | "PODIUM" | "RESIDENTIAL" | "PENTHOUSE";
export type ApartmentStatus = "VACANT" | "OCCUPIED";

export interface ApartmentResponse {
  apartmentId: number;
  apartmentCode: string;
  apartmentFloor: number;
  apartmentArea: number;
  apartmentType: ApartmentType;
  apartmentStatus: ApartmentStatus;
  note: string | null;
}

export interface AddApartmentRequest {
  apartmentCode: string;
  apartmentFloor: number;
  apartmentArea: number;
  apartmentType: ApartmentType;
  note?: string;
}

export interface UpdateApartmentRequest {
  apartmentArea?: number;
  apartmentType?: ApartmentType;
  note?: string;
}

// ---------------- Household ----------------
export type HouseholdStatus = "ACTIVE" | "MOVED_OUT";

export interface HouseholdResponse {
  householdId: number;
  apartmentId: number;
  apartmentCode: string;
  householdCode: string;
  moveInDate: string;
  moveOutDate: string | null;
  householdStatus: HouseholdStatus;
}

export interface AddHouseholdRequest {
  apartmentId: number;
  householdCode: string;
  moveInDate: string;
}

export interface UpdateHouseholdRequest {
  householdCode?: string;
  moveInDate?: string;
}

export interface MoveOutRequest {
  moveOutDate: string;
}

export interface UndoMoveOutRequest {
  residentIds: number[];
  vehicleIds: number[];
}

// ---------------- Resident & ChangeLog ----------------
export type Gender = "MALE" | "FEMALE" | "OTHER";
export type ResidentStatus = "PERMANENT" | "TEMPORARY" | "ABSENT" | "MOVED_OUT";
export type ChangeType = "TAM_VANG" | "TAM_TRU" | "CHUYEN_DEN" | "CHUYEN_DI";

export interface ResidentResponse {
  residentId: number;
  householdId: number;
  householdCode: string;
  fullName: string;
  dateOfBirth: string | null;
  gender: Gender | null;
  idNumber: string | null;
  phoneNumber: string | null;
  relationToOwner: string;
  residentStatus: ResidentStatus;
}

export interface AddResidentRequest {
  householdId: number;
  fullName: string;
  dateOfBirth?: string | null;
  gender?: Gender | null;
  idNumber?: string | null;
  phoneNumber?: string | null;
  relationToOwner: string;
  residentStatus?: "PERMANENT" | "TEMPORARY";
}

export interface UpdateResidentRequest {
  fullName?: string;
  dateOfBirth?: string | null;
  gender?: Gender | null;
  idNumber?: string | null;
  phoneNumber?: string | null;
  relationToOwner?: string;
}

export interface ChangeLogResponse {
  residentLogId: number;
  residentId: number;
  residentName: string;
  changeType: ChangeType;
  fromDate: string;
  toDate: string | null;
  note: string | null;
}

export interface AddChangeLogRequest {
  residentId: number;
  changeType: ChangeType;
  fromDate: string;
  toDate?: string | null;
  note?: string | null;
}

export interface EndChangeLogRequest {
  toDate: string;
}

// ---------------- Vehicle ----------------
export type VehicleType = "MOTORBIKE" | "CAR";
export type VehicleStatus = "ACTIVE" | "CANCELLED";

export interface VehicleResponse {
  vehicleId: number;
  householdId: number;
  householdCode: string;
  plateNumber: string;
  vehicleType: VehicleType;
  brand: string | null;
  registeredDate: string | null;
  vehicleStatus: VehicleStatus;
}

export interface AddVehicleRequest {
  householdId: number;
  plateNumber: string;
  vehicleType: VehicleType;
  brand?: string | null;
  registeredDate?: string | null;
}

export interface UpdateVehicleRequest {
  brand?: string | null;
}

// ---------------- Fee & FeeRate ----------------
export type FeeCategory = "MANDATORY" | "VOLUNTARY" | "COLLECTION_ON_BEHALF";
export type CalcMethod = "PER_M2" | "PER_VEHICLE" | "FIXED" | "MANUAL";
export type FeeStatus = "ACTIVE" | "CLOSED";
export type AppliesTo = "ALL" | "MOTORBIKE" | "CAR";

export interface FeeResponse {
  feeId: number;
  feeName: string;
  feeCategory: FeeCategory;
  calcMethod: CalcMethod;
  description: string | null;
  startDate: string;
  endDate: string | null;
  status: FeeStatus;
  createdBy: number;
  createdByUsername: string;
}

export interface AddFeeRequest {
  feeName: string;
  feeCategory: FeeCategory;
  calcMethod: CalcMethod;
  description?: string | null;
  startDate: string;
  endDate?: string | null;
}

export interface UpdateFeeRequest {
  feeName?: string;
  description?: string | null;
  endDate?: string | null;
}

export interface FeeRateResponse {
  feeRateId: number;
  feeId: number;
  appliesTo: AppliesTo;
  amount: number;
  effectiveFrom: string;
  effectiveTo: string | null;
}

export interface AddFeeRateRequest {
  appliesTo: AppliesTo;
  amount: number;
  effectiveFrom: string;
}

export interface UpdateFeeRateRequest {
  amount?: number;
  effectiveFrom?: string;
}

// ---------------- Charge ----------------
export interface ChargeResponse {
  chargeId: number;
  householdId: number;
  householdCode: string;
  apartmentCode?: string; // chỉ có ở danh sách theo kỳ, chưa đóng đủ, quá hạn (ADMIN)
  feeId: number;
  feeName: string;
  period: string; // YYYY-MM-01
  amountDue: number;
  paidAmount: number;
  remaining: number;
  dueDate: string | null;
  createdAt: string;
  createdBy: number | null;
}

export interface GenerateChargesRequest {
  period: string; // YYYY-MM-01
  dueDate?: string | null;
}

export interface GenerateChargesResult {
  period: string;
  created: number;
  skippedExisting: number;
  skippedFees: string[];
}

export interface AddManualChargeRequest {
  householdId: number;
  feeId: number;
  period: string;
  amountDue: number;
  dueDate?: string | null;
}

export interface UpdateChargeRequest {
  amountDue?: number;
  dueDate?: string | null;
}

// ---------------- Payment ----------------
export type PaymentMethod = "CASH" | "BANK_TRANSFER";

export interface PaymentResponse {
  paymentId: number;
  chargeId: number;
  householdId: number;
  householdCode: string;
  feeName: string;
  period: string;
  amount: number;
  remainingAfter: number;
  paidAt: string;
  method: PaymentMethod;
  receiptNo: string;
  collectedByUsername: string | null;
  note: string | null;
}

export interface AddPaymentRequest {
  chargeId: number;
  amount: number;
  method: PaymentMethod;
  paidAt?: string | null;
  note?: string | null;
}

// ---------------- Stats ----------------
export interface OverviewStatsResponse {
  totalApartments: number;
  vacantApartments: number;
  occupiedApartments: number;
  activeHouseholds: number;
  movedOutHouseholds: number;
  residentsByStatus: Record<ResidentStatus, number>;
  activeVehicles: {
    MOTORBIKE: number;
    CAR: number;
  };
}

export interface PeriodStatsResponse {
  period: string;
  totalDue: number;
  totalCollected: number;
  collectionRate: number;
  unpaidChargeCount: number;
  totalChargeCount: number;
}

export interface FeeStatsResponse {
  feeId: number;
  feeName: string;
  feeCategory: FeeCategory;
  totalCollectedAllTime: number;
  totalCollectedInPeriod: number | null;
}

export interface ContributionMatrixRow {
  householdId: number;
  householdCode: string;
  apartmentCode: string;
  amountsByFeeId: Record<number, number>;
  total: number;
}

export interface ContributionMatrixResponse {
  period: string;
  fees: Array<{
    feeId: number;
    feeName: string;
    feeCategory: FeeCategory;
  }>;
  rows: ContributionMatrixRow[];
  totalsByFeeId: Record<number, number>;
  grandTotal: number;
}

export interface CollectedBetweenResponse {
  from: string;
  to: string;
  totalCollected: number;
  paymentCount: number;
  payments: PaymentResponse[];
}
