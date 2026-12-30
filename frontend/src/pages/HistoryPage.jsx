import { useEffect, useMemo, useState } from 'react';
import { exportTransactionsCsv, listTransactions } from '../api/payments';

const FILTERS = ['ALL', 'SENT', 'RECEIVED', 'SUCCESS', 'FAILED'];

function formatDate(iso) {
  if (!iso) return '-';
  try {
    return new Date(iso).toLocaleString('en-IN', {
      day: '2-digit',
      month: 'short',
      year: 'numeric',
      hour: '2-digit',
      minute: '2-digit'
    });
  } catch {
    return iso;
  }
}

export default function HistoryPage() {
  const [transactions, setTransactions] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [filter, setFilter] = useState('ALL');
  const [query, setQuery] = useState('');
  const [exporting, setExporting] = useState(false);

  function load() {
    setLoading(true);
    setError('');
    listTransactions()
      .then(setTransactions)
      .catch((err) => setError(err.response?.data?.message || 'Unable to load transaction history.'))
      .finally(() => setLoading(false));
  }

  useEffect(() => {
    load();
  }, []);

  async function handleExport() {
    setExporting(true);
    setError('');
    try {
      const blob = await exportTransactionsCsv();
      const url = window.URL.createObjectURL(blob);
      const a = document.createElement('a');
      a.href = url;
      a.download = `transactions-${new Date().toISOString().slice(0, 10)}.csv`;
      a.click();
      window.URL.revokeObjectURL(url);
    } catch (err) {
      setError('Could not export CSV: ' + (err.response?.data?.message || err.message || 'Error'));
    } finally {
      setExporting(false);
    }
  }

  const stats = useMemo(() => {
    let totalSent = 0;
    let totalReceived = 0;
    let settled = 0;
    transactions.forEach((t) => {
      const amt = Number(t.amount || 0);
      if (t.status === 'SUCCESS') {
        settled++;
        if (t.direction === 'SENT') totalSent += amt;
        else totalReceived += amt;
      }
    });
    return { totalSent, totalReceived, settled, total: transactions.length };
  }, [transactions]);

  const filtered = useMemo(() => {
    const q = query.trim().toLowerCase();
    return transactions.filter((t) => {
      if (filter === 'SENT' || filter === 'RECEIVED') {
        if (t.direction !== filter) return false;
      } else if (filter !== 'ALL') {
        if (t.status !== filter) return false;
      }
      if (!q) return true;
      return (
        String(t.counterpartyVpa || '').toLowerCase().includes(q) ||
        String(t.id || '').toLowerCase().includes(q) ||
        String(t.status || '').toLowerCase().includes(q)
      );
    });
  }, [transactions, filter, query]);

  return (
    <div className="page-container">
      <div className="history-header-row">
        <div className="page-header" style={{ marginBottom: 0 }}>
          <h1>Transaction History</h1>
          <p>Complete ledger of your online, offline QR, and BLE mesh settlements</p>
        </div>
        <div className="button-row">
          <button type="button" className="secondary" onClick={load} disabled={loading}>
            Refresh
          </button>
          <button type="button" onClick={handleExport} disabled={exporting || transactions.length === 0}>
            {exporting ? 'Exporting...' : 'Export CSV'}
          </button>
        </div>
      </div>

      <div className="mesh-metrics-grid" style={{ marginTop: 20 }}>
        <div className="mesh-metric">
          <div className="mesh-metric-label">Total Sent</div>
          <div className="mesh-metric-value" style={{ color: 'var(--gpay-red)' }}>
            ₹{stats.totalSent.toLocaleString('en-IN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })}
          </div>
        </div>
        <div className="mesh-metric">
          <div className="mesh-metric-label">Total Received</div>
          <div className="mesh-metric-value" style={{ color: 'var(--gpay-green-dark)' }}>
            ₹{stats.totalReceived.toLocaleString('en-IN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })}
          </div>
        </div>
        <div className="mesh-metric">
          <div className="mesh-metric-label">Settled</div>
          <div className="mesh-metric-value">{stats.settled}</div>
        </div>
        <div className="mesh-metric">
          <div className="mesh-metric-label">Total Records</div>
          <div className="mesh-metric-value">{stats.total}</div>
        </div>
      </div>

      <div className="card" style={{ marginTop: 18 }}>
        <div className="history-toolbar">
          <div className="filter-chips">
            {FILTERS.map((f) => (
              <button
                type="button"
                key={f}
                className={`filter-chip ${filter === f ? 'active' : ''}`}
                onClick={() => setFilter(f)}
              >
                {f}
              </button>
            ))}
          </div>
          <input
            type="text"
            className="history-search"
            value={query}
            onChange={(e) => setQuery(e.target.value)}
            placeholder="Search by VPA or Txn ID..."
          />
        </div>

        {error && <div className="error-banner" style={{ marginBottom: 14 }}>{error}</div>}

        {loading ? (
          <p style={{ color: 'var(--text-secondary)', fontSize: 13.5, padding: '20px 0' }}>
            Loading transactions...
          </p>
        ) : filtered.length === 0 ? (
          <p style={{ color: 'var(--text-secondary)', fontSize: 13.5, padding: '20px 0' }}>
            No matching transactions found.
          </p>
        ) : (
          <ul className="txn-list">
            {filtered.map((t) => {
              const isSent = t.direction === 'SENT';
              const statusClass =
                t.status === 'SUCCESS' ? 'success' :
                t.status === 'FAILED' ? 'failed' :
                t.status === 'REVERSED' ? 'reversed' : 'neutral';

              return (
                <li key={t.id} className="txn-row">
                  <div className="txn-left">
                    <div className={`txn-icon ${isSent ? 'sent' : 'received'}`}>
                      <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.4" strokeLinecap="round" strokeLinejoin="round">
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
                        <span>{formatDate(t.settledAt || t.createdAt)}</span>
                        <span>·</span>
                        <span className="txn-id">{t.id.slice(0, 8)}</span>
                        {t.failureReason && (
                          <>
                            <span>·</span>
                            <span style={{ color: 'var(--gpay-red)' }}>{t.failureReason}</span>
                          </>
                        )}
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
    </div>
  );
}
