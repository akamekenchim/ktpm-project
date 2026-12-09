import { useEffect, useState } from "react";
import { chargeApi, paymentApi, residentApi, vehicleApi } from "@/api";
import {
  ApiError,
  type ChargeResponse,
  type PaymentResponse,
  type ResidentResponse,
  type VehicleResponse,
} from "@/types/api";

export interface HouseholdDetailData {
  residents: ResidentResponse[];
  vehicles: VehicleResponse[];
  charges: ChargeResponse[];
  payments: PaymentResponse[];
}

const EMPTY: HouseholdDetailData = { residents: [], vehicles: [], charges: [], payments: [] };

interface Loaded {
  householdId: number;
  data: HouseholdDetailData;
  error: string;
}

/** Tải nhân khẩu, xe, công nợ, thanh toán của một hộ; tự bỏ kết quả cũ khi đổi hộ. */
export function useHouseholdDetail(householdId: number | null) {
  const [loaded, setLoaded] = useState<Loaded | null>(null);

  useEffect(() => {
    if (householdId === null) return;
    let cancelled = false;
    Promise.all([
      residentApi.search(undefined, undefined, householdId),
      vehicleApi.getAll({ householdId }),
      chargeApi.getByHousehold(householdId),
      paymentApi.getAll({ householdId }),
    ])
      .then(([residents, vehicles, charges, payments]) => {
        if (cancelled) return;
        setLoaded({ householdId, data: { residents, vehicles, charges, payments }, error: "" });
      })
      .catch((err) => {
        if (cancelled) return;
        setLoaded({
          householdId,
          data: EMPTY,
          error: err instanceof ApiError ? err.message : "Không thể tải chi tiết hộ",
        });
      });
    return () => {
      cancelled = true;
    };
  }, [householdId]);

  const current = householdId !== null && loaded?.householdId === householdId ? loaded : null;
  return {
    data: current?.data ?? EMPTY,
    error: current?.error ?? "",
    loading: householdId !== null && current === null,
  };
}
