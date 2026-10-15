import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { registerUpiId } from '../api/payments';

export default function RegisterPage() {
  const { register } = useAuth();
  const navigate = useNavigate();
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [vpa, setVpa] = useState('');
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  async function handleSubmit(e) {
    e.preventDefault();
    setError('');
    setLoading(true);
    try {
      await register(email, password);
      if (vpa.trim()) {
        await registerUpiId(vpa.trim());
      }
      navigate('/');
    } catch (err) {
      setError(err.response?.data?.message || 'Registration failed');
    } finally {
      setLoading(false);
    }
  }

  return (
    <div className="auth-page">
      <form className="auth-card" onSubmit={handleSubmit}>
        <h1>Offline UPI</h1>
        <p className="subtitle">Create your account</p>

        <label>Email</label>
        <input type="email" value={email} onChange={(e) => setEmail(e.target.value)} required />

        <label>Password (min 8 characters)</label>
        <input type="password" value={password} onChange={(e) => setPassword(e.target.value)} minLength={8} required />

        <label>UPI ID (e.g. yourname@demo)</label>
        <input type="text" value={vpa} onChange={(e) => setVpa(e.target.value)} placeholder="yourname@demo" />

        {error && <div className="error-banner">{error}</div>}

        <button type="submit" disabled={loading}>{loading ? 'Creating account...' : 'Register'}</button>

        <p className="switch-link">
          Already have an account? <Link to="/login">Log In</Link>
        </p>
      </form>
    </div>
  );
}
