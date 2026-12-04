import { useCallback, useEffect, useState } from "react";
import { toast } from "sonner";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card";
import { Checkbox } from "@/components/ui/checkbox";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Progress } from "@/components/ui/progress";
import {
  Table,
  TableBody,
  TableCell,
  TableFooter,
  TableHead,
  TableHeader,
  TableRow,
} from "@/components/ui/table";
import { Tabs, TabsContent, TabsList, TabsTrigger } from "@/components/ui/tabs";
import {
  FEE_CATEGORY_LABEL,
  formatDateTime,
  formatPeriod,
  currentPeriod,
  formatVnd,
  monthInputToPeriod,
  PAYMENT_METHOD_LABEL,
  periodToMonthInput,
} from "@/lib/format";
import { statsApi } from "@/api";
import {
  ApiError,
  type CollectedBetweenResponse,
  type ContributionMatrixResponse,
  type FeeStatsResponse,
  type PeriodStatsResponse,
} from "@/types/api";

export function StatsPage() {
  const [period, setPeriod] = useState(() => currentPeriod());
  const [onlyVoluntary, setOnlyVoluntary] = useState(false);
  const [periodStat, setPeriodStat] = useState<PeriodStatsResponse | null>(null);
  const [feeStats, setFeeStats] = useState<FeeStatsResponse[]>([]);
  const [matrix, setMatrix] = useState<ContributionMatrixResponse | null>(null);

  const [fromDate, setFromDate] = useState(() => `${currentPeriod(0)}T00:00`);
  const [toDate, setToDate] = useState(() => `${currentPeriod(1)}T00:00`);
  const [collected, setCollected] = useState<CollectedBetweenResponse | null>(null);

  useEffect(() => {
    let cancelled = false;
    Promise.all([
      statsApi.period(period),
      statsApi.fees(period),
      statsApi.contributions(period, onlyVoluntary),
    ])
      .then(([p, f, m]) => {
        if (cancelled) return;
        setPeriodStat(p);
        setFeeStats(f);
        setMatrix(m);
      })
      .catch((err) => {
        if (!cancelled) toast.error(err instanceof ApiError ? err.message : "Không tải được thống kê");
      });
    return () => {
      cancelled = true;
    };
  }, [period, onlyVoluntary]);

  const loadCollected = useCallback(async () => {
    try {
      const res = await statsApi.collectedBetween(fromDate, toDate);
      setCollected(res);
    } catch (err) {
      toast.error(err instanceof ApiError ? err.message : "Khoảng thời gian không hợp lệ");
    }
  }, [fromDate, toDate]);

  useEffect(() => {
    loadCollected();
  }, [loadCollected]);

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-end justify-between gap-4">
        <div>
          <h2 className="text-2xl font-bold tracking-tight">Thống kê &amp; Sổ đóng góp</h2>
          <p className="text-muted-foreground text-sm">
            Tổng hợp công nợ, tỷ lệ thu và bảng kê đóng góp theo từng hộ gia đình
          </p>
        </div>
        <div className="flex items-center gap-2">
          <Label htmlFor="stats-month">Kỳ thống kê</Label>
          <Input
            id="stats-month"
            type="month"
            className="w-44"
            value={periodToMonthInput(period)}
            onChange={(e) => setPeriod(monthInputToPeriod(e.target.value))}
          />
        </div>
      </div>

      <Tabs defaultValue="contributions">
        <TabsList>
          <TabsTrigger value="contributions">Sổ đóng góp (Hộ × Khoản)</TabsTrigger>
          <TabsTrigger value="period">Theo kỳ &amp; Khoản thu</TabsTrigger>
          <TabsTrigger value="collected">Thực thu theo thời gian</TabsTrigger>
        </TabsList>

        <TabsContent value="contributions" className="mt-4">
          <Card>
            <CardHeader className="flex flex-row flex-wrap items-center justify-between gap-4">
              <div>
                <CardTitle>Bảng quản lý thu các khoản đóng góp — {formatPeriod(period)}</CardTitle>
                <CardDescription>
                  Mỗi hộ gia đình một dòng, mỗi khoản thu một cột (Mẫu sổ Hình 1-1)
                </CardDescription>
              </div>
              <div className="flex items-center gap-2">
                <Checkbox
                  id="only-voluntary"
                  checked={onlyVoluntary}
                  onCheckedChange={(v) => setOnlyVoluntary(Boolean(v))}
                />
                <Label htmlFor="only-voluntary" className="cursor-pointer text-sm">
                  Chỉ hiện quỹ tự nguyện
                </Label>
              </div>
            </CardHeader>
            <CardContent>
              {!matrix || matrix.fees.length === 0 ? (
                <p className="text-muted-foreground py-8 text-center text-sm">
                  Chưa có dữ liệu thu phí trong kỳ {formatPeriod(period)}.
                </p>
              ) : (
                <div className="overflow-x-auto">
                  <Table>
                    <TableHeader>
                      <TableRow>
                        <TableHead>Hộ gia đình</TableHead>
                        <TableHead>Căn hộ</TableHead>
                        {matrix.fees.map((f) => (
                          <TableHead key={f.feeId} className="text-right">
                            {f.feeName}
                          </TableHead>
                        ))}
                        <TableHead className="text-right font-bold">Tổng đã nộp</TableHead>
                      </TableRow>
                    </TableHeader>
                    <TableBody>
                      {matrix.rows.map((row) => (
                        <TableRow key={row.householdId}>
                          <TableCell className="font-medium">{row.householdCode}</TableCell>
                          <TableCell>{row.apartmentCode}</TableCell>
                          {matrix.fees.map((f) => {
                            const val = row.amountsByFeeId[f.feeId] ?? 0;
                            return (
                              <TableCell key={f.feeId} className="text-right">
                                {val > 0 ? formatVnd(val) : "—"}
                              </TableCell>
                            );
                          })}
                          <TableCell className="text-right font-semibold">
                            {formatVnd(row.total)}
                          </TableCell>
                        </TableRow>
                      ))}
                    </TableBody>
                    <TableFooter>
                      <TableRow>
                        <TableCell colSpan={2} className="font-bold">
                          Tổng cộng
                        </TableCell>
                        {matrix.fees.map((f) => (
                          <TableCell key={f.feeId} className="text-right font-bold">
                            {formatVnd(matrix.totalsByFeeId[f.feeId] ?? 0)}
                          </TableCell>
                        ))}
                        <TableCell className="text-right font-bold">
                          {formatVnd(matrix.grandTotal)}
                        </TableCell>
                      </TableRow>
                    </TableFooter>
                  </Table>
                </div>
              )}
            </CardContent>
          </Card>
        </TabsContent>

        <TabsContent value="period" className="mt-4 space-y-4">
          {periodStat && (
            <div className="grid gap-4 md:grid-cols-4">
              <Card>
                <CardHeader className="pb-2">
                  <CardTitle className="text-sm font-medium">Tổng phải thu</CardTitle>
                </CardHeader>
                <CardContent className="text-2xl font-bold">
                  {formatVnd(periodStat.totalDue)}
                </CardContent>
              </Card>
              <Card>
                <CardHeader className="pb-2">
                  <CardTitle className="text-sm font-medium">Tổng đã thu</CardTitle>
                </CardHeader>
                <CardContent className="text-2xl font-bold text-emerald-600">
                  {formatVnd(periodStat.totalCollected)}
                </CardContent>
              </Card>
              <Card>
                <CardHeader className="pb-2">
                  <CardTitle className="text-sm font-medium">Tỷ lệ hoàn thành</CardTitle>
                </CardHeader>
                <CardContent className="space-y-2">
                  <div className="text-2xl font-bold">{periodStat.collectionRate}%</div>
                  <Progress value={periodStat.collectionRate} />
                </CardContent>
              </Card>
              <Card>
                <CardHeader className="pb-2">
                  <CardTitle className="text-sm font-medium">Khoản chưa đóng đủ</CardTitle>
                </CardHeader>
                <CardContent className="text-2xl font-bold">
                  {periodStat.unpaidChargeCount} / {periodStat.totalChargeCount}
                </CardContent>
              </Card>
            </div>
          )}

          <Card>
            <CardHeader>
              <CardTitle>Tổng hợp theo từng khoản thu</CardTitle>
            </CardHeader>
            <CardContent>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>Khoản thu</TableHead>
                    <TableHead>Phân loại</TableHead>
                    <TableHead className="text-right">Đã thu trong {formatPeriod(period)}</TableHead>
                    <TableHead className="text-right">Tổng đã thu mọi kỳ</TableHead>
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {feeStats.map((fs) => (
                    <TableRow key={fs.feeId}>
                      <TableCell className="font-medium">{fs.feeName}</TableCell>
                      <TableCell>
                        <Badge variant="outline">{FEE_CATEGORY_LABEL[fs.feeCategory]}</Badge>
                      </TableCell>
                      <TableCell className="text-right">
                        {formatVnd(fs.totalCollectedInPeriod ?? 0)}
                      </TableCell>
                      <TableCell className="text-right font-semibold">
                        {formatVnd(fs.totalCollectedAllTime)}
                      </TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            </CardContent>
          </Card>
        </TabsContent>

        <TabsContent value="collected" className="mt-4 space-y-4">
          <Card>
            <CardHeader>
              <CardTitle>Thống kê thực thu theo khoảng thời gian [Từ, Đến)</CardTitle>
            </CardHeader>
            <CardContent className="space-y-4">
              <div className="flex flex-wrap items-end gap-4">
                <div className="space-y-1.5">
                  <Label htmlFor="col-from">Từ thời điểm</Label>
                  <Input
                    id="col-from"
                    type="datetime-local"
                    value={fromDate}
                    onChange={(e) => setFromDate(e.target.value)}
                  />
                </div>
                <div className="space-y-1.5">
                  <Label htmlFor="col-to">Đến trước thời điểm</Label>
                  <Input
                    id="col-to"
                    type="datetime-local"
                    value={toDate}
                    onChange={(e) => setToDate(e.target.value)}
                  />
                </div>
                <Button onClick={loadCollected}>Lọc dữ liệu</Button>
              </div>

              {collected && (
                <div className="space-y-4">
                  <div className="flex items-center gap-4 text-sm">
                    <span>
                      Số phiếu thu: <strong>{collected.paymentCount}</strong>
                    </span>
                    <span>
                      Tổng thực thu: <strong className="text-emerald-600">{formatVnd(collected.totalCollected)}</strong>
                    </span>
                  </div>
                  <Table>
                    <TableHeader>
                      <TableRow>
                        <TableHead>Số biên lai</TableHead>
                        <TableHead>Thời gian</TableHead>
                        <TableHead>Hộ</TableHead>
                        <TableHead>Khoản thu</TableHead>
                        <TableHead>Phương thức</TableHead>
                        <TableHead className="text-right">Số tiền</TableHead>
                      </TableRow>
                    </TableHeader>
                    <TableBody>
                      {collected.payments.map((p) => (
                        <TableRow key={p.paymentId}>
                          <TableCell className="font-mono">{p.receiptNo}</TableCell>
                          <TableCell>{formatDateTime(p.paidAt)}</TableCell>
                          <TableCell>{p.householdCode}</TableCell>
                          <TableCell>{p.feeName}</TableCell>
                          <TableCell>{PAYMENT_METHOD_LABEL[p.method]}</TableCell>
                          <TableCell className="text-right font-semibold">
                            {formatVnd(p.amount)}
                          </TableCell>
                        </TableRow>
                      ))}
                    </TableBody>
                  </Table>
                </div>
              )}
            </CardContent>
          </Card>
        </TabsContent>
      </Tabs>
    </div>
  );
}
