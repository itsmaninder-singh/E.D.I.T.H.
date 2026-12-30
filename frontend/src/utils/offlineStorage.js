const OUTBOX_KEY = 'edith_offline_outbox';

export function getOfflineOutbox() {
  try {
    const raw = localStorage.getItem(OUTBOX_KEY);
    return raw ? JSON.parse(raw) : [];
  } catch {
    return [];
  }
}

export function saveOfflinePacket(packet) {
  const current = getOfflineOutbox();
  const exists = packet.packetId && current.some((p) => p.packetId === packet.packetId);
  if (exists) {
    return current;
  }
  const updated = [
    {
      ...packet,
      queuedAt: new Date().toISOString(),
      id: packet.id || crypto.randomUUID()
    },
    ...current
  ];
  localStorage.setItem(OUTBOX_KEY, JSON.stringify(updated));
  return updated;
}

export function removeOfflinePacket(id) {
  const current = getOfflineOutbox();
  const updated = current.filter((p) => p.id !== id);
  localStorage.setItem(OUTBOX_KEY, JSON.stringify(updated));
  return updated;
}

export function clearOfflineOutbox() {
  localStorage.removeItem(OUTBOX_KEY);
}
