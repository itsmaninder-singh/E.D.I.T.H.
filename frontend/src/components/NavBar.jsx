import { Link, useLocation, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';

export default function NavBar() {
  const { user, logout } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();

  function handleLogout() {
    logout();
    navigate('/login');
  }

  if (!user) return null;

  const initial = (user.email || 'U').charAt(0).toUpperCase();

  const links = [
    { to: '/', label: 'Dashboard' },
    { to: '/pay', label: 'Send Money' },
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
