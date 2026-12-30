import { useEffect, useState } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';

export default function NavBar() {
  const { user, logout } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const [isOnline, setIsOnline] = useState(navigator.onLine);

  useEffect(() => {
    function handleOnline() { setIsOnline(true); }
    function handleOffline() { setIsOnline(false); }
    window.addEventListener('online', handleOnline);
    window.addEventListener('offline', handleOffline);
    return () => {
      window.removeEventListener('online', handleOnline);
      window.removeEventListener('offline', handleOffline);
    };
  }, []);

  function handleLogout() {
    logout();
    navigate('/login');
  }

  if (!user) return null;

  const initial = (user.email || 'U').charAt(0).toUpperCase();

  const links = [
    { to: '/', label: 'Dashboard' },
    { to: '/pay', label: 'Send Money' },
    { to: '/history', label: 'History' },
    { to: '/qr', label: 'QR Pay' },
    { to: '/offline', label: 'Mesh Demo' },
    { to: '/contacts', label: 'Contacts' },
  ];

  if (user.role === 'ADMIN') {
    links.push({ to: '/admin', label: 'Admin' });
  }

  return (
    <nav className="navbar">
      <Link to="/" style={{ textDecoration: 'none' }}>
        <div className="navbar-brand">
          <div className="gpay-dots">
            <span className="gdot blue"></span>
            <span className="gdot red"></span>
            <span className="gdot yellow"></span>
            <span className="gdot green"></span>
          </div>
          <span>Offline UPI</span>
        </div>
      </Link>

      <div className="navbar-links">
        {links.map((link) => {
          const isActive = location.pathname === link.to;
          return (
            <Link
              key={link.to}
              to={link.to}
              className={isActive ? 'active' : ''}
            >
              {link.label}
            </Link>
          );
        })}
      </div>

      <div className="navbar-user">
        <span
          className="role-tag"
          style={{
            background: isOnline ? 'var(--gpay-green-subtle)' : 'var(--gpay-yellow-subtle)',
            color: isOnline ? 'var(--gpay-green-dark)' : '#b06000',
            fontWeight: 800,
            fontSize: 11
          }}
        >
          {isOnline ? 'Online' : 'Air-Gapped'}
        </span>
        <div className="user-badge">
          <div className="user-avatar">{initial}</div>
          <span>{user.email}</span>
          <span className={`role-tag ${user.role === 'ADMIN' ? 'admin' : 'user'}`}>
            {user.role}
          </span>
        </div>
        <button className="logout-btn" onClick={handleLogout}>
          Logout
        </button>
      </div>
    </nav>
  );
}
