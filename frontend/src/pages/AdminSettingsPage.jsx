import React, { useCallback, useEffect, useState } from 'react';
import { auditApi, settingsApi, userApi } from '../api/services';
import { extractErrorMessage } from '../api/axiosClient';
import { StatusBadge } from '../components/StatusBadge';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import { formatDateTime } from '../utils/formatters';

export function AdminSettingsPage() {
  const { setCompanySettings } = useAuth();
  const { showToast } = useToast();

  const [tab, setTab] = useState('users');
  const [users, setUsers] = useState([]);
  const [auditLogs, setAuditLogs] = useState([]);
  const [settingsForm, setSettingsForm] = useState(null);
  const [loading, setLoading] = useState(true);

  const [userModal, setUserModal] = useState(false);
  const [editingUser, setEditingUser] = useState(null);
  const [userForm, setUserForm] = useState({
    username: '',
    email: '',
    password: '',
    fullName: '',
    role: 'EMPLOYEE',
    active: true
  });

  const [resetUser, setResetUser] = useState(null);
  const [newPassword, setNewPassword] = useState('');

  const loadAll = useCallback(async () => {
    setLoading(true);
    try {
      const [userPage, cfg, logsPage] = await Promise.all([
        userApi.list({ page: 0, size: 50 }),
        settingsApi.get(),
        auditApi.list({ page: 0, size: 50 })
      ]);
      setUsers(userPage?.content || []);
      setSettingsForm(cfg);
      setAuditLogs(logsPage?.content || []);
    } catch (err) {
      showToast(extractErrorMessage(err, 'Failed to load admin console'), 'danger');
    } finally {
      setLoading(false);
    }
  }, [showToast]);

  useEffect(() => {
    loadAll();
  }, [loadAll]);

  const openCreateUser = () => {
    setEditingUser(null);
    setUserForm({ username: '', email: '', password: '', fullName: '', role: 'EMPLOYEE', active: true });
    setUserModal(true);
  };

  const openEditUser = (u) => {
    setEditingUser(u);
    setUserForm({
      username: u.username,
      email: u.email,
      password: '',
      fullName: u.fullName,
      role: u.role,
      active: u.active
    });
    setUserModal(true);
  };

  const handleSaveUser = async (e) => {
    e.preventDefault();
    try {
      if (editingUser) {
        await userApi.update(editingUser.id, {
          email: userForm.email,
          fullName: userForm.fullName,
          role: userForm.role,
          active: userForm.active
        });
        showToast('User updated');
      } else {
        await userApi.create(userForm);
        showToast('User account created');
      }
      setUserModal(false);
      await loadAll();
    } catch (err) {
      showToast(extractErrorMessage(err), 'danger');
    }
  };

  const handleResetPassword = async (e) => {
    e.preventDefault();
    try {
      await userApi.resetPassword(resetUser.id, newPassword);
      setResetUser(null);
      setNewPassword('');
      showToast('Password reset successfully');
    } catch (err) {
      showToast(extractErrorMessage(err), 'danger');
    }
  };

  const handleSaveSettings = async (e) => {
    e.preventDefault();
    try {
      const updated = await settingsApi.update({
        ...settingsForm,
        gracePeriodMinutes: Number(settingsForm.gracePeriodMinutes),
        halfDayHoursThreshold: Number(settingsForm.halfDayHoursThreshold),
        standardWorkingDays: Number(settingsForm.standardWorkingDays)
      });
      setSettingsForm(updated);
      setCompanySettings(updated);
      showToast('Company settings updated');
    } catch (err) {
      showToast(extractErrorMessage(err), 'danger');
    }
  };

  return (
    <div className="hrsp-card p-3 p-md-4">
      <div className="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-3">
        <ul className="nav nav-pills">
          <li className="nav-item">
            <button className={`nav-link ${tab === 'users' ? 'active' : ''}`} onClick={() => setTab('users')}>
              Users &amp; Roles ({users.length})
            </button>
          </li>
          <li className="nav-item">
            <button className={`nav-link ${tab === 'settings' ? 'active' : ''}`} onClick={() => setTab('settings')}>
              Company Settings
            </button>
          </li>
          <li className="nav-item">
            <button className={`nav-link ${tab === 'audit' ? 'active' : ''}`} onClick={() => setTab('audit')}>
              Audit Logs
            </button>
          </li>
        </ul>

        {tab === 'users' && (
          <button className="btn btn-primary btn-sm fw-semibold" onClick={openCreateUser}>
            + Create User
          </button>
        )}
      </div>

      {loading ? (
        <div className="text-center py-5">
          <div className="spinner-border text-primary" />
        </div>
      ) : tab === 'users' ? (
        <div className="table-responsive">
          <table className="table hrsp-table mb-0">
            <thead>
              <tr>
                <th>Username</th>
                <th>Full Name</th>
                <th>Email</th>
                <th>Role</th>
                <th>Last Login</th>
                <th>Status</th>
                <th className="text-end">Actions</th>
              </tr>
            </thead>
            <tbody>
              {users.map((u) => (
                <tr key={u.id}>
                  <td><code>{u.username}</code></td>
                  <td className="fw-semibold">{u.fullName}</td>
                  <td>{u.email}</td>
                  <td><StatusBadge value={u.role} /></td>
                  <td className="small">{formatDateTime(u.lastLoginAt)}</td>
                  <td><StatusBadge value={u.active ? 'ACTIVE' : 'INACTIVE'} /></td>
                  <td className="text-end">
                    <div className="btn-group btn-group-sm">
                      <button className="btn btn-outline-primary" onClick={() => openEditUser(u)}>
                        Edit
                      </button>
                      <button
                        className="btn btn-outline-secondary"
                        onClick={() => {
                          setResetUser(u);
                          setNewPassword('');
                        }}
                      >
                        Reset Pwd
                      </button>
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      ) : tab === 'settings' && settingsForm ? (
        <form onSubmit={handleSaveSettings} className="row g-3" style={{ maxWidth: 820 }}>
          <div className="col-md-6">
            <label className="form-label small fw-semibold">Company Name *</label>
            <input
              type="text"
              className="form-control"
              required
              value={settingsForm.companyName}
              onChange={(e) => setSettingsForm({ ...settingsForm, companyName: e.target.value })}
            />
          </div>
          <div className="col-md-6">
            <label className="form-label small fw-semibold">Company Email</label>
            <input
              type="email"
              className="form-control"
              value={settingsForm.companyEmail || ''}
              onChange={(e) => setSettingsForm({ ...settingsForm, companyEmail: e.target.value })}
            />
          </div>
          <div className="col-md-6">
            <label className="form-label small fw-semibold">Phone</label>
            <input
              type="text"
              className="form-control"
              value={settingsForm.companyPhone || ''}
              onChange={(e) => setSettingsForm({ ...settingsForm, companyPhone: e.target.value })}
            />
          </div>
          <div className="col-md-6">
            <label className="form-label small fw-semibold">Website</label>
            <input
              type="text"
              className="form-control"
              value={settingsForm.website || ''}
              onChange={(e) => setSettingsForm({ ...settingsForm, website: e.target.value })}
            />
          </div>
          <div className="col-12">
            <label className="form-label small fw-semibold">Headquarters Address</label>
            <input
              type="text"
              className="form-control"
              value={settingsForm.address || ''}
              onChange={(e) => setSettingsForm({ ...settingsForm, address: e.target.value })}
            />
          </div>
          <div className="col-md-4">
            <label className="form-label small fw-semibold">Work Start Time *</label>
            <input
              type="time"
              className="form-control"
              required
              value={settingsForm.workStartTime}
              onChange={(e) => setSettingsForm({ ...settingsForm, workStartTime: e.target.value })}
            />
          </div>
          <div className="col-md-4">
            <label className="form-label small fw-semibold">Work End Time *</label>
            <input
              type="time"
              className="form-control"
              required
              value={settingsForm.workEndTime}
              onChange={(e) => setSettingsForm({ ...settingsForm, workEndTime: e.target.value })}
            />
          </div>
          <div className="col-md-4">
            <label className="form-label small fw-semibold">Late Grace Period (min)</label>
            <input
              type="number"
              min={0}
              max={120}
              className="form-control"
              value={settingsForm.gracePeriodMinutes}
              onChange={(e) => setSettingsForm({ ...settingsForm, gracePeriodMinutes: e.target.value })}
            />
          </div>
          <div className="col-md-4">
            <label className="form-label small fw-semibold">Half-Day Threshold (hrs)</label>
            <input
              type="number"
              step="0.5"
              min={1}
              max={12}
              className="form-control"
              value={settingsForm.halfDayHoursThreshold}
              onChange={(e) => setSettingsForm({ ...settingsForm, halfDayHoursThreshold: e.target.value })}
            />
          </div>
          <div className="col-md-4">
            <label className="form-label small fw-semibold">Standard Working Days/Mo</label>
            <input
              type="number"
              min={15}
              max={31}
              className="form-control"
              value={settingsForm.standardWorkingDays}
              onChange={(e) => setSettingsForm({ ...settingsForm, standardWorkingDays: e.target.value })}
            />
          </div>
          <div className="col-md-4">
            <label className="form-label small fw-semibold">Currency Code</label>
            <input
              type="text"
              className="form-control"
              value={settingsForm.currencyCode}
              onChange={(e) => setSettingsForm({ ...settingsForm, currencyCode: e.target.value })}
            />
          </div>
          <div className="col-12 pt-2">
            <button type="submit" className="btn btn-primary fw-semibold">
              Save Company Settings
            </button>
          </div>
        </form>
      ) : (
        <div className="table-responsive">
          <table className="table hrsp-table mb-0">
            <thead>
              <tr>
                <th>Timestamp</th>
                <th>Actor</th>
                <th>Action</th>
                <th>Entity</th>
                <th>Details</th>
              </tr>
            </thead>
            <tbody>
              {auditLogs.map((a) => (
                <tr key={a.id}>
                  <td className="small text-nowrap">{formatDateTime(a.createdAt)}</td>
                  <td>
                    <code>{a.actorUsername}</code>
                    <div className="text-muted" style={{ fontSize: '0.72rem' }}>
                      {a.actorRole}
                    </div>
                  </td>
                  <td className="fw-semibold small">{a.action}</td>
                  <td className="small">
                    {a.entityType}
                    {a.entityId ? ` #${a.entityId}` : ''}
                  </td>
                  <td className="small">{a.details}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      {/* User Modal */}
      {userModal && (
        <div className="modal d-block bg-dark bg-opacity-50" tabIndex="-1">
          <div className="modal-dialog modal-dialog-centered">
            <form className="modal-content" onSubmit={handleSaveUser}>
              <div className="modal-header">
                <h5 className="modal-title fw-bold">{editingUser ? 'Edit User' : 'Create User Account'}</h5>
                <button type="button" className="btn-close" onClick={() => setUserModal(false)} />
              </div>
              <div className="modal-body">
                <div className="row g-3">
                  {!editingUser && (
                    <div className="col-12">
                      <label className="form-label small fw-semibold">Username *</label>
                      <input
                        type="text"
                        className="form-control"
                        required
                        value={userForm.username}
                        onChange={(e) => setUserForm({ ...userForm, username: e.target.value })}
                      />
                    </div>
                  )}
                  <div className="col-12">
                    <label className="form-label small fw-semibold">Full Name *</label>
                    <input
                      type="text"
                      className="form-control"
                      required
                      value={userForm.fullName}
                      onChange={(e) => setUserForm({ ...userForm, fullName: e.target.value })}
                    />
                  </div>
                  <div className="col-12">
                    <label className="form-label small fw-semibold">Email *</label>
                    <input
                      type="email"
                      className="form-control"
                      required
                      value={userForm.email}
                      onChange={(e) => setUserForm({ ...userForm, email: e.target.value })}
                    />
                  </div>
                  {!editingUser && (
                    <div className="col-12">
                      <label className="form-label small fw-semibold">Password *</label>
                      <input
                        type="password"
                        className="form-control"
                        required
                        minLength={6}
                        value={userForm.password}
                        onChange={(e) => setUserForm({ ...userForm, password: e.target.value })}
                      />
                    </div>
                  )}
                  <div className="col-6">
                    <label className="form-label small fw-semibold">Role *</label>
                    <select
                      className="form-select"
                      value={userForm.role}
                      onChange={(e) => setUserForm({ ...userForm, role: e.target.value })}
                    >
                      <option value="EMPLOYEE">Employee</option>
                      <option value="MANAGER">Manager</option>
                      <option value="HR_ADMIN">HR Admin</option>
                      <option value="SUPER_ADMIN">Super Admin</option>
                    </select>
                  </div>
                  <div className="col-6 d-flex align-items-end pb-2">
                    <div className="form-check form-switch">
                      <input
                        className="form-check-input"
                        type="checkbox"
                        checked={userForm.active}
                        onChange={(e) => setUserForm({ ...userForm, active: e.target.checked })}
                      />
                      <label className="form-check-label small">Active</label>
                    </div>
                  </div>
                </div>
              </div>
              <div className="modal-footer">
                <button type="button" className="btn btn-light" onClick={() => setUserModal(false)}>
                  Cancel
                </button>
                <button type="submit" className="btn btn-primary">
                  Save User
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Reset Password Modal */}
      {resetUser && (
        <div className="modal d-block bg-dark bg-opacity-50" tabIndex="-1">
          <div className="modal-dialog modal-dialog-centered">
            <form className="modal-content" onSubmit={handleResetPassword}>
              <div className="modal-header">
                <h5 className="modal-title fw-bold">Reset Password — {resetUser.username}</h5>
                <button type="button" className="btn-close" onClick={() => setResetUser(null)} />
              </div>
              <div className="modal-body">
                <label className="form-label small fw-semibold">New Password *</label>
                <input
                  type="password"
                  className="form-control"
                  required
                  minLength={6}
                  value={newPassword}
                  onChange={(e) => setNewPassword(e.target.value)}
                />
              </div>
              <div className="modal-footer">
                <button type="button" className="btn btn-light" onClick={() => setResetUser(null)}>
                  Cancel
                </button>
                <button type="submit" className="btn btn-primary">
                  Update Password
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
