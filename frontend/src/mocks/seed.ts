import type {
  ApartmentType,
  AppliesTo,
  CalcMethod,
  ChangeType,
  FeeCategory,
  FeeStatus,
  Gender,
  HouseholdStatus,
  PaymentMethod,
  ResidentStatus,
  UserRole,
  VehicleStatus,
  VehicleType,
} from "@/types/api";

export interface DbUserAccount {
  userId: number;
  username: string;
  password: string;
  fullName: string | null;
  email: string | null;
  phoneNumber: string | null;
  role: UserRole;
  residentId: number | null;
  enabled: boolean;
  createdAt: string;
}

export interface DbApartment {
  apartmentId: number;
  apartmentCode: string;
  apartmentFloor: number;
  apartmentArea: number;
  apartmentType: ApartmentType;
  apartmentStatus: "VACANT" | "OCCUPIED";
  note: string | null;
}

export interface DbHousehold {
  householdId: number;
  apartmentId: number;
  householdCode: string;
  moveInDate: string;
  moveOutDate: string | null;
  householdStatus: HouseholdStatus;
}

export interface DbResident {
  residentId: number;
  householdId: number;
  fullName: string;
  dateOfBirth: string | null;
  gender: Gender | null;
  idNumber: string | null;
  phoneNumber: string | null;
  relationToOwner: string;
  residentStatus: ResidentStatus;
}

export interface DbResidentChangeLog {
  residentLogId: number;
  residentId: number;
  changeType: ChangeType;
  fromDate: string;
  toDate: string | null;
  note: string | null;
}

export interface DbVehicle {
  vehicleId: number;
  householdId: number;
  plateNumber: string;
  vehicleType: VehicleType;
  brand: string | null;
  registeredDate: string | null;
  vehicleStatus: VehicleStatus;
}

export interface DbFee {
  feeId: number;
  feeName: string;
  feeCategory: FeeCategory;
  calcMethod: CalcMethod;
  description: string | null;
  startDate: string;
  endDate: string | null;
  status: FeeStatus;
  createdBy: number;
}

export interface DbFeeRate {
  feeRateId: number;
  feeId: number;
  appliesTo: AppliesTo;
  amount: number;
  effectiveFrom: string;
  effectiveTo: string | null;
}

export interface DbCharge {
  chargeId: number;
  householdId: number;
  feeId: number;
  period: string;
  amountDue: number;
  dueDate: string | null;
  createdAt: string;
  createdBy: number;
}

export interface DbPayment {
  paymentId: number;
  chargeId: number;
  amount: number;
  paidAt: string;
  method: PaymentMethod;
  receiptNo: string;
  collectedBy: number;
  note: string | null;
}

export interface MockDatabase {
  users: DbUserAccount[];
  apartments: DbApartment[];
  households: DbHousehold[];
  residents: DbResident[];
  changeLogs: DbResidentChangeLog[];
  vehicles: DbVehicle[];
  fees: DbFee[];
  feeRates: DbFeeRate[];
  charges: DbCharge[];
  payments: DbPayment[];
}

