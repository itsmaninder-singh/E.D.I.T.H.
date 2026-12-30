import { useCallback, useEffect, useRef, useState } from 'react';
import { demoSendOffline, meshState, meshGossip, meshFlush, meshReset } from '../api/offline';
import { useMeshSocket } from '../hooks/useMeshSocket';

const WIDTH = 720;
const HEIGHT = 340;
const NODE_W = 108;
const NODE_H = 84;

const NODE_POSITIONS = {
  'phone-alice': { x: 90, y: 170 },
  'phone-stranger1': { x: 278, y: 76 },
  'phone-stranger2': { x: 278, y: 264 },
  'phone-bridge': { x: 468, y: 170 }
};

const BACKEND_POS = { x: 634, y: 170 };

const DEFAULT_LINKS = [
  { from: 'phone-alice', to: 'phone-stranger1' },
  { from: 'phone-alice', to: 'phone-stranger2' },
  { from: 'phone-stranger1', to: 'phone-stranger2' },
  { from: 'phone-stranger1', to: 'phone-bridge' },
  { from: 'phone-stranger2', to: 'phone-bridge' }
];

const STAGES = [
  { key: 'inject', label: '1. Seal & Inject' },
  { key: 'hop1', label: '2. BLE Relay Hop 1' },
  { key: 'hop2', label: '3. BLE Relay Hop 2' },
  { key: 'upload', label: '4. Bridge Upload' },
  { key: 'settled', label: '5. Bank Settlement' }
];

function edgeKey(a, b) {
  return a < b ? `${a}|${b}` : `${b}|${a}`;
}

function getDevicePos(deviceId, index, total) {
  if (NODE_POSITIONS[deviceId]) return NODE_POSITIONS[deviceId];
  const angle = (2 * Math.PI * index) / Math.max(1, total) - Math.PI / 2;
  return {
    x: 278 + 140 * Math.cos(angle),
    y: 170 + 105 * Math.sin(angle)
  };
}

function sleep(ms) {
  return new Promise((resolve) => setTimeout(resolve, ms));
}

