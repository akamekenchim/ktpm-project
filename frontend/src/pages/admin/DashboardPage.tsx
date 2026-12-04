import { AlertTriangle, Building2, Car, Home, Users, Wallet } from "lucide-react";
import { useEffect, useState } from "react";
import { toast } from "sonner";
import { Link } from "react-router-dom";
import { Bar, BarChart, CartesianGrid, XAxis, YAxis } from "recharts";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card";
import {
  ChartContainer,
  ChartLegend,
  ChartLegendContent,
  ChartTooltip,
  ChartTooltipContent,
  type ChartConfig,
} from "@/components/ui/chart";
import { Progress } from "@/components/ui/progress";
import { Skeleton } from "@/components/ui/skeleton";
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from "@/components/ui/table";
import { currentPeriod, formatDate, formatPeriod, formatVnd } from "@/lib/format";
import { chargeApi, statsApi } from "@/api";
import {
  ApiError,
  type ChargeResponse,
  type OverviewStatsResponse,
  type PeriodStatsResponse,
} from "@/types/api";

const chartConfig = {
  totalDue: { label: "Phải thu", color: "var(--chart-1)" },
  totalCollected: { label: "Đã thu", color: "var(--chart-2)" },
} satisfies ChartConfig;

export function DashboardPage() {
  const [overview, setOverview] = useState<OverviewStatsResponse | null>(null);
  const [periodStats, setPeriodStats] = useState<PeriodStatsResponse[]>([]);
  const [overdue, setOverdue] = useState<ChargeResponse[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  // 3 kỳ gần nhất tính từ tháng hiện tại: tháng -2, tháng trước, tháng này
  const [periods] = useState(() => [currentPeriod(-2), currentPeriod(-1), currentPeriod(0)]);

  useEffect(() => {
    Promise.all([
      statsApi.overview(),
      Promise.all([
        ...periods.map((p) => statsApi.period(p)),
      ]),
      chargeApi.getOverdue(),
    ])
      .then(([ov, periods, od]) => {
        setOverview(ov);
        setPeriodStats(periods);
        setOverdue(od);
      })
      .catch((err) => {
        const message = err instanceof ApiError ? err.message : "Không thể tải dữ liệu tổng quan";
        setError(message);
        toast.error(message);
      })
      .finally(() => setLoading(false));
  }, [periods]);

  if (error) {
    return (
      <Card>
        <CardHeader>
          <CardTitle>Không tải được tổng quan</CardTitle>
          <CardDescription>{error}</CardDescription>
        </CardHeader>
        <CardContent>
          <Button onClick={() => window.location.reload()}>Tải lại trang</Button>
        </CardContent>
      </Card>
    );
  }

  if (loading || !overview) {
    return (
      <div className="space-y-4">
        <div className="grid gap-4 md:grid-cols-4">
          {[1, 2, 3, 4].map((i) => (
            <Skeleton key={i} className="h-28 w-full rounded-xl" />
          ))}
        </div>
        <Skeleton className="h-80 w-full rounded-xl" />
      </div>
    );
  }

  const lastMonthPeriod = periods[1];
  const lastMonthStats = periodStats.find((p) => p.period === lastMonthPeriod);
  const chartData = periodStats.map((p) => ({
    period: formatPeriod(p.period),
    totalDue: p.totalDue,
    totalCollected: p.totalCollected,
  }));

  return (
    <div className="space-y-6">
      <div className="grid gap-4 md:grid-cols-2 lg:grid-cols-4">
        <Card>
          <CardHeader className="flex flex-row items-center justify-between pb-2">
            <CardTitle className="text-sm font-medium">Căn hộ đang có người</CardTitle>
            <Building2 className="text-muted-foreground size-4" />
          </CardHeader>
          <CardContent>
            <div className="text-2xl font-bold">
              {overview.occupiedApartments}/{overview.totalApartments}
            </div>
            <p className="text-muted-foreground text-xs">
              Còn {overview.vacantApartments} căn hộ trống
            </p>
          </CardContent>
        </Card>

        <Card>
          <CardHeader className="flex flex-row items-center justify-between pb-2">
            <CardTitle className="text-sm font-medium">Hộ gia đình &amp; Nhân khẩu</CardTitle>
            <Home className="text-muted-foreground size-4" />
          </CardHeader>
          <CardContent>
            <div className="text-2xl font-bold">{overview.activeHouseholds} hộ đang ở</div>
            <p className="text-muted-foreground text-xs">
              Thường trú: {overview.residentsByStatus.PERMANENT} · Tạm trú:{" "}
              {overview.residentsByStatus.TEMPORARY} · Tạm vắng:{" "}
              {overview.residentsByStatus.ABSENT}
            </p>
          </CardContent>
        </Card>

        <Card>
          <CardHeader className="flex flex-row items-center justify-between pb-2">
            <CardTitle className="text-sm font-medium">Phương tiện đăng ký</CardTitle>
            <Car className="text-muted-foreground size-4" />
          </CardHeader>
          <CardContent>
            <div className="text-2xl font-bold">
              {overview.activeVehicles.MOTORBIKE + overview.activeVehicles.CAR} xe
            </div>
            <p className="text-muted-foreground text-xs">
              {overview.activeVehicles.MOTORBIKE} xe máy · {overview.activeVehicles.CAR} ô tô
            </p>
          </CardContent>
        </Card>

        <Card>
          <CardHeader className="flex flex-row items-center justify-between pb-2">
            <CardTitle className="text-sm font-medium">Tỷ lệ thu {formatPeriod(lastMonthPeriod)}</CardTitle>
            <Wallet className="text-muted-foreground size-4" />
          </CardHeader>
          <CardContent className="space-y-2">
            <div className="text-2xl font-bold">{lastMonthStats?.collectionRate ?? 0}%</div>
            <Progress value={lastMonthStats?.collectionRate ?? 0} />
            <p className="text-muted-foreground text-xs">
              Đã thu {formatVnd(lastMonthStats?.totalCollected)} / {formatVnd(lastMonthStats?.totalDue)}
            </p>
          </CardContent>
        </Card>
      </div>

      <div className="grid gap-6 lg:grid-cols-7">
        <Card className="lg:col-span-4">
          <CardHeader>
            <CardTitle>Tình hình thu phí 3 kỳ gần nhất</CardTitle>
            <CardDescription>So sánh tổng phải thu và thực thu (VNĐ)</CardDescription>
          </CardHeader>
          <CardContent>
            <ChartContainer config={chartConfig} className="h-72 w-full">
              <BarChart data={chartData}>
                <CartesianGrid vertical={false} />
                <XAxis dataKey="period" tickLine={false} axisLine={false} />
                <YAxis tickLine={false} axisLine={false} width={80} />
                <ChartTooltip content={<ChartTooltipContent />} />
                <ChartLegend content={<ChartLegendContent />} />
                <Bar dataKey="totalDue" fill="var(--color-totalDue)" radius={4} />
                <Bar dataKey="totalCollected" fill="var(--color-totalCollected)" radius={4} />
              </BarChart>
            </ChartContainer>
          </CardContent>
        </Card>

        <Card className="lg:col-span-3">
          <CardHeader className="flex flex-row items-center justify-between">
            <div>
              <CardTitle className="flex items-center gap-2">
                <AlertTriangle className="text-destructive size-4" />
                Công nợ quá hạn ({overdue.length})
              </CardTitle>
              <CardDescription>Các khoản chưa đóng đủ đã quá hạn nộp</CardDescription>
            </div>
            <Button asChild variant="outline" size="sm">
              <Link to="/charges">Xem tất cả</Link>
            </Button>
          </CardHeader>
          <CardContent>
            {overdue.length === 0 ? (
              <p className="text-muted-foreground py-8 text-center text-sm">
                Không có khoản công nợ quá hạn.
              </p>
            ) : (
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>Hộ</TableHead>
                    <TableHead>Khoản thu</TableHead>
                    <TableHead className="text-right">Còn nợ</TableHead>
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {overdue.slice(0, 5).map((c) => (
                    <TableRow key={c.chargeId}>
                      <TableCell>
                        <div className="font-medium">{c.householdCode}</div>
                        <div className="text-muted-foreground text-xs">Hạn: {formatDate(c.dueDate)}</div>
                      </TableCell>
                      <TableCell className="text-sm">{c.feeName}</TableCell>
                      <TableCell className="text-right">
                        <Badge variant="destructive">{formatVnd(c.remaining)}</Badge>
                      </TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            )}
          </CardContent>
        </Card>
      </div>

      <Card>
        <CardHeader className="flex flex-row items-center justify-between">
          <div>
            <CardTitle className="flex items-center gap-2">
              <Users className="size-4" />
              Truy cập nhanh nghiệp vụ
            </CardTitle>
          </div>
        </CardHeader>
        <CardContent className="flex flex-wrap gap-2">
          <Button asChild variant="outline">
            <Link to="/charges">Sinh công nợ hàng tháng</Link>
          </Button>
          <Button asChild variant="outline">
            <Link to="/payments">Lập phiếu thu tiền</Link>
          </Button>
          <Button asChild variant="outline">
            <Link to="/stats">Xem sổ đóng góp (Hình 1-1)</Link>
          </Button>
          <Button asChild variant="outline">
            <Link to="/residents">Quản lý nhân khẩu &amp; Tạm trú/Tạm vắng</Link>
          </Button>
        </CardContent>
      </Card>
    </div>
  );
}
