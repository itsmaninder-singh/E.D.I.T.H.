import { useEffect, useRef, useState } from 'react';
import QRCode from 'qrcode';
import jsQR from 'jsqr';
import { buildOfflinePacket, ingestOfflinePacket } from '../api/offline';

export default function QrPaymentPage() {
  const [activeTab, setActiveTab] = useState('generate'); // 'generate' | 'scan'
  const [senderVpa, setSenderVpa] = useState('alice@demo');
  const [receiverVpa, setReceiverVpa] = useState('bob@demo');
  const [amount, setAmount] = useState('50');
  const [qrDataUrl, setQrDataUrl] = useState('');
  const [packetPreview, setPacketPreview] = useState(null);
  const [genError, setGenError] = useState('');
  const [genBusy, setGenBusy] = useState(false);

  const [pastedJson, setPastedJson] = useState('');
  const [scanResult, setScanResult] = useState(null);
  const [scanError, setScanError] = useState('');
  const [scanBusy, setScanBusy] = useState(false);
  const [cameraActive, setCameraActive] = useState(false);
  const [cameraError, setCameraError] = useState('');

  const videoRef = useRef(null);
  const canvasRef = useRef(null);
  const streamRef = useRef(null);
  const scanLoopRef = useRef(null);

  async function handleGenerate(e) {
    e.preventDefault();
    setGenError('');
    setGenBusy(true);
    try {
      const packet = await buildOfflinePacket(senderVpa, receiverVpa, Number(amount), 5);
      setPacketPreview(packet);
      const dataUrl = await QRCode.toDataURL(JSON.stringify(packet), {
        width: 260,
        margin: 1,
        color: { dark: '#090d16', light: '#ffffff' }
      });
      setQrDataUrl(dataUrl);
    } catch (err) {
      setGenError(err.response?.data?.message || 'Could not build cryptographic offline packet');
    } finally {
      setGenBusy(false);
    }
  }

  async function submitPacket(packet) {
    setScanError('');
    setScanResult(null);
    setScanBusy(true);
    try {
      const result = await ingestOfflinePacket(packet);
      setScanResult(result);
    } catch (err) {
      setScanError(err.response?.data?.message || 'Could not ingest offline packet');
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

  async function startCamera() {
    setCameraError('');
    try {
      const stream = await navigator.mediaDevices.getUserMedia({ video: { facingMode: 'environment' } });
      streamRef.current = stream;
      if (videoRef.current) {
        videoRef.current.srcObject = stream;
        await videoRef.current.play();
      }
      setCameraActive(true);
      scanLoop();
    } catch (err) {
      setCameraError('Could not access camera: ' + err.message);
    }
  }

  function stopCamera() {
    if (scanLoopRef.current) cancelAnimationFrame(scanLoopRef.current);
    if (streamRef.current) {
      streamRef.current.getTracks().forEach((t) => t.stop());
      streamRef.current = null;
    }
    setCameraActive(false);
  }

  function scanLoop() {
    const video = videoRef.current;
    const canvas = canvasRef.current;
    if (!video || !canvas || video.readyState !== video.HAVE_ENOUGH_DATA) {
      scanLoopRef.current = requestAnimationFrame(scanLoop);
      return;
    }
    canvas.width = video.videoWidth;
    canvas.height = video.videoHeight;
    const ctx = canvas.getContext('2d');
    ctx.drawImage(video, 0, 0, canvas.width, canvas.height);
    const imageData = ctx.getImageData(0, 0, canvas.width, canvas.height);
    const code = jsQR(imageData.data, imageData.width, imageData.height, { inversionAttempts: 'dontInvert' });

    if (code && code.data) {
      try {
        const packet = JSON.parse(code.data);
        stopCamera();
        submitPacket(packet);
        return;
      } catch {
        // keep scanning
      }
    }
    scanLoopRef.current = requestAnimationFrame(scanLoop);
  }

  useEffect(() => {
    return () => stopCamera();
  }, []);

  return (
    <div className="page-container">
      <div className="page-header">
        <h1>Offline QR Engine</h1>
        <p>Air-gapped transaction generation and camera ingestion using asymmetric ECDSA signatures</p>
      </div>

      <div className="tab-bar">
        <button
          className={activeTab === 'generate' ? 'active' : ''}
          onClick={() => setActiveTab('generate')}
        >
          📤 Generate Encrypted QR
        </button>
        <button
          className={activeTab === 'scan' ? 'active' : ''}
          onClick={() => setActiveTab('scan')}
        >
          📷 Scan & Settle QR
        </button>
      </div>

      {activeTab === 'generate' ? (
        <form className="card" onSubmit={handleGenerate}>
          <h2>Generate Signed Offline QR</h2>
          <p style={{ color: '#94a3b8', fontSize: 13, marginBottom: 16 }}>
            Creates a tamper-proof signed payload that can be scanned by a merchant device completely offline.
          </p>

          <label>Sender VPA</label>
          <input value={senderVpa} onChange={(e) => setSenderVpa(e.target.value)} required />

          <label>Receiver VPA</label>
          <input value={receiverVpa} onChange={(e) => setReceiverVpa(e.target.value)} required />

          <label>Amount (₹)</label>
          <input type="number" step="0.01" min="0.01" value={amount} onChange={(e) => setAmount(e.target.value)} required />

          {genError && <div className="error-banner">❌ {genError}</div>}

          <button type="submit" disabled={genBusy}>
            {genBusy ? '⚡ Encrypting & Signing...' : 'Generate Offline QR'}
          </button>

          {qrDataUrl && (
            <div style={{ marginTop: 24, textAlign: 'center' }}>
              <div className="qr-image-wrap">
                <img src={qrDataUrl} alt="Offline UPI QR" className="qr-code-img" />
              </div>
              <p style={{ color: '#34d399', fontSize: 13, fontWeight: 600 }}>
                ✓ Offline Payload Encrypted (RSA-OAEP + AES-GCM + ECDSA)
              </p>
              {packetPreview && (
                <div style={{ background: '#090d16', padding: 12, borderRadius: 8, fontSize: 11, textAlign: 'left', marginTop: 12, border: '1px solid var(--border-subtle)' }}>
                  <div style={{ color: '#818cf8', fontWeight: 700, marginBottom: 4 }}>CIPHERTEXT HASH:</div>
                  <div style={{ color: '#cbd5e1', wordBreak: 'break-all', fontFamily: 'monospace' }}>
                    {packetPreview.ciphertext ? packetPreview.ciphertext.slice(0, 48) + '...' : 'Signed payload'}
                  </div>
                </div>
              )}
            </div>
          )}
        </form>
      ) : (
        <div className="card">
          <h2>Scan / Ingest Offline QR</h2>
          <p style={{ color: '#94a3b8', fontSize: 13, marginBottom: 16 }}>
            Scan an offline QR code with your camera or paste the JSON payload to ingest into the settlement engine.
          </p>

          {cameraError && <div className="error-banner">{cameraError}</div>}

          <div style={{ display: 'flex', gap: 10, marginBottom: 16 }}>
            {!cameraActive ? (
              <button type="button" onClick={startCamera}>
                📷 Open Camera Scanner
              </button>
            ) : (
              <button type="button" className="danger" onClick={stopCamera}>
                ⏹ Stop Camera
              </button>
            )}
          </div>

          {cameraActive && (
            <div className="scanner-frame">
              <video ref={videoRef} className="scanner-video" playsInline />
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
              placeholder='{"ciphertext": "...", "maxHops": 5, ...}'
            />
            {scanError && <div className="error-banner">❌ {scanError}</div>}
            <button type="submit" disabled={scanBusy || !pastedJson.trim()}>
              {scanBusy ? '⚡ Ingesting...' : 'Submit Raw Packet'}
            </button>
          </form>

          {scanResult && (
            <div className={`success-banner outcome-${scanResult.outcome}`} style={{ marginTop: 20 }}>
              <div style={{ fontSize: 20 }}>
                {scanResult.outcome === 'SETTLED' ? '✅' : '⚠️'}
              </div>
              <div>
                <div style={{ fontWeight: 700 }}>
                  Ingest Outcome: {scanResult.outcome}
                </div>
                <div style={{ fontSize: 12 }}>
                  {scanResult.settledTransactionId
                    ? `Settled as Txn: ${scanResult.settledTransactionId}`
                    : scanResult.rejectionReason || 'Duplicate or invalid packet dropped'}
                </div>
              </div>
            </div>
          )}
        </div>
      )}
    </div>
  );
}
