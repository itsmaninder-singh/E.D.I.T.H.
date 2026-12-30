import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { getMyWallet, replenishQuota } from '../api/wallet';
import { listTransactions } from '../api/payments';
import { useWalletSocket } from '../hooks/useWalletSocket';

export default function DashboardPage() {
  const [wallet, setWallet] = useState(null);
  const [loading, setLoading] = useState(true);
  const [liveEvents, setLiveEvents] = useState([]);
  const [recentTxns, setRecentTxns] = useState([]);
  const [flash, setFlash] = useState(false);
  const [replenishing, setReplenishing] = useState(false);
  const [notice, setNotice] = useState(null);

  async function handleReplenishQuota() {
    setReplenishing(true);
    setNotice(null);
    try {
      const updated = await replenishQuota();
      setWallet(updated);
      setFlash(true);
      setNotice({ type: 'success', text: 'Offline safety quota synced and refilled.' });
      setTimeout(() => setFlash(false), 800);
    } catch (err) {
      setNotice({ type: 'error', text: 'Could not refill offline quota: ' + (err.response?.data?.message || err.message) });
    } finally {
      setReplenishing(false);
    }
  }

  const refreshRecentTxns = useCallback(() => {
    listTransactions()
      .then((rows) => setRecentTxns(rows.slice(0, 5)))
      .catch(() => {});
  }, []);

  useEffect(() => {
    getMyWallet()
      .then((w) => {
        setWallet(w);
        refreshRecentTxns();
      })
      .catch((err) => {
        setNotice({
          type: 'error',
          text: err.response?.data?.message || 'Unable to load wallet. Please sign in again or check the server.'
        });
      })
      .finally(() => setLoading(false));
  }, [refreshRecentTxns]);

  const handleSocketMessage = useCallback((msg) => {
    setLiveEvents((prev) => [
      { ...msg, receivedAt: new Date().toLocaleTimeString(), id: Math.random() },
      ...prev
    ].slice(0, 10));

    if (msg.event === 'BALANCE_UPDATED' || msg.event === 'PAYMENT_SETTLED') {
      setWallet((prev) => (prev ? { ...prev, balance: msg.balance ?? prev.balance } : prev));
      refreshRecentTxns();
      setFlash(true);
      setTimeout(() => setFlash(false), 900);
    }
    if (msg.event === 'WALLET_FROZEN' || msg.event === 'WALLET_UNFROZEN') {
      setWallet((prev) => (prev ? { ...prev, status: msg.event === 'WALLET_FROZEN' ? 'FROZEN' : 'ACTIVE' } : prev));
    }
  }, [refreshRecentTxns]);

  const connected = useWalletSocket(wallet?.walletId, handleSocketMessage);

  if (loading) {
    return (
      <div className="page-container" style={{ textAlign: 'center', paddingTop: 80 }}>
        <div className="ws-dot" style={{ width: 24, height: 24, margin: '0 auto', backgroundColor: 'var(--gpay-blue)' }}></div>
        <p style={{ color: '#5f6368', marginTop: 14, fontWeight: 600 }}>Loading wallet data...</p>
      </div>
    );
  }

  if (!wallet) {
    return (
      <div className="page-container">
        <div className="card error-banner">
          {notice?.text || 'Unable to load wallet. Please sign in again or check the server.'}
        </div>
      </div>
    );
  }

  const quotaTotal = Number(wallet.offlineQuota ?? 0);
  const quotaSpent = Number(wallet.offlineSpent ?? 0);
  const quotaPercent = quotaTotal > 0 ? Math.min(100, Math.round((quotaSpent / quotaTotal) * 100)) : 0;

  return (
    <div className="page-container">
      <div className="page-header">
        <h1>Wallet Dashboard</h1>
        <p>Real-time balance, offline safety quota & live mesh activity</p>
      </div>

      <div className={`balance-card ${flash ? 'flash' : ''} ${wallet.status === 'FROZEN' ? 'frozen' : ''}`}>
        <div className="balance-top-row">
          <div className="balance-label">Total Available Balance</div>
          <div className="balance-chip-icon">
            <div className={`ws-indicator ${connected ? 'live' : ''}`}>
              <div className="ws-dot"></div>
              <span>{connected ? 'LIVE WEBSOCKET' : 'CONNECTING...'}</span>
            </div>
            <svg width="30" height="22" viewBox="0 0 34 26" fill="none">
              <rect width="34" height="26" rx="4" fill="#ffffff" fillOpacity="0.22" stroke="#ffffff" strokeWidth="1.2"/>
              <path d="M0 13H34M11 0V26M23 0V26" stroke="#ffffff" strokeOpacity="0.55"/>
            </svg>
          </div>
        </div>

        <div className="balance-amount">₹{Number(wallet.balance).toLocaleString('en-IN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })}</div>

        <div className="balance-meta-grid">
          <div className="meta-item">
            <span className="meta-label">Account Status</span>
            <span className="meta-val" style={{ color: wallet.status === 'ACTIVE' ? '#ffffff' : '#fca5a5' }}>
              {wallet.status}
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

        <div className="quota-bar-wrap">
          <div className="quota-bar-header">
            <span>Offline Safety Quota (UPI Lite X)</span>
            <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
              <span>₹{quotaSpent.toFixed(2)} / ₹{quotaTotal.toFixed(2)} spent</span>
              {quotaSpent > 0 && (
                <button
                  type="button"
                  onClick={handleReplenishQuota}
                  disabled={replenishing}
                  style={{
                    margin: 0,
                    padding: '3px 10px',
                    fontSize: 11,
                    background: 'rgba(255, 255, 255, 0.25)',
                    color: '#ffffff',
                    border: '1px solid rgba(255, 255, 255, 0.4)',
                    boxShadow: 'none',
                    fontWeight: 700
                  }}
                >
                  {replenishing ? 'Syncing...' : 'Sync & Refill'}
                </button>
              )}
            </div>
          </div>
          <div className="quota-track">
            <div className="quota-fill" style={{ width: `${100 - quotaPercent}%` }}></div>
          </div>
        </div>
      </div>

      {notice && (
        <div className={notice.type === 'error' ? 'error-banner' : 'success-banner'} style={{ marginBottom: 20 }}>
          {notice.text}
        </div>
      )}

      <div className="action-grid">
        <Link to="/pay" className="action-card">
          <div className="action-icon">
            <svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
              <line x1="22" y1="2" x2="11" y2="13"></line>
              <polygon points="22 2 15 22 11 13 2 9 22 2"></polygon>
            </svg>
          </div>
          <div className="action-content">
            <h3>Send Money</h3>
            <p>Instant UPI settlement</p>
          </div>
        </Link>
        <Link to="/qr" className="action-card">
          <div className="action-icon">
            <svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
              <rect x="3" y="3" width="7" height="7"></rect>
              <rect x="14" y="3" width="7" height="7"></rect>
              <rect x="14" y="14" width="7" height="7"></rect>
              <rect x="3" y="14" width="7" height="7"></rect>
            </svg>
          </div>
          <div className="action-content">
            <h3>QR Pay & Scan</h3>
            <p>Offline QR scanner</p>
          </div>
        </Link>
        <Link to="/offline" className="action-card">
          <div className="action-icon">
            <svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
              <polygon points="13 2 3 14 12 14 11 22 21 10 12 10 13 2"></polygon>
            </svg>
          </div>
          <div className="action-content">
            <h3>BLE Mesh Hub</h3>
            <p>Peer-to-peer gossip</p>
          </div>
        </Link>
        <Link to="/contacts" className="action-card">
          <div className="action-icon">
            <svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
              <path d="M17 21v-2a4 4 0 0 0-4-4H5a4 4 0 0 0-4 4v2"></path>
              <circle cx="9" cy="7" r="4"></circle>
              <path d="M23 21v-2a4 4 0 0 0-3-3.87"></path>
              <path d="M16 3.13a4 4 0 0 1 0 7.75"></path>
            </svg>
          </div>
          <div className="action-content">
            <h3>Contacts</h3>
            <p>Favorite recipients</p>
          </div>
        </Link>
      </div>

      <div className="card">
        <div className="mesh-header-row" style={{ marginBottom: 8 }}>
          <h2 style={{ marginBottom: 0 }}>Recent Transactions</h2>
          <Link to="/history" style={{ fontSize: 13.5, fontWeight: 700, color: 'var(--gpay-blue)', textDecoration: 'none' }}>
            View all →
          </Link>
        </div>
        {recentTxns.length === 0 ? (
          <p style={{ color: 'var(--text-secondary)', fontSize: 13.5, padding: '12px 0', fontWeight: 500 }}>
            No transactions recorded yet. Send an online, QR, or mesh payment to see it here.
          </p>
        ) : (
          <ul className="txn-list">
            {recentTxns.map((t) => {
              const isSent = t.direction === 'SENT';
              const statusClass =
                t.status === 'SUCCESS' ? 'success' :
                t.status === 'FAILED' ? 'failed' :
                t.status === 'REVERSED' ? 'reversed' : 'neutral';

              return (
                <li key={t.id} className="txn-row">
                  <div className="txn-left">
                    <div className={`txn-icon ${isSent ? 'sent' : 'received'}`}>
                      <svg width="17" height="17" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.4" strokeLinecap="round" strokeLinejoin="round">
                        {isSent ? (
                          <>
                            <line x1="7" y1="17" x2="17" y2="7"></line>
                            <polyline points="7 7 17 7 17 17"></polyline>
                          </>
                        ) : (
                          <>
                            <line x1="17" y1="7" x2="7" y2="17"></line>
                            <polyline points="17 17 7 17 7 7"></polyline>
                          </>
                        )}
                      </svg>
                    </div>
                    <div>
                      <div className="txn-title">
                        {isSent ? `Paid to ${t.counterpartyVpa}` : `Received from ${t.counterpartyVpa}`}
                      </div>
                      <div className="txn-meta">
                        <span>{new Date(t.settledAt || t.createdAt).toLocaleString('en-IN', { day: '2-digit', month: 'short', hour: '2-digit', minute: '2-digit' })}</span>
                        <span>·</span>
                        <span className="txn-id">{t.id.slice(0, 8)}</span>
                      </div>
                    </div>
                  </div>
                  <div className="txn-right">
                    <div className={`txn-amount ${isSent ? 'sent' : 'received'}`}>
                      {isSent ? '-' : '+'}₹{Number(t.amount).toLocaleString('en-IN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })}
                    </div>
                    <span className={`status-badge ${statusClass}`}>{t.status}</span>
                  </div>
                </li>
              );
            })}
          </ul>
        )}
      </div>

      <div className="card">
        <h2>Live Activity Feed</h2>
        {liveEvents.length === 0 ? (
          <p style={{ color: '#5f6368', fontSize: 13.5, padding: '16px 0', fontWeight: 500 }}>
            No live events received yet. Real-time notifications appear here as payments settle.
          </p>
        ) : (
          <ul className="event-list">
            {liveEvents.map((e) => (
              <li key={e.id} className="event-item">
                <div className="event-left">
                  <div className="event-icon-circle">
                    <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
                      {e.event === 'BALANCE_UPDATED' || e.event === 'PAYMENT_SETTLED' ? (
                        <>
                          <line x1="12" y1="19" x2="12" y2="5"></line>
                          <polyline points="5 12 12 5 19 12"></polyline>
                        </>
                      ) : (
                        <>
                          <circle cx="12" cy="12" r="10"></circle>
                          <line x1="12" y1="8" x2="12" y2="12"></line>
                          <line x1="12" y1="16" x2="12.01" y2="16"></line>
                        </>
                      )}
                    </svg>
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
