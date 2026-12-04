import { Printer } from "lucide-react";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { Card, CardContent } from "@/components/ui/card";
import {
  Dialog,
  DialogContent,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from "@/components/ui/dialog";
import { Separator } from "@/components/ui/separator";
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from "@/components/ui/table";
import { formatDate, formatPeriod, formatVnd, toIsoDate } from "@/lib/format";
import type { ChargeResponse } from "@/types/api";

interface PaymentNoticeDialogProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  householdCode: string;
  apartmentCode?: string;
  period: string;
  /** Tất cả khoản của hộ trong kỳ. */
  charges: ChargeResponse[];
  loading?: boolean;
}

export function PaymentNoticeDialog({
  open,
  onOpenChange,
  householdCode,
  apartmentCode,
  period,
  charges,
  loading = false,
}: PaymentNoticeDialogProps) {
  const today = toIsoDate();
  const totalRemaining = charges.reduce((sum, c) => sum + c.remaining, 0);

  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent className="sm:max-w-2xl">
        <DialogHeader>
          <DialogTitle>Thông báo thu tiền — {formatPeriod(period)}</DialogTitle>
        </DialogHeader>

        <Card>
          <CardContent className="space-y-4 pt-6">
            <div className="text-center">
              <div className="text-base font-bold uppercase">Ban quản trị chung cư BlueMoon</div>
              <div className="text-muted-foreground text-xs">
                Thông báo thu phí và đóng góp {formatPeriod(period)}
              </div>
            </div>

            <Separator />

            <div className="grid grid-cols-2 gap-y-2 text-sm">
              <div className="text-muted-foreground">Hộ gia đình:</div>
              <div className="font-medium">{householdCode}</div>
              <div className="text-muted-foreground">Căn hộ:</div>
              <div>{apartmentCode || "—"}</div>
              <div className="text-muted-foreground">Kỳ thu:</div>
              <div>{formatPeriod(period)}</div>
            </div>

            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Khoản thu</TableHead>
                  <TableHead className="text-right">Phải thu</TableHead>
                  <TableHead className="text-right">Đã nộp</TableHead>
                  <TableHead className="text-right">Còn lại</TableHead>
                  <TableHead>Hạn nộp</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {charges.length === 0 ? (
                  <TableRow>
                    <TableCell colSpan={5} className="text-muted-foreground py-6 text-center">
                      {loading ? "Đang tải..." : "Hộ không có khoản nào trong kỳ này."}
                    </TableCell>
                  </TableRow>
                ) : (
                  charges.map((c) => (
                    <TableRow key={c.chargeId}>
                      <TableCell className="font-medium">{c.feeName}</TableCell>
                      <TableCell className="text-right">{formatVnd(c.amountDue)}</TableCell>
                      <TableCell className="text-right">{formatVnd(c.paidAmount)}</TableCell>
                      <TableCell className="text-right font-semibold">
                        {formatVnd(c.remaining)}
                      </TableCell>
                      <TableCell>
                        {formatDate(c.dueDate)}
                        {c.remaining > 0 && c.dueDate && c.dueDate < today && (
                          <Badge variant="destructive" className="ml-1">
                            Quá hạn
                          </Badge>
                        )}
                      </TableCell>
                    </TableRow>
                  ))
                )}
              </TableBody>
            </Table>

            <div className="flex items-center justify-between text-sm">
              <span className="text-muted-foreground">Tổng còn phải nộp:</span>
              <span className="text-base font-bold">
                {loading || charges.length === 0 ? (
                  "—"
                ) : totalRemaining === 0 ? (
                  <Badge variant="secondary">Đã đóng đủ</Badge>
                ) : (
                  formatVnd(totalRemaining)
                )}
              </span>
            </div>
          </CardContent>
        </Card>

        <DialogFooter>
          <Button variant="outline" onClick={() => window.print()}>
            <Printer className="mr-2 size-4" />
            In thông báo
          </Button>
          <Button onClick={() => onOpenChange(false)}>Đóng</Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  );
}
