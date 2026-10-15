import { useEffect, useState } from 'react';
import { listFavoriteContacts, addFavoriteContact, removeFavoriteContact } from '../api/payments';

export default function ContactsPage() {
  const [contacts, setContacts] = useState([]);
  const [vpa, setVpa] = useState('');
  const [nickname, setNickname] = useState('');
  const [error, setError] = useState('');
  const [submitting, setSubmitting] = useState(false);

  function refresh() {
    listFavoriteContacts().then(setContacts).catch(() => {});
  }

  useEffect(refresh, []);

  async function handleAdd(e) {
    e.preventDefault();
    setError('');
    setSubmitting(true);
    try {
      await addFavoriteContact(vpa, nickname);
      setVpa('');
      setNickname('');
      refresh();
    } catch (err) {
      setError(err.response?.data?.message || 'Could not add contact');
    } finally {
      setSubmitting(false);
    }
  }

  async function handleRemove(id) {
    await removeFavoriteContact(id);
    refresh();
  }

  return (
    <div className="page-container">
      <div className="page-header">
        <h1>Favorite Contacts</h1>
        <p>Save trusted UPI VPA identifiers for fast one-tap transfers</p>
      </div>

      <form className="card" onSubmit={handleAdd}>
        <h2>
          <span>➕</span>
          <span>Add New Contact</span>
        </h2>
        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(200px, 1fr))', gap: 12 }}>
          <div>
            <label>UPI ID (VPA)</label>
            <input
              type="text"
              placeholder="e.g. carol@demo"
              value={vpa}
              onChange={(e) => setVpa(e.target.value)}
              required
            />
          </div>
          <div>
            <label>Nickname</label>
            <input
              type="text"
              placeholder="e.g. Carol Store"
              value={nickname}
              onChange={(e) => setNickname(e.target.value)}
            />
          </div>
        </div>

        {error && <div className="error-banner">❌ {error}</div>}

        <button type="submit" disabled={submitting}>
          {submitting ? 'Adding...' : 'Save Contact'}
        </button>
      </form>

      <div className="card">
        <h2>
          <span>👥</span>
          <span>Saved Contacts ({contacts.length})</span>
        </h2>
        {contacts.length === 0 ? (
          <p style={{ color: '#64748b', fontSize: 13, padding: '12px 0' }}>
            No saved contacts yet. Add your frequently used UPI addresses above for rapid payments!
          </p>
        ) : (
          <ul style={{ listStyle: 'none', display: 'flex', flexDirection: 'column', gap: 8, marginTop: 12 }}>
            {contacts.map((c) => {
              const initial = (c.nickname || c.vpa || '?').charAt(0).toUpperCase();
              return (
                <li
                  key={c.id}
                  style={{
                    display: 'flex',
                    alignItems: 'center',
                    justifyContent: 'space-between',
                    padding: '12px 14px',
                    background: 'rgba(15, 23, 42, 0.5)',
                    borderRadius: 10,
                    border: '1px solid var(--border-subtle)',
                  }}
                >
                  <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
                    <div className="user-avatar" style={{ width: 34, height: 34, fontSize: 14 }}>
                      {initial}
                    </div>
                    <div>
                      <div style={{ fontWeight: 700, color: '#f8fafc' }}>
                        {c.nickname || c.vpa}
                      </div>
                      {c.nickname && (
                        <div style={{ fontSize: 12, color: '#94a3b8' }}>{c.vpa}</div>
                      )}
                    </div>
                  </div>
                  <button
                    type="button"
                    className="danger"
                    style={{ margin: 0, padding: '6px 12px', fontSize: 12 }}
                    onClick={() => handleRemove(c.id)}
                  >
                    Remove
                  </button>
                </li>
              );
            })}
          </ul>
        )}
      </div>
    </div>
  );
}
