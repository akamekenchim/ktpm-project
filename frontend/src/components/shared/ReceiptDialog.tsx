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
import { formatDateTime, formatPeriod, formatVnd, PAYMENT_METHOD_LABEL } from "@/lib/format";
import type { PaymentResponse } from "@/types/api";

interface ReceiptDialogProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  payment: PaymentResponse | null;
}

export function ReceiptDialog({ open, onOpenChange, payment }: ReceiptDialogProps) {
  if (!payment) return null;

  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent className="sm:max-w-lg">
        <DialogHeader>
          <DialogTitle className="flex items-center justify-between pr-6">
            <span>Biên lai thu tiền</span>
            <Badge variant="secondary" className="font-mono">
              {payment.receiptNo}
            </Badge>
          </DialogTitle>
        </DialogHeader>

        <Card>
          <CardContent className="space-y-4 pt-6">
            <div className="text-center">
              <div className="text-base font-bold uppercase">Ban quản trị chung cư BlueMoon</div>
              <div className="text-muted-foreground text-xs">
                Phiếu xác nhận đã thu phí / đóng góp
              </div>
            </div>

            <Separator />

            <div className="grid grid-cols-2 gap-y-2 text-sm">
              <div className="text-muted-foreground">Hộ gia đình:</div>
              <div className="font-medium">{payment.householdCode}</div>

              <div className="text-muted-foreground">Ngày giờ thu:</div>
              <div>{formatDateTime(payment.paidAt)}</div>

              <div className="text-muted-foreground">Phương thức:</div>
              <div>{PAYMENT_METHOD_LABEL[payment.method]}</div>

              <div className="text-muted-foreground">Người thu:</div>
              <div>{payment.collectedByUsername ? `@${payment.collectedByUsername}` : "—"}</div>
            </div>

            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Khoản thu</TableHead>
                  <TableHead>Kỳ</TableHead>
                  <TableHead className="text-right">Số tiền nộp</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                <TableRow>
                  <TableCell className="font-medium">{payment.feeName}</TableCell>
                  <TableCell>{formatPeriod(payment.period)}</TableCell>
                  <TableCell className="text-right font-semibold">
                    {formatVnd(payment.amount)}
                  </TableCell>
                </TableRow>
              </TableBody>
            </Table>

            <div className="flex items-center justify-between text-sm">
              <span className="text-muted-foreground">Còn nợ sau khi nộp:</span>
              <span className="font-semibold">
                {payment.remainingAfter === 0 ? (
                  <Badge variant="secondary">Đã hoàn thành</Badge>
                ) : (
                  formatVnd(payment.remainingAfter)
                )}
              </span>
            </div>

            {payment.note && (
              <div className="bg-muted/50 rounded-md p-2.5 text-xs">
                <span className="text-muted-foreground">Ghi chú: </span>
                {payment.note}
              </div>
            )}
          </CardContent>
        </Card>

        <DialogFooter>
          <Button variant="outline" onClick={() => window.print()}>
            <Printer className="mr-2 size-4" />
            In biên lai
          </Button>
          <Button onClick={() => onOpenChange(false)}>Đóng</Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  );
}
