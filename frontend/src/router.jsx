import { createBrowserRouter } from 'react-router'
import RequireAuth from './auth/RequireAuth.jsx'
import Layout from './components/Layout.jsx'
import ErrorPage from './pages/ErrorPage.jsx'
import ShopFloorPage from './pages/ShopFloorPage.jsx'
import CatalogPage from './pages/CatalogPage.jsx'
import ProductPage from './pages/ProductPage.jsx'
import CartPage from './pages/CartPage.jsx'
import CheckoutPage from './pages/CheckoutPage.jsx'
import OrderCompletePage from './pages/OrderCompletePage.jsx'
import LoginPage from './pages/LoginPage.jsx'
import RegisterPage from './pages/RegisterPage.jsx'
import AccountPage from './pages/AccountPage.jsx'
import RequireAdmin from './auth/RequireAdmin.jsx'
import AdminPage from './pages/AdminPage.jsx'
import SalesHistoryPage from './pages/admin/SalesHistoryPage.jsx'
import CustomersPage from './pages/admin/CustomersPage.jsx'
import CustomerDetailPage from './pages/admin/CustomerDetailPage.jsx'
import InventoryPage from './pages/admin/InventoryPage.jsx'
import NotFoundPage from './pages/NotFoundPage.jsx'

/**
 * Every URL in the app. All pages render inside <Layout>, which supplies the
 * header and footer. To add a page: create it in pages/ and add a route here.
 */
export const router = createBrowserRouter([
  {
    path: '/',
    element: <Layout />,
    errorElement: <ErrorPage />,
    children: [
      { index: true, element: <ShopFloorPage /> },
      { path: 'catalog', element: <CatalogPage /> },
      { path: 'items/:id', element: <ProductPage /> },
      { path: 'cart', element: <CartPage /> },
      { path: 'checkout', element: <CheckoutPage /> },
      {
        path: 'checkout/complete/:orderId',
        element: (
          <RequireAuth>
            <OrderCompletePage />
          </RequireAuth>
        ),
      },
      { path: 'login', element: <LoginPage /> },
      { path: 'register', element: <RegisterPage /> },
      {
        path: 'account',
        element: (
          <RequireAuth>
            <AccountPage />
          </RequireAuth>
        ),
      },
      {
        path: 'admin',
        element: (
          <RequireAdmin>
            <AdminPage />
          </RequireAdmin>
        ),
        children: [
          { index: true, element: <SalesHistoryPage /> },
          { path: 'customers', element: <CustomersPage /> },
          { path: 'customers/:id', element: <CustomerDetailPage /> },
          { path: 'inventory', element: <InventoryPage /> },
        ],
      },
      { path: '*', element: <NotFoundPage /> },
    ],
  },
])
