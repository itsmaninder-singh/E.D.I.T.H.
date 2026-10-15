import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { getMyWallet } from '../api/wallet';
import { useWalletSocket } from '../hooks/useWalletSocket';

export default function DashboardPage() {
  const [wallet, setWallet] = useState(null);
  const [loading, setLoading] = useState(true);
  const [liveEvents, setLiveEvents] = useState([]);
  const [flash, setFlash] = useState(false);

  useEffect(() => {
    getMyWallet()
      .then(setWallet)
      .finally(() => setLoading(false));
  }, []);

  const handleSocketMessage = useCallback((msg) => {
    setLiveEvents((prev) => [
      { ...msg, receivedAt: new Date().toLocaleTimeString(), id: Math.random() },
      ...prev
    ].slice(0, 10));

    if (msg.event === 'BALANCE_UPDATED' || msg.event === 'PAYMENT_SETTLED') {
      setWallet((prev) => (prev ? { ...prev, balance: msg.balance ?? prev.balance } : prev));
      setFlash(true);
      setTimeout(() => setFlash(false), 900);
    }
    if (msg.event === 'WALLET_FROZEN' || msg.event === 'WALLET_UNFROZEN') {
      setWallet((prev) => (prev ? { ...prev, status: msg.event === 'WALLET_FROZEN' ? 'FROZEN' : 'ACTIVE' } : prev));
    }
  }, []);

  const connected = useWalletSocket(wallet?.walletId, handleSocketMessage);

  if (loading) {
    return (
      <div className="page-container" style={{ textAlign: 'center', paddingTop: 80 }}>
        <div style={{ fontSize: 32, animation: 'pulseDot 1s infinite' }}>⚡</div>
        <p style={{ color: '#94a3b8', marginTop: 12 }}>Syncing encrypted wallet...</p>
      </div>
    );
  }

  if (!wallet) {
    return (
      <div className="page-container">
        <div className="card error-banner">Could not load wallet. Is the backend server running?</div>
      </div>
    );
  }

  const quotaTotal = Number(wallet.offlineQuota || 500);
  const quotaSpent = Number(wallet.offlineSpent || 0);
  const quotaPercent = quotaTotal > 0 ? Math.min(100, Math.round((quotaSpent / quotaTotal) * 100)) : 0;

  return (
    <div className="page-container">
      <div className="page-header">
        <h1>Wallet Dashboard</h1>
        <p>Real-time balance, offline safety quota & live mesh activity</p>
      </div>

      {/* Holographic Fintech Card */}
      <div className={`balance-card ${flash ? 'flash' : ''} ${wallet.status === 'FROZEN' ? 'frozen' : ''}`}>
        <div className="balance-top-row">
          <div className="balance-label">Total Available Balance</div>
          <div className="balance-chip-icon">
            <svg width="34" height="26" viewBox="0 0 34 26" fill="none">
              <rect width="34" height="26" rx="4" fill="#fbbf24" fillOpacity="0.25" stroke="#fbbf24" strokeWidth="1.2"/>
              <path d="M0 13H34M11 0V26M23 0V26" stroke="#fbbf24" strokeOpacity="0.6"/>
            </svg>
            <span style={{ fontSize: 18, color: '#94a3b8' }}>📶</span>
          </div>
        </div>

        <div className="balance-amount">₹{Number(wallet.balance).toLocaleString('en-IN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })}</div>

        <div className="balance-meta-grid">
          <div className="meta-item">
            <span className="meta-label">Account Status</span>
            <span className="meta-val" style={{ color: wallet.status === 'ACTIVE' ? '#34d399' : '#f87171' }}>
              ● {wallet.status}
            </span>
          </div>
          <div className="meta-item">
            <span className="meta-label">Daily Limit</span>
            <span className="meta-val">₹{Number(wallet.dailyLimit).toFixed(2)}</span>
          </div>
          <div className="meta-item">
            <span className="meta-label">Spent Today</span>
            <span className="meta-val">₹{Number(wallet.spentToday).toFixed(2)}</span>
          </div>
        </div>

        {/* Offline Safety Quota Bar */}
        <div className="quota-bar-wrap">
          <div className="quota-bar-header">
            <span>🛡️ Offline Quota (UPI Lite X Escrow)</span>
            <span>₹{quotaSpent.toFixed(2)} / ₹{quotaTotal.toFixed(2)} spent</span>
          </div>
          <div className="quota-track">
            <div className="quota-fill" style={{ width: `${100 - quotaPercent}%` }}></div>
          </div>
        </div>

        <div className={`ws-indicator ${connected ? 'live' : ''}`}>
          <div className="ws-dot"></div>
          <span>{connected ? 'LIVE WEBSOCKET' : 'CONNECTING...'}</span>
        </div>
      </div>

      {/* Quick Action Grid */}
      <div className="action-grid">
        <Link to="/pay" className="action-card">
          <div className="action-icon">💸</div>
          <div className="action-content">
            <h3>Send Money</h3>
            <p>Instant UPI settlement</p>
          </div>
        </Link>
        <Link to="/qr" className="action-card">
          <div className="action-icon">📷</div>
          <div className="action-content">
            <h3>QR Pay & Scan</h3>
            <p>Offline QR scanner</p>
          </div>
        </Link>
        <Link to="/offline" className="action-card">
          <div className="action-icon">📶</div>
          <div className="action-content">
            <h3>BLE Mesh Hub</h3>
            <p>Peer-to-peer gossip</p>
          </div>
        </Link>
        <Link to="/contacts" className="action-card">
          <div className="action-icon">👥</div>
          <div className="action-content">
            <h3>Contacts</h3>
            <p>Favorite recipients</p>
          </div>
        </Link>
      </div>

      {/* Live Event Stream */}
      <div className="card">
        <h2>
          <span>⚡</span>
          <span>Live Wallet Stream</span>
        </h2>
        {liveEvents.length === 0 ? (
          <p style={{ color: '#64748b', fontSize: 13, padding: '16px 0' }}>
            No live events received yet. Try sending money or flushing an offline packet to see instant push updates!
          </p>
        ) : (
          <ul className="event-list">
            {liveEvents.map((e) => (
              <li key={e.id} className="event-item">
                <div className="event-left">
                  <div className="event-icon-circle">
                    {e.event === 'BALANCE_UPDATED' || e.event === 'PAYMENT_SETTLED' ? '💰' : '🔔'}
                  </div>
                  <div>
                    <div className="event-name">{e.event.replace(/_/g, ' ')}</div>
                    <div className="event-time">{e.receivedAt}</div>
                  </div>
                </div>
                {e.balance !== undefined && (
                  <div className="event-balance-tag">
                    ₹{Number(e.balance).toFixed(2)}
                  </div>
                )}
              </li>
            ))}
          </ul>
        )}
      </div>
    </div>
  );
}
