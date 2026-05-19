import { Navigate, Route, Routes, useLocation } from "react-router-dom";
import { AdminLayout } from "../layout/AdminLayout";
import { useAuth } from "../auth/AuthProvider";
import { LoginPage } from "../pages/login/LoginPage";
import { DashboardPage } from "../pages/dashboard/DashboardPage";
import { CreditsPage } from "../pages/credits/CreditsPage";
import { NoticeCreatePage } from "../pages/notices/create/NoticeCreatePage";
import { NoticeDetailPage } from "../pages/notices/detail/NoticeDetailPage";
import { NoticeEditPage } from "../pages/notices/edit/NoticeEditPage";
import { NoticesPage } from "../pages/notices/NoticesPage";
import { OrderDetailPage } from "../pages/orders/detail/OrderDetailPage";
import { OrdersPage } from "../pages/orders/OrdersPage";
import { ProductCreatePage } from "../pages/products/create/ProductCreatePage";
import { ProductDetailPage } from "../pages/products/detail/ProductDetailPage";
import { ProductEditPage } from "../pages/products/edit/ProductEditPage";
import { ProductsPage } from "../pages/products/ProductsPage";
import { SupportInquiriesPage } from "../pages/support-inquiries/SupportInquiriesPage";
import { SupportInquiryDetailPage } from "../pages/support-inquiries/detail/SupportInquiryDetailPage";
import { UserCreatePage } from "../pages/users/create/UserCreatePage";
import { UserDetailPage } from "../pages/users/detail/UserDetailPage";
import { UsersPage } from "../pages/users/UsersPage";
import { VendorManagementPage } from "../pages/vendors/VendorManagementPage";

function RequireAdmin(): JSX.Element {
  const { isAuthenticated, isLoading } = useAuth();
  const location = useLocation();

  if (isLoading) {
    return <div className="loading-screen">관리자 세션을 확인하고 있습니다.</div>;
  }

  if (!isAuthenticated) {
    return <Navigate replace state={{ from: location }} to="/login" />;
  }

  return <AdminLayout />;
}

export function AppRoutes(): JSX.Element {
  return (
    <Routes>
      <Route path="/login" element={<LoginPage />} />
      <Route element={<RequireAdmin />}>
        <Route path="/dashboard" element={<DashboardPage />} />
        <Route path="/orders" element={<OrdersPage />} />
        <Route path="/orders/:orderId" element={<OrderDetailPage />} />
        <Route path="/products" element={<ProductsPage />} />
        <Route path="/products/new" element={<ProductCreatePage />} />
        <Route path="/products/:productId" element={<ProductDetailPage />} />
        <Route path="/products/:productId/edit" element={<ProductEditPage />} />
        <Route path="/credits" element={<CreditsPage />} />
        <Route path="/users" element={<UsersPage />} />
        <Route path="/users/new" element={<UserCreatePage />} />
        <Route path="/users/:userId" element={<UserDetailPage />} />
        <Route path="/notices" element={<NoticesPage />} />
        <Route path="/notices/new" element={<NoticeCreatePage />} />
        <Route path="/notices/categories" element={<Navigate replace to="/notices?tab=categories" />} />
        <Route path="/notices/:noticeId" element={<NoticeDetailPage />} />
        <Route path="/notices/:noticeId/edit" element={<NoticeEditPage />} />
        <Route path="/notice-categories" element={<Navigate replace to="/notices?tab=categories" />} />
        <Route path="/support-inquiries" element={<SupportInquiriesPage />} />
        <Route path="/support-inquiries/:inquiryId" element={<SupportInquiryDetailPage />} />
        <Route path="/vendors" element={<VendorManagementPage />} />
      </Route>
      <Route path="/" element={<Navigate replace to="/login" />} />
      <Route path="*" element={<Navigate replace to="/dashboard" />} />
    </Routes>
  );
}
