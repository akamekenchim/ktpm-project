import { Building2, KeyRound, Lock } from "lucide-react";
import { useState } from "react";
import { useNavigate } from "react-router-dom";
import { toast } from "sonner";
import { Alert, AlertDescription } from "@/components/ui/alert";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import {
  Card,
  CardContent,
  CardDescription,
  CardHeader,
  CardTitle,
} from "@/components/ui/card";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Separator } from "@/components/ui/separator";
import { useAuth } from "@/context/AuthContext";
import { ApiError } from "@/types/api";

const DEMO_ACCOUNTS = [
  { label: "Ban quản trị (ADMIN)", username: "admin", password: "admin123", role: "ADMIN" as const },
  { label: "Cư dân P601", username: "cudan.p601", password: "cudan123", role: "RESIDENT" as const },
  { label: "Cư dân P1202", username: "cudan.p1202", password: "cudan123", role: "RESIDENT" as const },
  { label: "Tài khoản bị khóa", username: "cudan.khoa", password: "cudan123", role: "LOCKED" as const },
];

export function LoginPage() {
  const { login } = useAuth();
  const navigate = useNavigate();
  const [username, setUsername] = useState("admin");
  const [password, setPassword] = useState("admin123");
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const doLogin = async (u: string, p: string) => {
    setError(null);
    setLoading(true);
    try {
      const user = await login({ username: u, password: p });
      toast.success(`Xin chào, ${user.fullName || user.username}`);
      navigate(user.role === "ADMIN" ? "/dashboard" : "/my-household", { replace: true });
    } catch (err) {
      setError(err instanceof ApiError ? err.message : "Đăng nhập thất bại");
    } finally {
      setLoading(false);
    }
  };

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    doLogin(username, password);
  };

  return (
    <div className="bg-muted/40 flex min-h-screen items-center justify-center p-4">
      <div className="w-full max-w-md space-y-4">
        <div className="flex flex-col items-center space-y-2 text-center">
          <div className="bg-primary text-primary-foreground flex size-12 items-center justify-center rounded-xl shadow-sm">
            <Building2 className="size-6" />
          </div>
          <h1 className="text-2xl font-bold tracking-tight">Chung cư BlueMoon</h1>
          <p className="text-muted-foreground text-sm">
            Hệ thống quản lý căn hộ, nhân khẩu &amp; thu phí
          </p>
        </div>

        <Card>
          <CardHeader>
            <CardTitle>Đăng nhập</CardTitle>
            <CardDescription>
              Nhập tên đăng nhập và mật khẩu để truy cập hệ thống
            </CardDescription>
          </CardHeader>
          <CardContent className="space-y-4">
            {error && (
              <Alert variant="destructive">
                <AlertDescription>{error}</AlertDescription>
              </Alert>
            )}

            <form onSubmit={handleSubmit} className="space-y-4">
              <div className="space-y-2">
                <Label htmlFor="login-username">Tên đăng nhập</Label>
                <Input
                  id="login-username"
                  value={username}
                  onChange={(e) => setUsername(e.target.value)}
                  placeholder="admin hoặc cudan.p601"
                  required
                />
              </div>

              <div className="space-y-2">
                <Label htmlFor="login-password">Mật khẩu</Label>
                <Input
                  id="login-password"
                  type="password"
                  value={password}
                  onChange={(e) => setPassword(e.target.value)}
                  required
                />
              </div>

              <Button type="submit" className="w-full" disabled={loading}>
                <KeyRound className="mr-2 size-4" />
                {loading ? "Đang xác thực..." : "Đăng nhập"}
              </Button>
            </form>

            <Separator />

            <div className="space-y-2">
              <div className="text-muted-foreground text-xs font-medium">
                Tài khoản dùng thử (1-Click):
              </div>
              <div className="grid grid-cols-2 gap-2">
                {DEMO_ACCOUNTS.map((acc) => (
                  <Button
                    key={acc.username}
                    type="button"
                    variant="outline"
                    size="sm"
                    className="justify-between text-xs"
                    disabled={loading}
                    onClick={() => {
                      setUsername(acc.username);
                      setPassword(acc.password);
                      doLogin(acc.username, acc.password);
                    }}
                  >
                    <span className="truncate">{acc.label}</span>
                    {acc.role === "LOCKED" ? (
                      <Lock className="text-destructive ml-1 size-3 shrink-0" />
                    ) : (
                      <Badge variant={acc.role === "ADMIN" ? "default" : "secondary"} className="ml-1 px-1 py-0 text-[10px]">
                        {acc.role}
                      </Badge>
                    )}
                  </Button>
                ))}
              </div>
            </div>
          </CardContent>
        </Card>
      </div>
    </div>
  );
}
