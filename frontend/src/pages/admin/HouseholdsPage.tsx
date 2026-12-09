import { Eye, LogOut, Pencil, Plus, Search, Undo2 } from "lucide-react";
import { useCallback, useEffect, useState } from "react";
import { toast } from "sonner";
import { Alert, AlertDescription } from "@/components/ui/alert";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { Checkbox } from "@/components/ui/checkbox";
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
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from "@/components/ui/table";
import { HouseholdDetailSheet } from "@/components/shared/HouseholdDetailSheet";
import { formatDate, toIsoDate } from "@/lib/format";
import { apartmentApi, householdApi, residentApi, vehicleApi } from "@/api";
import {
  ApiError,
  type ApartmentResponse,
  type HouseholdResponse,
  type ResidentResponse,
  type VehicleResponse,
} from "@/types/api";

export function HouseholdsPage() {
  const [households, setHouseholds] = useState<HouseholdResponse[]>([]);
  const [vacantApartments, setVacantApartments] = useState<ApartmentResponse[]>([]);
  const [statusFilter, setStatusFilter] = useState("ALL");
  const [search, setSearch] = useState("");

  const [addOpen, setAddOpen] = useState(false);
  const [aptId, setAptId] = useState("");
  const [code, setCode] = useState("");
  const [moveInDate, setMoveInDate] = useState(() => toIsoDate());

  const [editTarget, setEditTarget] = useState<HouseholdResponse | null>(null);
  const [editCode, setEditCode] = useState("");
  const [editMoveIn, setEditMoveIn] = useState("");

  const [moveOutTarget, setMoveOutTarget] = useState<HouseholdResponse | null>(null);
  const [moveOutDate, setMoveOutDate] = useState(() => toIsoDate());

  const [undoTarget, setUndoTarget] = useState<HouseholdResponse | null>(null);

  const [detailTarget, setDetailTarget] = useState<HouseholdResponse | null>(null);

  const [busy, setBusy] = useState(false);

  const load = useCallback(async () => {
    try {
    const [hh, vac] = await Promise.all([
      householdApi.getAll(statusFilter === "ALL" ? undefined : statusFilter),
      apartmentApi.getAll("VACANT"),
    ]);
    setHouseholds(hh);
    setVacantApartments(vac);
    } catch (err) {
      toast.error(err instanceof ApiError ? err.message : "Không thể tải danh sách hộ gia đình");
    }
  }, [statusFilter]);

  useEffect(() => {
    load();
  }, [load]);

  const filtered = households.filter(
    (h) =>
      h.householdCode.toLowerCase().includes(search.trim().toLowerCase()) ||
      h.apartmentCode.toLowerCase().includes(search.trim().toLowerCase())
  );

  const handleAdd = async (e: React.FormEvent) => {
    e.preventDefault();
    if (busy) return;
    setBusy(true);
    try {
      await householdApi.add({
        apartmentId: Number(aptId),
        householdCode: code,
        moveInDate,
      });
      toast.success("Đã thêm hộ gia đình mới");
      setAddOpen(false);
      setCode("");
      load();
    } catch (err) {
      toast.error(err instanceof ApiError ? err.message : "Không thể thêm hộ gia đình");
    } finally {
      setBusy(false);
    }
  };

  const handleEdit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!editTarget || busy) return;
    setBusy(true);
    try {
      await householdApi.update(editTarget.householdId, {
        householdCode: editCode,
        moveInDate: editMoveIn,
      });
      toast.success("Đã cập nhật hộ gia đình");
      setEditTarget(null);
      load();
    } catch (err) {
      toast.error(err instanceof ApiError ? err.message : "Không thể cập nhật");
    } finally {
      setBusy(false);
    }
  };

  const handleMoveOut = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!moveOutTarget || busy) return;
    setBusy(true);
    try {
      await householdApi.moveOut(moveOutTarget.householdId, { moveOutDate });
      toast.success(`Hộ ${moveOutTarget.householdCode} đã chuyển đi`);
      setMoveOutTarget(null);
      load();
    } catch (err) {
      toast.error(err instanceof ApiError ? err.message : "Không thể thực hiện chuyển đi");
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h2 className="text-2xl font-bold tracking-tight">Quản lý Hộ gia đình</h2>
          <p className="text-muted-foreground text-sm">
            Theo dõi hộ đang ở, lịch sử chuyển vào/chuyển đi và thông tin liên kết
          </p>
        </div>
        <Button
          onClick={() => {
            setAptId(vacantApartments[0] ? String(vacantApartments[0].apartmentId) : "");
            setMoveInDate(toIsoDate());
            setAddOpen(true);
          }}
        >
          <Plus className="mr-2 size-4" />
          Thêm hộ chuyển vào
        </Button>
      </div>

      <Card>
        <CardHeader className="flex flex-row flex-wrap items-center justify-between gap-4">
          <CardTitle className="text-base">Danh sách hộ gia đình ({filtered.length})</CardTitle>
          <div className="flex flex-wrap items-center gap-2">
            <div className="relative">
              <Search className="text-muted-foreground absolute top-2.5 left-2.5 size-4" />
              <Input
                className="w-48 pl-8"
                placeholder="Tìm mã hộ / căn hộ..."
                value={search}
                onChange={(e) => setSearch(e.target.value)}
              />
            </div>
            <Select value={statusFilter} onValueChange={setStatusFilter}>
              <SelectTrigger className="w-40">
                <SelectValue />
              </SelectTrigger>
              <SelectContent>
                <SelectItem value="ALL">Tất cả</SelectItem>
                <SelectItem value="ACTIVE">Đang ở</SelectItem>
                <SelectItem value="MOVED_OUT">Đã chuyển đi</SelectItem>
              </SelectContent>
            </Select>
          </div>
        </CardHeader>
        <CardContent>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Mã hộ</TableHead>
                <TableHead>Căn hộ</TableHead>
                <TableHead>Ngày chuyển vào</TableHead>
                <TableHead>Ngày chuyển đi</TableHead>
                <TableHead>Trạng thái</TableHead>
                <TableHead className="text-right">Thao tác</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {filtered.map((hh) => (
                <TableRow key={hh.householdId}>
                  <TableCell className="font-semibold">{hh.householdCode}</TableCell>
                  <TableCell>{hh.apartmentCode}</TableCell>
                  <TableCell>{formatDate(hh.moveInDate)}</TableCell>
                  <TableCell>{formatDate(hh.moveOutDate)}</TableCell>
                  <TableCell>
                    <Badge variant={hh.householdStatus === "ACTIVE" ? "default" : "secondary"}>
                      {hh.householdStatus === "ACTIVE" ? "Đang ở" : "Đã chuyển đi"}
                    </Badge>
                  </TableCell>
                  <TableCell className="text-right">
                    <div className="flex justify-end gap-1">
                      <Button variant="ghost" size="icon" onClick={() => setDetailTarget(hh)}>
                        <Eye className="size-4" />
                      </Button>
                      <Button
                        variant="ghost"
                        size="icon"
                        onClick={() => {
                          setEditTarget(hh);
                          setEditCode(hh.householdCode);
                          setEditMoveIn(hh.moveInDate);
                        }}
                      >
                        <Pencil className="size-4" />
                      </Button>
                      {hh.householdStatus === "ACTIVE" && (
                        <Button
                          variant="ghost"
                          size="icon"
                          className="text-destructive"
                          title="Ghi nhận chuyển đi"
                          onClick={() => {
                            setMoveOutDate(toIsoDate());
                            setMoveOutTarget(hh);
                          }}
                        >
                          <LogOut className="size-4" />
                        </Button>
                      )}
                      {hh.householdStatus === "MOVED_OUT" && (
                        <Button
                          variant="ghost"
                          size="icon"
                          title="Hoàn tác chuyển đi"
                          onClick={() => setUndoTarget(hh)}
                        >
                          <Undo2 className="size-4" />
                        </Button>
                      )}
                    </div>
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </CardContent>
      </Card>

      <Dialog open={addOpen} onOpenChange={setAddOpen}>
        <DialogContent>
          <DialogHeader>
            <DialogTitle>Thêm hộ gia đình chuyển vào</DialogTitle>
          </DialogHeader>
          {vacantApartments.length === 0 ? (
            <Alert>
              <AlertDescription>Hiện không còn căn hộ trống nào.</AlertDescription>
            </Alert>
          ) : (
            <form onSubmit={handleAdd} className="space-y-4">
              <div className="space-y-2">
                <Label>Chọn căn hộ trống</Label>
                <Select value={aptId} onValueChange={setAptId}>
                  <SelectTrigger className="w-full">
                    <SelectValue placeholder="Chọn căn hộ" />
                  </SelectTrigger>
                  <SelectContent>
                    {vacantApartments.map((a) => (
                      <SelectItem key={a.apartmentId} value={String(a.apartmentId)}>
                        {a.apartmentCode} (Tầng {a.apartmentFloor} · {a.apartmentArea} m²)
                      </SelectItem>
                    ))}
                  </SelectContent>
                </Select>
              </div>
              <div className="space-y-2">
                <Label>Mã hộ gia đình</Label>
                <Input
                  maxLength={15}
                  value={code}
                  onChange={(e) => setCode(e.target.value)}
                  placeholder="HK-P805"
                  required
                />
              </div>
              <div className="space-y-2">
                <Label>Ngày chuyển vào</Label>
                <Input
                  type="date"
                  max={toIsoDate()}
                  value={moveInDate}
                  onChange={(e) => setMoveInDate(e.target.value)}
                  required
                />
              </div>
              <DialogFooter>
                <Button type="button" variant="outline" onClick={() => setAddOpen(false)}>
                  Hủy
                </Button>
                <Button type="submit" disabled={busy}>
                  {busy ? "Đang lưu..." : "Xác nhận"}
                </Button>
              </DialogFooter>
            </form>
          )}
        </DialogContent>
      </Dialog>

      <Dialog open={Boolean(editTarget)} onOpenChange={(o) => !o && setEditTarget(null)}>
        <DialogContent>
          <DialogHeader>
            <DialogTitle>Sửa thông tin hộ {editTarget?.householdCode}</DialogTitle>
          </DialogHeader>
          <form onSubmit={handleEdit} className="space-y-4">
            <div className="space-y-2">
              <Label>Mã hộ gia đình</Label>
              <Input
                maxLength={15}
                value={editCode}
                onChange={(e) => setEditCode(e.target.value)}
                required
              />
            </div>
            <div className="space-y-2">
              <Label>Ngày chuyển vào</Label>
              <Input
                type="date"
                max={toIsoDate()}
                value={editMoveIn}
                onChange={(e) => setEditMoveIn(e.target.value)}
                required
              />
            </div>
            <DialogFooter>
              <Button type="button" variant="outline" onClick={() => setEditTarget(null)}>
                Hủy
              </Button>
              <Button type="submit" disabled={busy}>
                {busy ? "Đang lưu..." : "Lưu"}
              </Button>
            </DialogFooter>
          </form>
        </DialogContent>
      </Dialog>

      <Dialog open={Boolean(moveOutTarget)} onOpenChange={(o) => !o && setMoveOutTarget(null)}>
        <DialogContent>
          <DialogHeader>
            <DialogTitle>Ghi nhận chuyển đi — {moveOutTarget?.householdCode}</DialogTitle>
          </DialogHeader>
          <Alert>
            <AlertDescription>
              Khi xác nhận chuyển đi: căn hộ {moveOutTarget?.apartmentCode} sẽ thành Trống, toàn bộ
              nhân khẩu thành Đã chuyển đi, toàn bộ xe đang gửi sẽ bị hủy. Công nợ chưa đóng vẫn
              được giữ lại để theo dõi.
            </AlertDescription>
          </Alert>
          <form onSubmit={handleMoveOut} className="space-y-4">
            <div className="space-y-2">
              <Label>Ngày chuyển đi</Label>
              <Input
                type="date"
                max={toIsoDate()}
                value={moveOutDate}
                onChange={(e) => setMoveOutDate(e.target.value)}
                required
              />
            </div>
            <DialogFooter>
              <Button type="button" variant="outline" onClick={() => setMoveOutTarget(null)}>
                Hủy
              </Button>
              <Button type="submit" variant="destructive" disabled={busy}>
                Xác nhận chuyển đi
              </Button>
            </DialogFooter>
          </form>
        </DialogContent>
      </Dialog>

      {undoTarget && (
        <UndoMoveOutDialog
          household={undoTarget}
          onClose={() => setUndoTarget(null)}
          onDone={load}
        />
      )}

      <HouseholdDetailSheet household={detailTarget} onClose={() => setDetailTarget(null)} />
    </div>
  );
}

function UndoMoveOutDialog({
  household,
  onClose,
  onDone,
}: {
  household: HouseholdResponse;
  onClose: () => void;
  onDone: () => void;
}) {
  const [items, setItems] = useState<{
    residents: ResidentResponse[];
    vehicles: VehicleResponse[];
  } | null>(null);
  const [loadError, setLoadError] = useState("");
  const [residentIds, setResidentIds] = useState<number[]>([]);
  const [vehicleIds, setVehicleIds] = useState<number[]>([]);
  const [busy, setBusy] = useState(false);

  useEffect(() => {
    let cancelled = false;
    Promise.all([
      residentApi.search(undefined, "MOVED_OUT", household.householdId),
      vehicleApi.getAll({ householdId: household.householdId, status: "CANCELLED" }),
    ])
      .then(([residents, vehicles]) => {
        if (cancelled) return;
        setItems({ residents, vehicles });
        setResidentIds(residents.map((r) => r.residentId));
        setVehicleIds(vehicles.map((v) => v.vehicleId));
      })
      .catch((err) => {
        if (!cancelled)
          setLoadError(err instanceof ApiError ? err.message : "Không thể tải nhân khẩu và xe của hộ");
      });
    return () => {
      cancelled = true;
    };
  }, [household.householdId]);

  const toggle = (ids: number[], id: number) =>
    ids.includes(id) ? ids.filter((x) => x !== id) : [...ids, id];

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!items || busy) return;
    setBusy(true);
    try {
      await householdApi.undoMoveOut(household.householdId, { residentIds, vehicleIds });
      toast.success(`Đã hoàn tác chuyển đi của hộ ${household.householdCode}`);
      onClose();
      onDone();
    } catch (err) {
      toast.error(err instanceof ApiError ? err.message : "Không thể hoàn tác chuyển đi");
    } finally {
      setBusy(false);
    }
  };

  return (
    <Dialog open onOpenChange={(o) => !o && onClose()}>
      <DialogContent>
        <DialogHeader>
          <DialogTitle>Hoàn tác chuyển đi — {household.householdCode}</DialogTitle>
        </DialogHeader>
        <Alert>
          <AlertDescription>
            Hộ sẽ trở lại căn {household.apartmentCode}. Hãy bỏ chọn những người đã rời đi và xe đã
            hủy từ trước khi hộ chuyển đi.
          </AlertDescription>
        </Alert>
        <form onSubmit={handleSubmit} className="space-y-4">
          {loadError ? (
            <p className="text-destructive text-sm">{loadError}</p>
          ) : !items ? (
            <p className="text-muted-foreground text-sm">Đang tải danh sách...</p>
          ) : (
            <div className="max-h-80 space-y-4 overflow-y-auto">
              <div className="space-y-2">
                <p className="text-sm font-medium">Nhân khẩu</p>
                {items.residents.length === 0 && (
                  <p className="text-muted-foreground text-sm">Không có nhân khẩu nào.</p>
                )}
                {items.residents.map((r) => (
                  <Label key={r.residentId} className="font-normal">
                    <Checkbox
                      checked={residentIds.includes(r.residentId)}
                      onCheckedChange={() => setResidentIds((ids) => toggle(ids, r.residentId))}
                    />
                    {r.fullName} ({r.relationToOwner})
                  </Label>
                ))}
              </div>
              <div className="space-y-2">
                <p className="text-sm font-medium">Xe</p>
                {items.vehicles.length === 0 && (
                  <p className="text-muted-foreground text-sm">Không có xe nào.</p>
                )}
                {items.vehicles.map((v) => (
                  <Label key={v.vehicleId} className="font-normal">
                    <Checkbox
                      checked={vehicleIds.includes(v.vehicleId)}
                      onCheckedChange={() => setVehicleIds((ids) => toggle(ids, v.vehicleId))}
                    />
                    {v.plateNumber} ({v.vehicleType === "CAR" ? "Ô tô" : "Xe máy"})
                  </Label>
                ))}
              </div>
            </div>
          )}
          <DialogFooter>
            <Button type="button" variant="outline" onClick={onClose}>
              Hủy
            </Button>
            <Button type="submit" disabled={!items || busy}>
              {busy ? "Đang lưu..." : "Xác nhận hoàn tác"}
            </Button>
          </DialogFooter>
        </form>
      </DialogContent>
    </Dialog>
  );
}
