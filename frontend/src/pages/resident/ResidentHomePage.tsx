import { Car, CreditCard, Home, Users } from "lucide-react";
import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { Alert, AlertDescription } from "@/components/ui/alert";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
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
import {
  APARTMENT_TYPE_LABEL,
  formatArea,
  formatDate,
  formatVnd,
  RESIDENT_STATUS_LABEL,
  VEHICLE_TYPE_LABEL,
} from "@/lib/format";
import { chargeApi, residentApi, vehicleApi } from "@/mocks/api";
import type { ChargeResponse, ResidentResponse, VehicleResponse } from "@/types/api";

export function ResidentHomePage() {
  const { myHouseholdInfo } = useAuth();
  const [residents, setResidents] = useState<ResidentResponse[]>([]);
  const [vehicles, setVehicles] = useState<VehicleResponse[]>([]);
  const [charges, setCharges] = useState<ChargeResponse[]>([]);

  useEffect(() => {
    if (!myHouseholdInfo) return;
    const hhId = myHouseholdInfo.household.householdId;
    Promise.all([
      residentApi.search(undefined, undefined, hhId),
      vehicleApi.getAll({ householdId: hhId, status: "ACTIVE" }),
      chargeApi.getByHousehold(hhId),
    ]).then(([res, veh, chg]) => {
      setResidents(res);
      setVehicles(veh);
      setCharges(chg);
    });
  }, [myHouseholdInfo]);

  if (!myHouseholdInfo) {
    return (
      <Alert>
        <AlertDescription>Tài khoản của bạn chưa được gắn với hộ gia đình nào.</AlertDescription>
      </Alert>
    );
  }

  const { household, apartment } = myHouseholdInfo;
  const totalRemaining = charges.reduce((s, c) => s + c.remaining, 0);

  return (
    <div className="space-y-6">
      <div className="grid gap-4 md:grid-cols-3">
        <Card>
          <CardHeader className="flex flex-row items-center justify-between pb-2">
            <CardTitle className="text-sm font-medium">Căn hộ &amp; Hộ gia đình</CardTitle>
            <Home className="text-muted-foreground size-4" />
          </CardHeader>
          <CardContent>
            <div className="text-2xl font-bold">{apartment.apartmentCode}</div>
            <p className="text-muted-foreground text-xs">
              Hộ {household.householdCode} · {APARTMENT_TYPE_LABEL[apartment.apartmentType]} ·{" "}
              {formatArea(apartment.apartmentArea)}
            </p>
          </CardContent>
        </Card>

        <Card>
          <CardHeader className="flex flex-row items-center justify-between pb-2">
            <CardTitle className="text-sm font-medium">Thành viên &amp; Phương tiện</CardTitle>
            <Users className="text-muted-foreground size-4" />
          </CardHeader>
          <CardContent>
            <div className="text-2xl font-bold">{residents.length} nhân khẩu</div>
            <p className="text-muted-foreground text-xs">
              {vehicles.length} phương tiện đang gửi · Chuyển vào {formatDate(household.moveInDate)}
            </p>
          </CardContent>
        </Card>

        <Card>
          <CardHeader className="flex flex-row items-center justify-between pb-2">
            <CardTitle className="text-sm font-medium">Công nợ còn phải đóng</CardTitle>
            <CreditCard className="text-muted-foreground size-4" />
          </CardHeader>
          <CardContent className="space-y-2">
            <div className="text-destructive text-2xl font-bold">{formatVnd(totalRemaining)}</div>
            <Button asChild variant="outline" size="sm">
              <Link to="/my-charges">Xem chi tiết công nợ</Link>
            </Button>
          </CardContent>
        </Card>
      </div>

      <div className="grid gap-6 lg:grid-cols-2">
        <Card>
          <CardHeader>
            <CardTitle>Thành viên trong hộ</CardTitle>
            <CardDescription>Danh sách nhân khẩu thuộc hộ {household.householdCode}</CardDescription>
          </CardHeader>
          <CardContent>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Họ tên</TableHead>
                  <TableHead>Quan hệ</TableHead>
                  <TableHead>Trạng thái</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {residents.map((r) => (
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
          </CardContent>
        </Card>

        <Card>
          <CardHeader>
            <CardTitle className="flex items-center gap-2">
              <Car className="size-4" />
              Phương tiện đang đăng ký
            </CardTitle>
          </CardHeader>
          <CardContent>
            {vehicles.length === 0 ? (
              <p className="text-muted-foreground text-sm">Chưa đăng ký phương tiện nào.</p>
            ) : (
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>Biển số</TableHead>
                    <TableHead>Loại xe</TableHead>
                    <TableHead>Hãng xe</TableHead>
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {vehicles.map((v) => (
                    <TableRow key={v.vehicleId}>
                      <TableCell className="font-mono font-medium">{v.plateNumber}</TableCell>
                      <TableCell>{VEHICLE_TYPE_LABEL[v.vehicleType]}</TableCell>
                      <TableCell>{v.brand || "—"}</TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            )}
          </CardContent>
        </Card>
      </div>
    </div>
  );
}
