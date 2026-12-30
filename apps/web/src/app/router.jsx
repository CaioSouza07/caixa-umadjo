import { createBrowserRouter, Navigate } from 'react-router'
import AppLayout from '../layouts/AppLayout.jsx'
import AuthLayout from '../layouts/AuthLayout.jsx'
import ProtectedRoute from '../features/auth/components/ProtectedRoute.jsx'
import PublicOnlyRoute from '../features/auth/components/PublicOnlyRoute.jsx'
import AccountPage from '../features/account/pages/AccountPage.jsx'
import LoginPage from '../features/auth/pages/LoginPage.jsx'
import CanteenDetailPage from '../features/cantina/pages/CanteenDetailPage.jsx'
import CanteenPage from '../features/cantina/pages/CanteenPage.jsx'
import DashboardPage from '../features/dashboard/pages/DashboardPage.jsx'
import ReportPage from '../features/report/pages/ReportPage.jsx'
import StatementPage from '../features/statement/pages/StatementPage.jsx'
import ComingSoonPage from '../pages/ComingSoonPage.jsx'

const COMING_SOON = [
  { path: '/tabelas', title: 'Tabelas' },
  { path: '/configuracoes', title: 'Configurações' },
]

export const router = createBrowserRouter([
  {
    element: <PublicOnlyRoute />,
    children: [
      {
        element: <AuthLayout />,
        children: [{ path: '/login', element: <LoginPage /> }],
      },
    ],
  },
  {
    element: <ProtectedRoute />,
    children: [
      {
        element: <AppLayout />,
        children: [
          { path: '/', element: <DashboardPage /> },
          { path: '/extrato', element: <StatementPage /> },
          { path: '/relatorio', element: <ReportPage /> },
          { path: '/cantina', element: <CanteenPage /> },
          { path: '/cantina/:id', element: <CanteenDetailPage /> },
          { path: '/conta', element: <AccountPage /> },
          ...COMING_SOON.map(({ path, title }) => ({
            path,
            element: <ComingSoonPage key={path} title={title} />,
          })),
        ],
      },
    ],
  },
  { path: '*', element: <Navigate to="/" replace /> },
])
