import { Lock, Plus, Unlock } from "lucide-react";
import { useCallback, useEffect, useState } from "react";
import { toast } from "sonner";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import {
  Dialog,
  DialogContent,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from "@/components/ui/dialog";
import { Input } from "@/components/ui/input";
import { PasswordInput } from "@/components/ui/password-input";
import { Label } from "@/components/ui/label";
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from "@/components/ui/select";
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from "@/components/ui/table";
import { formatDateTime } from "@/lib/format";
import { residentApi, userApi } from "@/api";
import {
  ApiError,
  type ResidentResponse,
  type UserAccountResponse,
  type UserRole,
} from "@/types/api";

export function UsersPage() {
  const [users, setUsers] = useState<UserAccountResponse[]>([]);
  const [residents, setResidents] = useState<ResidentResponse[]>([]);
  const [addOpen, setAddOpen] = useState(false);

  const [username, setUsername] = useState("");
  const [password, setPassword] = useState("");
  const [fullName, setFullName] = useState("");
  const [email, setEmail] = useState("");
  const [role, setRole] = useState<UserRole>("RESIDENT");
  const [residentId, setResidentId] = useState("");

  const [busy, setBusy] = useState(false);

  const load = useCallback(async () => {
    try {
      const [us, res] = await Promise.all([userApi.getAll(), residentApi.search()]);
      setUsers(us);
      setResidents(res);
    } catch (err) {
      toast.error(err instanceof ApiError ? err.message : "Không thể tải danh sách tài khoản");
    }
  }, []);

  useEffect(() => {
    load();
  }, [load]);

  const availableResidents = residents.filter(
    (r) => !users.some((u) => u.residentId === r.residentId)
  );

  const handleAdd = async (e: React.FormEvent) => {
    e.preventDefault();
    if (busy) return;
    setBusy(true);
    try {
      await userApi.register({
        username,
        password,
        fullName: fullName || undefined,
        email: email || undefined,
        role,
        residentId: role === "RESIDENT" && residentId ? Number(residentId) : null,
      });
      toast.success("Đã tạo tài khoản mới");
      setAddOpen(false);
      setUsername("");
      setPassword("");
      setFullName("");
      setEmail("");
      load();
    } catch (err) {
      toast.error(err instanceof ApiError ? err.message : "Không thể tạo tài khoản");
    } finally {
      setBusy(false);
    }
  };

  const toggleEnabled = async (u: UserAccountResponse) => {
    if (busy) return;
    setBusy(true);
    try {
      await userApi.setEnabled(u.userId, !u.enabled);
      toast.success(u.enabled ? `Đã khóa tài khoản @${u.username}` : `Đã mở khóa @${u.username}`);
      load();
    } catch (err) {
      toast.error(err instanceof ApiError ? err.message : "Thao tác thất bại");
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h2 className="text-2xl font-bold tracking-tight">Quản lý Tài khoản</h2>
          <p className="text-muted-foreground text-sm">
            Cấp tài khoản Ban quản trị (ADMIN) hoặc Cư dân (RESIDENT) và khóa/mở khóa truy cập
          </p>
        </div>
        <Button
          onClick={() => {
            setResidentId(availableResidents[0] ? String(availableResidents[0].residentId) : "");
            setAddOpen(true);
          }}
        >
          <Plus className="mr-2 size-4" />
          Tạo tài khoản
        </Button>
      </div>

      <Card>
        <CardHeader>
          <CardTitle className="text-base">Danh sách tài khoản ({users.length})</CardTitle>
        </CardHeader>
        <CardContent>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Tên đăng nhập</TableHead>
                <TableHead>Họ tên</TableHead>
                <TableHead>Vai trò</TableHead>
                <TableHead>Trạng thái</TableHead>
                <TableHead>Ngày tạo</TableHead>
                <TableHead className="text-right">Thao tác</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {users.map((u) => (
                <TableRow key={u.userId}>
                  <TableCell className="font-mono font-medium">@{u.username}</TableCell>
                  <TableCell>{u.fullName || "—"}</TableCell>
                  <TableCell>
                    <Badge variant={u.role === "ADMIN" ? "default" : "secondary"}>{u.role}</Badge>
                  </TableCell>
                  <TableCell>
                    <Badge variant={u.enabled ? "outline" : "destructive"}>
                      {u.enabled ? "Hoạt động" : "Đã khóa"}
                    </Badge>
                  </TableCell>
                  <TableCell className="text-xs">{formatDateTime(u.createdAt)}</TableCell>
                  <TableCell className="text-right">
                    <Button variant="ghost" size="sm" disabled={busy} onClick={() => toggleEnabled(u)}>
                      {u.enabled ? (
                        <>
                          <Lock className="mr-1 size-3.5" /> Khóa
                        </>
                      ) : (
                        <>
                          <Unlock className="mr-1 size-3.5" /> Mở khóa
                        </>
                      )}
                    </Button>
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </CardContent>
      </Card>

      <Dialog open={addOpen} onOpenChange={setAddOpen}>
        <DialogContent className="sm:max-w-lg">
          <DialogHeader>
            <DialogTitle>Tạo tài khoản mới</DialogTitle>
          </DialogHeader>
          <form onSubmit={handleAdd} className="space-y-3">
            <div className="grid grid-cols-2 gap-3">
              <div className="space-y-1.5">
                <Label>Tên đăng nhập</Label>
                <Input
                  maxLength={30}
                  value={username}
                  onChange={(e) => setUsername(e.target.value)}
                  required
                />
              </div>
              <div className="space-y-1.5">
                <Label>Mật khẩu (7-72 ký tự)</Label>
                <PasswordInput
                  minLength={7}
                  maxLength={72}
                  value={password}
                  onChange={(e) => setPassword(e.target.value)}
                  required
                />
              </div>
            </div>
            <div className="grid grid-cols-2 gap-3">
              <div className="space-y-1.5">
                <Label>Vai trò</Label>
                <Select value={role} onValueChange={(v) => setRole(v as UserRole)}>
                  <SelectTrigger className="w-full">
                    <SelectValue />
                  </SelectTrigger>
                  <SelectContent>
                    <SelectItem value="RESIDENT">RESIDENT</SelectItem>
                    <SelectItem value="ADMIN">ADMIN</SelectItem>
                  </SelectContent>
                </Select>
              </div>
              {role === "RESIDENT" && (
                <div className="space-y-1.5">
                  <Label>Gắn nhân khẩu</Label>
                  <Select value={residentId} onValueChange={setResidentId}>
                    <SelectTrigger className="w-full">
                      <SelectValue placeholder="Chọn nhân khẩu" />
                    </SelectTrigger>
                    <SelectContent>
                      {availableResidents.map((r) => (
                        <SelectItem key={r.residentId} value={String(r.residentId)}>
                          {r.fullName} ({r.householdCode})
                        </SelectItem>
                      ))}
                    </SelectContent>
                  </Select>
                </div>
              )}
            </div>
            <div className="grid grid-cols-2 gap-3">
              <div className="space-y-1.5">
                <Label>Họ tên</Label>
                <Input maxLength={50} value={fullName} onChange={(e) => setFullName(e.target.value)} />
              </div>
              <div className="space-y-1.5">
                <Label>Email</Label>
                <Input type="email" maxLength={50} value={email} onChange={(e) => setEmail(e.target.value)} />
              </div>
            </div>
            <DialogFooter>
              <Button type="button" variant="outline" onClick={() => setAddOpen(false)}>
                Hủy
              </Button>
              <Button type="submit" disabled={busy}>
                {busy ? "Đang lưu..." : "Tạo tài khoản"}
              </Button>
            </DialogFooter>
          </form>
        </DialogContent>
      </Dialog>
    </div>
  );
}
