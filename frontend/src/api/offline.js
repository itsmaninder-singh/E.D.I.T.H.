import client from './client';

export function demoSendOffline(senderVpa, receiverVpa, amount, ttl, startDevice) {
  return client.post('/offline/demo/send', { senderVpa, receiverVpa, amount, ttl, startDevice }).then((r) => r.data);
}

export function buildOfflinePacket(senderVpa, receiverVpa, amount, ttl) {
  return client.post('/offline/demo/build-packet', { senderVpa, receiverVpa, amount, ttl }).then((r) => r.data);
}

export function ingestOfflinePacket(packet) {
  return client.post('/offline/packets', packet).then((r) => r.data);
}

export function meshState() {
  return client.get('/offline/demo/mesh/state').then((r) => r.data);
}

export function meshGossip() {
  return client.post('/offline/demo/mesh/gossip').then((r) => r.data);
}

export function meshFlush() {
  return client.post('/offline/demo/mesh/flush').then((r) => r.data);
}

export function meshReset() {
  return client.post('/offline/demo/mesh/reset').then((r) => r.data);
}
