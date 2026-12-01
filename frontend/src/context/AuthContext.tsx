import { createContext, useContext, useEffect, useState, type ReactNode } from "react";
import { authApi } from "@/mocks/api";
import { loadDb } from "@/mocks/db";
import type { ApartmentResponse, HouseholdResponse, LoginRequest, UserAccountResponse } from "@/types/api";

interface ResidentHouseholdInfo {
  household: HouseholdResponse;
  apartment: ApartmentResponse;
}

interface AuthContextValue {
  user: UserAccountResponse | null;
  loading: boolean;
  myHouseholdInfo: ResidentHouseholdInfo | null;
  login: (req: LoginRequest) => Promise<UserAccountResponse>;
  logout: () => void;
  refreshMe: () => Promise<void>;
}

const AuthContext = createContext<AuthContextValue | null>(null);

function resolveResidentHousehold(user: UserAccountResponse | null): ResidentHouseholdInfo | null {
  if (!user || user.role !== "RESIDENT" || !user.residentId) return null;
  const db = loadDb();
  const resident = db.residents.find((r) => r.residentId === user.residentId);
  if (!resident) return null;
  const hh = db.households.find((h) => h.householdId === resident.householdId);
  if (!hh) return null;
  const apt = db.apartments.find((a) => a.apartmentId === hh.apartmentId);
  if (!apt) return null;
  return {
    household: {
      ...hh,
      apartmentCode: apt.apartmentCode,
    },
    apartment: apt,
  };
}

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<UserAccountResponse | null>(null);
  const [loading, setLoading] = useState(true);

  const refreshMe = async () => {
    try {
      const me = await authApi.me();
      setUser(me);
    } catch {
      setUser(null);
    }
  };

  useEffect(() => {
    refreshMe().finally(() => setLoading(false));
  }, []);

  const login = async (req: LoginRequest) => {
    const res = await authApi.login(req);
    setUser(res.user);
    return res.user;
  };

  const logout = () => {
    authApi.logout();
    setUser(null);
  };

  const myHouseholdInfo = resolveResidentHousehold(user);

  return (
    <AuthContext.Provider value={{ user, loading, myHouseholdInfo, login, logout, refreshMe }}>
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error("useAuth must be used inside AuthProvider");
  return ctx;
}
