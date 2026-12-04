import { Eye } from "lucide-react";
import { useEffect, useState } from "react";
import { toast } from "sonner";
import { ReceiptDialog } from "@/components/shared/ReceiptDialog";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from "@/components/ui/table";
import { useAuth } from "@/context/AuthContext";
import { formatDateTime, formatPeriod, formatVnd, PAYMENT_METHOD_LABEL } from "@/lib/format";
import { paymentApi } from "@/api";
import { ApiError, type PaymentResponse } from "@/types/api";

export function ResidentPaymentsPage() {
  const { myHouseholdInfo } = useAuth();
  const [payments, setPayments] = useState<PaymentResponse[]>([]);
  const [selected, setSelected] = useState<PaymentResponse | null>(null);

  useEffect(() => {
    if (!myHouseholdInfo) return;
    paymentApi
      .getAll({ householdId: myHouseholdInfo.householdId })
      .then(setPayments)
      .catch((err) =>
        toast.error(err instanceof ApiError ? err.message : "Không thể tải lịch sử nộp phí")
      );
  }, [myHouseholdInfo]);

  return (
    <div className="space-y-4">
      <div>
        <h2 className="text-2xl font-bold tracking-tight">Lịch sử nộp phí</h2>
        <p className="text-muted-foreground text-sm">
          Các phiếu thu đã ghi nhận cho hộ {myHouseholdInfo?.householdCode}
        </p>
      </div>

      <Card>
        <CardHeader>
          <CardTitle className="text-base">Danh sách phiếu thu ({payments.length})</CardTitle>
        </CardHeader>
        <CardContent>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Số biên lai</TableHead>
                <TableHead>Thời gian</TableHead>
                <TableHead>Khoản thu</TableHead>
                <TableHead>Kỳ</TableHead>
                <TableHead>Phương thức</TableHead>
                <TableHead className="text-right">Số tiền</TableHead>
                <TableHead className="text-right">Biên lai</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {payments.map((p) => (
                <TableRow key={p.paymentId}>
                  <TableCell className="font-mono font-semibold">{p.receiptNo}</TableCell>
                  <TableCell>{formatDateTime(p.paidAt)}</TableCell>
                  <TableCell>{p.feeName}</TableCell>
                  <TableCell>{formatPeriod(p.period)}</TableCell>
                  <TableCell>
                    <Badge variant="outline">{PAYMENT_METHOD_LABEL[p.method]}</Badge>
                  </TableCell>
                  <TableCell className="text-right font-semibold text-emerald-600">
                    {formatVnd(p.amount)}
                  </TableCell>
                  <TableCell className="text-right">
                    <Button variant="ghost" size="icon" onClick={() => setSelected(p)}>
                      <Eye className="size-4" />
                    </Button>
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </CardContent>
      </Card>

      <ReceiptDialog
        open={Boolean(selected)}
        onOpenChange={(o) => !o && setSelected(null)}
        payment={selected}
      />
    </div>
  );
}
