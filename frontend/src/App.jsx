import { BrowserRouter, Routes, Route } from 'react-router-dom';
import { AuthProvider } from './context/AuthContext';
import ProtectedRoute from './components/ProtectedRoute';
import NavBar from './components/NavBar';
import LoginPage from './pages/LoginPage';
import RegisterPage from './pages/RegisterPage';
import DashboardPage from './pages/DashboardPage';
import PaymentPage from './pages/PaymentPage';
import HistoryPage from './pages/HistoryPage';
import ContactsPage from './pages/ContactsPage';
import OfflineDemoPage from './pages/OfflineDemoPage';
import QrPaymentPage from './pages/QrPaymentPage';
import AdminPage from './pages/AdminPage';
import './styles.css';

export default function App() {
  return (
    <BrowserRouter>
      <AuthProvider>
        <div className="app-shell">
          <NavBar />
          <main className="app-main">
            <Routes>
              <Route path="/login" element={<LoginPage />} />
              <Route path="/register" element={<RegisterPage />} />
              <Route path="/" element={<ProtectedRoute><DashboardPage /></ProtectedRoute>} />
              <Route path="/pay" element={<ProtectedRoute><PaymentPage /></ProtectedRoute>} />
              <Route path="/history" element={<ProtectedRoute><HistoryPage /></ProtectedRoute>} />
              <Route path="/contacts" element={<ProtectedRoute><ContactsPage /></ProtectedRoute>} />
              <Route path="/offline" element={<ProtectedRoute><OfflineDemoPage /></ProtectedRoute>} />
              <Route path="/qr" element={<ProtectedRoute><QrPaymentPage /></ProtectedRoute>} />
              <Route
                path="/admin"
                element={<ProtectedRoute requireRole="ADMIN"><AdminPage /></ProtectedRoute>}
              />
            </Routes>
          </main>
          <footer className="app-footer">
            <div className="app-footer-inner">
              <span>E.D.I.T.H. — Offline UPI Settlement Platform</span>
              <span>RSA-2048 OAEP · AES-256 GCM · ECDSA P-256 · Destination-Bound Seals</span>
            </div>
          </footer>
        </div>
      </AuthProvider>
    </BrowserRouter>
  );
}
