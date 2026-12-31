import { useCallback, useEffect, useRef, useState } from 'react';
import QRCode from 'qrcode';
import jsQR from 'jsqr';
import { buildOfflinePacket, ingestOfflinePacket } from '../api/offline';
import {
  clearOfflineOutbox,
  getOfflineOutbox,
  removeOfflinePacket,
  saveOfflinePacket
} from '../utils/offlineStorage';

export default function QrPaymentPage() {
  const [activeTab, setActiveTab] = useState('generate');
  const [senderVpa, setSenderVpa] = useState('alice@demo');
  const [receiverVpa, setReceiverVpa] = useState('bob@demo');
  const [amount, setAmount] = useState('50');
  const [qrDataUrl, setQrDataUrl] = useState('');
  const [packetPreview, setPacketPreview] = useState(null);
  const [genError, setGenError] = useState('');
  const [genNotice, setGenNotice] = useState('');
  const [genBusy, setGenBusy] = useState(false);

  const [pastedJson, setPastedJson] = useState('');
  const [scanResult, setScanResult] = useState(null);
  const [scanError, setScanError] = useState('');
  const [scanBusy, setScanBusy] = useState(false);
  const [cameraActive, setCameraActive] = useState(false);
  const [cameraError, setCameraError] = useState('');

  const [isOnline, setIsOnline] = useState(navigator.onLine);
  const [outbox, setOutbox] = useState(() => getOfflineOutbox());
  const [syncing, setSyncing] = useState(false);
  const [syncReport, setSyncReport] = useState([]);

  const videoRef = useRef(null);
  const canvasRef = useRef(null);
  const fileInputRef = useRef(null);
  const streamRef = useRef(null);
  const scanLoopRef = useRef(null);
  const syncingRef = useRef(false);

  const toIngestPayload = useCallback((entry) => ({
    packetId: entry.packetId,
    ttl: entry.ttl,
    createdAt: entry.createdAt,
    ciphertext: entry.ciphertext,
    recipientSeal: entry.recipientSeal || null
  }), []);

  const syncOutbox = useCallback(async () => {
    const queued = getOfflineOutbox();
    if (queued.length === 0 || syncingRef.current || !navigator.onLine) {
      return;
    }
    syncingRef.current = true;
    setSyncing(true);
    const results = [];

    for (const entry of queued) {
      try {
        const res = await ingestOfflinePacket(toIngestPayload(entry));
        removeOfflinePacket(entry.id);
        results.push({
          id: entry.id,
          packetId: String(entry.packetId || '').slice(0, 8),
          outcome: res.outcome,
          detail: res.transactionId || res.reason || 'Processed'
        });
      } catch (err) {
        if (!err.response) {
          results.push({
            id: entry.id,
            packetId: String(entry.packetId || '').slice(0, 8),
            outcome: 'DEFERRED',
            detail: 'Still offline'
          });
          break;
        }
        removeOfflinePacket(entry.id);
        results.push({
          id: entry.id,
          packetId: String(entry.packetId || '').slice(0, 8),
          outcome: 'ERROR',
          detail: err.response?.data?.message || 'Rejected by server'
        });
      }
    }

    setOutbox(getOfflineOutbox());
    setSyncReport(results);
    syncingRef.current = false;
    setSyncing(false);
  }, [toIngestPayload]);

  useEffect(() => {
    function handleOnline() {
      setIsOnline(true);
      syncOutbox();
    }
    function handleOffline() {
      setIsOnline(false);
    }
    window.addEventListener('online', handleOnline);
    window.addEventListener('offline', handleOffline);
    return () => {
      window.removeEventListener('online', handleOnline);
      window.removeEventListener('offline', handleOffline);
    };
  }, [syncOutbox]);

  async function handleGenerate(e) {
    e.preventDefault();
    setGenError('');
    setGenNotice('');
    setGenBusy(true);
    try {
      const packet = await buildOfflinePacket(senderVpa, receiverVpa, Number(amount), 5);
      setPacketPreview(packet);
      const dataUrl = await QRCode.toDataURL(JSON.stringify(packet), {
        width: 260,
        margin: 1,
        color: { dark: '#1f1f1f', light: '#ffffff' }
      });
      setQrDataUrl(dataUrl);
    } catch (err) {
      setGenError(err.response?.data?.message || 'Could not build cryptographic offline packet');
    } finally {
      setGenBusy(false);
    }
  }

  function handleQueuePreview() {
    if (!packetPreview) return;
    const updated = saveOfflinePacket(packetPreview);
    setOutbox(updated);
    setGenNotice(`Packet ${String(packetPreview.packetId).slice(0, 8)} saved to local offline outbox.`);
  }

  async function handleCopyPacket() {
    if (!packetPreview) return;
    try {
      await navigator.clipboard.writeText(JSON.stringify(packetPreview));
      setGenNotice('Encrypted packet JSON copied to clipboard.');
    } catch {
      setGenError('Could not copy to clipboard.');
    }
  }

  async function submitPacket(packet) {
    setScanError('');
    setScanResult(null);

    if (!navigator.onLine) {
      const updated = saveOfflinePacket(packet);
      setOutbox(updated);
      setScanResult({
        outcome: 'QUEUED_OFFLINE',
        reason: 'Device is offline. Packet saved locally and will auto-sync on reconnect.'
      });
      return;
    }

    setScanBusy(true);
    try {
      const result = await ingestOfflinePacket(toIngestPayload(packet));
      setScanResult(result);
    } catch (err) {
      if (!err.response) {
        const updated = saveOfflinePacket(packet);
        setOutbox(updated);
        setScanResult({
          outcome: 'QUEUED_OFFLINE',
          reason: 'Server unreachable. Packet queued locally and will auto-sync when online.'
        });
      } else {
        setScanError(err.response?.data?.message || 'Could not ingest offline packet');
      }
    } finally {
      setScanBusy(false);
    }
  }

  function handlePasteSubmit(e) {
    e.preventDefault();
    try {
      const packet = JSON.parse(pastedJson);
      submitPacket(packet);
    } catch {
      setScanError('Invalid JSON format. Please paste a valid offline packet object.');
    }
  }

  function handleRemoveOutboxItem(id) {
    setOutbox(removeOfflinePacket(id));
  }

  function handleClearOutbox() {
    clearOfflineOutbox();
    setOutbox([]);
    setSyncReport([]);
  }

  const stopCamera = useCallback(() => {
    if (scanLoopRef.current) {
      cancelAnimationFrame(scanLoopRef.current);
      scanLoopRef.current = null;
    }
    if (streamRef.current) {
      streamRef.current.getTracks().forEach((t) => t.stop());
      streamRef.current = null;
    }
    if (videoRef.current) {
      videoRef.current.srcObject = null;
    }
    setCameraActive(false);
  }, []);

  const scanLoop = useCallback(() => {
    const video = videoRef.current;
    const canvas = canvasRef.current;
    if (!streamRef.current) return;
    if (!video || !canvas || video.readyState < 2 || video.videoWidth === 0) {
      scanLoopRef.current = requestAnimationFrame(scanLoop);
      return;
    }
    canvas.width = video.videoWidth;
    canvas.height = video.videoHeight;
    const ctx = canvas.getContext('2d', { willReadFrequently: true });
    ctx.drawImage(video, 0, 0, canvas.width, canvas.height);
    const imageData = ctx.getImageData(0, 0, canvas.width, canvas.height);
    const code = jsQR(imageData.data, imageData.width, imageData.height, { inversionAttempts: 'attemptBoth' });

    if (code && code.data) {
      try {
        const packet = JSON.parse(code.data);
        stopCamera();
        submitPacket(packet);
        return;
      } catch {
      }
    }
    scanLoopRef.current = requestAnimationFrame(scanLoop);
  }, [stopCamera]);

  async function startCamera() {
    setCameraError('');
    setScanError('');
    if (!navigator.mediaDevices || !navigator.mediaDevices.getUserMedia) {
      setCameraError('Camera API is unavailable. Use HTTPS or upload a QR image below.');
      return;
    }
    try {
      let stream;
      try {
        stream = await navigator.mediaDevices.getUserMedia({
          video: { facingMode: { ideal: 'environment' } },
          audio: false
        });
      } catch {
        stream = await navigator.mediaDevices.getUserMedia({ video: true, audio: false });
      }
      streamRef.current = stream;
      setCameraActive(true);
    } catch (err) {
      if (err.name === 'NotAllowedError') {
        setCameraError('Camera permission denied. Allow camera access in browser settings and retry.');
      } else if (err.name === 'NotFoundError') {
        setCameraError('No camera found on this device. Use "Upload QR Image" or paste JSON below.');
      } else {
        setCameraError('Could not access camera: ' + (err.message || err.name));
      }
    }
  }

  function handleQrFileUpload(e) {
    const file = e.target.files?.[0];
    e.target.value = '';
    if (!file) return;
    setCameraError('');
    setScanError('');
    const reader = new FileReader();
    reader.onload = () => {
      const img = new Image();
      img.onload = () => {
        const canvas = canvasRef.current;
        if (!canvas) return;
        canvas.width = img.width;
        canvas.height = img.height;
        const ctx = canvas.getContext('2d', { willReadFrequently: true });
        ctx.drawImage(img, 0, 0);
        const imageData = ctx.getImageData(0, 0, canvas.width, canvas.height);
        const code = jsQR(imageData.data, imageData.width, imageData.height, { inversionAttempts: 'attemptBoth' });
        if (!code || !code.data) {
          setScanError('No valid QR code found in the selected image.');
          return;
        }
        try {
          const packet = JSON.parse(code.data);
          submitPacket(packet);
        } catch {
          setScanError('QR code does not contain a valid EDITH offline packet JSON.');
        }
      };
      img.onerror = () => setScanError('Could not read the selected image file.');
      img.src = reader.result;
    };
    reader.readAsDataURL(file);
  }

  useEffect(() => {
    if (!cameraActive || !streamRef.current || !videoRef.current) return undefined;
    const video = videoRef.current;
    video.srcObject = streamRef.current;
    const startPlayback = async () => {
      try {
        await video.play();
        scanLoop();
      } catch (err) {
        setCameraError('Could not start camera preview: ' + (err.message || 'Playback blocked'));
        stopCamera();
      }
    };
    startPlayback();
    return () => {
      if (scanLoopRef.current) {
        cancelAnimationFrame(scanLoopRef.current);
        scanLoopRef.current = null;
      }
    };
  }, [cameraActive, scanLoop, stopCamera]);

  useEffect(() => {
    if (activeTab !== 'scan') {
      stopCamera();
    }
  }, [activeTab, stopCamera]);

  useEffect(() => {
    return () => stopCamera();
  }, [stopCamera]);

  return (
    <div className="page-container">
      <div className="mesh-header-row">
        <div className="page-header" style={{ marginBottom: 0 }}>
          <h1>Offline QR Engine</h1>
          <p>Air-gapped transaction generation, local offline outbox, and automatic reconnect sync</p>
        </div>
        <div className={`mesh-live-pill ${isOnline ? 'live' : ''}`}>
          <span>{isOnline ? 'ONLINE · AUTO-SYNC READY' : 'OFFLINE · QUEUING LOCALLY'}</span>
        </div>
      </div>

      <div className="tab-bar" style={{ marginTop: 22 }}>
        <button
          className={activeTab === 'generate' ? 'active' : ''}
          onClick={() => setActiveTab('generate')}
        >
          Generate Encrypted QR
        </button>
        <button
          className={activeTab === 'scan' ? 'active' : ''}
          onClick={() => setActiveTab('scan')}
        >
          Scan &amp; Settle QR
        </button>
      </div>

      {activeTab === 'generate' ? (
        <form className="card" onSubmit={handleGenerate}>
          <h2>Generate Signed Offline QR</h2>
          <p style={{ color: 'var(--text-secondary)', fontSize: 13.5, marginBottom: 16 }}>
            Creates a tamper-proof signed payload that can be scanned or queued completely offline.
          </p>

          <label>Sender VPA</label>
          <input value={senderVpa} onChange={(e) => setSenderVpa(e.target.value)} required />

          <label>Receiver VPA</label>
          <input value={receiverVpa} onChange={(e) => setReceiverVpa(e.target.value)} required />

          <label>Amount (₹)</label>
          <input type="number" step="0.01" min="0.01" value={amount} onChange={(e) => setAmount(e.target.value)} required />

          {genError && <div className="error-banner">{genError}</div>}
          {genNotice && <div className="success-banner" style={{ marginTop: 14 }}>{genNotice}</div>}

          <button type="submit" disabled={genBusy}>
            {genBusy ? 'Encrypting & Signing...' : 'Generate Offline QR'}
          </button>

          {qrDataUrl && (
            <div style={{ marginTop: 24, textAlign: 'center' }}>
              <div className="qr-image-wrap">
                <img src={qrDataUrl} alt="EDITH Offline QR" className="qr-code-img" />
              </div>
              <p style={{ color: 'var(--gpay-green-dark)', fontSize: 13, fontWeight: 700 }}>
                Offline Payload Encrypted (RSA-OAEP + AES-GCM + ECDSA)
              </p>
              {packetPreview && (
                <>
                  <div style={{ background: '#f8fafd', padding: 14, borderRadius: 12, fontSize: 11.5, textAlign: 'left', marginTop: 14, border: '1px solid var(--border-light)' }}>
                    <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 6 }}>
                      <div style={{ color: 'var(--gpay-blue)', fontWeight: 800 }}>DESTINATION COMMITMENT SEAL</div>
                      <span style={{ background: '#e6f4ea', color: 'var(--gpay-green-dark)', padding: '2px 8px', borderRadius: 10, fontSize: 10.5, fontWeight: 800 }}>CBDC SEALED</span>
                    </div>
                    <div style={{ color: '#202124', wordBreak: 'break-all', fontFamily: 'monospace', marginBottom: 8 }}>
                      {packetPreview.recipientSeal ? packetPreview.recipientSeal : 'Computed'}
                    </div>
                    <div style={{ fontSize: 11, color: '#5f6368', borderTop: '1px solid #e8eaed', paddingTop: 6, display: 'flex', justifyContent: 'space-between' }}>
                      <span>Bound Target: <strong style={{ color: '#202124' }}>{receiverVpa}</strong></span>
                      <span style={{ color: 'var(--gpay-green-dark)', fontWeight: 700 }}>Tamper-Proof Math</span>
                    </div>
                  </div>

                  <div className="button-row" style={{ justifyContent: 'center', marginTop: 14 }}>
                    <button type="button" className="secondary" onClick={handleCopyPacket}>
                      Copy Packet JSON
                    </button>
                    <button type="button" className="mesh-btn-live" onClick={handleQueuePreview}>
                      Queue to Offline Outbox
                    </button>
                  </div>
                </>
              )}
            </div>
          )}
        </form>
      ) : (
        <div className="card">
          <h2>Scan / Ingest Offline QR</h2>
          <p style={{ color: 'var(--text-secondary)', fontSize: 13.5, marginBottom: 16 }}>
            If your device is offline or the backend is unreachable, packets are automatically queued in the local outbox and settled once connectivity returns.
          </p>

          {cameraError && <div className="error-banner">{cameraError}</div>}

          <div className="button-row" style={{ marginBottom: 16 }}>
            {!cameraActive ? (
              <button type="button" onClick={startCamera}>
                Open Camera Scanner
              </button>
            ) : (
              <button type="button" className="danger" onClick={stopCamera}>
                Stop Camera
              </button>
            )}
            <button
              type="button"
              className="secondary"
              onClick={() => fileInputRef.current?.click()}
            >
              Upload QR Image
            </button>
            <input
              ref={fileInputRef}
              type="file"
              accept="image/*"
              style={{ display: 'none' }}
              onChange={handleQrFileUpload}
            />
          </div>

          {cameraActive && (
            <div className="scanner-frame">
              <video ref={videoRef} className="scanner-video" autoPlay muted playsInline />
              <div className="scanner-laser"></div>
              <div className="scanner-corners"></div>
            </div>
          )}
          <canvas ref={canvasRef} style={{ display: 'none' }} />

          <form onSubmit={handlePasteSubmit} style={{ marginTop: 20 }}>
            <label>Or Paste Raw Packet JSON</label>
            <textarea
              rows={4}
              value={pastedJson}
              onChange={(e) => setPastedJson(e.target.value)}
              placeholder='{"packetId": "...", "ttl": 5, "createdAt": 0, "ciphertext": "..."}'
            />
            {scanError && <div className="error-banner">{scanError}</div>}
            <button type="submit" disabled={scanBusy || !pastedJson.trim()}>
              {scanBusy ? 'Ingesting...' : isOnline ? 'Submit Raw Packet' : 'Queue Packet Offline'}
            </button>
          </form>

          {scanResult && (
            <div className={`success-banner outcome-${scanResult.outcome}`} style={{ marginTop: 20 }}>
              <div>
                <div style={{ fontWeight: 800 }}>
                  Ingest Outcome: {scanResult.outcome}
                </div>
                <div style={{ fontSize: 12.5, marginTop: 2 }}>
                  {scanResult.transactionId
                    ? `Settled as Txn: ${scanResult.transactionId}`
                    : scanResult.reason || 'Duplicate or invalid packet dropped'}
                </div>
              </div>
            </div>
          )}
        </div>
      )}

      <div className="card">
        <div className="mesh-header-row" style={{ marginBottom: 10 }}>
          <h2 style={{ marginBottom: 0 }}>Local Offline Outbox ({outbox.length})</h2>
          <div className="button-row">
            <button
              type="button"
              className="mesh-btn-live"
              onClick={syncOutbox}
              disabled={syncing || outbox.length === 0 || !isOnline}
            >
              {syncing ? 'Syncing...' : 'Sync Now'}
            </button>
            {outbox.length > 0 && (
              <button type="button" className="danger" onClick={handleClearOutbox} disabled={syncing}>
                Clear Outbox
              </button>
            )}
          </div>
        </div>

        <p style={{ color: 'var(--text-secondary)', fontSize: 13, marginBottom: 12 }}>
          Stored persistently in browser localStorage. Queued packets auto-sync immediately when your connection returns.
        </p>

        {outbox.length === 0 ? (
          <p style={{ color: 'var(--text-tertiary)', fontSize: 13, padding: '10px 0' }}>
            Outbox is empty. Generate a QR and click &quot;Queue to Offline Outbox&quot;, or turn on Offline mode in DevTools and submit a packet.
          </p>
        ) : (
          <div style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
            {outbox.map((entry) => (
              <div key={entry.id} className="mesh-packet-card outbox-item-row">
                <div style={{ minWidth: 0 }}>
                  <div style={{ display: 'flex', gap: 10, alignItems: 'center', marginBottom: 3 }}>
                    <strong style={{ color: 'var(--gpay-blue)' }}>PKT {String(entry.packetId || entry.id).slice(0, 8)}</strong>
                    <span className="status-badge reversed">PENDING SYNC</span>
                    {entry.ttl !== undefined && <span style={{ color: 'var(--text-secondary)', fontWeight: 700 }}>TTL {entry.ttl}</span>}
                  </div>
                  {entry.recipientSeal && (
                    <div style={{ color: 'var(--gpay-green-dark)', wordBreak: 'break-all' }}>
                      Seal: {String(entry.recipientSeal).slice(0, 28)}...
                    </div>
                  )}
                  <div style={{ color: 'var(--text-tertiary)', marginTop: 2 }}>
                    Queued: {new Date(entry.queuedAt).toLocaleString('en-IN')}
                  </div>
                </div>
                <button
                  type="button"
                  className="secondary"
                  style={{ margin: 0, padding: '6px 12px', fontSize: 12 }}
                  onClick={() => handleRemoveOutboxItem(entry.id)}
                >
                  Remove
                </button>
              </div>
            ))}
          </div>
        )}

        {syncReport.length > 0 && (
          <div style={{ marginTop: 16 }}>
            <h3 style={{ marginTop: 0 }}>Last Sync Results</h3>
            <div className="log-box" style={{ maxHeight: 150 }}>
              {syncReport.map((r, idx) => (
                <div key={`${r.id}-${idx}`} className="log-line">
                  pkt {r.packetId} -&gt; {r.outcome} ({r.detail})
                </div>
              ))}
            </div>
          </div>
        )}
      </div>
    </div>
  );
}