export function createSeedDatabase(): MockDatabase {
  return {
    users: [
      {
        userId: 1,
        username: "admin",
        password: "admin123",
        fullName: "Nguyễn Văn Quản Trị",
        email: "bqt@bluemoon.vn",
        phoneNumber: "0901234567",
        role: "ADMIN",
        residentId: null,
        enabled: true,
        createdAt: "2025-01-01T08:00:00",
      },
      {
        userId: 2,
        username: "cudan.p601",
        password: "cudan123",
        fullName: "Trần Minh Tuấn",
        email: "tuan.tran@gmail.com",
        phoneNumber: "0912345678",
        role: "RESIDENT",
        residentId: 1,
        enabled: true,
        createdAt: "2025-02-10T09:15:00",
      },
      {
        userId: 3,
        username: "cudan.p1202",
        password: "cudan123",
        fullName: "Lê Thị Hương",
        email: "huong.le@gmail.com",
        phoneNumber: "0987654321",
        role: "RESIDENT",
        residentId: 7,
        enabled: true,
        createdAt: "2025-03-05T14:20:00",
      },
      {
        userId: 4,
        username: "cudan.khoa",
        password: "cudan123",
        fullName: "Phạm Quốc Bảo",
        email: "bao.pham@gmail.com",
        phoneNumber: "0933445566",
        role: "RESIDENT",
        residentId: 11,
        enabled: false,
        createdAt: "2025-04-01T10:00:00",
      },
    ],
    apartments: [
      { apartmentId: 1, apartmentCode: "K101", apartmentFloor: 1, apartmentArea: 45, apartmentType: "KIOT", apartmentStatus: "OCCUPIED", note: "Kiot siêu thị mini" },
      { apartmentId: 2, apartmentCode: "K102", apartmentFloor: 1, apartmentArea: 40, apartmentType: "KIOT", apartmentStatus: "VACANT", note: "Mặt bằng sảnh Đông" },
      { apartmentId: 3, apartmentCode: "PD201", apartmentFloor: 2, apartmentArea: 120, apartmentType: "PODIUM", apartmentStatus: "OCCUPIED", note: "Văn phòng tầng đế" },
      { apartmentId: 4, apartmentCode: "P601", apartmentFloor: 6, apartmentArea: 60, apartmentType: "RESIDENTIAL", apartmentStatus: "OCCUPIED", note: "Căn góc ban công Nam" },
      { apartmentId: 5, apartmentCode: "P602", apartmentFloor: 6, apartmentArea: 75.5, apartmentType: "RESIDENTIAL", apartmentStatus: "OCCUPIED", note: null },
      { apartmentId: 6, apartmentCode: "P805", apartmentFloor: 8, apartmentArea: 68, apartmentType: "RESIDENTIAL", apartmentStatus: "VACANT", note: "Đã bàn giao lại" },
      { apartmentId: 7, apartmentCode: "P1202", apartmentFloor: 12, apartmentArea: 82, apartmentType: "RESIDENTIAL", apartmentStatus: "OCCUPIED", note: null },
      { apartmentId: 8, apartmentCode: "P1504", apartmentFloor: 15, apartmentArea: 64, apartmentType: "RESIDENTIAL", apartmentStatus: "OCCUPIED", note: null },
      { apartmentId: 9, apartmentCode: "P1801", apartmentFloor: 18, apartmentArea: 72, apartmentType: "RESIDENTIAL", apartmentStatus: "VACANT", note: "Đang bảo trì" },
      { apartmentId: 10, apartmentCode: "P2203", apartmentFloor: 22, apartmentArea: 90, apartmentType: "RESIDENTIAL", apartmentStatus: "OCCUPIED", note: null },
      { apartmentId: 11, apartmentCode: "PH3001", apartmentFloor: 30, apartmentArea: 210, apartmentType: "PENTHOUSE", apartmentStatus: "OCCUPIED", note: "Penthouse sân vườn" },
    ],
    households: [
      { householdId: 1, apartmentId: 1, householdCode: "HK-K101", moveInDate: "2024-03-01", moveOutDate: null, householdStatus: "ACTIVE" },
      { householdId: 2, apartmentId: 3, householdCode: "HK-PD201", moveInDate: "2024-05-15", moveOutDate: null, householdStatus: "ACTIVE" },
      { householdId: 3, apartmentId: 4, householdCode: "HK-P601", moveInDate: "2024-01-10", moveOutDate: null, householdStatus: "ACTIVE" },
      { householdId: 4, apartmentId: 5, householdCode: "HK-P602", moveInDate: "2024-06-01", moveOutDate: null, householdStatus: "ACTIVE" },
      { householdId: 5, apartmentId: 6, householdCode: "HK-P805-OLD", moveInDate: "2024-02-01", moveOutDate: "2026-10-15", householdStatus: "MOVED_OUT" },
      { householdId: 6, apartmentId: 7, householdCode: "HK-P1202", moveInDate: "2024-08-20", moveOutDate: null, householdStatus: "ACTIVE" },
      { householdId: 7, apartmentId: 8, householdCode: "HK-P1504", moveInDate: "2025-01-05", moveOutDate: null, householdStatus: "ACTIVE" },
      { householdId: 8, apartmentId: 10, householdCode: "HK-P2203", moveInDate: "2025-03-12", moveOutDate: null, householdStatus: "ACTIVE" },
      { householdId: 9, apartmentId: 11, householdCode: "HK-PH3001", moveInDate: "2024-11-01", moveOutDate: null, householdStatus: "ACTIVE" },
    ],
    residents: [
      { residentId: 1, householdId: 3, fullName: "Trần Minh Tuấn", dateOfBirth: "1988-04-12", gender: "MALE", idNumber: "001088012345", phoneNumber: "0912345678", relationToOwner: "Chủ hộ", residentStatus: "PERMANENT" },
      { residentId: 2, householdId: 3, fullName: "Nguyễn Ngọc Anh", dateOfBirth: "1990-09-20", gender: "FEMALE", idNumber: "001190023456", phoneNumber: "0912345679", relationToOwner: "Vợ", residentStatus: "PERMANENT" },
      { residentId: 3, householdId: 3, fullName: "Trần Gia Bảo", dateOfBirth: "2019-06-15", gender: "MALE", idNumber: null, phoneNumber: null, relationToOwner: "Con", residentStatus: "PERMANENT" },
      { residentId: 4, householdId: 4, fullName: "Hoàng Văn Nam", dateOfBirth: "1982-11-03", gender: "MALE", idNumber: "001082034567", phoneNumber: "0903456789", relationToOwner: "Chủ hộ", residentStatus: "PERMANENT" },
      { residentId: 5, householdId: 4, fullName: "Đỗ Thị Lan", dateOfBirth: "1985-02-14", gender: "FEMALE", idNumber: "001185045678", phoneNumber: "0903456788", relationToOwner: "Vợ", residentStatus: "ABSENT" },
      { residentId: 6, householdId: 5, fullName: "Vũ Đức Thịnh", dateOfBirth: "1991-07-19", gender: "MALE", idNumber: "001091056789", phoneNumber: "0945678901", relationToOwner: "Chủ hộ", residentStatus: "MOVED_OUT" },
      { residentId: 7, householdId: 6, fullName: "Lê Thị Hương", dateOfBirth: "1992-12-08", gender: "FEMALE", idNumber: "001192067890", phoneNumber: "0987654321", relationToOwner: "Chủ hộ", residentStatus: "PERMANENT" },
      { residentId: 8, householdId: 6, fullName: "Lê Minh Khôi", dateOfBirth: "2021-03-22", gender: "MALE", idNumber: null, phoneNumber: null, relationToOwner: "Con", residentStatus: "PERMANENT" },
      { residentId: 9, householdId: 6, fullName: "Phạm Thu Thảo", dateOfBirth: "1998-05-11", gender: "FEMALE", idNumber: "001198078901", phoneNumber: "0977112233", relationToOwner: "Em họ", residentStatus: "TEMPORARY" },
      { residentId: 10, householdId: 7, fullName: "Đặng Quang Huy", dateOfBirth: "1986-01-30", gender: "MALE", idNumber: "001086089012", phoneNumber: "0966554433", relationToOwner: "Chủ hộ", residentStatus: "PERMANENT" },
      { residentId: 11, householdId: 8, fullName: "Phạm Quốc Bảo", dateOfBirth: "1979-08-25", gender: "MALE", idNumber: "001079090123", phoneNumber: "0933445566", relationToOwner: "Chủ hộ", residentStatus: "PERMANENT" },
      { residentId: 12, householdId: 9, fullName: "Bùi Thanh Tùng", dateOfBirth: "1975-10-10", gender: "MALE", idNumber: "001075001122", phoneNumber: "0909090909", relationToOwner: "Chủ hộ", residentStatus: "PERMANENT" },
      { residentId: 13, householdId: 1, fullName: "Nguyễn Thị Mai", dateOfBirth: "1989-03-17", gender: "FEMALE", idNumber: "001189011223", phoneNumber: "0911223344", relationToOwner: "Chủ hộ", residentStatus: "PERMANENT" },
      { residentId: 14, householdId: 2, fullName: "Công ty TNHH BlueTech", dateOfBirth: "1990-01-01", gender: "OTHER", idNumber: "010998877665", phoneNumber: "02438889999", relationToOwner: "Đại diện", residentStatus: "PERMANENT" },
    ],
    changeLogs: [
      { residentLogId: 1, residentId: 1, changeType: "CHUYEN_DEN", fromDate: "2024-01-10", toDate: null, note: "Nhận bàn giao căn P601" },
      { residentLogId: 2, residentId: 5, changeType: "TAM_VANG", fromDate: "2026-11-10", toDate: null, note: "Đi công tác Đà Nẵng" },
      { residentLogId: 3, residentId: 9, changeType: "TAM_TRU", fromDate: "2026-10-01", toDate: null, note: "Thực tập tại Hà Nội" },
      { residentLogId: 4, residentId: 6, changeType: "CHUYEN_DI", fromDate: "2026-10-15", toDate: null, note: "Chuyển công tác" },
    ],
    vehicles: [
      { vehicleId: 1, householdId: 3, plateNumber: "29A1-12345", vehicleType: "MOTORBIKE", brand: "Honda Vision", registeredDate: "2024-01-15", vehicleStatus: "ACTIVE" },
      { vehicleId: 2, householdId: 3, plateNumber: "29A1-54321", vehicleType: "MOTORBIKE", brand: "Yamaha Exciter", registeredDate: "2024-02-01", vehicleStatus: "ACTIVE" },
      { vehicleId: 3, householdId: 3, plateNumber: "30G-68686", vehicleType: "CAR", brand: "Mazda CX-5", registeredDate: "2024-06-10", vehicleStatus: "ACTIVE" },
      { vehicleId: 4, householdId: 4, plateNumber: "29B1-99887", vehicleType: "MOTORBIKE", brand: "Honda SH", registeredDate: "2024-06-05", vehicleStatus: "ACTIVE" },
      { vehicleId: 5, householdId: 6, plateNumber: "30H-11223", vehicleType: "CAR", brand: "Toyota Cross", registeredDate: "2024-09-01", vehicleStatus: "ACTIVE" },
      { vehicleId: 6, householdId: 7, plateNumber: "29C1-77665", vehicleType: "MOTORBIKE", brand: "Honda Lead", registeredDate: "2025-01-10", vehicleStatus: "ACTIVE" },
      { vehicleId: 7, householdId: 9, plateNumber: "30K-99999", vehicleType: "CAR", brand: "Mercedes GLC", registeredDate: "2024-11-05", vehicleStatus: "ACTIVE" },
      { vehicleId: 8, householdId: 5, plateNumber: "29D1-44556", vehicleType: "MOTORBIKE", brand: "Piaggio Vespa", registeredDate: "2024-02-15", vehicleStatus: "CANCELLED" },
    ],
    fees: [
      { feeId: 1, feeName: "Phí dịch vụ chung cư", feeCategory: "MANDATORY", calcMethod: "PER_M2", description: "Vệ sinh, an ninh, chiếu sáng công cộng", startDate: "2024-01-01", endDate: null, status: "ACTIVE", createdBy: 1 },
      { feeId: 2, feeName: "Phí quản lý vận hành", feeCategory: "MANDATORY", calcMethod: "PER_M2", description: "Quản lý tòa nhà BlueMoon", startDate: "2024-01-01", endDate: null, status: "ACTIVE", createdBy: 1 },
      { feeId: 3, feeName: "Phí gửi xe hàng tháng", feeCategory: "MANDATORY", calcMethod: "PER_VEHICLE", description: "Thu theo phương tiện đăng ký", startDate: "2024-01-01", endDate: null, status: "ACTIVE", createdBy: 1 },
      { feeId: 4, feeName: "Phí bảo trì thang máy", feeCategory: "MANDATORY", calcMethod: "FIXED", description: "Phí cố định mỗi hộ/tháng", startDate: "2024-01-01", endDate: null, status: "ACTIVE", createdBy: 1 },
      { feeId: 5, feeName: "Tiền điện sinh hoạt (EVN)", feeCategory: "COLLECTION_ON_BEHALF", calcMethod: "MANUAL", description: "Thu hộ theo hóa đơn EVN", startDate: "2024-01-01", endDate: null, status: "ACTIVE", createdBy: 1 },
      { feeId: 6, feeName: "Tiền nước sạch", feeCategory: "COLLECTION_ON_BEHALF", calcMethod: "MANUAL", description: "Thu hộ theo đồng hồ nước", startDate: "2024-01-01", endDate: null, status: "ACTIVE", createdBy: 1 },
      { feeId: 7, feeName: "Quỹ Vì người nghèo 2026", feeCategory: "VOLUNTARY", calcMethod: "MANUAL", description: "Đóng góp tự nguyện đợt 2026", startDate: "2026-01-01", endDate: "2026-12-31", status: "ACTIVE", createdBy: 1 },
      { feeId: 8, feeName: "Quỹ Khuyến học BlueMoon", feeCategory: "VOLUNTARY", calcMethod: "MANUAL", description: "Khen thưởng học sinh giỏi", startDate: "2026-01-01", endDate: null, status: "ACTIVE", createdBy: 1 },
      { feeId: 9, feeName: "Quỹ Trung thu 2025", feeCategory: "VOLUNTARY", calcMethod: "MANUAL", description: "Đã kết thúc", startDate: "2025-08-01", endDate: "2025-09-30", status: "CLOSED", createdBy: 1 },
    ],
    feeRates: [
      { feeRateId: 1, feeId: 1, appliesTo: "ALL", amount: 6500, effectiveFrom: "2024-01-01", effectiveTo: "2025-12-31" },
      { feeRateId: 2, feeId: 1, appliesTo: "ALL", amount: 7000, effectiveFrom: "2026-01-01", effectiveTo: null },
      { feeRateId: 3, feeId: 2, appliesTo: "ALL", amount: 7000, effectiveFrom: "2024-01-01", effectiveTo: null },
      { feeRateId: 4, feeId: 3, appliesTo: "MOTORBIKE", amount: 70000, effectiveFrom: "2024-01-01", effectiveTo: null },
      { feeRateId: 5, feeId: 3, appliesTo: "CAR", amount: 1200000, effectiveFrom: "2024-01-01", effectiveTo: null },
      { feeRateId: 6, feeId: 4, appliesTo: "ALL", amount: 50000, effectiveFrom: "2024-01-01", effectiveTo: null },
    ],
    charges: [
      // Kỳ 2026-10-01
      { chargeId: 1, householdId: 3, feeId: 1, period: "2026-10-01", amountDue: 420000, dueDate: "2026-10-15", createdAt: "2026-10-01T08:00:00", createdBy: 1 },
      { chargeId: 2, householdId: 3, feeId: 2, period: "2026-10-01", amountDue: 420000, dueDate: "2026-10-15", createdAt: "2026-10-01T08:00:00", createdBy: 1 },
      { chargeId: 3, householdId: 3, feeId: 3, period: "2026-10-01", amountDue: 1340000, dueDate: "2026-10-15", createdAt: "2026-10-01T08:00:00", createdBy: 1 },
      { chargeId: 4, householdId: 4, feeId: 1, period: "2026-10-01", amountDue: 528500, dueDate: "2026-10-15", createdAt: "2026-10-01T08:00:00", createdBy: 1 },
      { chargeId: 5, householdId: 5, feeId: 1, period: "2026-10-01", amountDue: 476000, dueDate: "2026-10-15", createdAt: "2026-10-01T08:00:00", createdBy: 1 },
      // Kỳ 2026-11-01
      { chargeId: 6, householdId: 3, feeId: 1, period: "2026-11-01", amountDue: 420000, dueDate: "2026-11-15", createdAt: "2026-11-01T08:00:00", createdBy: 1 },
      { chargeId: 7, householdId: 3, feeId: 2, period: "2026-11-01", amountDue: 420000, dueDate: "2026-11-15", createdAt: "2026-11-01T08:00:00", createdBy: 1 },
      { chargeId: 8, householdId: 3, feeId: 3, period: "2026-11-01", amountDue: 1340000, dueDate: "2026-11-15", createdAt: "2026-11-01T08:00:00", createdBy: 1 },
      { chargeId: 9, householdId: 3, feeId: 5, period: "2026-11-01", amountDue: 865000, dueDate: "2026-11-20", createdAt: "2026-11-05T10:00:00", createdBy: 1 },
      { chargeId: 10, householdId: 3, feeId: 7, period: "2026-11-01", amountDue: 200000, dueDate: "2026-11-30", createdAt: "2026-11-10T09:00:00", createdBy: 1 },
      { chargeId: 11, householdId: 4, feeId: 1, period: "2026-11-01", amountDue: 528500, dueDate: "2026-11-15", createdAt: "2026-11-01T08:00:00", createdBy: 1 },
      { chargeId: 12, householdId: 6, feeId: 1, period: "2026-11-01", amountDue: 574000, dueDate: "2026-11-15", createdAt: "2026-11-01T08:00:00", createdBy: 1 },
      { chargeId: 13, householdId: 6, feeId: 3, period: "2026-11-01", amountDue: 1200000, dueDate: "2026-11-15", createdAt: "2026-11-01T08:00:00", createdBy: 1 },
      { chargeId: 14, householdId: 6, feeId: 7, period: "2026-11-01", amountDue: 500000, dueDate: "2026-11-30", createdAt: "2026-11-12T15:00:00", createdBy: 1 },
      { chargeId: 15, householdId: 9, feeId: 1, period: "2026-11-01", amountDue: 1470000, dueDate: "2026-11-15", createdAt: "2026-11-01T08:00:00", createdBy: 1 },
      { chargeId: 16, householdId: 9, feeId: 8, period: "2026-11-01", amountDue: 1000000, dueDate: "2026-11-30", createdAt: "2026-11-14T11:00:00", createdBy: 1 },
      // Kỳ 2026-12-01 (chỉ có 1 khoản thu hộ để test nút "Sinh công nợ tháng 12/2026")
      { chargeId: 17, householdId: 3, feeId: 5, period: "2026-12-01", amountDue: 790000, dueDate: "2026-12-20", createdAt: "2026-12-01T08:30:00", createdBy: 1 },
    ],
    payments: [
      { paymentId: 1, chargeId: 1, amount: 420000, paidAt: "2026-10-08T09:30:00", method: "BANK_TRANSFER", receiptNo: "PT00000001", collectedBy: 1, note: "Chuyển khoản VCB" },
      { paymentId: 2, chargeId: 2, amount: 420000, paidAt: "2026-10-08T09:32:00", method: "BANK_TRANSFER", receiptNo: "PT00000002", collectedBy: 1, note: null },
      { paymentId: 3, chargeId: 3, amount: 1340000, paidAt: "2026-10-09T14:15:00", method: "CASH", receiptNo: "PT00000003", collectedBy: 1, note: "Nộp tại quầy BQL" },
      { paymentId: 4, chargeId: 4, amount: 528500, paidAt: "2026-10-12T10:00:00", method: "BANK_TRANSFER", receiptNo: "PT00000004", collectedBy: 1, note: null },
      { paymentId: 5, chargeId: 6, amount: 420000, paidAt: "2026-11-06T09:00:00", method: "BANK_TRANSFER", receiptNo: "PT00000005", collectedBy: 1, note: null },
      { paymentId: 6, chargeId: 7, amount: 200000, paidAt: "2026-11-07T16:20:00", method: "CASH", receiptNo: "PT00000006", collectedBy: 1, note: "Đóng trước một phần" },
      { paymentId: 7, chargeId: 10, amount: 200000, paidAt: "2026-11-10T09:05:00", method: "CASH", receiptNo: "PT00000007", collectedBy: 1, note: "Ủng hộ quỹ" },
      { paymentId: 8, chargeId: 12, amount: 574000, paidAt: "2026-11-11T11:30:00", method: "BANK_TRANSFER", receiptNo: "PT00000008", collectedBy: 1, note: null },
      { paymentId: 9, chargeId: 14, amount: 500000, paidAt: "2026-11-12T15:05:00", method: "BANK_TRANSFER", receiptNo: "PT00000009", collectedBy: 1, note: "Đóng góp tự nguyện" },
      { paymentId: 10, chargeId: 15, amount: 1470000, paidAt: "2026-11-13T10:45:00", method: "BANK_TRANSFER", receiptNo: "PT00000010", collectedBy: 1, note: null },
      { paymentId: 11, chargeId: 16, amount: 1000000, paidAt: "2026-11-14T11:05:00", method: "CASH", receiptNo: "PT00000011", collectedBy: 1, note: "Quỹ khuyến học" },
    ],
  };
}
