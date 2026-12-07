import { createContext, useContext, useEffect, useMemo, useState, type ReactNode } from "react";
import { authApi } from "@/api";
import { getToken, onUnauthorized } from "@/api/http";
import type { LoginRequest, UserAccountResponse } from "@/types/api";

interface ResidentHouseholdInfo {
  householdId: number;
  householdCode: string | null;
  apartmentCode: string | null;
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
  if (user?.role !== "RESIDENT" || user.householdId == null) return null;
  const { householdId, householdCode, apartmentCode } = user;
  return { householdId, householdCode, apartmentCode };
}

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<UserAccountResponse | null>(null);
  const [loading, setLoading] = useState(true);

  const refreshMe = async () => {
    const token = getToken();
    if (!token) return;
    try {
      const me = await authApi.me();

      if (getToken() === token) setUser(me);
    } catch {
      return;
    }
  };

  useEffect(() => {
    onUnauthorized(() => setUser(null));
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

  const myHouseholdInfo = useMemo(() => resolveResidentHousehold(user), [user]);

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
