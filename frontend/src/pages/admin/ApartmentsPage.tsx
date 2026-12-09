import { Eye, Pencil, Plus, Search } from "lucide-react";
import { useCallback, useEffect, useState } from "react";
import { toast } from "sonner";
import { Badge } from "@/components/ui/badge";
import { HouseholdDetailSheet } from "@/components/shared/HouseholdDetailSheet";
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
  APARTMENT_TYPE_LABEL,
  expectedTypeForFloor,
  formatArea,
  formatDate,
  formatVnd,
  RESIDENT_STATUS_LABEL,
  toIsoDate,
} from "@/lib/format";
import { useHouseholdDetail } from "@/hooks/useHouseholdDetail";
import { apartmentApi } from "@/api";
import {
  ApiError,
  type ApartmentResponse,
  type ApartmentType,
  type HouseholdResponse,
} from "@/types/api";

export function ApartmentsPage() {
  const [apartments, setApartments] = useState<ApartmentResponse[]>([]);
  const [statusFilter, setStatusFilter] = useState<string>("ALL");
  const [search, setSearch] = useState("");

  const [addOpen, setAddOpen] = useState(false);
  const [code, setCode] = useState("");
  const [floor, setFloor] = useState("6");
  const [area, setArea] = useState("65");
  const [type, setType] = useState<ApartmentType>("RESIDENTIAL");
  const [note, setNote] = useState("");

  const [editTarget, setEditTarget] = useState<ApartmentResponse | null>(null);
  const [editArea, setEditArea] = useState("");
  const [editNote, setEditNote] = useState("");

  const [detailTarget, setDetailTarget] = useState<ApartmentResponse | null>(null);
  const [history, setHistory] = useState<HouseholdResponse[]>([]);
  const [fullHousehold, setFullHousehold] = useState<HouseholdResponse | null>(null);

  const [busy, setBusy] = useState(false);

  const load = useCallback(async () => {
    try {
      const data = await apartmentApi.getAll(statusFilter === "ALL" ? undefined : statusFilter);
      setApartments(data);
    } catch (err) {
      toast.error(err instanceof ApiError ? err.message : "Không thể tải danh sách căn hộ");
    }
  }, [statusFilter]);

  useEffect(() => {
    load();
  }, [load]);

  const filtered = apartments.filter((a) =>
    a.apartmentCode.toLowerCase().includes(search.trim().toLowerCase())
  );

  const handleFloorChange = (val: string) => {
    setFloor(val);
    const num = Number(val);
    if (num >= 1 && num <= 30) {
      setType(expectedTypeForFloor(num));
    }
  };

  const handleAdd = async (e: React.FormEvent) => {
    e.preventDefault();
    if (busy) return;
    setBusy(true);
    try {
      await apartmentApi.add({
        apartmentCode: code,
        apartmentFloor: Number(floor),
        apartmentArea: Number(area),
        apartmentType: type,
        note: note || undefined,
      });
      toast.success("Đã thêm căn hộ mới");
      setAddOpen(false);
      setCode("");
      setNote("");
      load();
    } catch (err) {
      toast.error(err instanceof ApiError ? err.message : "Không thể thêm căn hộ");
    } finally {
      setBusy(false);
    }
  };

  const handleEdit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!editTarget || busy) return;
    setBusy(true);
    try {
      await apartmentApi.update(editTarget.apartmentId, {
        apartmentArea: Number(editArea),
        note: editNote,
      });
      toast.success("Đã cập nhật căn hộ");
      setEditTarget(null);
      load();
    } catch (err) {
      toast.error(err instanceof ApiError ? err.message : "Không thể cập nhật căn hộ");
    } finally {
      setBusy(false);
    }
  };

  const openDetail = async (apt: ApartmentResponse) => {
    setDetailTarget(apt);
    setHistory([]);
    try {
      setHistory(await apartmentApi.getHouseholds(apt.apartmentId));
    } catch (err) {
      toast.error(err instanceof ApiError ? err.message : "Không thể tải lịch sử hộ của căn hộ");
    }
  };

  return (
    <div className="space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h2 className="text-2xl font-bold tracking-tight">Quản lý Căn hộ</h2>
          <p className="text-muted-foreground text-sm">
            Tầng 1: Kiot · Tầng 2–5: Podium · Tầng 6–29: Căn hộ ở · Tầng 30: Penthouse
          </p>
        </div>
        <Button onClick={() => setAddOpen(true)}>
          <Plus className="mr-2 size-4" />
          Thêm căn hộ
        </Button>
      </div>

      <Card>
        <CardHeader className="flex flex-row flex-wrap items-center justify-between gap-4">
          <CardTitle className="text-base">Danh sách căn hộ ({filtered.length})</CardTitle>
          <div className="flex flex-wrap items-center gap-2">
            <div className="relative">
              <Search className="text-muted-foreground absolute top-2.5 left-2.5 size-4" />
              <Input
                className="w-48 pl-8"
                placeholder="Tìm mã căn hộ..."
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
                <SelectItem value="OCCUPIED">Đang có người</SelectItem>
                <SelectItem value="VACANT">Đang trống</SelectItem>
              </SelectContent>
            </Select>
          </div>
        </CardHeader>
        <CardContent>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Mã căn</TableHead>
                <TableHead>Tầng</TableHead>
                <TableHead>Loại căn hộ</TableHead>
                <TableHead className="text-right">Diện tích</TableHead>
                <TableHead>Trạng thái</TableHead>
                <TableHead>Ghi chú</TableHead>
                <TableHead className="text-right">Thao tác</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {filtered.map((apt) => (
                <TableRow key={apt.apartmentId}>
                  <TableCell className="font-semibold">{apt.apartmentCode}</TableCell>
                  <TableCell>{apt.apartmentFloor}</TableCell>
                  <TableCell>{APARTMENT_TYPE_LABEL[apt.apartmentType]}</TableCell>
                  <TableCell className="text-right">{formatArea(apt.apartmentArea)}</TableCell>
                  <TableCell>
                    <Badge variant={apt.apartmentStatus === "OCCUPIED" ? "default" : "secondary"}>
                      {apt.apartmentStatus === "OCCUPIED" ? "Có người ở" : "Trống"}
                    </Badge>
                  </TableCell>
                  <TableCell className="text-muted-foreground text-sm">
                    {apt.note || "—"}
                  </TableCell>
                  <TableCell className="text-right">
                    <div className="flex justify-end gap-1">
                      <Button variant="ghost" size="icon" onClick={() => openDetail(apt)}>
                        <Eye className="size-4" />
                      </Button>
                      <Button
                        variant="ghost"
                        size="icon"
                        onClick={() => {
                          setEditTarget(apt);
                          setEditArea(String(apt.apartmentArea));
                          setEditNote(apt.note ?? "");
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

      <Dialog open={addOpen} onOpenChange={setAddOpen}>
        <DialogContent className="sm:max-w-lg">
          <DialogHeader>
            <DialogTitle>Thêm căn hộ mới</DialogTitle>
          </DialogHeader>
          <form onSubmit={handleAdd} className="space-y-4">
            <div className="grid grid-cols-2 gap-4">
              <div className="space-y-2">
                <Label>Mã căn hộ</Label>
                <Input
                  maxLength={15}
                  value={code}
                  onChange={(e) => setCode(e.target.value)}
                  placeholder="P901"
                  required
                />
              </div>
              <div className="space-y-2">
                <Label>Tầng (1–30)</Label>
                <Input
                  type="number"
                  min={1}
                  max={30}
                  value={floor}
                  onChange={(e) => handleFloorChange(e.target.value)}
                  required
                />
              </div>
            </div>
            <div className="grid grid-cols-2 gap-4">
              <div className="space-y-2">
                <Label>Diện tích (m²)</Label>
                <Input
                  type="number"
                  step="0.01"
                  min={1}
                  value={area}
                  onChange={(e) => setArea(e.target.value)}
                  required
                />
              </div>
              <div className="space-y-2">
                <Label>Loại căn hộ</Label>
                <Select value={type} onValueChange={(v) => setType(v as ApartmentType)}>
                  <SelectTrigger className="w-full">
                    <SelectValue />
                  </SelectTrigger>
                  <SelectContent>
                    <SelectItem value="KIOT">KIOT (Tầng 1)</SelectItem>
                    <SelectItem value="PODIUM">PODIUM (Tầng 2–5)</SelectItem>
                    <SelectItem value="RESIDENTIAL">RESIDENTIAL (Tầng 6–29)</SelectItem>
                    <SelectItem value="PENTHOUSE">PENTHOUSE (Tầng 30)</SelectItem>
                  </SelectContent>
                </Select>
              </div>
            </div>
            <div className="space-y-2">
              <Label>Ghi chú</Label>
              <Input maxLength={50} value={note} onChange={(e) => setNote(e.target.value)} />
            </div>
            <DialogFooter>
              <Button type="button" variant="outline" onClick={() => setAddOpen(false)}>
                Hủy
              </Button>
              <Button type="submit" disabled={busy}>
                {busy ? "Đang lưu..." : "Thêm căn hộ"}
              </Button>
            </DialogFooter>
          </form>
        </DialogContent>
      </Dialog>

      <Dialog open={Boolean(editTarget)} onOpenChange={(o) => !o && setEditTarget(null)}>
        <DialogContent>
          <DialogHeader>
            <DialogTitle>Sửa căn hộ {editTarget?.apartmentCode}</DialogTitle>
          </DialogHeader>
          <form onSubmit={handleEdit} className="space-y-4">
            <div className="space-y-2">
              <Label>Diện tích (m²)</Label>
              <Input
                type="number"
                step="0.01"
                min={1}
                value={editArea}
                onChange={(e) => setEditArea(e.target.value)}
                required
              />
            </div>
            <div className="space-y-2">
              <Label>Ghi chú</Label>
              <Input maxLength={50} value={editNote} onChange={(e) => setEditNote(e.target.value)} />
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

      <Sheet open={Boolean(detailTarget)} onOpenChange={(o) => !o && setDetailTarget(null)}>
        <SheetContent className="overflow-y-auto sm:max-w-lg">
          <SheetHeader>
            <SheetTitle>Căn hộ {detailTarget?.apartmentCode}</SheetTitle>
            <SheetDescription>
              Tầng {detailTarget?.apartmentFloor} · {formatArea(detailTarget?.apartmentArea)} ·{" "}
              {detailTarget ? APARTMENT_TYPE_LABEL[detailTarget.apartmentType] : ""}
            </SheetDescription>
          </SheetHeader>
          <div className="mt-6 space-y-4">
            {detailTarget?.apartmentStatus === "OCCUPIED" && (
              <CurrentHouseholdSection
                key={detailTarget.apartmentId}
                apartmentId={detailTarget.apartmentId}
                onViewFull={setFullHousehold}
              />
            )}
            <h4 className="text-sm font-semibold">Lịch sử hộ gia đình cư trú</h4>
            {history.length === 0 ? (
              <p className="text-muted-foreground text-sm">Chưa có hộ gia đình nào từng ở.</p>
            ) : (
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>Mã hộ</TableHead>
                    <TableHead>Chuyển vào</TableHead>
                    <TableHead>Chuyển đi</TableHead>
                    <TableHead>Trạng thái</TableHead>
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {history.map((h) => (
                    <TableRow key={h.householdId}>
                      <TableCell className="font-medium">{h.householdCode}</TableCell>
                      <TableCell>{formatDate(h.moveInDate)}</TableCell>
                      <TableCell>{formatDate(h.moveOutDate)}</TableCell>
                      <TableCell>
                        <Badge variant={h.householdStatus === "ACTIVE" ? "default" : "secondary"}>
                          {h.householdStatus === "ACTIVE" ? "Đang ở" : "Đã chuyển đi"}
                        </Badge>
                      </TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            )}
          </div>
        </SheetContent>
      </Sheet>

      <HouseholdDetailSheet household={fullHousehold} onClose={() => setFullHousehold(null)} />
    </div>
  );
}

function CurrentHouseholdSection({
  apartmentId,
  onViewFull,
}: {
  apartmentId: number;
  onViewFull: (household: HouseholdResponse) => void;
}) {
  const [loaded, setLoaded] = useState<{
    apartmentId: number;
    household: HouseholdResponse | null;
    error: string;
  } | null>(null);

  useEffect(() => {
    let cancelled = false;
    apartmentApi
      .getCurrentHousehold(apartmentId)
      .then((household) => {
        if (!cancelled) setLoaded({ apartmentId, household, error: "" });
      })
      .catch((err) => {
        if (!cancelled)
          setLoaded({
            apartmentId,
            household: null,
            error: err instanceof ApiError ? err.message : "Không thể tải hộ đang ở",
          });
      });
    return () => {
      cancelled = true;
    };
  }, [apartmentId]);

  const current = loaded?.apartmentId === apartmentId ? loaded : null;
  const household = current?.household ?? null;
  const summary = useHouseholdDetail(household?.householdId ?? null);

  let body;
  if (!current) {
    body = <p className="text-muted-foreground text-sm">Đang tải...</p>;
  } else if (current.error || !household) {
    body = <p className="text-destructive text-sm">{current.error || "Không có hộ đang ở"}</p>;
  } else if (summary.loading) {
    body = <p className="text-muted-foreground text-sm">Đang tải...</p>;
  } else if (summary.error) {
    body = <p className="text-destructive text-sm">{summary.error}</p>;
  } else {
    const { residents, vehicles, charges } = summary.data;
    const owner = residents.find(
      (r) => r.relationToOwner === "Chủ hộ" && r.residentStatus !== "MOVED_OUT"
    );
    const staying = residents.filter((r) => r.residentStatus !== "MOVED_OUT");
    const activeVehicles = vehicles.filter((v) => v.vehicleStatus === "ACTIVE").length;
    const owing = charges.filter((c) => c.remaining > 0);
    const totalOwed = owing.reduce((sum, c) => sum + c.remaining, 0);
    const today = toIsoDate();
    const overdue = owing.filter((c) => c.dueDate && c.dueDate < today).length;
    body = (
      <div className="space-y-3 text-sm">
        <dl className="grid grid-cols-2 gap-x-4 gap-y-2">
          <dt className="text-muted-foreground">Mã hộ</dt>
          <dd className="font-medium">{household.householdCode}</dd>
          <dt className="text-muted-foreground">Chuyển vào</dt>
          <dd>{formatDate(household.moveInDate)}</dd>
          <dt className="text-muted-foreground">Chủ hộ</dt>
          <dd>{owner?.fullName ?? "—"}</dd>
          <dt className="text-muted-foreground">Nhân khẩu đang ở</dt>
          <dd>{staying.length}</dd>
          <dt className="text-muted-foreground">Xe đang gửi</dt>
          <dd>{activeVehicles}</dd>
          <dt className="text-muted-foreground">Còn nợ</dt>
          <dd>
            {totalOwed > 0 ? (
              <>
                <span className="font-semibold">{formatVnd(totalOwed)}</span>
                {overdue > 0 && (
                  <span className="text-destructive"> · có {overdue} khoản quá hạn</span>
                )}
              </>
            ) : (
              "Đã đóng đủ"
            )}
          </dd>
        </dl>
        {residents.length > 0 && (
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Họ tên</TableHead>
                <TableHead>Quan hệ</TableHead>
                <TableHead>Trạng thái</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {residents.map((r) => (
                <TableRow key={r.residentId}>
                  <TableCell className="font-medium">{r.fullName}</TableCell>
                  <TableCell>{r.relationToOwner}</TableCell>
                  <TableCell>
                    <Badge variant="outline">{RESIDENT_STATUS_LABEL[r.residentStatus]}</Badge>
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        )}
        <Button variant="outline" size="sm" onClick={() => onViewFull(household)}>
          Xem đầy đủ
        </Button>
      </div>
    );
  }

  return (
    <div className="space-y-3">
      <h4 className="text-sm font-semibold">Hộ đang ở</h4>
      {body}
    </div>
  );
}
