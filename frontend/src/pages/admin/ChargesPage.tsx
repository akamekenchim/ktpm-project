import { Bell, Pencil, Plus, Sparkles, Wallet } from "lucide-react";
import { useCallback, useEffect, useState } from "react";
import { toast } from "sonner";
import { PaymentNoticeDialog } from "@/components/shared/PaymentNoticeDialog";
import { PaymentFormDialog } from "@/components/shared/PaymentFormDialog";
import { Alert, AlertDescription, AlertTitle } from "@/components/ui/alert";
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
import { Tabs, TabsContent, TabsList, TabsTrigger } from "@/components/ui/tabs";
import {
  currentPeriod,
  defaultDueDate,
  formatDate,
  formatPeriod,
  formatVnd,
  monthInputToPeriod,
  periodToMonthInput,
} from "@/lib/format";
import { chargeApi, feeApi, householdApi, paymentApi } from "@/api";
import {
  ApiError,
  type ChargeResponse,
  type FeeResponse,
  type GenerateChargesResult,
  type HouseholdResponse,
} from "@/types/api";

export function ChargesPage() {
  const [period, setPeriod] = useState(() => currentPeriod());
  const [charges, setCharges] = useState<ChargeResponse[]>([]);
  const [unpaid, setUnpaid] = useState<ChargeResponse[]>([]);
  const [overdue, setOverdue] = useState<ChargeResponse[]>([]);

  const [genOpen, setGenOpen] = useState(false);
  // null = dùng hạn mặc định theo kỳ đang chọn (ngày 15 / ngày 20), đổi kỳ thì đặt lại
  const [genDueOverride, setGenDueOverride] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const [search, setSearch] = useState("");
  const [genResult, setGenResult] = useState<GenerateChargesResult | null>(null);

  const [manualOpen, setManualOpen] = useState(false);
  const [households, setHouseholds] = useState<HouseholdResponse[]>([]);
  const [manualFees, setManualFees] = useState<FeeResponse[]>([]);
  const [mHhId, setMHhId] = useState("");
  const [mFeeId, setMFeeId] = useState("");
  const [mAmount, setMAmount] = useState("");
  const [mDueOverride, setMDueOverride] = useState<string | null>(null);
  const [payNow, setPayNow] = useState(false);

  const [editTarget, setEditTarget] = useState<ChargeResponse | null>(null);
  const [editAmount, setEditAmount] = useState("");
  const [editDueDate, setEditDueDate] = useState("");

  const [noticeTarget, setNoticeTarget] = useState<ChargeResponse | null>(null);
  const [noticeCharges, setNoticeCharges] = useState<ChargeResponse[]>([]);
  const [noticeLoading, setNoticeLoading] = useState(false);
  const [noticeKey, setNoticeKey] = useState(0);
  const [payTarget, setPayTarget] = useState<ChargeResponse | null>(null);

  // Phiếu thông báo theo kỳ của dòng được bấm, gồm mọi khoản của hộ trong kỳ đó (kể cả đã đóng đủ)
  useEffect(() => {
    if (!noticeTarget) return;
    let cancelled = false;
    setNoticeLoading(true);
    setNoticeCharges([]);
    chargeApi
      .getByHousehold(noticeTarget.householdId)
      .then((list) => {
        if (!cancelled) setNoticeCharges(list.filter((c) => c.period === noticeTarget.period));
      })
      .catch((err) => {
        if (!cancelled)
          toast.error(err instanceof ApiError ? err.message : "Không thể tải thông báo thu tiền");
      })
      .finally(() => {
        if (!cancelled) setNoticeLoading(false);
      });
    return () => {
      cancelled = true;
    };
  }, [noticeTarget, noticeKey]);

  const genDueDate = genDueOverride ?? defaultDueDate(period, 15);
  const mDueDate = mDueOverride ?? defaultDueDate(period, 20);

  const changePeriod = (value: string) => {
    setPeriod(value);
    setGenDueOverride(null);
    setMDueOverride(null);
  };

  const load = useCallback(async () => {
    try {
    const [all, unp, ov, hh, fs] = await Promise.all([
      chargeApi.getByPeriod(period),
      chargeApi.getUnpaid(period),
      chargeApi.getOverdue(),
      householdApi.getAll("ACTIVE"),
      feeApi.search({ status: "ACTIVE" }),
    ]);
    setCharges(all);
    setUnpaid(unp);
    setOverdue(ov);
    setHouseholds(hh);
    setManualFees(fs.filter((f) => f.calcMethod === "MANUAL"));
    } catch (err) {
      toast.error(err instanceof ApiError ? err.message : "Không thể tải danh sách công nợ");
    }
  }, [period]);

  useEffect(() => {
    load();
  }, [load]);

  const handleGenerate = async (e: React.FormEvent) => {
    e.preventDefault();
    if (busy) return;
    setBusy(true);
    try {
      const res = await chargeApi.generate({ period, dueDate: genDueDate || null });
      setGenResult(res);
      toast.success(`Đã sinh ${res.created} khoản công nợ cho ${formatPeriod(period)}`);
      load();
    } catch (err) {
      toast.error(err instanceof ApiError ? err.message : "Không thể sinh công nợ");
    } finally {
      setBusy(false);
    }
  };

  const handleAddManual = async (e: React.FormEvent) => {
    e.preventDefault();
    if (busy) return;
    setBusy(true);
    let created: ChargeResponse;
    try {
      created = await chargeApi.addManual({
        householdId: Number(mHhId),
        feeId: Number(mFeeId),
        period,
        amountDue: Number(mAmount),
        dueDate: mDueDate || null,
      });
    } catch (err) {
      toast.error(err instanceof ApiError ? err.message : "Không thể thêm công nợ");
      setBusy(false);
      return;
    }
    try {
      if (payNow && created.amountDue > 0) {
        await paymentApi.add({
          chargeId: created.chargeId,
          amount: created.amountDue,
          method: "CASH",
          note: "Thu ngay khi ghi nhận",
        });
      }
      toast.success(
        payNow && created.amountDue > 0
          ? "Đã ghi nhận công nợ và thu tiền mặt"
          : "Đã ghi nhận công nợ nhập tay"
      );
    } catch (err) {
      toast.error(
        `Công nợ đã được tạo nhưng chưa thu được tiền: ${
          err instanceof ApiError ? err.message : "lỗi không xác định"
        }. Hãy thu tiền ở danh sách công nợ.`
      );
    } finally {
      setManualOpen(false);
      setMAmount("");
      setBusy(false);
      load();
    }
  };

  const handleEdit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!editTarget || busy) return;
    if (editTarget.dueDate && !editDueDate) {
      toast.error("Không thể xóa trắng hạn nộp; hãy chọn một ngày khác");
      return;
    }
    setBusy(true);
    try {
      await chargeApi.update(editTarget.chargeId, {
        amountDue: Number(editAmount),
        dueDate: editDueDate || null,
      });
      toast.success("Đã cập nhật công nợ");
      setEditTarget(null);
      load();
    } catch (err) {
      toast.error(err instanceof ApiError ? err.message : "Không thể sửa công nợ");
    } finally {
      setBusy(false);
    }
  };

  const matches = (c: ChargeResponse) => {
    const q = search.trim().toLowerCase();
    return (
      !q ||
      c.householdCode.toLowerCase().includes(q) ||
      (c.apartmentCode ?? "").toLowerCase().includes(q) ||
      c.feeName.toLowerCase().includes(q)
    );
  };

  const renderTable = (allRows: ChargeResponse[]) => {
    const rows = allRows.filter(matches);
    return (
    <Table>
      <TableHeader>
        <TableRow>
          <TableHead>Hộ / Căn</TableHead>
          <TableHead>Khoản thu</TableHead>
          <TableHead>Kỳ</TableHead>
          <TableHead className="text-right">Phải thu</TableHead>
          <TableHead className="text-right">Đã nộp</TableHead>
          <TableHead className="text-right">Còn nợ</TableHead>
          <TableHead>Hạn nộp</TableHead>
          <TableHead className="text-right">Thao tác</TableHead>
        </TableRow>
      </TableHeader>
      <TableBody>
        {rows.length === 0 ? (
          <TableRow>
            <TableCell colSpan={8} className="text-muted-foreground py-8 text-center">
              Không có dữ liệu công nợ.
            </TableCell>
          </TableRow>
        ) : (
          rows.map((c) => (
            <TableRow key={c.chargeId}>
              <TableCell>
                <div className="font-medium">{c.householdCode}</div>
                <div className="text-muted-foreground text-xs">{c.apartmentCode}</div>
              </TableCell>
              <TableCell>{c.feeName}</TableCell>
              <TableCell>{formatPeriod(c.period)}</TableCell>
              <TableCell className="text-right">{formatVnd(c.amountDue)}</TableCell>
              <TableCell className="text-right text-emerald-600">{formatVnd(c.paidAmount)}</TableCell>
              <TableCell className="text-right font-semibold">
                {c.remaining === 0 ? (
                  <Badge variant="secondary">Đã đủ</Badge>
                ) : (
                  <span className="text-destructive">{formatVnd(c.remaining)}</span>
                )}
              </TableCell>
              <TableCell>{formatDate(c.dueDate)}</TableCell>
              <TableCell className="text-right">
                <div className="flex justify-end gap-1">
                  <Button
                    variant="ghost"
                    size="icon"
                    title="Thông báo thu tiền của hộ"
                    onClick={() => {
                      setNoticeKey((k) => k + 1);
                      setNoticeTarget(c);
                    }}
                  >
                    <Bell className="size-4" />
                  </Button>
                  {c.paidAmount === 0 && (
                    <Button
                      variant="ghost"
                      size="icon"
                      title="Sửa công nợ"
                      onClick={() => {
                        setEditTarget(c);
                        setEditAmount(String(c.amountDue));
                        setEditDueDate(c.dueDate ?? "");
                      }}
                    >
                      <Pencil className="size-4" />
                    </Button>
                  )}
                  {c.remaining > 0 && (
                    <Button size="sm" onClick={() => setPayTarget(c)}>
                      <Wallet className="mr-1 size-3.5" />
                      Thu tiền
                    </Button>
                  )}
                </div>
              </TableCell>
            </TableRow>
          ))
        )}
      </TableBody>
    </Table>
    );
  };

  return (
    <div className="space-y-4">
      <div className="flex flex-wrap items-end justify-between gap-4">
        <div>
          <h2 className="text-2xl font-bold tracking-tight">Công nợ hàng tháng</h2>
          <p className="text-muted-foreground text-sm">
            Sinh công nợ tự động cho các khoản bắt buộc và nhập tay tiền điện, nước, quỹ tự nguyện
          </p>
        </div>
        <div className="flex flex-wrap items-center gap-2">
          <Input
            className="w-52"
            placeholder="Tìm mã hộ, căn hộ, khoản thu..."
            value={search}
            onChange={(e) => setSearch(e.target.value)}
          />
          <Input
            type="month"
            className="w-40"
            value={periodToMonthInput(period)}
            onChange={(e) => changePeriod(monthInputToPeriod(e.target.value))}
          />
          <Button
            variant="outline"
            onClick={() => {
              setMHhId(households[0] ? String(households[0].householdId) : "");
              setMFeeId(manualFees[0] ? String(manualFees[0].feeId) : "");
              setMDueOverride(null);
              setManualOpen(true);
            }}
          >
            <Plus className="mr-2 size-4" />
            Nhập tay (Điện/Nước/Quỹ)
          </Button>
          <Button
            onClick={() => {
              setGenResult(null);
              setGenDueOverride(null);
              setGenOpen(true);
            }}
          >
            <Sparkles className="mr-2 size-4" />
            Sinh công nợ tháng
          </Button>
        </div>
      </div>

      <Tabs defaultValue="all">
        <TabsList>
          <TabsTrigger value="all">Tất cả trong kỳ ({charges.length})</TabsTrigger>
          <TabsTrigger value="unpaid">Chưa đóng đủ ({unpaid.length})</TabsTrigger>
          <TabsTrigger value="overdue">Quá hạn ({overdue.length})</TabsTrigger>
        </TabsList>

        <TabsContent value="all" className="mt-4">
          <Card>
            <CardHeader>
              <CardTitle className="text-base">Công nợ {formatPeriod(period)}</CardTitle>
            </CardHeader>
            <CardContent>{renderTable(charges)}</CardContent>
          </Card>
        </TabsContent>

        <TabsContent value="unpaid" className="mt-4">
          <Card>
            <CardHeader>
              <CardTitle className="text-base">Chưa đóng đủ — {formatPeriod(period)}</CardTitle>
            </CardHeader>
            <CardContent>{renderTable(unpaid)}</CardContent>
          </Card>
        </TabsContent>

        <TabsContent value="overdue" className="mt-4">
          <Card>
            <CardHeader>
              <CardTitle className="text-base">Công nợ quá hạn</CardTitle>
            </CardHeader>
            <CardContent>{renderTable(overdue)}</CardContent>
          </Card>
        </TabsContent>
      </Tabs>

      {/* Dialog Sinh công nợ */}
      <Dialog open={genOpen} onOpenChange={setGenOpen}>
        <DialogContent>
          <DialogHeader>
            <DialogTitle>Sinh công nợ tự động — {formatPeriod(period)}</DialogTitle>
          </DialogHeader>
          <form onSubmit={handleGenerate} className="space-y-4">
            <div className="space-y-1.5">
              <Label>Hạn nộp dự kiến</Label>
              <Input
                type="date"
                min={period}
                value={genDueDate}
                onChange={(e) => setGenDueOverride(e.target.value)}
              />
            </div>

            {genResult && (
              <Alert>
                <AlertTitle>Kết quả sinh công nợ</AlertTitle>
                <AlertDescription className="space-y-1 text-xs">
                  <div>• Đã tạo mới: <strong>{genResult.created}</strong> khoản</div>
                  <div>• Bỏ qua (đã tồn tại): <strong>{genResult.skippedExisting}</strong> khoản</div>
                  {genResult.skippedFees.length > 0 && (
                    <div>• Khoản thiếu đơn giá: {genResult.skippedFees.join(", ")}</div>
                  )}
                </AlertDescription>
              </Alert>
            )}

            <DialogFooter>
              <Button type="button" variant="outline" onClick={() => setGenOpen(false)}>
                Đóng
              </Button>
              <Button type="submit" disabled={busy}>
                {busy ? "Đang chạy..." : "Chạy sinh công nợ"}
              </Button>
            </DialogFooter>
          </form>
        </DialogContent>
      </Dialog>

      {/* Dialog Nhập tay */}
      <Dialog open={manualOpen} onOpenChange={setManualOpen}>
        <DialogContent className="sm:max-w-lg">
          <DialogHeader>
            <DialogTitle>Nhập tay công nợ / Đóng góp tự nguyện</DialogTitle>
          </DialogHeader>
          <form onSubmit={handleAddManual} className="space-y-3">
            <div className="space-y-1.5">
              <Label>Hộ gia đình</Label>
              <Select value={mHhId} onValueChange={setMHhId}>
                <SelectTrigger className="w-full">
                  <SelectValue />
                </SelectTrigger>
                <SelectContent>
                  {households.map((h) => (
                    <SelectItem key={h.householdId} value={String(h.householdId)}>
                      {h.householdCode} ({h.apartmentCode})
                    </SelectItem>
                  ))}
                </SelectContent>
              </Select>
            </div>
            <div className="space-y-1.5">
              <Label>Khoản thu (MANUAL)</Label>
              <Select value={mFeeId} onValueChange={setMFeeId}>
                <SelectTrigger className="w-full">
                  <SelectValue />
                </SelectTrigger>
                <SelectContent>
                  {manualFees.map((f) => (
                    <SelectItem key={f.feeId} value={String(f.feeId)}>
                      {f.feeName}
                    </SelectItem>
                  ))}
                </SelectContent>
              </Select>
            </div>
            <div className="grid grid-cols-2 gap-3">
              <div className="space-y-1.5">
                <Label>Số tiền (VNĐ)</Label>
                <Input
                  type="number"
                  min={0}
                  max={9_000_000_000_000}
                  value={mAmount}
                  onChange={(e) => setMAmount(e.target.value)}
                  required
                />
              </div>
              <div className="space-y-1.5">
                <Label>Hạn nộp</Label>
                <Input
                  type="date"
                  min={period}
                  value={mDueDate}
                  onChange={(e) => setMDueOverride(e.target.value)}
                />
              </div>
            </div>
            <div className="flex items-center gap-2 pt-1">
              <Checkbox
                id="pay-now"
                checked={payNow}
                onCheckedChange={(v) => setPayNow(Boolean(v))}
              />
              <Label htmlFor="pay-now" className="cursor-pointer text-sm">
                Ghi nhận đã thu tiền mặt ngay (phù hợp quỹ tự nguyện)
              </Label>
            </div>
            <DialogFooter>
              <Button type="button" variant="outline" onClick={() => setManualOpen(false)}>
                Hủy
              </Button>
              <Button type="submit" disabled={busy}>
                {busy ? "Đang lưu..." : "Lưu công nợ"}
              </Button>
            </DialogFooter>
          </form>
        </DialogContent>
      </Dialog>

      {/* Dialog Sửa */}
      <Dialog open={Boolean(editTarget)} onOpenChange={(o) => !o && setEditTarget(null)}>
        <DialogContent>
          <DialogHeader>
            <DialogTitle>Sửa công nợ — {editTarget?.householdCode}</DialogTitle>
          </DialogHeader>
          <form onSubmit={handleEdit} className="space-y-3">
            <div className="space-y-1.5">
              <Label>Số tiền phải thu (VNĐ)</Label>
              <Input
                type="number"
                min={0}
                value={editAmount}
                onChange={(e) => setEditAmount(e.target.value)}
                required
              />
            </div>
            <div className="space-y-1.5">
              <Label>Hạn nộp</Label>
              <Input
                type="date"
                min={editTarget?.period}
                required={Boolean(editTarget?.dueDate)}
                value={editDueDate}
                onChange={(e) => setEditDueDate(e.target.value)}
              />
              {editTarget?.dueDate && (
                <p className="text-muted-foreground text-xs">Hạn nộp đã đặt thì không thể xóa trắng.</p>
              )}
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

      <PaymentNoticeDialog
        open={Boolean(noticeTarget)}
        onOpenChange={(o) => !o && setNoticeTarget(null)}
        householdCode={noticeTarget?.householdCode ?? ""}
        apartmentCode={noticeTarget?.apartmentCode}
        period={noticeTarget?.period ?? period}
        loading={noticeLoading}
        charges={noticeCharges}
      />

      <PaymentFormDialog
        open={Boolean(payTarget)}
        onOpenChange={(o) => !o && setPayTarget(null)}
        charge={payTarget}
        onSuccess={load}
      />
    </div>
  );
}
