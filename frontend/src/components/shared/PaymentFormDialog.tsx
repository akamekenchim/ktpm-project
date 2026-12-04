import { useEffect, useState } from "react";
import { toast } from "sonner";
import { Alert, AlertDescription } from "@/components/ui/alert";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import {
  Dialog,
  DialogContent,
  DialogDescription,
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
import { Textarea } from "@/components/ui/textarea";
import { formatPeriod, formatVnd } from "@/lib/format";
import { paymentApi } from "@/api";
import { ApiError, type ChargeResponse, type PaymentMethod, type PaymentResponse } from "@/types/api";

interface PaymentFormDialogProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  charge: ChargeResponse | null;
  onSuccess?: (payment: PaymentResponse) => void;
}

export function PaymentFormDialog({
  open,
  onOpenChange,
  charge,
  onSuccess,
}: PaymentFormDialogProps) {
  const [amount, setAmount] = useState("");
  const [method, setMethod] = useState<PaymentMethod>("BANK_TRANSFER");
  const [note, setNote] = useState("");
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (open && charge) {
      setAmount(String(charge.remaining));
      setMethod("BANK_TRANSFER");
      setNote("");
      setError(null);
    }
  }, [open, charge]);

  if (!charge) return null;

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (submitting) return;
    setError(null);
    const numAmount = Number(amount);
    if (!Number.isFinite(numAmount) || numAmount <= 0) {
      setError("Số tiền nộp phải lớn hơn 0");
      return;
    }
    setSubmitting(true);
    try {
      const created = await paymentApi.add({
        chargeId: charge.chargeId,
        amount: Math.round(numAmount),
        method,
        note: note.trim() || null,
      });
      toast.success(`Đã lập phiếu thu ${created.receiptNo} (${formatVnd(created.amount)})`);
      onOpenChange(false);
      onSuccess?.(created);
    } catch (err) {
      setError(err instanceof ApiError ? err.message : "Không thể ghi nhận thanh toán");
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent className="sm:max-w-md">
        <DialogHeader>
          <DialogTitle>Lập phiếu thu tiền</DialogTitle>
          <DialogDescription>
            Hộ <strong>{charge.householdCode}</strong>
            {charge.apartmentCode && ` (${charge.apartmentCode})`} ·{" "}
            {charge.feeName} · {formatPeriod(charge.period)}
          </DialogDescription>
        </DialogHeader>

        <div className="bg-muted/50 grid grid-cols-3 gap-2 rounded-lg border p-3 text-sm">
          <div>
            <div className="text-muted-foreground text-xs">Phải thu</div>
            <div className="font-semibold">{formatVnd(charge.amountDue)}</div>
          </div>
          <div>
            <div className="text-muted-foreground text-xs">Đã nộp</div>
            <div className="font-semibold text-emerald-600">{formatVnd(charge.paidAmount)}</div>
          </div>
          <div>
            <div className="text-muted-foreground text-xs">Còn nợ</div>
            <div className="text-destructive font-semibold">{formatVnd(charge.remaining)}</div>
          </div>
        </div>

        <form onSubmit={handleSubmit} className="space-y-4">
          {error && (
            <Alert variant="destructive">
              <AlertDescription>{error}</AlertDescription>
            </Alert>
          )}

          <div className="space-y-2">
            <div className="flex items-center justify-between">
              <Label htmlFor="pay-amount">Số tiền nộp (VNĐ)</Label>
              <Button
                type="button"
                variant="link"
                size="sm"
                className="h-auto p-0 text-xs"
                onClick={() => setAmount(String(charge.remaining))}
              >
                Nộp đủ {formatVnd(charge.remaining)}
              </Button>
            </div>
            <Input
              id="pay-amount"
              type="number"
              min={1}
              max={charge.remaining}
              value={amount}
              onChange={(e) => setAmount(e.target.value)}
              required
            />
          </div>

          <div className="space-y-2">
            <Label>Phương thức thanh toán</Label>
            <Select value={method} onValueChange={(v) => setMethod(v as PaymentMethod)}>
              <SelectTrigger className="w-full">
                <SelectValue />
              </SelectTrigger>
              <SelectContent>
                <SelectItem value="BANK_TRANSFER">Chuyển khoản (BANK_TRANSFER)</SelectItem>
                <SelectItem value="CASH">Tiền mặt (CASH)</SelectItem>
              </SelectContent>
            </Select>
          </div>

          <div className="space-y-2">
            <Label htmlFor="pay-note">Ghi chú (tối đa 50 ký tự)</Label>
            <Textarea
              id="pay-note"
              maxLength={50}
              rows={2}
              value={note}
              onChange={(e) => setNote(e.target.value)}
              placeholder="Ví dụ: Chuyển khoản VCB, nộp tại quầy..."
            />
          </div>

          <div className="flex items-center justify-between text-xs">
            <span className="text-muted-foreground">Số biên lai sẽ tự sinh dạng PT000000xx</span>
            <Badge variant="outline">Không thể sửa/xóa sau khi lưu</Badge>
          </div>

          <DialogFooter>
            <Button type="button" variant="outline" onClick={() => onOpenChange(false)}>
              Hủy
            </Button>
            <Button type="submit" disabled={submitting}>
              {submitting ? "Đang lưu..." : "Xác nhận thu tiền"}
            </Button>
          </DialogFooter>
        </form>
      </DialogContent>
    </Dialog>
  );
}
