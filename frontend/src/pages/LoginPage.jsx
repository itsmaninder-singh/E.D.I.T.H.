import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';

const DEMO_PERSONAS = [
  { name: 'Alice', email: 'alice@demo.com', role: 'Sender • ₹5,000', tag: 'A', color: '#1a73e8' },
  { name: 'Bob', email: 'bob@demo.com', role: 'Receiver • ₹1,000', tag: 'B', color: '#1e8e3e' },
  { name: 'Carol', email: 'carol@demo.com', role: 'Merchant • ₹2,500', tag: 'C', color: '#f9ab00' },
  { name: 'Admin', email: 'admin@demo.com', role: 'Operations', tag: 'ADM', color: '#d93025' },
];

export default function LoginPage() {
  const { login } = useAuth();
  const navigate = useNavigate();
  const [email, setEmail] = useState('alice@demo.com');
  const [password, setPassword] = useState('demo1234');
  const [selectedPersona, setSelectedPersona] = useState('Alice');
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  function pickPersona(p) {
    setSelectedPersona(p.name);
    setEmail(p.email);
    setPassword('demo1234');
    setError('');
  }

  async function handleSubmit(e) {
    e.preventDefault();
    setError('');
    setLoading(true);
    try {
      await login(email, password);
      navigate('/');
    } catch (err) {
      setError(err.response?.data?.message || 'Login failed. Please verify credentials.');
    } finally {
      setLoading(false);
    }
  }

  return (
    <div className="auth-page">
      <div className="auth-card">
        <div style={{ textAlign: 'center', marginBottom: 24 }}>
          <div className="gpay-dots" style={{ display: 'inline-flex', gap: 6, marginBottom: 14 }}>
            <span className="gdot blue" style={{ width: 11, height: 11 }}></span>
            <span className="gdot red" style={{ width: 11, height: 11 }}></span>
            <span className="gdot yellow" style={{ width: 11, height: 11 }}></span>
            <span className="gdot green" style={{ width: 11, height: 11 }}></span>
          </div>
          <h1 style={{ color: 'var(--text-primary)', fontWeight: 800, letterSpacing: '-0.035em' }}>
            Offline UPI
          </h1>
          <p className="subtitle" style={{ marginBottom: 0 }}>Air-Gapped Digital Settlement Platform</p>
          <div className="auth-security-row">
            <span className="auth-security-pill">RSA-2048 OAEP</span>
            <span className="auth-security-pill">AES-256 GCM</span>
            <span className="auth-security-pill">ECDSA P-256</span>
          </div>
        </div>

        <form onSubmit={handleSubmit}>
          <label>Email Address</label>
          <input
            type="email"
            value={email}
            onChange={(e) => {
              setEmail(e.target.value);
              setSelectedPersona('');
            }}
            placeholder="name@demo.com"
            required
          />

          <label>Password</label>
          <input
            type="password"
            value={password}
            onChange={(e) => setPassword(e.target.value)}
            placeholder="••••••••"
            required
          />

          {error && <div className="error-banner">{error}</div>}

          <button type="submit" disabled={loading}>
            {loading ? 'Authenticating...' : 'Sign In'}
          </button>
        </form>

        <div className="persona-selector">
          <div className="persona-title">Quick Demo Switcher</div>
          <div className="persona-grid">
            {DEMO_PERSONAS.map((p) => (
              <button
                type="button"
                key={p.name}
                className={`persona-btn ${selectedPersona === p.name ? 'active' : ''}`}
                onClick={() => pickPersona(p)}
              >
                <span
                  style={{
                    display: 'inline-flex',
                    alignItems: 'center',
                    justifyContent: 'center',
                    width: 24,
                    height: 24,
                    borderRadius: '50%',
                    backgroundColor: p.color,
                    color: '#ffffff',
                    fontSize: 10,
                    fontWeight: 800,
                  }}
                >
                  {p.tag}
                </span>
                <div style={{ textAlign: 'left', lineHeight: 1.2 }}>
                  <div style={{ fontWeight: 800, color: '#202124' }}>{p.name}</div>
                  <div style={{ fontSize: 10.5, color: '#5f6368', fontWeight: 600 }}>{p.role}</div>
                </div>
              </button>
            ))}
          </div>
        </div>

        <p className="switch-link">
          Need an account? <Link to="/register">Create one</Link>
        </p>
      </div>
    </div>
  );
}
