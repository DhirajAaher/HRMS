import React, { useCallback, useEffect, useState } from 'react';
import { employeeApi, performanceApi } from '../api/services';
import { extractErrorMessage } from '../api/axiosClient';
import { StatusBadge } from '../components/StatusBadge';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import { formatDateTime } from '../utils/formatters';

export function PerformancePage() {
  const { user, hasRole } = useAuth();
  const { showToast } = useToast();
  const canReview = hasRole('SUPER_ADMIN', 'HR_ADMIN', 'MANAGER');

  const [reviews, setReviews] = useState([]);
  const [candidatesForReview, setCandidatesForReview] = useState([]);
  const [loading, setLoading] = useState(true);

  const [modalOpen, setModalOpen] = useState(false);
  const [form, setForm] = useState({
    employeeId: '',
    reviewPeriod: `H2 ${new Date().getFullYear()}`,
    goals: '',
    achievements: '',
    feedback: '',
    rating: 4.5,
    status: 'SUBMITTED'
  });

  const [ackTarget, setAckTarget] = useState(null);
  const [ackComments, setAckComments] = useState('');

  const loadData = useCallback(async () => {
    setLoading(true);
    try {
      const list = await performanceApi.list({});
      setReviews(list || []);
      if (hasRole('SUPER_ADMIN', 'HR_ADMIN')) {
        const dir = await employeeApi.directory();
        setCandidatesForReview((dir || []).filter((e) => e.id !== user?.employeeId));
      } else if (hasRole('MANAGER')) {
        const team = await employeeApi.team();
        setCandidatesForReview(team || []);
      }
    } catch (err) {
      showToast(extractErrorMessage(err, 'Failed to load performance reviews'), 'danger');
    } finally {
      setLoading(false);
    }
  }, [hasRole, showToast, user?.employeeId]);

  useEffect(() => {
    loadData();
  }, [loadData]);

  const handleSaveReview = async (e) => {
    e.preventDefault();
    try {
      await performanceApi.create({
        ...form,
        employeeId: Number(form.employeeId),
        rating: Number(form.rating)
      });
      setModalOpen(false);
      setForm({ ...form, goals: '', achievements: '', feedback: '' });
      showToast('Performance review published');
      await loadData();
    } catch (err) {
      showToast(extractErrorMessage(err), 'danger');
    }
  };

  const handleAcknowledge = async (e) => {
    e.preventDefault();
    try {
      await performanceApi.acknowledge(ackTarget.id, ackComments);
      setAckTarget(null);
      setAckComments('');
      showToast('Review acknowledged');
      await loadData();
    } catch (err) {
      showToast(extractErrorMessage(err), 'danger');
    }
  };

  return (
    <div className="hrsp-card p-3 p-md-4">
      <div className="d-flex justify-content-between align-items-center mb-3">
        <div>
          <h5 className="fw-bold mb-0">Performance Management</h5>
          <div className="text-muted small">Goals, feedback, ratings, and review acknowledgements</div>
        </div>
        {canReview && (
          <button className="btn btn-primary btn-sm fw-semibold" onClick={() => setModalOpen(true)}>
            + New Performance Review
          </button>
        )}
      </div>

      {loading ? (
        <div className="text-center py-5">
          <div className="spinner-border text-primary" />
        </div>
      ) : reviews.length === 0 ? (
        <div className="text-center text-muted py-5">No performance reviews recorded yet.</div>
      ) : (
        <div className="row g-3">
          {reviews.map((pr) => (
            <div className="col-md-6" key={pr.id}>
              <div className="p-3 rounded border h-100 d-flex flex-column justify-content-between">
                <div>
                  <div className="d-flex justify-content-between align-items-start mb-2">
                    <div>
                      <h6 className="fw-bold mb-0">{pr.employeeName}</h6>
                      <div className="text-muted small">
                        {pr.employeeCode} · {pr.reviewPeriod}
                      </div>
                    </div>
                    <div className="d-flex align-items-center gap-2">
                      <span className="badge text-bg-warning bg-opacity-25 text-dark fw-bold">
                        <i className="bi bi-star-fill text-warning me-1" />
                        {pr.rating} / 5.0
                      </span>
                      <StatusBadge value={pr.status} />
                    </div>
                  </div>
                  <div className="small mb-2">
                    <strong>Goals:</strong> {pr.goals}
                  </div>
                  {pr.achievements && (
                    <div className="small mb-2">
                      <strong>Achievements:</strong> {pr.achievements}
                    </div>
                  )}
                  {pr.feedback && (
                    <div className="small mb-2">
                      <strong>Reviewer Feedback:</strong> {pr.feedback}
                    </div>
                  )}
                  {pr.employeeComments && (
                    <div className="small p-2 rounded bg-light border mb-2">
                      <strong>Employee Note:</strong> {pr.employeeComments}
                    </div>
                  )}
                </div>

                <div className="d-flex justify-content-between align-items-center pt-2 border-top small text-muted">
                  <span>
                    Reviewer: {pr.reviewerName || 'HR'} · {formatDateTime(pr.reviewedAt)}
                  </span>
                  {pr.employeeId === user?.employeeId && pr.status === 'SUBMITTED' && (
                    <button
                      className="btn btn-sm btn-outline-success"
                      onClick={() => {
                        setAckTarget(pr);
                        setAckComments('');
                      }}
                    >
                      Acknowledge
                    </button>
                  )}
                </div>
              </div>
            </div>
          ))}
        </div>
      )}

      {modalOpen && (
        <div className="modal d-block bg-dark bg-opacity-50" tabIndex="-1">
          <div className="modal-dialog modal-lg modal-dialog-centered">
            <form className="modal-content" onSubmit={handleSaveReview}>
              <div className="modal-header">
                <h5 className="modal-title fw-bold">Submit Performance Review</h5>
                <button type="button" className="btn-close" onClick={() => setModalOpen(false)} />
              </div>
              <div className="modal-body">
                <div className="row g-3">
                  <div className="col-md-6">
                    <label className="form-label small fw-semibold">Employee *</label>
                    <select
                      className="form-select"
                      required
                      value={form.employeeId}
                      onChange={(e) => setForm({ ...form, employeeId: e.target.value })}
                    >
                      <option value="">Select Employee</option>
                      {candidatesForReview.map((e) => (
                        <option key={e.id} value={e.id}>
                          {e.fullName} ({e.employeeCode})
                        </option>
                      ))}
                    </select>
                  </div>
                  <div className="col-md-3">
                    <label className="form-label small fw-semibold">Period *</label>
                    <input
                      type="text"
                      className="form-control"
                      required
                      value={form.reviewPeriod}
                      onChange={(e) => setForm({ ...form, reviewPeriod: e.target.value })}
                    />
                  </div>
                  <div className="col-md-3">
                    <label className="form-label small fw-semibold">Rating (1-5) *</label>
                    <input
                      type="number"
                      min={1}
                      max={5}
                      step="0.1"
                      className="form-control"
                      required
                      value={form.rating}
                      onChange={(e) => setForm({ ...form, rating: e.target.value })}
                    />
                  </div>
                  <div className="col-12">
                    <label className="form-label small fw-semibold">Goals *</label>
                    <textarea
                      className="form-control"
                      rows={2}
                      required
                      value={form.goals}
                      onChange={(e) => setForm({ ...form, goals: e.target.value })}
                    />
                  </div>
                  <div className="col-12">
                    <label className="form-label small fw-semibold">Key Achievements</label>
                    <textarea
                      className="form-control"
                      rows={2}
                      value={form.achievements}
                      onChange={(e) => setForm({ ...form, achievements: e.target.value })}
                    />
                  </div>
                  <div className="col-12">
                    <label className="form-label small fw-semibold">Manager Feedback</label>
                    <textarea
                      className="form-control"
                      rows={2}
                      value={form.feedback}
                      onChange={(e) => setForm({ ...form, feedback: e.target.value })}
                    />
                  </div>
                </div>
              </div>
              <div className="modal-footer">
                <button type="button" className="btn btn-light" onClick={() => setModalOpen(false)}>
                  Cancel
                </button>
                <button type="submit" className="btn btn-primary">
                  Publish Review
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {ackTarget && (
        <div className="modal d-block bg-dark bg-opacity-50" tabIndex="-1">
          <div className="modal-dialog modal-dialog-centered">
            <form className="modal-content" onSubmit={handleAcknowledge}>
              <div className="modal-header">
                <h5 className="modal-title fw-bold">Acknowledge Performance Review</h5>
                <button type="button" className="btn-close" onClick={() => setAckTarget(null)} />
              </div>
              <div className="modal-body">
                <p className="small text-muted">Period: {ackTarget.reviewPeriod}</p>
                <label className="form-label small fw-semibold">Your Comments (Optional)</label>
                <textarea
                  className="form-control"
                  rows={3}
                  value={ackComments}
                  onChange={(e) => setAckComments(e.target.value)}
                />
              </div>
              <div className="modal-footer">
                <button type="button" className="btn btn-light" onClick={() => setAckTarget(null)}>
                  Cancel
                </button>
                <button type="submit" className="btn btn-success">
                  Confirm Acknowledgement
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
