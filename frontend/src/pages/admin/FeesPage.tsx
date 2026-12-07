import { DollarSign, Lock, LockOpen, Pencil, Plus, Search } from "lucide-react";
import { useEffect, useState } from "react";
import { toast } from "sonner";
import { Alert, AlertDescription } from "@/components/ui/alert";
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
  ALLOWED_FEE_COMBINATIONS,
  CALC_METHOD_LABEL,
  FEE_CATEGORY_LABEL,
  formatDate,
  formatVnd,
  toIsoDate,
} from "@/lib/format";
import { feeApi } from "@/api";
import {
  ApiError,
  type AppliesTo,
  type CalcMethod,
  type FeeCategory,
  type FeeRateResponse,
  type FeeResponse,
} from "@/types/api";

export function FeesPage() {
  const [fees, setFees] = useState<FeeResponse[]>([]);
  const [search, setSearch] = useState("");
  const [catFilter, setCatFilter] = useState("ALL");

  const [addOpen, setAddOpen] = useState(false);
  const [feeName, setFeeName] = useState("");
  const [feeCategory, setFeeCategory] = useState<FeeCategory>("MANDATORY");
  const [calcMethod, setCalcMethod] = useState<CalcMethod>("PER_M2");
  const [description, setDescription] = useState("");
  const [startDate, setStartDate] = useState(() => toIsoDate());

  const [closeTarget, setCloseTarget] = useState<FeeResponse | null>(null);

  const [reopenTarget, setReopenTarget] = useState<FeeResponse | null>(null);

  const [rateTarget, setRateTarget] = useState<FeeResponse | null>(null);
  const [rates, setRates] = useState<FeeRateResponse[]>([]);
  const [appliesTo, setAppliesTo] = useState<AppliesTo>("ALL");
  const [rateAmount, setRateAmount] = useState("");
  const [effectiveFrom, setEffectiveFrom] = useState(() => toIsoDate());

  const [editRate, setEditRate] = useState<FeeRateResponse | null>(null);
  const [editRateAmount, setEditRateAmount] = useState("");
  const [editRateFrom, setEditRateFrom] = useState("");

  const [busy, setBusy] = useState(false);
  const [reloadKey, setReloadKey] = useState(0);
  const load = () => setReloadKey((k) => k + 1);
  const [debouncedSearch, setDebouncedSearch] = useState(search);
  useEffect(() => {
    const id = window.setTimeout(() => setDebouncedSearch(search), 300);
    return () => window.clearTimeout(id);
  }, [search]);

  const [editTarget, setEditTarget] = useState<FeeResponse | null>(null);
  const [editName, setEditName] = useState("");
  const [editDesc, setEditDesc] = useState("");
  const [editEnd, setEditEnd] = useState("");

  useEffect(() => {
    let cancelled = false;
    feeApi
      .search({
        name: debouncedSearch,
        category: catFilter === "ALL" ? undefined : catFilter,
      })
      .then((data) => {
        if (!cancelled) setFees(data);
      })
      .catch((err) => {
        if (!cancelled)
          toast.error(err instanceof ApiError ? err.message : "Không thể tải danh sách khoản thu");
      });
    return () => {
      cancelled = true;
    };
  }, [debouncedSearch, catFilter, reloadKey]);

  const handleCategoryChange = (cat: FeeCategory) => {
    setFeeCategory(cat);
    setCalcMethod(ALLOWED_FEE_COMBINATIONS[cat][0]);
  };

  const handleAddFee = async (e: React.FormEvent) => {
    e.preventDefault();
    if (busy) return;
    setBusy(true);
    try {
      await feeApi.add({
        feeName,
        feeCategory,
        calcMethod,
        description: description || null,
        startDate,
      });
      toast.success("Đã tạo khoản thu mới");
      setAddOpen(false);
      setFeeName("");
      setDescription("");
      load();
    } catch (err) {
      toast.error(err instanceof ApiError ? err.message : "Không thể tạo khoản thu");
    } finally {
      setBusy(false);
    }
  };

  const openEdit = (f: FeeResponse) => {
    setEditTarget(f);
    setEditName(f.feeName);
    setEditDesc(f.description ?? "");
    setEditEnd(f.endDate ?? "");
  };

  const handleEditFee = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!editTarget || busy) return;
    setBusy(true);
    try {
      await feeApi.update(editTarget.feeId, {
        feeName: editName,
        description: editDesc,
        endDate: editEnd || null,
      });
      toast.success("Đã cập nhật khoản thu");
      setEditTarget(null);
      load();
    } catch (err) {
      toast.error(err instanceof ApiError ? err.message : "Không thể sửa khoản thu");
    } finally {
      setBusy(false);
    }
  };

  const handleCloseFee = async () => {
    if (!closeTarget || busy) return;
    setBusy(true);
    try {
      await feeApi.close(closeTarget.feeId);
      toast.success(`Đã đóng khoản thu ${closeTarget.feeName}`);
      setCloseTarget(null);
      load();
    } catch (err) {
      toast.error(err instanceof ApiError ? err.message : "Không thể đóng khoản thu");
    } finally {
      setBusy(false);
    }
  };

  const handleReopenFee = async () => {
    if (!reopenTarget || busy) return;
    setBusy(true);
    try {
      await feeApi.reopen(reopenTarget.feeId);
      toast.success(`Đã mở lại khoản thu ${reopenTarget.feeName}`);
      setReopenTarget(null);
      load();
    } catch (err) {
      toast.error(err instanceof ApiError ? err.message : "Không thể mở lại khoản thu");
    } finally {
      setBusy(false);
    }
  };

  const loadRates = async (feeId: number) => {
    try {
      setRates(await feeApi.getRates(feeId));
    } catch (err) {
      toast.error(err instanceof ApiError ? err.message : "Không thể tải đơn giá");
    }
  };

  const openRates = async (fee: FeeResponse) => {
    setRateTarget(fee);
    setAppliesTo(fee.calcMethod === "PER_VEHICLE" ? "MOTORBIKE" : "ALL");
    setRates([]);
    await loadRates(fee.feeId);
  };

  const openEditRate = (r: FeeRateResponse) => {
    setEditRate(r);
    setEditRateAmount(String(r.amount));
    setEditRateFrom(r.effectiveFrom);
  };

  const handleEditRate = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!editRate || busy) return;
    setBusy(true);
    try {
      await feeApi.updateRate(editRate.feeId, editRate.feeRateId, {
        amount: Number(editRateAmount),
        effectiveFrom: editRateFrom,
      });
      toast.success("Đã sửa đơn giá");
      setEditRate(null);
      await loadRates(editRate.feeId);
    } catch (err) {
      toast.error(err instanceof ApiError ? err.message : "Không thể sửa đơn giá");
    } finally {
      setBusy(false);
    }
  };

  const handleAddRate = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!rateTarget || busy) return;
    setBusy(true);
    try {
      await feeApi.addRate(rateTarget.feeId, {
        appliesTo,
        amount: Number(rateAmount),
        effectiveFrom,
      });
      toast.success("Đã thêm đơn giá mới (tự đóng mức giá cũ)");
      setRateAmount("");
      const data = await feeApi.getRates(rateTarget.feeId);
      setRates(data);
    } catch (err) {
      toast.error(err instanceof ApiError ? err.message : "Không thể thêm đơn giá");
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h2 className="text-2xl font-bold tracking-tight">Khoản thu &amp; Đơn giá</h2>
          <p className="text-muted-foreground text-sm">
            Quản lý các khoản thu bắt buộc, thu hộ, tự nguyện và lịch sử đơn giá theo thời gian
          </p>
        </div>
        <Button onClick={() => setAddOpen(true)}>
          <Plus className="mr-2 size-4" />
          Tạo khoản thu
        </Button>
      </div>

      <Card>
        <CardHeader className="flex flex-row flex-wrap items-center justify-between gap-4">
          <CardTitle className="text-base">Danh mục khoản thu ({fees.length})</CardTitle>
          <div className="flex flex-wrap items-center gap-2">
            <div className="relative">
              <Search className="text-muted-foreground absolute top-2.5 left-2.5 size-4" />
              <Input
                className="w-48 pl-8"
                placeholder="Tìm tên khoản thu..."
                value={search}
                onChange={(e) => setSearch(e.target.value)}
              />
            </div>
            <Select value={catFilter} onValueChange={setCatFilter}>
              <SelectTrigger className="w-44">
                <SelectValue />
              </SelectTrigger>
              <SelectContent>
                <SelectItem value="ALL">Tất cả phân loại</SelectItem>
                <SelectItem value="MANDATORY">Bắt buộc</SelectItem>
                <SelectItem value="COLLECTION_ON_BEHALF">Thu hộ</SelectItem>
                <SelectItem value="VOLUNTARY">Tự nguyện</SelectItem>
              </SelectContent>
            </Select>
          </div>
        </CardHeader>
        <CardContent>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Tên khoản thu</TableHead>
                <TableHead>Phân loại</TableHead>
                <TableHead>Cách tính</TableHead>
                <TableHead>Ngày bắt đầu</TableHead>
                <TableHead>Trạng thái</TableHead>
                <TableHead className="text-right">Thao tác</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {fees.map((f) => (
                <TableRow key={f.feeId}>
                  <TableCell>
                    <div className="font-medium">{f.feeName}</div>
                    <div className="text-muted-foreground text-xs">{f.description || "—"}</div>
                  </TableCell>
                  <TableCell>
                    <Badge variant="outline">{FEE_CATEGORY_LABEL[f.feeCategory]}</Badge>
                  </TableCell>
                  <TableCell className="text-sm">{CALC_METHOD_LABEL[f.calcMethod]}</TableCell>
                  <TableCell>{formatDate(f.startDate)}</TableCell>
                  <TableCell>
                    <Badge variant={f.status === "ACTIVE" ? "default" : "secondary"}>
                      {f.status === "ACTIVE" ? "Đang mở" : "Đã đóng"}
                    </Badge>
                  </TableCell>
                  <TableCell className="text-right">
                    <div className="flex justify-end gap-1">
                      {f.calcMethod !== "MANUAL" && (
                        <Button variant="outline" size="sm" onClick={() => openRates(f)}>
                          <DollarSign className="mr-1 size-3.5" />
                          Đơn giá
                        </Button>
                      )}
                      <Button
                        variant="ghost"
                        size="icon"
                        title="Sửa khoản thu"
                        onClick={() => openEdit(f)}
                      >
                        <Pencil className="size-4" />
                      </Button>
                      {f.status === "ACTIVE" && (
                        <Button
                          variant="ghost"
                          size="icon"
                          className="text-destructive"
                          title="Đóng khoản thu"
                          onClick={() => setCloseTarget(f)}
                        >
                          <Lock className="size-4" />
                        </Button>
                      )}
                      {f.status === "CLOSED" && (
                        <Button
                          variant="ghost"
                          size="icon"
                          title="Mở lại khoản thu"
                          onClick={() => setReopenTarget(f)}
                        >
                          <LockOpen className="size-4" />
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
            <DialogTitle>Tạo khoản thu mới</DialogTitle>
          </DialogHeader>
          <form onSubmit={handleAddFee} className="space-y-3">
            <div className="space-y-1.5">
              <Label>Tên khoản thu</Label>
              <Input
                maxLength={50}
                value={feeName}
                onChange={(e) => setFeeName(e.target.value)}
                required
              />
            </div>
            <div className="grid grid-cols-2 gap-3">
              <div className="space-y-1.5">
                <Label>Phân loại</Label>
                <Select
                  value={feeCategory}
                  onValueChange={(v) => handleCategoryChange(v as FeeCategory)}
                >
                  <SelectTrigger className="w-full">
                    <SelectValue />
                  </SelectTrigger>
                  <SelectContent>
                    <SelectItem value="MANDATORY">Bắt buộc</SelectItem>
                    <SelectItem value="COLLECTION_ON_BEHALF">Thu hộ</SelectItem>
                    <SelectItem value="VOLUNTARY">Tự nguyện</SelectItem>
                  </SelectContent>
                </Select>
              </div>
              <div className="space-y-1.5">
                <Label>Cách tính</Label>
                <Select value={calcMethod} onValueChange={(v) => setCalcMethod(v as CalcMethod)}>
                  <SelectTrigger className="w-full">
                    <SelectValue />
                  </SelectTrigger>
                  <SelectContent>
                    {ALLOWED_FEE_COMBINATIONS[feeCategory].map((m) => (
                      <SelectItem key={m} value={m}>
                        {CALC_METHOD_LABEL[m]}
                      </SelectItem>
                    ))}
                  </SelectContent>
                </Select>
              </div>
            </div>
            <div className="space-y-1.5">
              <Label>Ngày bắt đầu</Label>
              <Input
                type="date"
                value={startDate}
                onChange={(e) => setStartDate(e.target.value)}
                required
              />
            </div>
            <div className="space-y-1.5">
              <Label>Mô tả</Label>
              <Input
                maxLength={128}
                value={description}
                onChange={(e) => setDescription(e.target.value)}
              />
            </div>
            <DialogFooter>
              <Button type="button" variant="outline" onClick={() => setAddOpen(false)}>
                Hủy
              </Button>
              <Button type="submit" disabled={busy}>
                {busy ? "Đang lưu..." : "Tạo khoản thu"}
              </Button>
            </DialogFooter>
          </form>
        </DialogContent>
      </Dialog>

      <Dialog open={Boolean(editTarget)} onOpenChange={(o) => !o && setEditTarget(null)}>
        <DialogContent>
          <DialogHeader>
            <DialogTitle>Sửa khoản thu</DialogTitle>
          </DialogHeader>
          <form onSubmit={handleEditFee} className="space-y-3">
            <div className="space-y-1.5">
              <Label>Tên khoản thu</Label>
              <Input
                maxLength={50}
                value={editName}
                onChange={(e) => setEditName(e.target.value)}
                required
              />
            </div>
            <div className="space-y-1.5">
              <Label>Mô tả</Label>
              <Input
                maxLength={128}
                value={editDesc}
                onChange={(e) => setEditDesc(e.target.value)}
              />
            </div>
            <div className="space-y-1.5">
              <Label>Ngày kết thúc</Label>
              <Input
                type="date"
                min={editTarget?.startDate}
                value={editEnd}
                onChange={(e) => setEditEnd(e.target.value)}
              />
              <p className="text-muted-foreground text-xs">
                Để trống nếu khoản thu chưa có ngày kết thúc. Cách tính và phân loại không sửa được.
              </p>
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

      <AlertDialog open={Boolean(closeTarget)} onOpenChange={(o) => !o && setCloseTarget(null)}>
        <AlertDialogContent>
          <AlertDialogHeader>
            <AlertDialogTitle>Đóng khoản thu "{closeTarget?.feeName}"?</AlertDialogTitle>
            <AlertDialogDescription>
              Khoản thu đã đóng sẽ không thể sinh công nợ mới ở các kỳ tiếp theo. Bạn có thể mở lại khoản thu này sau.
            </AlertDialogDescription>
          </AlertDialogHeader>
          <AlertDialogFooter>
            <AlertDialogCancel>Hủy</AlertDialogCancel>
            <AlertDialogAction disabled={busy} onClick={handleCloseFee}>Xác nhận đóng</AlertDialogAction>
          </AlertDialogFooter>
        </AlertDialogContent>
      </AlertDialog>

      <AlertDialog open={Boolean(reopenTarget)} onOpenChange={(o) => !o && setReopenTarget(null)}>
        <AlertDialogContent>
          <AlertDialogHeader>
            <AlertDialogTitle>Mở lại khoản thu "{reopenTarget?.feeName}"?</AlertDialogTitle>
            <AlertDialogDescription>
              Khoản thu sẽ hoạt động trở lại và có thể sinh công nợ ở các kỳ tiếp theo.
            </AlertDialogDescription>
          </AlertDialogHeader>
          <AlertDialogFooter>
            <AlertDialogCancel>Hủy</AlertDialogCancel>
            <AlertDialogAction disabled={busy} onClick={handleReopenFee}>Xác nhận mở lại</AlertDialogAction>
          </AlertDialogFooter>
        </AlertDialogContent>
      </AlertDialog>

      <Sheet open={Boolean(rateTarget)} onOpenChange={(o) => !o && setRateTarget(null)}>
        <SheetContent className="overflow-y-auto sm:max-w-xl">
          <SheetHeader>
            <SheetTitle>Đơn giá — {rateTarget?.feeName}</SheetTitle>
            <SheetDescription>
              Cách tính: {rateTarget ? CALC_METHOD_LABEL[rateTarget.calcMethod] : ""}
            </SheetDescription>
          </SheetHeader>

          <div className="mt-6 space-y-6">
            <Alert>
              <AlertDescription>
                Khi thêm đơn giá mới, hệ thống tự động đóng mức giá đang mở của cùng đối tượng vào
                ngày liền trước.
              </AlertDescription>
            </Alert>

            <form onSubmit={handleAddRate} className="grid grid-cols-3 items-end gap-2 rounded-lg border p-3">
              <div className="space-y-1">
                <Label className="text-xs">Đối tượng</Label>
                <Select value={appliesTo} onValueChange={(v) => setAppliesTo(v as AppliesTo)}>
                  <SelectTrigger className="w-full">
                    <SelectValue />
                  </SelectTrigger>
                  <SelectContent>
                    {rateTarget?.calcMethod === "PER_VEHICLE" ? (
                      <>
                        <SelectItem value="MOTORBIKE">MOTORBIKE</SelectItem>
                        <SelectItem value="CAR">CAR</SelectItem>
                      </>
                    ) : (
                      <SelectItem value="ALL">ALL</SelectItem>
                    )}
                  </SelectContent>
                </Select>
              </div>
              <div className="space-y-1">
                <Label className="text-xs">Đơn giá (VNĐ)</Label>
                <Input
                  type="number"
                  min={0}
                  max={9_000_000_000_000}
                  value={rateAmount}
                  onChange={(e) => setRateAmount(e.target.value)}
                  required
                />
              </div>
              <div className="space-y-1">
                <Label className="text-xs">Hiệu lực từ</Label>
                <Input
                  type="date"
                  value={effectiveFrom}
                  onChange={(e) => setEffectiveFrom(e.target.value)}
                  required
                />
              </div>
              <Button type="submit" size="sm" className="col-span-3 mt-1" disabled={busy}>
                Thêm mức giá mới
              </Button>
            </form>

            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Đối tượng</TableHead>
                  <TableHead className="text-right">Đơn giá</TableHead>
                  <TableHead>Hiệu lực từ</TableHead>
                  <TableHead>Đến ngày</TableHead>
                  <TableHead />
                </TableRow>
              </TableHeader>
              <TableBody>
                {rates.map((r) => (
                  <TableRow key={r.feeRateId}>
                    <TableCell>
                      <Badge variant="outline">{r.appliesTo}</Badge>
                    </TableCell>
                    <TableCell className="text-right font-semibold">{formatVnd(r.amount)}</TableCell>
                    <TableCell>{formatDate(r.effectiveFrom)}</TableCell>
                    <TableCell>
                      {r.effectiveTo ? (
                        formatDate(r.effectiveTo)
                      ) : (
                        <Badge variant="default">Đang áp dụng</Badge>
                      )}
                    </TableCell>
                    <TableCell className="text-right">
                      <Button
                        variant="ghost"
                        size="icon"
                        title="Sửa đơn giá"
                        onClick={() => openEditRate(r)}
                      >
                        <Pencil className="size-4" />
                      </Button>
                    </TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          </div>
        </SheetContent>
      </Sheet>

      <Dialog open={Boolean(editRate)} onOpenChange={(o) => !o && setEditRate(null)}>
        <DialogContent>
          <DialogHeader>
            <DialogTitle>Sửa đơn giá</DialogTitle>
          </DialogHeader>
          <form onSubmit={handleEditRate} className="space-y-3">
            <div className="space-y-1.5">
              <Label>Đơn giá (VNĐ)</Label>
              <Input
                type="number"
                min={0}
                max={9_000_000_000_000}
                value={editRateAmount}
                onChange={(e) => setEditRateAmount(e.target.value)}
                required
              />
            </div>
            <div className="space-y-1.5">
              <Label>Hiệu lực từ</Label>
              <Input
                type="date"
                value={editRateFrom}
                onChange={(e) => setEditRateFrom(e.target.value)}
                disabled={Boolean(editRate?.effectiveTo)}
                required
              />
              <p className="text-muted-foreground text-xs">
                Chỉ sửa được khi đơn giá chưa dùng để tính công nợ. Mức giá đã kết thúc không đổi được
                ngày hiệu lực.
              </p>
            </div>
            <DialogFooter>
              <Button type="button" variant="outline" onClick={() => setEditRate(null)}>
                Hủy
              </Button>
              <Button type="submit" disabled={busy}>
                {busy ? "Đang lưu..." : "Lưu"}
              </Button>
            </DialogFooter>
          </form>
        </DialogContent>
      </Dialog>
    </div>
  );
}
