import { Ban, Pencil, Plus, Search } from "lucide-react";
import { useEffect, useState } from "react";
import { toast } from "sonner";
import {
  AlertDialog,
  AlertDialogAction,
  AlertDialogCancel,
  AlertDialogContent,
  AlertDialogDescription,
  AlertDialogFooter,
  AlertDialogHeader,
  AlertDialogTitle,
} from "@/components/ui/alert-dialog";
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
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from "@/components/ui/table";
import { formatDate, VEHICLE_TYPE_LABEL } from "@/lib/format";
import { useDebouncedValue } from "@/hooks/use-debounced-value";
import { householdApi, vehicleApi } from "@/api";
import { ApiError, type HouseholdResponse, type VehicleResponse, type VehicleType } from "@/types/api";

export function VehiclesPage() {
  const [vehicles, setVehicles] = useState<VehicleResponse[]>([]);
  const [activeHouseholds, setActiveHouseholds] = useState<HouseholdResponse[]>([]);
  const [plateSearch, setPlateSearch] = useState("");
  const [statusFilter, setStatusFilter] = useState("ALL");

  const [addOpen, setAddOpen] = useState(false);
  const [hhId, setHhId] = useState("");
  const [plate, setPlate] = useState("");
  const [vType, setVType] = useState<VehicleType>("MOTORBIKE");
  const [brand, setBrand] = useState("");

  const [editTarget, setEditTarget] = useState<VehicleResponse | null>(null);
  const [editBrand, setEditBrand] = useState("");

  const [cancelTarget, setCancelTarget] = useState<VehicleResponse | null>(null);

  const [busy, setBusy] = useState(false);
  const [reloadKey, setReloadKey] = useState(0);
  const load = () => setReloadKey((k) => k + 1);
  const debouncedPlate = useDebouncedValue(plateSearch);

  useEffect(() => {
    let cancelled = false;
    Promise.all([
      vehicleApi.getAll({
        plate: debouncedPlate,
        status: statusFilter === "ALL" ? undefined : statusFilter,
      }),
      householdApi.getAll("ACTIVE"),
    ])
      .then(([veh, hh]) => {
        if (cancelled) return;
        setVehicles(veh);
        setActiveHouseholds(hh);
      })
      .catch((err) => {
        if (!cancelled)
          toast.error(err instanceof ApiError ? err.message : "Không thể tải danh sách phương tiện");
      });
    return () => {
      cancelled = true;
    };
  }, [debouncedPlate, statusFilter, reloadKey]);

  const handleAdd = async (e: React.FormEvent) => {
    e.preventDefault();
    if (busy) return;
    setBusy(true);
    try {
      const res = await vehicleApi.add({
        householdId: Number(hhId),
        plateNumber: plate,
        vehicleType: vType,
        brand: brand || null,
      });
      toast.success(
        res.reactivated
          ? `Đã kích hoạt lại biển số ${res.vehicle.plateNumber}`
          : `Đã đăng ký xe ${res.vehicle.plateNumber}`
      );
      setAddOpen(false);
      setPlate("");
      setBrand("");
      load();
    } catch (err) {
      toast.error(err instanceof ApiError ? err.message : "Không thể đăng ký xe");
    } finally {
      setBusy(false);
    }
  };

  const handleEdit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!editTarget || busy) return;
    setBusy(true);
    try {
      await vehicleApi.update(editTarget.vehicleId, { brand: editBrand });
      toast.success("Đã cập nhật thông tin xe");
      setEditTarget(null);
      load();
    } catch (err) {
      toast.error(err instanceof ApiError ? err.message : "Không thể cập nhật");
    } finally {
      setBusy(false);
    }
  };

  const handleCancel = async () => {
    if (!cancelTarget || busy) return;
    setBusy(true);
    try {
      await vehicleApi.cancel(cancelTarget.vehicleId);
      toast.success(`Đã hủy đăng ký xe ${cancelTarget.plateNumber}`);
      setCancelTarget(null);
      load();
    } catch (err) {
      toast.error(err instanceof ApiError ? err.message : "Không thể hủy xe");
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h2 className="text-2xl font-bold tracking-tight">Quản lý Phương tiện</h2>
          <p className="text-muted-foreground text-sm">
            Xe đang ACTIVE được dùng để tự động tính phí gửi xe hàng tháng (70.000đ/xe máy, 1.200.000đ/ô tô)
          </p>
        </div>
        <Button
          onClick={() => {
            setHhId(activeHouseholds[0] ? String(activeHouseholds[0].householdId) : "");
            setAddOpen(true);
          }}
        >
          <Plus className="mr-2 size-4" />
          Đăng ký xe
        </Button>
      </div>

      <Card>
        <CardHeader className="flex flex-row flex-wrap items-center justify-between gap-4">
          <CardTitle className="text-base">Danh sách phương tiện ({vehicles.length})</CardTitle>
          <div className="flex flex-wrap items-center gap-2">
            <div className="relative">
              <Search className="text-muted-foreground absolute top-2.5 left-2.5 size-4" />
              <Input
                className="w-48 pl-8"
                placeholder="Tìm biển số..."
                value={plateSearch}
                onChange={(e) => setPlateSearch(e.target.value)}
              />
            </div>
            <Select value={statusFilter} onValueChange={setStatusFilter}>
              <SelectTrigger className="w-40">
                <SelectValue />
              </SelectTrigger>
              <SelectContent>
                <SelectItem value="ALL">Tất cả</SelectItem>
                <SelectItem value="ACTIVE">Đang gửi</SelectItem>
                <SelectItem value="CANCELLED">Đã hủy</SelectItem>
              </SelectContent>
            </Select>
          </div>
        </CardHeader>
        <CardContent>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Biển số</TableHead>
                <TableHead>Hộ gia đình</TableHead>
                <TableHead>Loại xe</TableHead>
                <TableHead>Hãng xe</TableHead>
                <TableHead>Ngày đăng ký</TableHead>
                <TableHead>Trạng thái</TableHead>
                <TableHead className="text-right">Thao tác</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {vehicles.map((v) => (
                <TableRow key={v.vehicleId}>
                  <TableCell className="font-mono font-semibold">{v.plateNumber}</TableCell>
                  <TableCell>{v.householdCode}</TableCell>
                  <TableCell>{VEHICLE_TYPE_LABEL[v.vehicleType]}</TableCell>
                  <TableCell>{v.brand || "—"}</TableCell>
                  <TableCell>{formatDate(v.registeredDate)}</TableCell>
                  <TableCell>
                    <Badge variant={v.vehicleStatus === "ACTIVE" ? "default" : "secondary"}>
                      {v.vehicleStatus === "ACTIVE" ? "Đang gửi" : "Đã hủy"}
                    </Badge>
                  </TableCell>
                  <TableCell className="text-right">
                    <div className="flex justify-end gap-1">
                      <Button
                        variant="ghost"
                        size="icon"
                        onClick={() => {
                          setEditTarget(v);
                          setEditBrand(v.brand ?? "");
                        }}
                      >
                        <Pencil className="size-4" />
                      </Button>
                      {v.vehicleStatus === "ACTIVE" && (
                        <Button
                          variant="ghost"
                          size="icon"
                          className="text-destructive"
                          onClick={() => setCancelTarget(v)}
                        >
                          <Ban className="size-4" />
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
        <DialogContent className="sm:max-w-lg">
          <DialogHeader>
            <DialogTitle>Đăng ký phương tiện</DialogTitle>
          </DialogHeader>
          <form onSubmit={handleAdd} className="space-y-3">
            <div className="space-y-1.5">
              <Label>Hộ gia đình</Label>
              <Select value={hhId} onValueChange={setHhId}>
                <SelectTrigger className="w-full">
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
                <Label>Biển số xe</Label>
                <Input
                  maxLength={20}
                  value={plate}
                  onChange={(e) => setPlate(e.target.value)}
                  placeholder="29A1-12345"
                  required
                />
              </div>
              <div className="space-y-1.5">
                <Label>Loại xe</Label>
                <Select value={vType} onValueChange={(v) => setVType(v as VehicleType)}>
                  <SelectTrigger className="w-full">
                    <SelectValue />
                  </SelectTrigger>
                  <SelectContent>
                    <SelectItem value="MOTORBIKE">Xe máy</SelectItem>
                    <SelectItem value="CAR">Ô tô</SelectItem>
                  </SelectContent>
                </Select>
              </div>
            </div>
            <div className="space-y-1.5">
              <Label>Hãng xe</Label>
              <Input
                maxLength={30}
                value={brand}
                onChange={(e) => setBrand(e.target.value)}
                placeholder="Honda Vision"
              />
            </div>
            <DialogFooter>
              <Button type="button" variant="outline" onClick={() => setAddOpen(false)}>
                Hủy
              </Button>
              <Button type="submit" disabled={busy}>
                {busy ? "Đang lưu..." : "Đăng ký"}
              </Button>
            </DialogFooter>
          </form>
        </DialogContent>
      </Dialog>

      <Dialog open={Boolean(editTarget)} onOpenChange={(o) => !o && setEditTarget(null)}>
        <DialogContent>
          <DialogHeader>
            <DialogTitle>Sửa thông tin xe {editTarget?.plateNumber}</DialogTitle>
          </DialogHeader>
          <form onSubmit={handleEdit} className="space-y-4">
            <div className="space-y-1.5">
              <Label>Hãng xe</Label>
              <Input
                maxLength={30}
                value={editBrand}
                onChange={(e) => setEditBrand(e.target.value)}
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

      <AlertDialog open={Boolean(cancelTarget)} onOpenChange={(o) => !o && setCancelTarget(null)}>
        <AlertDialogContent>
          <AlertDialogHeader>
            <AlertDialogTitle>Hủy đăng ký xe {cancelTarget?.plateNumber}?</AlertDialogTitle>
            <AlertDialogDescription>
              Xe sau khi hủy sẽ chuyển sang trạng thái CANCELLED và không bị tính phí gửi xe ở các
              kỳ tiếp theo.
            </AlertDialogDescription>
          </AlertDialogHeader>
          <AlertDialogFooter>
            <AlertDialogCancel>Đóng</AlertDialogCancel>
            <AlertDialogAction disabled={busy} onClick={handleCancel}>Xác nhận hủy</AlertDialogAction>
          </AlertDialogFooter>
        </AlertDialogContent>
      </AlertDialog>
    </div>
  );
}
