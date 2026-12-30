import { useState } from 'react';
import * as adminApi from '../api/admin';

const TABS = ['Wallets', 'Transactions', 'Fraud', 'Audit', 'Reconciliation', 'Analytics'];

export default function AdminPage() {
  const [tab, setTab] = useState('Wallets');

  return (
    <div className="page-container">
      <h1>Admin Dashboard</h1>
      <div className="tab-bar">
        {TABS.map((t) => (
          <button key={t} className={tab === t ? 'active' : ''} onClick={() => setTab(t)}>{t}</button>
        ))}
      </div>

      {tab === 'Wallets' && <WalletsTab />}
      {tab === 'Transactions' && <TransactionsTab />}
      {tab === 'Fraud' && <FraudTab />}
      {tab === 'Audit' && <AuditTab />}
      {tab === 'Reconciliation' && <ReconciliationTab />}
      {tab === 'Analytics' && <AnalyticsTab />}
    </div>
  );
}

function WalletsTab() {
  const [email, setEmail] = useState('');
  const [result, setResult] = useState(null);
  const [error, setError] = useState('');

  async function run(action) {
    setError('');
    setResult(null);
    try {
      const res = await action(email);
      setResult(res);
    } catch (err) {
      setError(err.response?.data?.message || 'Action failed');
    }
  }

  return (
    <div className="card">
      <h2>Wallet &amp; Account Actions</h2>
      <input type="email" placeholder="user email" value={email} onChange={(e) => setEmail(e.target.value)} />
      <div className="button-row">
        <button onClick={() => run(adminApi.freezeWallet)}>Freeze Wallet</button>
        <button onClick={() => run(adminApi.unfreezeWallet)}>Unfreeze Wallet</button>
        <button className="danger" onClick={() => run(adminApi.blacklistUser)}>Blacklist User</button>
      </div>
      {error && <div className="error-banner">{error}</div>}
      {result && <pre className="result-box">{JSON.stringify(result, null, 2)}</pre>}
    </div>
  );
}

function TransactionsTab() {
  const [status, setStatus] = useState('');
  const [transactions, setTransactions] = useState([]);
  const [reverseId, setReverseId] = useState('');
  const [message, setMessage] = useState('');

  async function search() {
    const results = await adminApi.searchTransactions(status);
    setTransactions(results);
  }

  async function reverse() {
    setMessage('');
    try {
      await adminApi.reverseTransaction(reverseId);
      setMessage('Reversed successfully');
      search();
    } catch (err) {
      setMessage(err.response?.data?.message || 'Reverse failed');
    }
  }

  return (
    <div className="card">
      <h2>Transaction Search</h2>
      <div className="inline-form">
        <select value={status} onChange={(e) => setStatus(e.target.value)}>
          <option value="">All statuses</option>
          <option value="SUCCESS">SUCCESS</option>
          <option value="FAILED">FAILED</option>
          <option value="REVERSED">REVERSED</option>
          <option value="EXPIRED">EXPIRED</option>
        </select>
        <button onClick={search}>Search</button>
      </div>

      <table className="data-table">
        <thead><tr><th>ID</th><th>Status</th><th>Amount</th><th>Created</th></tr></thead>
        <tbody>
          {transactions.map((t) => (
            <tr key={t.id}><td>{t.id.slice(0, 8)}...</td><td>{t.status}</td><td>₹{t.amount}</td><td>{t.createdAt}</td></tr>
          ))}
        </tbody>
      </table>

      <h3>Reverse a Transaction</h3>
      <div className="inline-form">
        <input placeholder="transaction ID" value={reverseId} onChange={(e) => setReverseId(e.target.value)} />
        <button onClick={reverse}>Reverse</button>
      </div>
      {message && <div className="info-banner">{message}</div>}
    </div>
  );
}

