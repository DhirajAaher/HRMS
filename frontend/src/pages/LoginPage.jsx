import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { extractErrorMessage } from '../api/axiosClient';

const DEMO_ACCOUNTS = [
]

export function LoginPage() {
  const { login } = useAuth();
  const navigate = useNavigate();
  const [usernameOrEmail, setUsernameOrEmail] = useState('');
  const [password, setPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [error, setError] = useState('');
  const [submitting, setSubmitting] = useState(false);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    if (!usernameOrEmail.trim() || !password) {
      setError('Please enter both username/email and password.');
      return;
    }
    setSubmitting(true);
    try {
      await login({ usernameOrEmail: usernameOrEmail.trim(), password });
      navigate('/dashboard', { replace: true });
    } catch (err) {
      setError(extractErrorMessage(err, 'Invalid credentials. Please try again.'));
    } finally {
      setSubmitting(false);
    }
  };

  const applyDemo = (acc) => {
    setUsernameOrEmail(acc.username);
    setPassword(acc.password);
    setError('');
  };

  return (
    <div className="hrsp-login-wrapper">
      <div className="hrsp-login-card bg-white row g-0">
        <div
          className="col-lg-5 p-4 p-md-5 text-white d-flex flex-column justify-content-between"
          style={{ background: 'linear-gradient(160deg, #0f172a 0%, #1e3a8a 100%)' }}
        >
          <div>
            <div className="d-flex align-items-center gap-2 mb-4">
              <img src="/logo.png" alt="BlissApex Logo"
                style={{ width: 60, height: 60, objectFit: 'contain', borderRadius: 8 }}
              />
              <span className="fw-bold fs-5">BlissApex HRSP</span>
            </div>
            <h2 className="fw-bold mb-3">Centralized People &amp; HR Operations</h2>
            <p className="text-white-50 small lh-lg">
              Manage employee directories, real-time attendance, leave approvals, payroll
              processing, recruitment pipelines, and performance reviews from one unified
              platform.
            </p>
          </div>

          <div className="mt-4 pt-3 border-top border-light border-opacity-25">
            <div className="small text-white-50 mb-2">Role-based enterprise access</div>
            <div className="d-flex flex-wrap gap-2">
              <span className="badge bg-light bg-opacity-10 text-white fw-normal">JWT Secured</span>
              <span className="badge bg-light bg-opacity-10 text-white fw-normal">RBAC Enabled</span>
              <span className="badge bg-light bg-opacity-10 text-white fw-normal">MySQL Backed</span>
            </div>
          </div>
        </div>

        <div className="col-lg-7 p-4 p-md-5">
          <h3 className="fw-bold mb-1">Welcome Back</h3>
          <p className="text-muted small mb-4">Sign in with your BlissApex corporate credentials</p>

          {error && (
            <div className="alert alert-danger py-2 small d-flex align-items-center gap-2">
              <i className="bi bi-exclamation-circle-fill" />
              <span>{error}</span>
            </div>
          )}

          <form onSubmit={handleSubmit} noValidate>
            <div className="mb-3">
              <label className="form-label small fw-semibold">Username or Corporate Email</label>
              <div className="input-group">
                <span className="input-group-text bg-light">
                  <i className="bi bi-person" />
                </span>
                <input
                  type="text"
                  className="form-control"
                  placeholder="e.g. superadmin or hr@blissapex.com"
                  value={usernameOrEmail}
                  onChange={(e) => setUsernameOrEmail(e.target.value)}
                  autoFocus
                />
              </div>
            </div>

            <div className="mb-4">
              <label className="form-label small fw-semibold">Password</label>
              <div className="input-group">
                <span className="input-group-text bg-light">
                  <i className="bi bi-lock" />
                </span>
                <input
                  type={showPassword ? 'text' : 'password'}
                  className="form-control"
                  placeholder="Enter your password"
                  value={password}
                  onChange={(e) => setPassword(e.target.value)}
                />
                <button
                  type="button"
                  className="btn btn-outline-secondary"
                  onClick={() => setShowPassword((s) => !s)}
                  tabIndex={-1}
                >
                  <i className={`bi ${showPassword ? 'bi-eye-slash' : 'bi-eye'}`} />
                </button>
              </div>
            </div>

            <button
              type="submit"
              className="btn btn-primary w-100 py-2 fw-semibold"
              disabled={submitting}
            >
              {submitting ? (
                <>
                  <span className="spinner-border spinner-border-sm me-2" />
                  Signing in...
                </>
              ) : (
                'Sign In to Workspace'
              )}
            </button>
          </form>

          <div className="mt-4 pt-3 border-top">
            <div className="text-muted small fw-semibold mb-2">
              Quick Demo Credentials (Click to autofill):
            </div>
            <div className="row g-2">
              {DEMO_ACCOUNTS.map((acc) => (
                <div className="col-sm-6" key={acc.username}>
                  <button
                    type="button"
                    className="hrsp-demo-btn w-100"
                    onClick={() => applyDemo(acc)}
                  >
                    <div className="d-flex justify-content-between align-items-center">
                      <span className="small fw-semibold text-primary">{acc.label}</span>
                      <code className="small text-dark">{acc.username}</code>
                    </div>
                    <div className="text-muted" style={{ fontSize: '0.72rem' }}>
                      {acc.desc}
                    </div>
                  </button>
                </div>
              ))}
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}
