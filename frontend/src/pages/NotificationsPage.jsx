import React, { useCallback, useEffect, useState } from 'react';
import { departmentApi, notificationApi } from '../api/services';
import { extractErrorMessage } from '../api/axiosClient';
import { StatusBadge } from '../components/StatusBadge';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import { formatDateTime } from '../utils/formatters';

export function NotificationsPage() {
  const { hasRole } = useAuth();
  const { showToast } = useToast();
  const [items, setItems] = useState([]);
  const [departments, setDepartments] = useState([]);
  const [loading, setLoading] = useState(true);
  const [showModal, setShowModal] = useState(false);
  const [form, setForm] = useState({ title: '', message: '', departmentId: '' });
  const [sending, setSending] = useState(false);

  const canBroadcast = hasRole('SUPER_ADMIN', 'HR_ADMIN');

  const loadData = useCallback(async () => {
    try {
      const page = await notificationApi.list({ page: 0, size: 50 });
      setItems(page?.content || []);
      if (canBroadcast) {
        const depts = await departmentApi.list({ active: true });
        setDepartments(depts || []);
      }
    } catch (err) {
      showToast(extractErrorMessage(err, 'Failed to load notifications'), 'danger');
    } finally {
      setLoading(false);
    }
  }, [canBroadcast, showToast]);

  useEffect(() => {
    loadData();
  }, [loadData]);

  const handleMarkRead = async (id) => {
    try {
      await notificationApi.markRead(id);
      setItems((prev) => prev.map((n) => (n.id === id ? { ...n, read: true } : n)));
    } catch (err) {
      showToast(extractErrorMessage(err), 'danger');
    }
  };

  const handleMarkAll = async () => {
    try {
      await notificationApi.markAllRead();
      setItems((prev) => prev.map((n) => ({ ...n, read: true })));
      showToast('All notifications marked as read');
    } catch (err) {
      showToast(extractErrorMessage(err), 'danger');
    }
  };

  const handleBroadcast = async (e) => {
    e.preventDefault();
    setSending(true);
    try {
      const res = await notificationApi.broadcast({
        title: form.title,
        message: form.message,
        departmentId: form.departmentId ? Number(form.departmentId) : null
      });
      showToast(`Announcement sent to ${res.recipientCount} recipient(s)`);
      setForm({ title: '', message: '', departmentId: '' });
      setShowModal(false);
      await loadData();
    } catch (err) {
      showToast(extractErrorMessage(err, 'Failed to send announcement'), 'danger');
    } finally {
      setSending(false);
    }
  };

  return (
    <div className="hrsp-card p-3 p-md-4">
      <div className="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-3">
        <div>
          <h5 className="fw-bold mb-0">Notification Center</h5>
          <div className="text-muted small">Leave decisions, attendance alerts, payroll updates &amp; HR announcements</div>
        </div>
        <div className="d-flex gap-2">
          <button className="btn btn-outline-secondary btn-sm" onClick={handleMarkAll}>
            <i className="bi bi-check2-all me-1" /> Mark All Read
          </button>
          {canBroadcast && (
            <button className="btn btn-primary btn-sm" onClick={() => setShowModal(true)}>
              <i className="bi bi-megaphone-fill me-1" /> Send Announcement
            </button>
          )}
        </div>
      </div>

      {loading ? (
        <div className="text-center py-5">
          <div className="spinner-border text-primary" />
        </div>
      ) : items.length === 0 ? (
        <div className="text-center text-muted py-5">
          <i className="bi bi-bell-slash fs-2 d-block mb-2" />
          No notifications yet.
        </div>
      ) : (
        <div className="list-group">
          {items.map((n) => (
            <div
              key={n.id}
              className={`list-group-item list-group-item-action d-flex justify-content-between align-items-start gap-3 ${
                !n.read ? 'bg-primary bg-opacity-10 border-primary border-opacity-25' : ''
              }`}
            >
              <div>
                <div className="d-flex align-items-center gap-2 mb-1">
                  <StatusBadge value={n.type} />
                  <span className="fw-semibold">{n.title}</span>
                  {!n.read && <span className="badge bg-primary rounded-pill">New</span>}
                </div>
                <p className="mb-1 small text-dark">{n.message}</p>
                <div className="text-muted" style={{ fontSize: '0.75rem' }}>
                  {formatDateTime(n.createdAt)}
                </div>
              </div>
              {!n.read && (
                <button
                  className="btn btn-sm btn-outline-primary flex-shrink-0"
                  onClick={() => handleMarkRead(n.id)}
                >
                  Mark Read
                </button>
              )}
            </div>
          ))}
        </div>
      )}

      {showModal && (
        <div className="modal d-block bg-dark bg-opacity-50" tabIndex="-1">
          <div className="modal-dialog modal-dialog-centered">
            <form className="modal-content" onSubmit={handleBroadcast}>
              <div className="modal-header">
                <h5 className="modal-title fw-bold">Broadcast HR Announcement</h5>
                <button type="button" className="btn-close" onClick={() => setShowModal(false)} />
              </div>
              <div className="modal-body">
                <div className="mb-3">
                  <label className="form-label small fw-semibold">Target Audience</label>
                  <select
                    className="form-select"
                    value={form.departmentId}
                    onChange={(e) => setForm({ ...form, departmentId: e.target.value })}
                  >
                    <option value="">All Active Company Users</option>
                    {departments.map((d) => (
                      <option key={d.id} value={d.id}>
                        {d.name} Department Only
                      </option>
                    ))}
                  </select>
                </div>
                <div className="mb-3">
                  <label className="form-label small fw-semibold">Title</label>
                  <input
                    type="text"
                    className="form-control"
                    required
                    value={form.title}
                    onChange={(e) => setForm({ ...form, title: e.target.value })}
                  />
                </div>
                <div className="mb-2">
                  <label className="form-label small fw-semibold">Message</label>
                  <textarea
                    className="form-control"
                    rows={4}
                    required
                    value={form.message}
                    onChange={(e) => setForm({ ...form, message: e.target.value })}
                  />
                </div>
              </div>
              <div className="modal-footer">
                <button type="button" className="btn btn-light" onClick={() => setShowModal(false)}>
                  Cancel
                </button>
                <button type="submit" className="btn btn-primary" disabled={sending}>
                  {sending ? 'Sending...' : 'Send Announcement'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
