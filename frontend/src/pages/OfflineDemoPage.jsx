import { useEffect, useRef, useState } from 'react';
import { demoSendOffline, meshState, meshGossip, meshFlush, meshReset } from '../api/offline';

function computeDevicePositions(count, radius, centerX, centerY) {
  const positions = [];
  for (let i = 0; i < count; i++) {
    const angle = (2 * Math.PI * i) / count - Math.PI / 2;
    positions.push({
      x: centerX + radius * Math.cos(angle),
      y: centerY + radius * Math.sin(angle)
    });
  }
  return positions;
}

export default function OfflineDemoPage() {
  const [senderVpa, setSenderVpa] = useState('alice@demo');
  const [receiverVpa, setReceiverVpa] = useState('bob@demo');
  const [amount, setAmount] = useState('100');
  const [devices, setDevices] = useState([]);
  const [log, setLog] = useState([]);
  const [busy, setBusy] = useState(false);
  const [pulses, setPulses] = useState({});
  const [flyingDots, setFlyingDots] = useState([]);
  const [outcomeBadges, setOutcomeBadges] = useState([]);
  const prevDevicesRef = useRef([]);

  const WIDTH = 640;
  const HEIGHT = 420;
  const CENTER = { x: WIDTH / 2, y: HEIGHT / 2 - 20 };
  const RADIUS = 150;
  const BACKEND_POS = { x: WIDTH / 2, y: HEIGHT - 30 };

  function addLog(text) {
    setLog((prev) => [`[${new Date().toLocaleTimeString()}] ${text}`, ...prev].slice(0, 30));
  }

  function pulseDevice(deviceId, kind = 'receive') {
    const key = `${deviceId}-${Date.now()}-${Math.random()}`;
    setPulses((prev) => ({ ...prev, [key]: { deviceId, kind } }));
    setTimeout(() => {
      setPulses((prev) => {
        const next = { ...prev };
        delete next[key];
        return next;
      });
    }, 900);
  }

  function flyDot(fromPos, toPos, color, onDone) {
    const id = `${Date.now()}-${Math.random()}`;
    setFlyingDots((prev) => [...prev, { id, from: fromPos, to: toPos, color }]);
    setTimeout(() => {
      setFlyingDots((prev) => prev.filter((d) => d.id !== id));
      if (onDone) onDone();
    }, 900);
  }

  function showOutcomeBadge(text, color) {
    const id = `${Date.now()}-${Math.random()}`;
    setOutcomeBadges((prev) => [...prev, { id, text, color }]);
    setTimeout(() => {
      setOutcomeBadges((prev) => prev.filter((b) => b.id !== id));
    }, 2200);
  }

  async function refreshState({ animateDiff } = {}) {
    const state = await meshState();
    const newDevices = state.devices;
    const positions = computeDevicePositions(newDevices.length, RADIUS, CENTER.x, CENTER.y);
    const withPositions = newDevices.map((d, i) => ({ ...d, pos: positions[i] }));

    if (animateDiff && prevDevicesRef.current.length === newDevices.length) {
      withPositions.forEach((d, i) => {
        const prev = prevDevicesRef.current[i];
        if (prev && d.packetCount > prev.packetCount) {
          pulseDevice(d.deviceId, 'receive');
        }
      });
    }

    prevDevicesRef.current = withPositions;
    setDevices(withPositions);
    return withPositions;
  }

  useEffect(() => {
    refreshState();
  }, []);

  async function handleInject(e) {
    e.preventDefault();
    setBusy(true);
    try {
      const res = await demoSendOffline(senderVpa, receiverVpa, Number(amount), 5, 'phone-alice');
      const sealInfo = res.recipientSeal ? ` [Seal: ${res.recipientSeal.slice(0, 8)}...]` : '';
      addLog(`Packet ${res.packetId.slice(0, 8)}... with Recipient Seal${sealInfo} injected at ${res.injectedAt} (TTL ${res.ttl})`);
      const updated = await refreshState();
      const target = updated.find((d) => d.deviceId === res.injectedAt);
      if (target) pulseDevice(target.deviceId, 'inject');
    } catch (err) {
      addLog(`Error: ${err.response?.data?.message || err.message}`);
    } finally {
      setBusy(false);
    }
  }

  async function handleGossip() {
    setBusy(true);
    try {
      const res = await meshGossip();
      addLog(`Gossip round: ${res.transfers} packet transfer(s)`);
      await refreshState({ animateDiff: true });
    } finally {
      setBusy(false);
    }
  }

  async function handleFlush() {
    setBusy(true);
    try {
      const bridgeDevices = devices.filter((d) => d.hasInternet && d.packetCount > 0);
      bridgeDevices.forEach((d) => {
        flyDot(d.pos, BACKEND_POS, '#4f46e5');
      });

      const res = await meshFlush();
      addLog(`${res.uploadsAttempted} bridge upload(s) attempted:`);

      setTimeout(() => {
        res.results.forEach((r, i) => {
          setTimeout(() => {
            addLog(`  ${r.bridgeNode} → packet ${r.packetId} → ${r.outcome}${r.reason ? ` (${r.reason})` : ''}`);
            const color =
              r.outcome === 'SETTLED' ? '#16a34a' :
              r.outcome === 'DUPLICATE_DROPPED' ? '#d97706' :
              r.outcome === 'REJECTED' ? '#dc2626' : '#6b7280';
            showOutcomeBadge(r.outcome, color);
          }, i * 250);
        });
      }, 700);

      setTimeout(() => refreshState(), 900);
    } finally {
      setBusy(false);
    }
  }

  async function handleReset() {
    setBusy(true);
    try {
      await meshReset();
      addLog('Mesh cleared');
      setOutcomeBadges([]);
      setFlyingDots([]);
      await refreshState();
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="page-container">
      <h1>Offline Payment Demo</h1>
      <p className="muted">
        Simulates a Bluetooth mesh: an encrypted payment packet hops between devices that have no
        internet, until a bridge device gets connectivity and uploads it to the backend for settlement.
      </p>

      <form className="card" onSubmit={handleInject}>
        <h2>1. Compose &amp; inject an offline payment</h2>
        <div className="inline-form">
          <input value={senderVpa} onChange={(e) => setSenderVpa(e.target.value)} placeholder="sender VPA" />
          <span>→</span>
          <input value={receiverVpa} onChange={(e) => setReceiverVpa(e.target.value)} placeholder="receiver VPA" />
          <input type="number" step="0.01" value={amount} onChange={(e) => setAmount(e.target.value)} placeholder="amount" />
          <button type="submit" disabled={busy}>Inject Packet</button>
        </div>
      </form>

      <div className="card">
        <h2>2. Gossip &amp; settle</h2>
        <div className="button-row">
          <button onClick={handleGossip} disabled={busy}>Run Gossip Round</button>
          <button onClick={handleFlush} disabled={busy}>Bridge Uploads to Backend</button>
          <button onClick={handleReset} disabled={busy} className="danger">Reset Mesh</button>
        </div>
      </div>

      <div className="card">
        <h2>Mesh Network</h2>
        <div className="mesh-canvas" style={{ width: WIDTH, height: HEIGHT }}>
          <svg width={WIDTH} height={HEIGHT} className="mesh-svg">
            {devices.map((d) =>
              d.hasInternet ? (
                <line
                  key={`line-${d.deviceId}`}
                  x1={d.pos.x} y1={d.pos.y}
                  x2={BACKEND_POS.x} y2={BACKEND_POS.y}
                  className="mesh-link-bridge"
                />
              ) : null
            )}
            {devices.map((a, i) =>
              devices.slice(i + 1).map((b) => (
                <line
                  key={`link-${a.deviceId}-${b.deviceId}`}
                  x1={a.pos.x} y1={a.pos.y} x2={b.pos.x} y2={b.pos.y}
                  className="mesh-link-faint"
                />
              ))
            )}
            {flyingDots.map((dot) => (
              <circle
                key={dot.id}
                r="7"
                fill={dot.color}
                className="mesh-flying-dot"
                style={{
                  '--from-x': `${dot.from.x}px`, '--from-y': `${dot.from.y}px`,
                  '--to-x': `${dot.to.x}px`, '--to-y': `${dot.to.y}px`
                }}
              />
            ))}
          </svg>

          <div
            className="mesh-node backend-node"
            style={{ left: BACKEND_POS.x - 45, top: BACKEND_POS.y - 30 }}
          >
            <div className="mesh-node-icon" style={{ display: 'flex', justifyContent: 'center' }}>
              <svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
                <rect x="2" y="2" width="20" height="8" rx="2" ry="2"></rect>
                <rect x="2" y="14" width="20" height="8" rx="2" ry="2"></rect>
                <line x1="6" y1="6" x2="6.01" y2="6"></line>
                <line x1="6" y1="18" x2="6.01" y2="18"></line>
              </svg>
            </div>
            <div className="mesh-node-label">Backend</div>
            <div className="outcome-badge-stack">
              {outcomeBadges.map((b) => (
                <div key={b.id} className="outcome-badge" style={{ background: b.color }}>{b.text}</div>
              ))}
            </div>
          </div>

          {devices.map((d) => {
            const activePulses = Object.values(pulses).filter((p) => p.deviceId === d.deviceId);
            return (
              <div
                key={d.deviceId}
                className={`mesh-node device-node ${d.hasInternet ? 'bridge' : ''}`}
                style={{ left: d.pos.x - 45, top: d.pos.y - 35 }}
              >
                {activePulses.map((p, idx) => (
                  <div key={idx} className={`pulse-ring ${p.kind === 'inject' ? 'pulse-inject' : 'pulse-receive'}`} />
                ))}
                <div className="mesh-node-icon" style={{ display: 'flex', justifyContent: 'center' }}>
                  <svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke={d.hasInternet ? 'var(--gpay-green)' : '#5f6368'} strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
                    <rect x="5" y="2" width="14" height="20" rx="2" ry="2"></rect>
                    <line x1="12" y1="18" x2="12.01" y2="18"></line>
                  </svg>
                </div>
                <div className="mesh-node-label">{d.deviceId.replace('phone-', '')}</div>
                {d.packetCount > 0 && <div className="packet-count-badge">{d.packetCount}</div>}
              </div>
            );
          })}
        </div>
        <div className="mesh-legend">
          <span><span className="legend-dot bridge-dot" /> Has internet (bridge)</span>
          <span><span className="legend-dot offline-dot" /> Offline device</span>
        </div>
      </div>

      <div className="card">
        <h2>Activity Log</h2>
        <div className="log-box">
          {log.length === 0 && <p className="muted">No activity yet.</p>}
          {log.map((line, i) => <div key={i} className="log-line">{line}</div>)}
        </div>
      </div>
    </div>
  );
}
