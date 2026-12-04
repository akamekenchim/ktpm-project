import { useEffect, useState } from "react";
import { toast } from "sonner";
import { Badge } from "@/components/ui/badge";
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card";
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from "@/components/ui/table";
import { useAuth } from "@/context/AuthContext";
import { formatDate, formatPeriod, formatVnd } from "@/lib/format";
import { chargeApi } from "@/api";
import { ApiError, type ChargeResponse } from "@/types/api";

export function ResidentChargesPage() {
  const { myHouseholdInfo } = useAuth();
  const [charges, setCharges] = useState<ChargeResponse[]>([]);

  useEffect(() => {
    if (!myHouseholdInfo) return;
    chargeApi
      .getByHousehold(myHouseholdInfo.householdId)
      .then(setCharges)
      .catch((err) => toast.error(err instanceof ApiError ? err.message : "Không thể tải công nợ"));
  }, [myHouseholdInfo]);

  return (
    <div className="space-y-4">
      <div>
        <h2 className="text-2xl font-bold tracking-tight">Công nợ của hộ gia đình</h2>
        <p className="text-muted-foreground text-sm">
          Theo dõi các khoản phí hàng tháng và trạng thái thanh toán của hộ{" "}
          {myHouseholdInfo?.householdCode}
        </p>
      </div>

      <Card>
        <CardHeader>
          <CardTitle className="text-base">Danh sách công nợ ({charges.length})</CardTitle>
          <CardDescription>
            Vui lòng thanh toán tại quầy Ban quản trị hoặc chuyển khoản theo thông báo
          </CardDescription>
        </CardHeader>
        <CardContent>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Kỳ</TableHead>
                <TableHead>Khoản thu</TableHead>
                <TableHead className="text-right">Phải thu</TableHead>
                <TableHead className="text-right">Đã nộp</TableHead>
                <TableHead className="text-right">Còn nợ</TableHead>
                <TableHead>Hạn nộp</TableHead>
                <TableHead>Trạng thái</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {charges.map((c) => (
                <TableRow key={c.chargeId}>
                  <TableCell>{formatPeriod(c.period)}</TableCell>
                  <TableCell className="font-medium">{c.feeName}</TableCell>
                  <TableCell className="text-right">{formatVnd(c.amountDue)}</TableCell>
                  <TableCell className="text-right text-emerald-600">{formatVnd(c.paidAmount)}</TableCell>
                  <TableCell className="text-right font-semibold">{formatVnd(c.remaining)}</TableCell>
                  <TableCell>{formatDate(c.dueDate)}</TableCell>
                  <TableCell>
                    <Badge variant={c.remaining === 0 ? "secondary" : "destructive"}>
                      {c.remaining === 0 ? "Đã hoàn thành" : "Chưa đóng đủ"}
                    </Badge>
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </CardContent>
      </Card>
    </div>
  );
}
