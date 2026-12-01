import {
  BarChart3,
  Building2,
  Car,
  CreditCard,
  FileSpreadsheet,
  Home,
  LayoutDashboard,
  Receipt,
  ShieldCheck,
  UserCog,
  Users,
  Wallet,
} from "lucide-react";
import { Link, useLocation } from "react-router-dom";
import {
  Sidebar,
  SidebarContent,
  SidebarFooter,
  SidebarGroup,
  SidebarGroupContent,
  SidebarGroupLabel,
  SidebarHeader,
  SidebarMenu,
  SidebarMenuButton,
  SidebarMenuItem,
  SidebarRail,
} from "@/components/ui/sidebar";
import { useAuth } from "@/context/AuthContext";

interface NavGroup {
  label: string;
  items: Array<{
    title: string;
    to: string;
    icon: React.ComponentType<{ className?: string }>;
  }>;
}

const ADMIN_GROUPS: NavGroup[] = [
  {
    label: "Tổng quan",
    items: [
      { title: "Bảng điều khiển", to: "/dashboard", icon: LayoutDashboard },
      { title: "Thống kê & Sổ đóng góp", to: "/stats", icon: BarChart3 },
    ],
  },
  {
    label: "Quản lý cư dân",
    items: [
      { title: "Căn hộ", to: "/apartments", icon: Building2 },
      { title: "Hộ gia đình", to: "/households", icon: Home },
      { title: "Nhân khẩu & Biến đổi", to: "/residents", icon: Users },
      { title: "Phương tiện", to: "/vehicles", icon: Car },
    ],
  },
  {
    label: "Tài chính & Thu phí",
    items: [
      { title: "Khoản thu & Đơn giá", to: "/fees", icon: Wallet },
      { title: "Công nợ hàng tháng", to: "/charges", icon: FileSpreadsheet },
      { title: "Thu phí & Biên lai", to: "/payments", icon: Receipt },
    ],
  },
  {
    label: "Hệ thống",
    items: [
      { title: "Quản lý tài khoản", to: "/users", icon: ShieldCheck },
      { title: "Tài khoản cá nhân", to: "/account", icon: UserCog },
    ],
  },
];

const RESIDENT_GROUPS: NavGroup[] = [
  {
    label: "Cổng cư dân BlueMoon",
    items: [
      { title: "Hộ gia đình của tôi", to: "/my-household", icon: Home },
      { title: "Công nợ cần đóng", to: "/my-charges", icon: CreditCard },
      { title: "Lịch sử nộp phí", to: "/my-payments", icon: Receipt },
    ],
  },
  {
    label: "Tài khoản",
    items: [{ title: "Hồ sơ & Mật khẩu", to: "/account", icon: UserCog }],
  },
];

export function AppSidebar() {
  const { user } = useAuth();
  const location = useLocation();
  const groups = user?.role === "ADMIN" ? ADMIN_GROUPS : RESIDENT_GROUPS;

  return (
    <Sidebar collapsible="icon">
      <SidebarHeader className="border-b px-3 py-3">
        <div className="flex items-center gap-2.5">
          <div className="bg-primary text-primary-foreground flex size-8 shrink-0 items-center justify-center rounded-lg font-bold">
            BM
          </div>
          <div className="flex flex-col overflow-hidden group-data-[collapsible=icon]:hidden">
            <span className="truncate text-sm font-semibold">BlueMoon</span>
            <span className="text-muted-foreground truncate text-xs">
              {user?.role === "ADMIN" ? "Ban quản trị" : "Cổng cư dân"}
            </span>
          </div>
        </div>
      </SidebarHeader>

      <SidebarContent>
        {groups.map((group) => (
          <SidebarGroup key={group.label}>
            <SidebarGroupLabel>{group.label}</SidebarGroupLabel>
            <SidebarGroupContent>
              <SidebarMenu>
                {group.items.map((item) => {
                  const Icon = item.icon;
                  const active = location.pathname === item.to;
                  return (
                    <SidebarMenuItem key={item.to}>
                      <SidebarMenuButton asChild isActive={active} tooltip={item.title}>
                        <Link to={item.to}>
                          <Icon className="size-4" />
                          <span>{item.title}</span>
                        </Link>
                      </SidebarMenuButton>
                    </SidebarMenuItem>
                  );
                })}
              </SidebarMenu>
            </SidebarGroupContent>
          </SidebarGroup>
        ))}
      </SidebarContent>

      <SidebarFooter className="border-t p-3 group-data-[collapsible=icon]:hidden">
        <div className="text-muted-foreground text-xs">
          Chung cư BlueMoon · v2.0
        </div>
      </SidebarFooter>
      <SidebarRail />
    </Sidebar>
  );
}