export default function OfflineDemoPage() {
  const [senderVpa, setSenderVpa] = useState('alice@demo');
  const [receiverVpa, setReceiverVpa] = useState('bob@demo');
  const [amount, setAmount] = useState('100');
  const [devices, setDevices] = useState([]);
  const [links, setLinks] = useState(DEFAULT_LINKS);
  const [log, setLog] = useState([]);
  const [busy, setBusy] = useState(false);
  const [autoRunning, setAutoRunning] = useState(false);
  const [stageIndex, setStageIndex] = useState(-1);
  const [pulses, setPulses] = useState({});
  const [flyingDots, setFlyingDots] = useState([]);
  const [activeEdges, setActiveEdges] = useState({});
  const [bridgeActive, setBridgeActive] = useState(false);
  const [outcomeBadges, setOutcomeBadges] = useState([]);
  const [selectedDeviceId, setSelectedDeviceId] = useState('phone-alice');
  const [totalHops, setTotalHops] = useState(0);
  const [lastOutcome, setLastOutcome] = useState('READY');
  const [lastSeal, setLastSeal] = useState('');
  const localBusyRef = useRef(false);

  const addLog = useCallback((text) => {
    setLog((prev) => [`[${new Date().toLocaleTimeString()}] ${text}`, ...prev].slice(0, 40));
  }, []);

  const pulseDevice = useCallback((deviceId, kind = 'receive') => {
    const key = `${deviceId}-${Date.now()}-${Math.random()}`;
    setPulses((prev) => ({ ...prev, [key]: { deviceId, kind } }));
    setTimeout(() => {
      setPulses((prev) => {
        const next = { ...prev };
        delete next[key];
        return next;
      });
    }, 950);
  }, []);

  const highlightEdge = useCallback((fromId, toId) => {
    const key = edgeKey(fromId, toId);
    setActiveEdges((prev) => ({ ...prev, [key]: true }));
    setTimeout(() => {
      setActiveEdges((prev) => {
        const next = { ...prev };
        delete next[key];
        return next;
      });
    }, 1050);
  }, []);

  const flyDot = useCallback((fromPos, toPos, color, onDone) => {
    const id = `${Date.now()}-${Math.random()}`;
    setFlyingDots((prev) => [...prev, { id, from: fromPos, to: toPos, color }]);
    setTimeout(() => {
      setFlyingDots((prev) => prev.filter((d) => d.id !== id));
      if (onDone) onDone();
    }, 880);
  }, []);

  const showOutcomeBadge = useCallback((text, color) => {
    const id = `${Date.now()}-${Math.random()}`;
    setOutcomeBadges((prev) => [...prev, { id, text, color }].slice(-3));
    setTimeout(() => {
      setOutcomeBadges((prev) => prev.filter((b) => b.id !== id));
    }, 2800);
  }, []);

  const refreshState = useCallback(async () => {
    const state = await meshState();
    const list = state.devices || [];
    const withPositions = list.map((d, i) => ({
      ...d,
      pos: getDevicePos(d.deviceId, i, list.length)
    }));
    setDevices(withPositions);
    if (Array.isArray(state.links) && state.links.length > 0) {
      setLinks(state.links);
    }
    return withPositions;
  }, []);

  const animateHops = useCallback((hops, deviceList) => {
    const posMap = {};
    deviceList.forEach((d) => { posMap[d.deviceId] = d.pos; });
    hops.forEach((hop, idx) => {
      const fromPos = posMap[hop.fromDeviceId] || NODE_POSITIONS[hop.fromDeviceId];
      const toPos = posMap[hop.toDeviceId] || NODE_POSITIONS[hop.toDeviceId];
      if (!fromPos || !toPos) return;
      setTimeout(() => {
        highlightEdge(hop.fromDeviceId, hop.toDeviceId);
        flyDot(fromPos, toPos, '#1a73e8', () => pulseDevice(hop.toDeviceId, 'receive'));
      }, idx * 180);
    });
  }, [flyDot, highlightEdge, pulseDevice]);

  const handleMeshSocketEvent = useCallback(async (event) => {
    if (localBusyRef.current) return;
    const type = event?.type;
    const payload = event?.payload;
    const latest = await refreshState();

    if (type === 'INJECTED' && payload) {
      setStageIndex(0);
      if (payload.recipientSeal) setLastSeal(payload.recipientSeal);
      pulseDevice(payload.injectedAt, 'inject');
      addLog(`Live sync: packet ${String(payload.packetId || '').slice(0, 8)} injected at ${payload.injectedAt} (TTL ${payload.ttl})`);
    } else if (type === 'GOSSIP' && payload) {
      const hops = payload.hops || [];
      if (hops.length > 0) {
        setTotalHops((prev) => prev + hops.length);
        animateHops(hops, latest);
      }
      addLog(`Live sync: gossip round transferred ${payload.transfers || 0} packet(s)`);
    } else if (type === 'FLUSH' && payload) {
      setBridgeActive(true);
      setTimeout(() => setBridgeActive(false), 1100);
      const bridgePos = NODE_POSITIONS['phone-bridge'];
      flyDot(bridgePos, BACKEND_POS, '#1e8e3e');
      (payload.results || []).forEach((r) => {
        const color =
          r.outcome === 'SETTLED' ? '#1e8e3e' :
          r.outcome === 'DUPLICATE_DROPPED' ? '#f9ab00' :
          '#d93025';
        setLastOutcome(r.outcome);
        showOutcomeBadge(r.outcome, color);
        addLog(`Live sync: ${r.bridgeNode} -> ${r.packetId} -> ${r.outcome}`);
      });
    } else if (type === 'RESET') {
      setStageIndex(-1);
      setTotalHops(0);
      setLastOutcome('READY');
      setLastSeal('');
      setOutcomeBadges([]);
      addLog('Live sync: mesh cleared');
    }
  }, [addLog, animateHops, flyDot, pulseDevice, refreshState, showOutcomeBadge]);

  const socketConnected = useMeshSocket(handleMeshSocketEvent);

  useEffect(() => {
    refreshState();
  }, [refreshState]);

  async function doInject() {
    const res = await demoSendOffline(senderVpa, receiverVpa, Number(amount), 5, 'phone-alice');
    if (res.recipientSeal) setLastSeal(res.recipientSeal);
    const sealInfo = res.recipientSeal ? ` [Seal: ${res.recipientSeal.slice(0, 10)}...]` : '';
    addLog(`Packet ${res.packetId.slice(0, 8)} sealed${sealInfo} and injected at ${res.injectedAt} (TTL ${res.ttl})`);
    const updated = await refreshState();
    setStageIndex(0);
    setLastOutcome('IN_TRANSIT');
    setSelectedDeviceId(res.injectedAt);
    const target = updated.find((d) => d.deviceId === res.injectedAt);
    if (target) pulseDevice(target.deviceId, 'inject');
    return updated;
  }

  async function doGossip(targetStage) {
    const res = await meshGossip();
    const hops = res.hops || [];
    const updated = await refreshState();
    if (hops.length > 0) {
      setTotalHops((prev) => prev + hops.length);
      if (typeof targetStage === 'number') setStageIndex(targetStage);
      animateHops(hops, updated);
      hops.forEach((h) => {
        addLog(`BLE Hop: ${h.fromDeviceId.replace('phone-', '')} -> ${h.toDeviceId.replace('phone-', '')} [pkt ${h.packetId}, TTL ${h.ttlRemaining}]`);
      });
    } else {
      addLog('Gossip round: all reachable devices already hold current packets');
    }
    return res;
  }

  async function doFlush(latestDevices) {
    const sourceDevices = latestDevices || devices;
    const bridgeDevices = sourceDevices.filter((d) => d.hasInternet && d.packetCount > 0);
    setStageIndex(3);
    setBridgeActive(true);
    setTimeout(() => setBridgeActive(false), 1100);

    if (bridgeDevices.length > 0) {
      bridgeDevices.forEach((d) => {
        flyDot(d.pos, BACKEND_POS, '#1e8e3e');
      });
    }

    const res = await meshFlush();
    addLog(`${res.uploadsAttempted} bridge upload(s) sent to settlement engine`);

    await sleep(650);
    (res.results || []).forEach((r, i) => {
      setTimeout(() => {
        const color =
          r.outcome === 'SETTLED' ? '#1e8e3e' :
          r.outcome === 'DUPLICATE_DROPPED' ? '#f9ab00' :
          '#d93025';
        setLastOutcome(r.outcome);
        setStageIndex(4);
        showOutcomeBadge(r.outcome, color);
        addLog(`  ${r.bridgeNode.replace('phone-', '')} -> pkt ${r.packetId} -> ${r.outcome}${r.reason ? ` (${r.reason})` : ''}`);
      }, i * 240);
    });

    await refreshState();
    return res;
  }

  async function handleInject(e) {
    e.preventDefault();
    setBusy(true);
    localBusyRef.current = true;
    try {
      await doInject();
    } catch (err) {
      addLog(`Error: ${err.response?.data?.message || err.message}`);
    } finally {
      localBusyRef.current = false;
      setBusy(false);
    }
  }

  async function handleGossip() {
    setBusy(true);
    localBusyRef.current = true;
    try {
      await doGossip(stageIndex < 1 ? 1 : 2);
    } finally {
      localBusyRef.current = false;
      setBusy(false);
    }
  }

  async function handleFlush() {
    setBusy(true);
    localBusyRef.current = true;
    try {
      await doFlush();
    } finally {
      localBusyRef.current = false;
      setBusy(false);
    }
  }

  async function handleReset() {
    setBusy(true);
    localBusyRef.current = true;
    try {
      await meshReset();
      setStageIndex(-1);
      setTotalHops(0);
      setLastOutcome('READY');
      setLastSeal('');
      setOutcomeBadges([]);
      setFlyingDots([]);
      setActiveEdges({});
      addLog('Mesh cleared');
      await refreshState();
    } finally {
      localBusyRef.current = false;
      setBusy(false);
    }
  }

  async function handleRunLiveDemo() {
    setBusy(true);
    setAutoRunning(true);
    localBusyRef.current = true;
    try {
      await meshReset();
      setStageIndex(-1);
      setTotalHops(0);
      setOutcomeBadges([]);
      setLastOutcome('STARTING');
      await refreshState();
      addLog('Starting live end-to-end mesh simulation');

      await sleep(300);
      await doInject();

      await sleep(1050);
      await doGossip(1);

      await sleep(1250);
      await doGossip(2);

      const refreshed = await refreshState();
      await sleep(1250);
      await doFlush(refreshed);
    } catch (err) {
      addLog(`Live demo error: ${err.response?.data?.message || err.message}`);
      setLastOutcome('ERROR');
    } finally {
      localBusyRef.current = false;
      setAutoRunning(false);
      setBusy(false);
    }
  }

  const selectedDevice = devices.find((d) => d.deviceId === selectedDeviceId) || devices[0];
  const bridgeQueue = devices.filter((d) => d.hasInternet).reduce((sum, d) => sum + (d.packetCount || 0), 0);
  const totalHeld = devices.reduce((sum, d) => sum + (d.packetCount || 0), 0);

  const outcomeColor =
    lastOutcome === 'SETTLED' ? 'var(--gpay-green-dark)' :
    lastOutcome === 'DUPLICATE_DROPPED' ? '#b06000' :
    lastOutcome === 'REJECTED' || lastOutcome === 'ERROR' ? 'var(--gpay-red)' :
    lastOutcome === 'IN_TRANSIT' ? 'var(--gpay-blue)' : '#202124';

  return (
    <div className="page-container">
      <div className="mesh-header-row">
        <div className="page-header" style={{ marginBottom: 0 }}>
          <h1>Live BLE Mesh Network</h1>
          <p>Watch an encrypted, destination-sealed payment hop across offline phones until a bridge settles it</p>
        </div>
        <div className={`mesh-live-pill ${socketConnected ? 'live' : ''}`}>
          <span className="mesh-live-dot"></span>
          <span>{socketConnected ? 'LIVE MESH SYNC' : 'CONNECTING...'}</span>
        </div>
      </div>

      <div className="mesh-metrics-grid">
        <div className="mesh-metric">
          <div className="mesh-metric-label">BLE Hops</div>
          <div className="mesh-metric-value">{totalHops}</div>
        </div>
        <div className="mesh-metric">
          <div className="mesh-metric-label">Copies in Mesh</div>
          <div className="mesh-metric-value">{totalHeld}</div>
        </div>
        <div className="mesh-metric">
          <div className="mesh-metric-label">Bridge Queue</div>
          <div className="mesh-metric-value">{bridgeQueue}</div>
        </div>
        <div className="mesh-metric">
          <div className="mesh-metric-label">Settlement Status</div>
          <div className="mesh-metric-value" style={{ fontSize: 15, color: outcomeColor }}>{lastOutcome}</div>
        </div>
      </div>

      <form className="card" onSubmit={handleInject} style={{ marginTop: 18 }}>
        <h2>Compose &amp; Launch Offline Payment</h2>
        <div className="inline-form">
          <input value={senderVpa} onChange={(e) => setSenderVpa(e.target.value)} placeholder="sender VPA" />
          <span style={{ fontWeight: 800, color: '#5f6368' }}>→</span>
          <input value={receiverVpa} onChange={(e) => setReceiverVpa(e.target.value)} placeholder="receiver VPA" />
          <input type="number" step="0.01" min="0.01" value={amount} onChange={(e) => setAmount(e.target.value)} placeholder="amount" style={{ maxWidth: 130 }} />
          <button type="button" className="mesh-btn-live" onClick={handleRunLiveDemo} disabled={busy}>
            {autoRunning ? 'Running Live...' : 'Run Live Demo'}
          </button>
        </div>

        <div className="button-row" style={{ marginTop: 14 }}>
          <button type="submit" disabled={busy}>1. Inject Packet</button>
          <button type="button" className="secondary" onClick={handleGossip} disabled={busy}>2. Next BLE Hop</button>
          <button type="button" className="secondary" onClick={handleFlush} disabled={busy}>3. Bridge Upload</button>
          <button type="button" className="danger" onClick={handleReset} disabled={busy}>Reset Mesh</button>
        </div>

        <div className="mesh-stage-strip">
          {STAGES.map((stage, idx) => {
            const cls = stageIndex > idx ? 'done' : stageIndex === idx ? 'active' : '';
            return (
              <span key={stage.key} className={`mesh-stage-step ${cls}`}>
                {stage.label}
              </span>
            );
          })}
        </div>
      </form>

      <div className="card">
        <div className="mesh-header-row" style={{ marginBottom: 4 }}>
          <h2 style={{ marginBottom: 0 }}>Live Topology</h2>
          {lastSeal && (
            <span style={{ fontSize: 11.5, fontFamily: 'monospace', color: 'var(--gpay-green-dark)', background: 'var(--gpay-green-subtle)', padding: '4px 10px', borderRadius: 999, fontWeight: 700 }}>
              SEAL: {lastSeal.slice(0, 14)}...
            </span>
          )}
        </div>

        <div className="mesh-canvas-wrap">
          <div className="mesh-canvas" style={{ width: WIDTH, height: HEIGHT }}>
            <svg width={WIDTH} height={HEIGHT} className="mesh-svg">
              {links.map((link) => {
                const a = NODE_POSITIONS[link.from];
                const b = NODE_POSITIONS[link.to];
                if (!a || !b) return null;
                const isActive = Boolean(activeEdges[edgeKey(link.from, link.to)]);
                return (
                  <line
                    key={`${link.from}-${link.to}`}
                    x1={a.x}
                    y1={a.y}
                    x2={b.x}
                    y2={b.y}
                    className={isActive ? 'mesh-link-active' : 'mesh-link-faint'}
                  />
                );
              })}

              {devices.filter((d) => d.hasInternet).map((d) => (
                <line
                  key={`bridge-${d.deviceId}`}
                  x1={d.pos.x}
                  y1={d.pos.y}
                  x2={BACKEND_POS.x}
                  y2={BACKEND_POS.y}
                  className={`mesh-link-bridge ${bridgeActive ? 'active' : ''}`}
                />
              ))}

              {flyingDots.map((dot) => (
                <circle
                  key={dot.id}
                  r="8"
                  fill={dot.color}
                  className="mesh-flying-dot"
                  style={{
                    '--from-x': `${dot.from.x}px`,
                    '--from-y': `${dot.from.y}px`,
                    '--to-x': `${dot.to.x}px`,
                    '--to-y': `${dot.to.y}px`
                  }}
                />
              ))}
            </svg>

            <div
              className="mesh-node backend-node"
              style={{ left: BACKEND_POS.x - NODE_W / 2, top: BACKEND_POS.y - NODE_H / 2 }}
            >
              <div className="mesh-node-icon" style={{ display: 'flex', justifyContent: 'center' }}>
                <svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
                  <rect x="2" y="2" width="20" height="8" rx="2" ry="2"></rect>
                  <rect x="2" y="14" width="20" height="8" rx="2" ry="2"></rect>
                  <line x1="6" y1="6" x2="6.01" y2="6"></line>
                  <line x1="6" y1="18" x2="6.01" y2="18"></line>
                </svg>
              </div>
              <div className="mesh-node-label">Bank Server</div>
              <div className="mesh-node-sub">Online</div>
              <div className="outcome-badge-stack">
                {outcomeBadges.map((b) => (
                  <div key={b.id} className="outcome-badge" style={{ background: b.color }}>{b.text}</div>
                ))}
              </div>
            </div>

            {devices.map((d) => {
              const activePulses = Object.values(pulses).filter((p) => p.deviceId === d.deviceId);
              const isSelected = selectedDeviceId === d.deviceId;
              const nodeClass = [
                'mesh-node',
                'device-node',
                d.hasInternet ? 'bridge' : '',
                d.packetCount > 0 ? 'has-packets' : '',
                isSelected ? 'selected' : ''
              ].filter(Boolean).join(' ');

              return (
                <div
                  key={d.deviceId}
                  className={nodeClass}
                  style={{ left: d.pos.x - NODE_W / 2, top: d.pos.y - NODE_H / 2 }}
                  onClick={() => setSelectedDeviceId(d.deviceId)}
                >
                  {activePulses.map((p, idx) => (
                    <div key={idx} className={`pulse-ring ${p.kind === 'inject' ? 'pulse-inject' : 'pulse-receive'}`} />
                  ))}
                  <div className="mesh-node-icon" style={{ display: 'flex', justifyContent: 'center' }}>
                    <svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke={d.hasInternet ? 'var(--gpay-green)' : d.packetCount > 0 ? 'var(--gpay-blue)' : '#5f6368'} strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
                      <rect x="5" y="2" width="14" height="20" rx="2" ry="2"></rect>
                      <line x1="12" y1="18" x2="12.01" y2="18"></line>
                    </svg>
                  </div>
                  <div className="mesh-node-label">{d.deviceId.replace('phone-', '')}</div>
                  <div className="mesh-node-sub">{d.hasInternet ? 'Bridge Node' : 'Air-Gapped'}</div>
                  {d.packetCount > 0 && <div className="packet-count-badge">{d.packetCount}</div>}
                </div>
              );
            })}
          </div>
        </div>

        <div className="mesh-legend">
          <span><span className="legend-dot offline-dot" /> Offline device</span>
          <span><span className="legend-dot relay-dot" /> Holding encrypted packet</span>
          <span><span className="legend-dot bridge-dot" /> Internet bridge</span>
        </div>

        {selectedDevice && (
          <div className="mesh-inspector">
            <div className="mesh-inspector-header">
              <div style={{ fontWeight: 800, fontSize: 13.5, color: '#202124' }}>
                Node Inspector: {selectedDevice.deviceId}
              </div>
              <span
                className="role-tag"
                style={{
                  background: selectedDevice.hasInternet ? 'var(--gpay-green-subtle)' : '#f1f3f4',
                  color: selectedDevice.hasInternet ? 'var(--gpay-green-dark)' : '#5f6368',
                  fontSize: 10.5
                }}
              >
                {selectedDevice.hasInternet ? 'Internet Connected' : 'Zero Connectivity'}
              </span>
            </div>

            {(!selectedDevice.packets || selectedDevice.packets.length === 0) ? (
              <div style={{ fontSize: 12.5, color: '#5f6368' }}>
                No encrypted packets stored on this device. Click another node or run the live demo.
              </div>
            ) : (
              selectedDevice.packets.map((pkt) => (
                <div key={pkt.packetId} className="mesh-packet-card">
                  <div style={{ display: 'flex', justifyContent: 'space-between', marginBottom: 4 }}>
                    <strong style={{ color: 'var(--gpay-blue)' }}>PKT {pkt.packetId}</strong>
                    <span style={{ color: '#202124', fontWeight: 700 }}>TTL {pkt.ttl}</span>
                  </div>
                  <div style={{ color: '#5f6368', wordBreak: 'break-all' }}>
                    Ciphertext: {pkt.ciphertextPreview}
                  </div>
                  {pkt.recipientSeal && (
                    <div style={{ color: 'var(--gpay-green-dark)', wordBreak: 'break-all', marginTop: 3 }}>
                      Seal: {pkt.recipientSeal.slice(0, 28)}...
                    </div>
                  )}
                </div>
              ))
            )}
          </div>
        )}
      </div>

      <div className="card">
        <h2>Live Activity Stream</h2>
        <div className="log-box">
          {log.length === 0 && <p style={{ color: '#9aa0a6' }}>Click &quot;Run Live Demo&quot; to watch the full multi-hop settlement.</p>}
          {log.map((line, i) => <div key={i} className="log-line">{line}</div>)}
        </div>
      </div>
    </div>
  );
}
