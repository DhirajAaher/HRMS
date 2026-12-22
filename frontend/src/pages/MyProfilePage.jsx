import React, { useEffect, useState } from 'react';
import { authApi, employeeApi } from '../api/services';
import { extractErrorMessage } from '../api/axiosClient';
import { StatusBadge } from '../components/StatusBadge';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import { formatDate, roleLabel } from '../utils/formatters';

export function MyProfilePage() {
  const { user } = useAuth();
  const { showToast } = useToast();
  const [profile, setProfile] = useState(null);
  const [loading, setLoading] = useState(true);
  const [contactForm, setContactForm] = useState({
    phone: '',
    address: '',
    emergencyContactName: '',
    emergencyContactPhone: ''
  });
  const [savingProfile, setSavingProfile] = useState(false);

  const [pwdForm, setPwdForm] = useState({
    currentPassword: '',
    newPassword: '',
    confirmPassword: ''
  });
  const [savingPwd, setSavingPwd] = useState(false);

  useEffect(() => {
    const load = async () => {
      try {
        const emp = await employeeApi.me();
        setProfile(emp);
        setContactForm({
          phone: emp.phone || '',
          address: emp.address || '',
          emergencyContactName: emp.emergencyContactName || '',
          emergencyContactPhone: emp.emergencyContactPhone || ''
        });
      } catch {
        setProfile(null);
      } finally {
        setLoading(false);
      }
    };
    load();
  }, []);

  const handleSaveProfile = async (e) => {
    e.preventDefault();
    setSavingProfile(true);
    try {
      const updated = await employeeApi.updateMe(contactForm);
      setProfile(updated);
      showToast('Personal contact details updated');
    } catch (err) {
      showToast(extractErrorMessage(err, 'Failed to update profile'), 'danger');
    } finally {
      setSavingProfile(false);
    }
  };

  const handleChangePassword = async (e) => {
    e.preventDefault();
    if (pwdForm.newPassword.length < 6) {
      showToast('New password must be at least 6 characters', 'danger');
      return;
    }
    if (pwdForm.newPassword !== pwdForm.confirmPassword) {
      showToast('New password and confirmation do not match', 'danger');
      return;
    }
    setSavingPwd(true);
    try {
      await authApi.changePassword({
        currentPassword: pwdForm.currentPassword,
        newPassword: pwdForm.newPassword
      });
      setPwdForm({ currentPassword: '', newPassword: '', confirmPassword: '' });
      showToast('Password updated successfully');
    } catch (err) {
      showToast(extractErrorMessage(err, 'Password change failed'), 'danger');
    } finally {
      setSavingPwd(false);
    }
  };

  if (loading) {
    return (
      <div className="d-flex justify-content-center py-5">
        <div className="spinner-border text-primary" />
      </div>
    );
  }

  return (
    <div className="row g-4">
      <div className="col-lg-7">
        <div className="hrsp-card p-4 mb-4">
          <div className="d-flex justify-content-between align-items-start mb-3">
            <div>
              <h5 className="fw-bold mb-1">{profile?.fullName || user?.fullName}</h5>
              <div className="text-muted small">
                {profile?.employeeCode ? `${profile.employeeCode} · ` : ''}
                {profile?.designationTitle || roleLabel(user?.role)}
                {profile?.departmentName ? ` · ${profile.departmentName}` : ''}
              </div>
            </div>
            {profile?.status && <StatusBadge value={profile.status} />}
          </div>

          {profile ? (
            <>
              <div className="row g-3 small mb-4">
                <div className="col-sm-6">
                  <div className="text-muted">Corporate Email</div>
                  <div className="fw-medium">{profile.email}</div>
                </div>
                <div className="col-sm-6">
                  <div className="text-muted">Reporting Manager</div>
                  <div className="fw-medium">{profile.managerName || '—'}</div>
                </div>
                <div className="col-sm-6">
                  <div className="text-muted">Joining Date</div>
                  <div className="fw-medium">{formatDate(profile.joiningDate)}</div>
                </div>
                <div className="col-sm-6">
                  <div className="text-muted">Work Location</div>
                  <div className="fw-medium">{profile.workLocation || '—'}</div>
                </div>
                <div className="col-sm-6">
                  <div className="text-muted">National ID</div>
                  <div className="fw-medium">{profile.nationalId || '—'}</div>
                </div>
                <div className="col-sm-6">
                  <div className="text-muted">Bank Account</div>
                  <div className="fw-medium">
                    {profile.bankAccountNumber ? `${profile.bankAccountNumber} (${profile.ifscCode || ''})` : '—'}
                  </div>
                </div>
              </div>

              <hr />
              <h6 className="fw-bold mb-3">Update Personal Contact Information</h6>
              <form onSubmit={handleSaveProfile}>
                <div className="row g-3">
                  <div className="col-md-6">
                    <label className="form-label small fw-semibold">Phone Number</label>
                    <input
                      type="text"
                      className="form-control"
                      value={contactForm.phone}
                      onChange={(e) => setContactForm({ ...contactForm, phone: e.target.value })}
                    />
                  </div>
                  <div className="col-md-6">
                    <label className="form-label small fw-semibold">Address</label>
                    <input
                      type="text"
                      className="form-control"
                      value={contactForm.address}
                      onChange={(e) => setContactForm({ ...contactForm, address: e.target.value })}
                    />
                  </div>
                  <div className="col-md-6">
                    <label className="form-label small fw-semibold">Emergency Contact Name</label>
                    <input
                      type="text"
                      className="form-control"
                      value={contactForm.emergencyContactName}
                      onChange={(e) => setContactForm({ ...contactForm, emergencyContactName: e.target.value })}
                    />
                  </div>
                  <div className="col-md-6">
                    <label className="form-label small fw-semibold">Emergency Contact Phone</label>
                    <input
                      type="text"
                      className="form-control"
                      value={contactForm.emergencyContactPhone}
                      onChange={(e) => setContactForm({ ...contactForm, emergencyContactPhone: e.target.value })}
                    />
                  </div>
                </div>
                <div className="mt-3">
                  <button type="submit" className="btn btn-primary" disabled={savingProfile}>
                    {savingProfile ? 'Saving...' : 'Save Contact Details'}
                  </button>
                </div>
              </form>
            </>
          ) : (
            <div className="alert alert-info mb-0 small">
              Your user account ({user?.username}) is not linked to an employee record yet.
            </div>
          )}
        </div>
      </div>

      <div className="col-lg-5">
        <div className="hrsp-card p-4">
          <h6 className="fw-bold mb-3">Account Security &amp; Password</h6>
          <div className="small text-muted mb-3">
            Signed in as <strong>{user?.username}</strong> ({user?.email})
          </div>
          <form onSubmit={handleChangePassword}>
            <div className="mb-3">
              <label className="form-label small fw-semibold">Current Password</label>
              <input
                type="password"
                className="form-control"
                required
                value={pwdForm.currentPassword}
                onChange={(e) => setPwdForm({ ...pwdForm, currentPassword: e.target.value })}
              />
            </div>
            <div className="mb-3">
              <label className="form-label small fw-semibold">New Password</label>
              <input
                type="password"
                className="form-control"
                required
                minLength={6}
                value={pwdForm.newPassword}
                onChange={(e) => setPwdForm({ ...pwdForm, newPassword: e.target.value })}
              />
            </div>
            <div className="mb-3">
              <label className="form-label small fw-semibold">Confirm New Password</label>
              <input
                type="password"
                className="form-control"
                required
                value={pwdForm.confirmPassword}
                onChange={(e) => setPwdForm({ ...pwdForm, confirmPassword: e.target.value })}
              />
            </div>
            <button type="submit" className="btn btn-outline-primary w-100" disabled={savingPwd}>
              {savingPwd ? 'Updating...' : 'Change Password'}
            </button>
          </form>
        </div>
      </div>
    </div>
  );
}