function FraudTab() {
  const [alerts, setAlerts] = useState([]);

  async function load() {
    setAlerts(await adminApi.getFraudAlerts());
  }

  return (
    <div className="card">
      <h2>Fraud Alerts</h2>
      <button onClick={load}>Refresh</button>
      <table className="data-table">
        <thead><tr><th>Wallet</th><th>Rules</th><th>Score</th><th>Detected</th></tr></thead>
        <tbody>
          {alerts.map((a) => (
            <tr key={a.id}><td>{a.walletId.slice(0, 8)}...</td><td>{a.ruleTriggered}</td><td>{a.riskScore}</td><td>{a.createdAt}</td></tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}

function AuditTab() {
  const [logs, setLogs] = useState([]);

  async function load() {
    setLogs(await adminApi.getAuditLogs());
  }

  return (
    <div className="card">
      <h2>Audit Trail</h2>
      <button onClick={load}>Refresh</button>
      <table className="data-table">
        <thead><tr><th>Action</th><th>Entity</th><th>Metadata</th><th>When</th></tr></thead>
        <tbody>
          {logs.map((l) => (
            <tr key={l.id}><td>{l.action}</td><td>{l.entityType}:{l.entityId.slice(0, 8)}...</td><td>{l.metadata}</td><td>{l.occurredAt}</td></tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}

function ReconciliationTab() {
  const [summary, setSummary] = useState(null);
  const [issues, setIssues] = useState([]);

  async function run() {
    setSummary(await adminApi.runReconciliation());
    setIssues(await adminApi.getReconciliationIssues());
  }

  return (
    <div className="card">
      <h2>Reconciliation</h2>
      <button onClick={run}>Run Now</button>
      {summary && (
        <p>Checked {summary.walletsChecked} wallets, found {summary.discrepanciesFound} discrepancies.</p>
      )}
      {issues.length > 0 && (
        <table className="data-table">
          <thead><tr><th>Wallet</th><th>Expected</th><th>Actual</th><th>Diff</th></tr></thead>
          <tbody>
            {issues.map((i) => (
              <tr key={i.id}><td>{i.walletId.slice(0, 8)}...</td><td>₹{i.expectedBalance}</td><td>₹{i.actualBalance}</td><td>₹{i.discrepancy}</td></tr>
            ))}
          </tbody>
        </table>
      )}
    </div>
  );
}

function AnalyticsTab() {
  const [dailyVolume, setDailyVolume] = useState([]);
  const [topUsers, setTopUsers] = useState([]);
  const [successRate, setSuccessRate] = useState(null);
  const [avgPayment, setAvgPayment] = useState(null);
  const [peakHour, setPeakHour] = useState(null);

  async function load() {
    setDailyVolume(await adminApi.getDailyVolume());
    setTopUsers(await adminApi.getTopUsers());
    setSuccessRate(await adminApi.getSuccessRate());
    setAvgPayment(await adminApi.getAveragePayment());
    setPeakHour(await adminApi.getPeakHour());
  }

  return (
    <div className="card">
      <h2>Analytics</h2>
      <button onClick={load}>Load</button>

      {successRate && (
        <div className="stat-row">
          <div className="stat">Success Rate: <strong>{successRate.successRatePercent}%</strong></div>
          <div className="stat">Completed: {successRate.completedCount}</div>
          <div className="stat">Failed: {successRate.failedCount}</div>
        </div>
      )}
      {avgPayment && <p>Average payment: ₹{Number(avgPayment.averageAmount).toFixed(2)}</p>}
      {peakHour && peakHour.hourOfDay >= 0 && (
        <p>Peak hour: {peakHour.hourOfDay}:00 ({peakHour.transactionCount} transactions)</p>
      )}

      {topUsers.length > 0 && (
        <>
          <h3>Top Senders</h3>
          <table className="data-table">
            <thead><tr><th>Email</th><th>Total Sent</th></tr></thead>
            <tbody>
              {topUsers.map((u, i) => <tr key={i}><td>{u.email}</td><td>₹{u.totalSent}</td></tr>)}
            </tbody>
          </table>
        </>
      )}

      {dailyVolume.length > 0 && (
        <>
          <h3>Daily Volume</h3>
          <table className="data-table">
            <thead><tr><th>Date</th><th>Count</th><th>Total</th></tr></thead>
            <tbody>
              {dailyVolume.map((d, i) => <tr key={i}><td>{d.date}</td><td>{d.transactionCount}</td><td>₹{d.totalAmount}</td></tr>)}
            </tbody>
          </table>
        </>
      )}
    </div>
  );
}
