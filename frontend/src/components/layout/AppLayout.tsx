import { LogOut, Moon, RotateCcw, Sun, User } from "lucide-react";
import { useState, type ReactNode } from "react";
import { useLocation, useNavigate } from "react-router-dom";
import { toast } from "sonner";
import {
  AlertDialog,
  AlertDialogAction,
  AlertDialogCancel,
  AlertDialogContent,
  AlertDialogDescription,
  AlertDialogFooter,
  AlertDialogHeader,
  AlertDialogTitle,
} from "@/components/ui/alert-dialog";
import { Avatar, AvatarFallback } from "@/components/ui/avatar";
import { Badge } from "@/components/ui/badge";
import {
  Breadcrumb,
  BreadcrumbItem,
  BreadcrumbList,
  BreadcrumbPage,
  BreadcrumbSeparator,
} from "@/components/ui/breadcrumb";
import { Button } from "@/components/ui/button";
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuLabel,
  DropdownMenuSeparator,
  DropdownMenuTrigger,
} from "@/components/ui/dropdown-menu";
import { Separator } from "@/components/ui/separator";
import { SidebarInset, SidebarProvider, SidebarTrigger } from "@/components/ui/sidebar";
import { useAuth } from "@/context/AuthContext";
import { useTheme } from "@/context/ThemeContext";
import { authApi } from "@/mocks/api";
import { AppSidebar } from "./AppSidebar";

const ROUTE_TITLES: Record<string, string> = {
  "/dashboard": "Bảng điều khiển",
  "/stats": "Thống kê & Sổ đóng góp",
  "/apartments": "Quản lý Căn hộ",
  "/households": "Quản lý Hộ gia đình",
  "/residents": "Nhân khẩu & Biến đổi",
  "/vehicles": "Quản lý Phương tiện",
  "/fees": "Khoản thu & Đơn giá",
  "/charges": "Công nợ hàng tháng",
  "/payments": "Thu phí & Biên lai",
  "/users": "Quản lý Tài khoản",
  "/account": "Hồ sơ cá nhân & Mật khẩu",
  "/my-household": "Hộ gia đình của tôi",
  "/my-charges": "Công nợ cần đóng",
  "/my-payments": "Lịch sử nộp phí",
};

export function AppLayout({ children }: { children: ReactNode }) {
  const { user, logout } = useAuth();
  const { theme, toggleTheme } = useTheme();
  const location = useLocation();
  const navigate = useNavigate();
  const [resetOpen, setResetOpen] = useState(false);

  const pageTitle = ROUTE_TITLES[location.pathname] ?? "BlueMoon";
  const initials = (user?.fullName || user?.username || "BM")
    .split(" ")
    .map((w) => w[0])
    .join("")
    .slice(0, 2)
    .toUpperCase();

  const handleResetDemo = async () => {
    await authApi.resetDemoData();
    setResetOpen(false);
    toast.success("Đã khôi phục dữ liệu mẫu ban đầu");
    window.location.reload();
  };

  const handleLogout = () => {
    logout();
    navigate("/login");
  };

  return (
    <SidebarProvider>
      <AppSidebar />
      <SidebarInset>
        <header className="bg-background/95 sticky top-0 z-20 flex h-14 shrink-0 items-center justify-between gap-2 border-b px-4 backdrop-blur">
          <div className="flex items-center gap-2">
            <SidebarTrigger className="-ml-1" />
            <Separator orientation="vertical" className="mr-2 h-4" />
            <Breadcrumb>
              <BreadcrumbList>
                <BreadcrumbItem className="hidden md:block">
                  <span className="text-muted-foreground">BlueMoon</span>
                </BreadcrumbItem>
                <BreadcrumbSeparator className="hidden md:block" />
                <BreadcrumbItem>
                  <BreadcrumbPage>{pageTitle}</BreadcrumbPage>
                </BreadcrumbItem>
              </BreadcrumbList>
            </Breadcrumb>
          </div>

          <div className="flex items-center gap-2">
            <Badge variant={user?.role === "ADMIN" ? "default" : "secondary"}>
              {user?.role === "ADMIN" ? "Ban quản trị" : "Cư dân"}
            </Badge>

            <Button
              variant="outline"
              size="sm"
              onClick={() => setResetOpen(true)}
              title="Khôi phục dữ liệu mẫu"
            >
              <RotateCcw className="size-4 md:mr-1.5" />
              <span className="hidden md:inline">Khôi phục mẫu</span>
            </Button>

            <Button
              variant="ghost"
              size="icon"
              onClick={toggleTheme}
              title={theme === "light" ? "Chế độ tối" : "Chế độ sáng"}
            >
              {theme === "light" ? <Moon className="size-4" /> : <Sun className="size-4" />}
            </Button>

            <DropdownMenu>
              <DropdownMenuTrigger asChild>
                <Button variant="ghost" className="flex items-center gap-2 px-2">
                  <Avatar className="size-7">
                    <AvatarFallback className="text-xs">{initials}</AvatarFallback>
                  </Avatar>
                  <span className="hidden text-sm font-medium sm:inline">
                    {user?.fullName || user?.username}
                  </span>
                </Button>
              </DropdownMenuTrigger>
              <DropdownMenuContent align="end" className="w-56">
                <DropdownMenuLabel>
                  <div className="flex flex-col">
                    <span>{user?.fullName || user?.username}</span>
                    <span className="text-muted-foreground text-xs font-normal">
                      @{user?.username}
                    </span>
                  </div>
                </DropdownMenuLabel>
                <DropdownMenuSeparator />
                <DropdownMenuItem onClick={() => navigate("/account")}>
                  <User className="mr-2 size-4" />
                  Hồ sơ &amp; Đổi mật khẩu
                </DropdownMenuItem>
                <DropdownMenuSeparator />
                <DropdownMenuItem onClick={handleLogout} className="text-destructive">
                  <LogOut className="mr-2 size-4" />
                  Đăng xuất
                </DropdownMenuItem>
              </DropdownMenuContent>
            </DropdownMenu>
          </div>
        </header>

        <main className="flex-1 p-4 md:p-6">{children}</main>
      </SidebarInset>

      <AlertDialog open={resetOpen} onOpenChange={setResetOpen}>
        <AlertDialogContent>
          <AlertDialogHeader>
            <AlertDialogTitle>Khôi phục dữ liệu mẫu?</AlertDialogTitle>
            <AlertDialogDescription>
              Mọi thay đổi bạn vừa tạo (căn hộ, hộ gia đình, công nợ, phiếu thu...) sẽ được đặt
              lại về dữ liệu mẫu ban đầu của chung cư BlueMoon.
            </AlertDialogDescription>
          </AlertDialogHeader>
          <AlertDialogFooter>
            <AlertDialogCancel>Hủy</AlertDialogCancel>
            <AlertDialogAction onClick={handleResetDemo}>Khôi phục ngay</AlertDialogAction>
          </AlertDialogFooter>
        </AlertDialogContent>
      </AlertDialog>
    </SidebarProvider>
  );
}
