import { History, Pencil, Plus, Search } from "lucide-react";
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
import { Label } from "@/components/ui/label";
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from "@/components/ui/select";
import {
  Sheet,
  SheetContent,
  SheetDescription,
  SheetHeader,
  SheetTitle,
} from "@/components/ui/sheet";
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from "@/components/ui/table";
import {
  CHANGE_TYPE_LABEL,
  formatDate,
  GENDER_LABEL,
  RESIDENT_STATUS_LABEL,
} from "@/lib/format";
import { changeLogApi, householdApi, residentApi } from "@/mocks/api";
import {
  ApiError,
  type ChangeLogResponse,
  type ChangeType,
  type Gender,
  type HouseholdResponse,
  type ResidentResponse,
} from "@/types/api";

export function ResidentsPage() {
  const [residents, setResidents] = useState<ResidentResponse[]>([]);
  const [activeHouseholds, setActiveHouseholds] = useState<HouseholdResponse[]>([]);
  const [search, setSearch] = useState("");
  const [statusFilter, setStatusFilter] = useState("ALL");

  const [addOpen, setAddOpen] = useState(false);
  const [hhId, setHhId] = useState("");
  const [fullName, setFullName] = useState("");
  const [dob, setDob] = useState("");
  const [gender, setGender] = useState<Gender>("MALE");
  const [idNumber, setIdNumber] = useState("");
  const [phone, setPhone] = useState("");
  const [relation, setRelation] = useState("Thành viên");
  const [resStatus, setResStatus] = useState<"PERMANENT" | "TEMPORARY">("PERMANENT");

  const [editTarget, setEditTarget] = useState<ResidentResponse | null>(null);

  const [logTarget, setLogTarget] = useState<ResidentResponse | null>(null);
  const [logs, setLogs] = useState<ChangeLogResponse[]>([]);
  const [addLogOpen, setAddLogOpen] = useState(false);
  const [changeType, setChangeType] = useState<ChangeType>("TAM_VANG");
  const [fromDate, setFromDate] = useState("2026-12-01");
  const [toDate, setToDate] = useState("");
  const [logNote, setLogNote] = useState("");

  const [endLogTarget, setEndLogTarget] = useState<ChangeLogResponse | null>(null);
  const [endToDate, setEndToDate] = useState("2026-12-01");

  const load = useCallback(async () => {
    const [res, hh] = await Promise.all([
      residentApi.search(search, statusFilter === "ALL" ? undefined : statusFilter),
      householdApi.getAll("ACTIVE"),
    ]);
    setResidents(res);
    setActiveHouseholds(hh);
  }, [search, statusFilter]);

  useEffect(() => {
    load();
  }, [load]);

  const loadLogs = async (residentId: number) => {
    const data = await changeLogApi.getHistory(residentId);
    setLogs(data);
  };

  const handleAdd = async (e: React.FormEvent) => {
    e.preventDefault();
    try {
      await residentApi.add({
        householdId: Number(hhId),
        fullName,
        dateOfBirth: dob || null,
        gender,
        idNumber: idNumber || null,
        phoneNumber: phone || null,
        relationToOwner: relation,
        residentStatus: resStatus,
      });
      toast.success("Đã thêm nhân khẩu");
      setAddOpen(false);
      setFullName("");
      setIdNumber("");
      setPhone("");
      load();
    } catch (err) {
      toast.error(err instanceof ApiError ? err.message : "Không thể thêm nhân khẩu");
    }
  };

  const handleEdit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!editTarget) return;
    try {
      await residentApi.update(editTarget.residentId, {
        fullName,
        dateOfBirth: dob || null,
        gender,
        idNumber: idNumber || null,
        phoneNumber: phone || null,
        relationToOwner: relation,
      });
      toast.success("Đã cập nhật thông tin nhân khẩu");
      setEditTarget(null);
      load();
    } catch (err) {
      toast.error(err instanceof ApiError ? err.message : "Không thể cập nhật");
    }
  };

  const handleAddLog = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!logTarget) return;
    try {
      await changeLogApi.add({
        residentId: logTarget.residentId,
        changeType,
        fromDate,
        toDate: toDate || null,
        note: logNote || null,
      });
      toast.success("Đã ghi nhận biến đổi nhân khẩu");
      setAddLogOpen(false);
      setLogNote("");
      await Promise.all([loadLogs(logTarget.residentId), load()]);
    } catch (err) {
      toast.error(err instanceof ApiError ? err.message : "Không thể ghi nhận biến đổi");
    }
  };

  const handleEndLog = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!endLogTarget || !logTarget) return;
    try {
      await changeLogApi.end(endLogTarget.residentLogId, { toDate: endToDate });
      toast.success("Đã kết thúc bản ghi biến đổi");
      setEndLogTarget(null);
      await Promise.all([loadLogs(logTarget.residentId), load()]);
    } catch (err) {
      toast.error(err instanceof ApiError ? err.message : "Không thể kết thúc");
    }
  };

  return (
    <div className="space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h2 className="text-2xl font-bold tracking-tight">Nhân khẩu &amp; Biến đổi nhân khẩu</h2>
          <p className="text-muted-foreground text-sm">
            Trạng thái Tạm vắng / Chuyển đi được cập nhật tự động qua Lịch sử biến đổi
          </p>
        </div>
        <Button
          onClick={() => {
            setHhId(activeHouseholds[0] ? String(activeHouseholds[0].householdId) : "");
            setFullName("");
            setDob("");
            setIdNumber("");
            setPhone("");
            setRelation("Thành viên");
            setAddOpen(true);
          }}
        >
          <Plus className="mr-2 size-4" />
          Thêm nhân khẩu
        </Button>
      </div>

      <Card>
        <CardHeader className="flex flex-row flex-wrap items-center justify-between gap-4">
          <CardTitle className="text-base">Danh sách nhân khẩu ({residents.length})</CardTitle>
          <div className="flex flex-wrap items-center gap-2">
            <div className="relative">
              <Search className="text-muted-foreground absolute top-2.5 left-2.5 size-4" />
              <Input
                className="w-56 pl-8"
                placeholder="Tìm họ tên hoặc CCCD..."
                value={search}
                onChange={(e) => setSearch(e.target.value)}
              />
            </div>
            <Select value={statusFilter} onValueChange={setStatusFilter}>
              <SelectTrigger className="w-40">
                <SelectValue />
              </SelectTrigger>
              <SelectContent>
                <SelectItem value="ALL">Tất cả trạng thái</SelectItem>
                <SelectItem value="PERMANENT">Thường trú</SelectItem>
                <SelectItem value="TEMPORARY">Tạm trú</SelectItem>
                <SelectItem value="ABSENT">Tạm vắng</SelectItem>
                <SelectItem value="MOVED_OUT">Đã chuyển đi</SelectItem>
              </SelectContent>
            </Select>
          </div>
        </CardHeader>
        <CardContent>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Họ tên</TableHead>
                <TableHead>Hộ</TableHead>
                <TableHead>Quan hệ</TableHead>
                <TableHead>Ngày sinh</TableHead>
                <TableHead>CCCD</TableHead>
                <TableHead>Trạng thái</TableHead>
                <TableHead className="text-right">Thao tác</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {residents.map((r) => (
                <TableRow key={r.residentId}>
                  <TableCell className="font-medium">
                    <div>{r.fullName}</div>
                    <div className="text-muted-foreground text-xs">
                      {r.gender ? GENDER_LABEL[r.gender] : "—"} · {r.phoneNumber || "Không có SĐT"}
                    </div>
                  </TableCell>
                  <TableCell>{r.householdCode}</TableCell>
                  <TableCell>{r.relationToOwner}</TableCell>
                  <TableCell>{formatDate(r.dateOfBirth)}</TableCell>
                  <TableCell className="font-mono text-xs">{r.idNumber || "Chưa có"}</TableCell>
                  <TableCell>
                    <Badge variant={r.residentStatus === "MOVED_OUT" ? "secondary" : "default"}>
                      {RESIDENT_STATUS_LABEL[r.residentStatus]}
                    </Badge>
                  </TableCell>
                  <TableCell className="text-right">
                    <div className="flex justify-end gap-1">
                      <Button
                        variant="ghost"
                        size="icon"
                        title="Lịch sử biến đổi"
                        onClick={() => {
                          setLogTarget(r);
                          loadLogs(r.residentId);
                        }}
                      >
                        <History className="size-4" />
                      </Button>
                      <Button
                        variant="ghost"
                        size="icon"
                        title="Sửa thông tin"
                        onClick={() => {
                          setEditTarget(r);
                          setFullName(r.fullName);
                          setDob(r.dateOfBirth ?? "");
                          setGender(r.gender ?? "MALE");
                          setIdNumber(r.idNumber ?? "");
                          setPhone(r.phoneNumber ?? "");
                          setRelation(r.relationToOwner);
                        }}
                      >
                        <Pencil className="size-4" />
                      </Button>
                    </div>
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </CardContent>
      </Card>

      {/* Dialog Thêm */}
      <Dialog open={addOpen} onOpenChange={setAddOpen}>
        <DialogContent>
          <DialogHeader>
            <DialogTitle>Thêm nhân khẩu mới</DialogTitle>
          </DialogHeader>
          <form onSubmit={handleAdd} className="space-y-3">
            <div className="space-y-1.5">
              <Label>Hộ gia đình</Label>
              <Select value={hhId} onValueChange={setHhId}>
                <SelectTrigger>
                  <SelectValue />
                </SelectTrigger>
                <SelectContent>
                  {activeHouseholds.map((h) => (
                    <SelectItem key={h.householdId} value={String(h.householdId)}>
                      {h.householdCode} ({h.apartmentCode})
                    </SelectItem>
                  ))}
                </SelectContent>
              </Select>
            </div>
            <div className="grid grid-cols-2 gap-3">
              <div className="space-y-1.5">
                <Label>Họ tên</Label>
                <Input value={fullName} onChange={(e) => setFullName(e.target.value)} required />
              </div>
              <div className="space-y-1.5">
                <Label>Quan hệ với chủ hộ</Label>
                <Input value={relation} onChange={(e) => setRelation(e.target.value)} required />
              </div>
            </div>
            <div className="grid grid-cols-2 gap-3">
              <div className="space-y-1.5">
                <Label>Ngày sinh</Label>
                <Input type="date" value={dob} onChange={(e) => setDob(e.target.value)} />
              </div>
              <div className="space-y-1.5">
                <Label>Giới tính</Label>
                <Select value={gender} onValueChange={(v) => setGender(v as Gender)}>
                  <SelectTrigger>
                    <SelectValue />
                  </SelectTrigger>
                  <SelectContent>
                    <SelectItem value="MALE">Nam</SelectItem>
                    <SelectItem value="FEMALE">Nữ</SelectItem>
                    <SelectItem value="OTHER">Khác</SelectItem>
                  </SelectContent>
                </Select>
              </div>
            </div>
            <div className="grid grid-cols-2 gap-3">
              <div className="space-y-1.5">
                <Label>CCCD (có thể bỏ trống)</Label>
                <Input value={idNumber} onChange={(e) => setIdNumber(e.target.value)} />
              </div>
              <div className="space-y-1.5">
                <Label>Trạng thái ban đầu</Label>
                <Select
                  value={resStatus}
                  onValueChange={(v) => setResStatus(v as "PERMANENT" | "TEMPORARY")}
                >
                  <SelectTrigger>
                    <SelectValue />
                  </SelectTrigger>
                  <SelectContent>
                    <SelectItem value="PERMANENT">Thường trú</SelectItem>
                    <SelectItem value="TEMPORARY">Tạm trú</SelectItem>
                  </SelectContent>
                </Select>
              </div>
            </div>
            <DialogFooter>
              <Button type="button" variant="outline" onClick={() => setAddOpen(false)}>
                Hủy
              </Button>
              <Button type="submit">Thêm nhân khẩu</Button>
            </DialogFooter>
          </form>
        </DialogContent>
      </Dialog>

      {/* Dialog Sửa */}
      <Dialog open={Boolean(editTarget)} onOpenChange={(o) => !o && setEditTarget(null)}>
        <DialogContent>
          <DialogHeader>
            <DialogTitle>Sửa thông tin nhân khẩu</DialogTitle>
          </DialogHeader>
          <form onSubmit={handleEdit} className="space-y-3">
            <div className="grid grid-cols-2 gap-3">
              <div className="space-y-1.5">
                <Label>Họ tên</Label>
                <Input value={fullName} onChange={(e) => setFullName(e.target.value)} required />
              </div>
              <div className="space-y-1.5">
                <Label>Quan hệ với chủ hộ</Label>
                <Input value={relation} onChange={(e) => setRelation(e.target.value)} required />
              </div>
            </div>
            <div className="grid grid-cols-2 gap-3">
              <div className="space-y-1.5">
                <Label>CCCD</Label>
                <Input value={idNumber} onChange={(e) => setIdNumber(e.target.value)} />
              </div>
              <div className="space-y-1.5">
                <Label>Số điện thoại</Label>
                <Input value={phone} onChange={(e) => setPhone(e.target.value)} />
              </div>
            </div>
            <DialogFooter>
              <Button type="button" variant="outline" onClick={() => setEditTarget(null)}>
                Hủy
              </Button>
              <Button type="submit">Lưu thay đổi</Button>
            </DialogFooter>
          </form>
        </DialogContent>
      </Dialog>

      {/* Sheet Lịch sử biến đổi */}
      <Sheet open={Boolean(logTarget)} onOpenChange={(o) => !o && setLogTarget(null)}>
        <SheetContent className="sm:max-w-xl">
          <SheetHeader>
            <SheetTitle>Biến đổi nhân khẩu — {logTarget?.fullName}</SheetTitle>
            <SheetDescription>
              Hộ {logTarget?.householdCode} · Trạng thái hiện tại:{" "}
              {logTarget ? RESIDENT_STATUS_LABEL[logTarget.residentStatus] : ""}
            </SheetDescription>
          </SheetHeader>
          <div className="mt-6 space-y-4">
            {logTarget?.residentStatus !== "MOVED_OUT" && (
              <Button size="sm" onClick={() => setAddLogOpen(true)}>
                <Plus className="mr-2 size-4" />
                Ghi nhận biến đổi mới
              </Button>
            )}

            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Loại</TableHead>
                  <TableHead>Từ ngày</TableHead>
                  <TableHead>Đến ngày</TableHead>
                  <TableHead>Ghi chú</TableHead>
                  <TableHead className="text-right">Thao tác</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {logs.map((l) => (
                  <TableRow key={l.residentLogId}>
                    <TableCell>
                      <Badge variant="outline">{CHANGE_TYPE_LABEL[l.changeType]}</Badge>
                    </TableCell>
                    <TableCell>{formatDate(l.fromDate)}</TableCell>
                    <TableCell>{formatDate(l.toDate)}</TableCell>
                    <TableCell className="text-xs">{l.note || "—"}</TableCell>
                    <TableCell className="text-right">
                      {(l.changeType === "TAM_VANG" || l.changeType === "TAM_TRU") &&
                        l.toDate === null && (
                          <Button
                            size="sm"
                            variant="outline"
                            onClick={() => setEndLogTarget(l)}
                          >
                            Kết thúc
                          </Button>
                        )}
                    </TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          </div>
        </SheetContent>
      </Sheet>

      {/* Dialog Thêm ChangeLog */}
      <Dialog open={addLogOpen} onOpenChange={setAddLogOpen}>
        <DialogContent>
          <DialogHeader>
            <DialogTitle>Ghi nhận biến đổi nhân khẩu</DialogTitle>
          </DialogHeader>
          <form onSubmit={handleAddLog} className="space-y-3">
            <div className="space-y-1.5">
              <Label>Loại biến đổi</Label>
              <Select value={changeType} onValueChange={(v) => setChangeType(v as ChangeType)}>
                <SelectTrigger>
                  <SelectValue />
                </SelectTrigger>
                <SelectContent>
                  <SelectItem value="TAM_VANG">Tạm vắng (→ ABSENT)</SelectItem>
                  <SelectItem value="TAM_TRU">Tạm trú (→ TEMPORARY)</SelectItem>
                  <SelectItem value="CHUYEN_DEN">Chuyển đến (→ PERMANENT)</SelectItem>
                  <SelectItem value="CHUYEN_DI">Chuyển đi (→ MOVED_OUT)</SelectItem>
                </SelectContent>
              </Select>
            </div>
            <div className="grid grid-cols-2 gap-3">
              <div className="space-y-1.5">
                <Label>Từ ngày</Label>
                <Input
                  type="date"
                  value={fromDate}
                  onChange={(e) => setFromDate(e.target.value)}
                  required
                />
              </div>
              <div className="space-y-1.5">
                <Label>Đến ngày (tùy chọn)</Label>
                <Input type="date" value={toDate} onChange={(e) => setToDate(e.target.value)} />
              </div>
            </div>
            <div className="space-y-1.5">
              <Label>Ghi chú (tối đa 30 ký tự)</Label>
              <Input
                maxLength={30}
                value={logNote}
                onChange={(e) => setLogNote(e.target.value)}
              />
            </div>
            <DialogFooter>
              <Button type="button" variant="outline" onClick={() => setAddLogOpen(false)}>
                Hủy
              </Button>
              <Button type="submit">Ghi nhận</Button>
            </DialogFooter>
          </form>
        </DialogContent>
      </Dialog>

      {/* Dialog Kết thúc ChangeLog */}
      <Dialog open={Boolean(endLogTarget)} onOpenChange={(o) => !o && setEndLogTarget(null)}>
        <DialogContent>
          <DialogHeader>
            <DialogTitle>Kết thúc {endLogTarget ? CHANGE_TYPE_LABEL[endLogTarget.changeType] : ""}</DialogTitle>
          </DialogHeader>
          <form onSubmit={handleEndLog} className="space-y-4">
            <div className="space-y-1.5">
              <Label>Ngày kết thúc</Label>
              <Input
                type="date"
                value={endToDate}
                onChange={(e) => setEndToDate(e.target.value)}
                required
              />
            </div>
            <DialogFooter>
              <Button type="button" variant="outline" onClick={() => setEndLogTarget(null)}>
                Hủy
              </Button>
              <Button type="submit">Xác nhận kết thúc</Button>
            </DialogFooter>
          </form>
        </DialogContent>
      </Dialog>
    </div>
  );
}
