import { useEffect } from "react";
import { toast } from "sonner";
import { Badge } from "@/components/ui/badge";
import {
  Sheet,
  SheetContent,
  SheetDescription,
  SheetHeader,
  SheetTitle,
} from "@/components/ui/sheet";
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from "@/components/ui/table";
import { Tabs, TabsContent, TabsList, TabsTrigger } from "@/components/ui/tabs";
import { useHouseholdDetail } from "@/hooks/useHouseholdDetail";
import { formatDate, formatPeriod, formatVnd, RESIDENT_STATUS_LABEL } from "@/lib/format";
import type { HouseholdResponse } from "@/types/api";

export function HouseholdDetailSheet({
  household,
  onClose,
}: {
  household: HouseholdResponse | null;
  onClose: () => void;
}) {
  const { data, error } = useHouseholdDetail(household?.householdId ?? null);
  const detailResidents = data.residents;
  const detailVehicles = data.vehicles;
  const detailCharges = data.charges;
  const detailPayments = data.payments;

  useEffect(() => {
    if (error) toast.error(error);
  }, [error]);

  return (
    <Sheet open={Boolean(household)} onOpenChange={(o) => !o && onClose()}>
      <SheetContent className="overflow-y-auto sm:max-w-2xl">
        <SheetHeader>
          <SheetTitle>Hộ {household?.householdCode}</SheetTitle>
          <SheetDescription>
            Căn hộ {household?.apartmentCode} · Chuyển vào {formatDate(household?.moveInDate)}
          </SheetDescription>
        </SheetHeader>
        <Tabs defaultValue="residents" className="mt-6">
          <TabsList className="grid w-full grid-cols-4">
            <TabsTrigger value="residents">Nhân khẩu ({detailResidents.length})</TabsTrigger>
            <TabsTrigger value="vehicles">Xe ({detailVehicles.length})</TabsTrigger>
            <TabsTrigger value="charges">Công nợ ({detailCharges.length})</TabsTrigger>
            <TabsTrigger value="payments">Đã nộp ({detailPayments.length})</TabsTrigger>
          </TabsList>

          <TabsContent value="residents" className="mt-4">
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Họ tên</TableHead>
                  <TableHead>Quan hệ</TableHead>
                  <TableHead>Trạng thái</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {detailResidents.map((r) => (
                  <TableRow key={r.residentId}>
                    <TableCell className="font-medium">{r.fullName}</TableCell>
                    <TableCell>{r.relationToOwner}</TableCell>
                    <TableCell>
                      <Badge variant="outline">{RESIDENT_STATUS_LABEL[r.residentStatus]}</Badge>
                    </TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          </TabsContent>

          <TabsContent value="vehicles" className="mt-4">
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Biển số</TableHead>
                  <TableHead>Loại</TableHead>
                  <TableHead>Hãng</TableHead>
                  <TableHead>Trạng thái</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {detailVehicles.map((v) => (
                  <TableRow key={v.vehicleId}>
                    <TableCell className="font-mono">{v.plateNumber}</TableCell>
                    <TableCell>{v.vehicleType === "CAR" ? "Ô tô" : "Xe máy"}</TableCell>
                    <TableCell>{v.brand || "—"}</TableCell>
                    <TableCell>
                      <Badge variant={v.vehicleStatus === "ACTIVE" ? "default" : "secondary"}>
                        {v.vehicleStatus}
                      </Badge>
                    </TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          </TabsContent>

          <TabsContent value="charges" className="mt-4">
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Kỳ</TableHead>
                  <TableHead>Khoản thu</TableHead>
                  <TableHead className="text-right">Phải thu</TableHead>
                  <TableHead className="text-right">Còn nợ</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {detailCharges.map((c) => (
                  <TableRow key={c.chargeId}>
                    <TableCell>{formatPeriod(c.period)}</TableCell>
                    <TableCell>{c.feeName}</TableCell>
                    <TableCell className="text-right">{formatVnd(c.amountDue)}</TableCell>
                    <TableCell className="text-right font-semibold">
                      {formatVnd(c.remaining)}
                    </TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          </TabsContent>

          <TabsContent value="payments" className="mt-4">
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Biên lai</TableHead>
                  <TableHead>Khoản thu</TableHead>
                  <TableHead className="text-right">Số tiền</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {detailPayments.map((p) => (
                  <TableRow key={p.paymentId}>
                    <TableCell className="font-mono">{p.receiptNo}</TableCell>
                    <TableCell>{p.feeName}</TableCell>
                    <TableCell className="text-right font-semibold">
                      {formatVnd(p.amount)}
                    </TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          </TabsContent>
        </Tabs>
      </SheetContent>
    </Sheet>
  );
}
