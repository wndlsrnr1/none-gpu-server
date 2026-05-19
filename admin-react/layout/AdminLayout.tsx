import {
  Boxes,
  Bell,
  ClipboardList,
  CreditCard,
  LayoutDashboard,
  LogOut,
  MessageSquareText,
  Package,
  Settings,
  Users
} from "lucide-react";
import { NavLink, Outlet, useLocation, useNavigate } from "react-router-dom";
import { useAuth } from "../auth/AuthProvider";

interface NavigationItem {
  to: string;
  label: string;
  icon: JSX.Element;
}

const NAVIGATION_ITEMS: Array<NavigationItem> = [
  { to: "/dashboard", label: "대시보드", icon: <LayoutDashboard size={20} /> },
  { to: "/orders", label: "주문 관리", icon: <ClipboardList size={20} /> },
  { to: "/products", label: "상품 관리", icon: <Package size={20} /> },
  { to: "/credits", label: "크레딧 관리", icon: <CreditCard size={20} /> },
  { to: "/users", label: "사용자 관리", icon: <Users size={20} /> },
  { to: "/notices", label: "공지 관리", icon: <Bell size={20} /> },
  { to: "/support-inquiries", label: "1:1 문의", icon: <MessageSquareText size={20} /> },
  { to: "/vendors", label: "벤더 설정", icon: <Boxes size={20} /> }
];

function isNavigationItemActive(pathname: string, item: NavigationItem): boolean {
  if (item.to === "/notices") {
    return pathname === "/notices" || pathname.startsWith("/notices/");
  }

  return pathname === item.to || pathname.startsWith(`${item.to}/`);
}

export function AdminLayout(): JSX.Element {
  const { logout, profile } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();

  const handleLogout = (): void => {
    logout();
    navigate("/login", { replace: true });
  };

  return (
    <div className="admin-shell">
      <aside className="admin-sidebar">
        <div className="sidebar-brand">
          <Settings size={26} />
          <span>Meeting Flow Admin</span>
        </div>
        <nav className="sidebar-nav" aria-label="관리자 메뉴">
          {NAVIGATION_ITEMS.map((item: NavigationItem): JSX.Element => (
            <NavLink
              aria-label={item.label}
              className={isNavigationItemActive(location.pathname, item) ? "sidebar-link sidebar-link-active" : "sidebar-link"}
              key={item.to}
              to={item.to}
            >
              {item.icon}
              <span>{item.label}</span>
            </NavLink>
          ))}
        </nav>
        <div className="sidebar-profile">
          <div className="profile-avatar">관</div>
          <div>
            <strong>{profile?.email ?? "admin@example.com"}</strong>
            <span>관리자</span>
          </div>
        </div>
        <button className="logout-button" type="button" onClick={handleLogout}>
          <LogOut size={18} />
          로그아웃
        </button>
      </aside>
      <main className="admin-main">
        <Outlet />
      </main>
    </div>
  );
}
