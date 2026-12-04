import { Bell, CreditCard, Home } from "lucide-react";
import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { toast } from "sonner";
import { chargeApi } from "@/api";
import { PaymentNoticeDialog } from "@/components/shared/PaymentNoticeDialog";
import { Alert, AlertDescription, AlertTitle } from "@/components/ui/alert";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { useAuth } from "@/context/AuthContext";
import { formatDate, formatPeriod, formatVnd, toIsoDate } from "@/lib/format";
import { ApiError, type ChargeResponse } from "@/types/api";

export function ResidentHomePage() {
  const { myHouseholdInfo } = useAuth();
  const [charges, setCharges] = useState<ChargeResponse[] | null>(null);
  const [noticeOpen, setNoticeOpen] = useState(false);

  useEffect(() => {
    if (!myHouseholdInfo) return;
    chargeApi
      .getByHousehold(myHouseholdInfo.householdId)
      .then(setCharges)
      .catch((err) => toast.error(err instanceof ApiError ? err.message : "Không tải được công nợ"));
  }, [myHouseholdInfo]);

  if (!myHouseholdInfo) {
    return (
      <Alert>
        <AlertDescription>Tài khoản của bạn chưa được gắn với hộ gia đình nào.</AlertDescription>
      </Alert>
    );
  }

  const today = toIsoDate();
  const unpaid = (charges ?? []).filter((c) => c.remaining > 0);
  const totalRemaining = unpaid.reduce((sum, c) => sum + c.remaining, 0);
  const overdueCount = unpaid.filter((c) => c.dueDate && c.dueDate < today).length;
  const dueDates = unpaid.map((c) => c.dueDate).filter((d): d is string => Boolean(d)).sort();
  const nearestDue = dueDates[0];
  const noticePeriod = unpaid.map((c) => c.period).sort().at(-1) ?? "";

  return (
    <div className="grid gap-4 md:grid-cols-2">
      {charges && (
        <Alert className="md:col-span-2" variant={overdueCount > 0 ? "destructive" : "default"}>
          <Bell className="size-4" />
          <AlertTitle>Thông báo thu tiền</AlertTitle>
          <AlertDescription className="space-y-2">
            {unpaid.length === 0 ? (
              <p>Hộ của bạn đã đóng đủ mọi khoản.</p>
            ) : (
              <>
                <p>
                  Còn {unpaid.length} khoản chưa đóng đủ, tổng còn phải nộp{" "}
                  <strong>{formatVnd(totalRemaining)}</strong>
                  {nearestDue && <>; hạn gần nhất {formatDate(nearestDue)}</>}.
                </p>
                {overdueCount > 0 && (
                  <p>
                    <Badge variant="destructive">Quá hạn</Badge> {overdueCount} khoản đã quá hạn nộp.
                  </p>
                )}
                <Button size="sm" variant="outline" onClick={() => setNoticeOpen(true)}>
                  Xem thông báo {formatPeriod(noticePeriod)}
                </Button>
              </>
            )}
          </AlertDescription>
        </Alert>
      )}
      <PaymentNoticeDialog
        open={noticeOpen}
        onOpenChange={setNoticeOpen}
        householdCode={myHouseholdInfo.householdCode ?? ""}
        apartmentCode={myHouseholdInfo.apartmentCode ?? undefined}
        period={noticePeriod}
        charges={(charges ?? []).filter((c) => c.period === noticePeriod)}
      />
      <Card>
        <CardHeader className="flex flex-row items-center justify-between pb-2">
          <CardTitle className="text-sm font-medium">Căn hộ &amp; Hộ gia đình</CardTitle>
          <Home className="text-muted-foreground size-4" />
        </CardHeader>
        <CardContent>
          <div className="text-2xl font-bold">{myHouseholdInfo.apartmentCode}</div>
          <p className="text-muted-foreground text-xs">Hộ {myHouseholdInfo.householdCode}</p>
        </CardContent>
      </Card>

      <Card>
        <CardHeader className="flex flex-row items-center justify-between pb-2">
          <CardTitle className="text-sm font-medium">Công nợ còn phải đóng</CardTitle>
          <CreditCard className="text-muted-foreground size-4" />
        </CardHeader>
        <CardContent className="space-y-2">
          <div className="text-destructive text-2xl font-bold">
            {charges ? formatVnd(charges.reduce((sum, c) => sum + c.remaining, 0)) : "—"}
          </div>
          <Button asChild variant="outline" size="sm">
            <Link to="/my-charges">Xem chi tiết công nợ</Link>
          </Button>
        </CardContent>
      </Card>
    </div>
  );
}
