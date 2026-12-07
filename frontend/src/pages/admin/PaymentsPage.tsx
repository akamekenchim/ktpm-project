import { Eye, Search } from "lucide-react";
import { useEffect, useState } from "react";
import { toast } from "sonner";
import { ReceiptDialog } from "@/components/shared/ReceiptDialog";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { Input } from "@/components/ui/input";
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
import { formatDateTime, formatPeriod, formatVnd, PAYMENT_METHOD_LABEL } from "@/lib/format";
import { paymentApi } from "@/api";
import { ApiError, type PaymentResponse } from "@/types/api";

export function PaymentsPage() {
  const [payments, setPayments] = useState<PaymentResponse[]>([]);
  const [receiptSearch, setReceiptSearch] = useState("");
  const [methodFilter, setMethodFilter] = useState("ALL");
  const [selectedReceipt, setSelectedReceipt] = useState<PaymentResponse | null>(null);

  const [debouncedReceipt, setDebouncedReceipt] = useState(receiptSearch);
  useEffect(() => {
    const id = window.setTimeout(() => setDebouncedReceipt(receiptSearch), 300);
    return () => window.clearTimeout(id);
  }, [receiptSearch]);

  useEffect(() => {
    let cancelled = false;
    paymentApi
      .getAll({
        receiptNo: debouncedReceipt,
        method: methodFilter === "ALL" ? undefined : methodFilter,
      })
      .then((data) => {
        if (!cancelled) setPayments(data);
      })
      .catch((err) => {
        if (!cancelled)
          toast.error(err instanceof ApiError ? err.message : "Không thể tải danh sách phiếu thu");
      });
    return () => {
      cancelled = true;
    };
  }, [debouncedReceipt, methodFilter]);

  return (
    <div className="space-y-4">
      <div>
        <h2 className="text-2xl font-bold tracking-tight">Thu phí &amp; Biên lai</h2>
        <p className="text-muted-foreground text-sm">
          Tra cứu lịch sử thu tiền và in biên lai (không hỗ trợ sửa/xóa phiếu thu đã lập)
        </p>
      </div>

      <Card>
        <CardHeader className="flex flex-row flex-wrap items-center justify-between gap-4">
          <CardTitle className="text-base">Danh sách phiếu thu ({payments.length})</CardTitle>
          <div className="flex flex-wrap items-center gap-2">
            <div className="relative">
              <Search className="text-muted-foreground absolute top-2.5 left-2.5 size-4" />
              <Input
                className="w-48 pl-8"
                placeholder="Tìm số biên lai PT..."
                value={receiptSearch}
                onChange={(e) => setReceiptSearch(e.target.value)}
              />
            </div>
            <Select value={methodFilter} onValueChange={setMethodFilter}>
              <SelectTrigger className="w-44">
                <SelectValue />
              </SelectTrigger>
              <SelectContent>
                <SelectItem value="ALL">Tất cả phương thức</SelectItem>
                <SelectItem value="BANK_TRANSFER">Chuyển khoản</SelectItem>
                <SelectItem value="CASH">Tiền mặt</SelectItem>
              </SelectContent>
            </Select>
          </div>
        </CardHeader>
        <CardContent>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Số biên lai</TableHead>
                <TableHead>Thời gian</TableHead>
                <TableHead>Hộ gia đình</TableHead>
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
                  <TableCell>{p.householdCode}</TableCell>
                  <TableCell>{p.feeName}</TableCell>
                  <TableCell>{formatPeriod(p.period)}</TableCell>
                  <TableCell>
                    <Badge variant="outline">{PAYMENT_METHOD_LABEL[p.method]}</Badge>
                  </TableCell>
                  <TableCell className="text-right font-semibold text-emerald-600">
                    {formatVnd(p.amount)}
                  </TableCell>
                  <TableCell className="text-right">
                    <Button variant="ghost" size="icon" onClick={() => setSelectedReceipt(p)}>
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
        open={Boolean(selectedReceipt)}
        onOpenChange={(o) => !o && setSelectedReceipt(null)}
        payment={selectedReceipt}
      />
    </div>
  );
}
