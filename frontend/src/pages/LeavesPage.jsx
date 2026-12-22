import React, { useCallback, useEffect, useState } from 'react';
import { leaveApi } from '../api/services';
import { extractErrorMessage } from '../api/axiosClient';
import { StatusBadge } from '../components/StatusBadge';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import { formatDate } from '../utils/formatters';

export function LeavesPage() {
  const { user, hasRole } = useAuth();
  const { showToast } = useToast();
  const canReview = hasRole('SUPER_ADMIN', 'HR_ADMIN', 'MANAGER');
  const isAdminOrHr = hasRole('SUPER_ADMIN', 'HR_ADMIN');

  const [tab, setTab] = useState('requests');
  const [balances, setBalances] = useState([]);
  const [leaveTypes, setLeaveTypes] = useState([]);
  const [requests, setRequests] = useState([]);
  const [statusFilter, setStatusFilter] = useState('');
  const [loading, setLoading] = useState(true);

  const [applyModal, setApplyModal] = useState(false);
  const [applyForm, setApplyForm] = useState({
    leaveTypeId: '',
    startDate: new Date().toISOString().slice(0, 10),
    endDate: new Date().toISOString().slice(0, 10),
    reason: ''
  });

  const [decisionTarget, setDecisionTarget] = useState(null);
  const [decisionAction, setDecisionAction] = useState('approve');
  const [decisionComment, setDecisionComment] = useState('');

  const [typeModal, setTypeModal] = useState(false);
  const [typeForm, setTypeForm] = useState({
    code: '',
    name: '',
    defaultDaysPerYear: 10,
    paid: true,
    carryForward: false,
    description: '',
    active: true
  });

  const loadData = useCallback(async () => {
    setLoading(true);
    try {
      const [typesData, reqPage, balData] = await Promise.all([
        leaveApi.types(false),
        leaveApi.list({ status: statusFilter || undefined, page: 0, size: 50 }),
        user?.employeeId ? leaveApi.myBalances() : Promise.resolve([])
      ]);
      setLeaveTypes(typesData || []);
      setRequests(reqPage?.content || []);
      setBalances(balData || []);
    } catch (err) {
      showToast(extractErrorMessage(err, 'Failed to load leave records'), 'danger');
    } finally {
      setLoading(false);
    }
  }, [showToast, statusFilter, user?.employeeId]);

  useEffect(() => {
    loadData();
  }, [loadData]);

  const handleApply = async (e) => {
    e.preventDefault();
    try {
      await leaveApi.apply({
        ...applyForm,
        leaveTypeId: Number(applyForm.leaveTypeId)
      });
      setApplyModal(false);
      setApplyForm({ ...applyForm, reason: '' });
      showToast('Leave application submitted');
      await loadData();
    } catch (err) {
      showToast(extractErrorMessage(err), 'danger');
    }
  };

  const submitDecision = async (e) => {
    e.preventDefault();
    try {
      if (decisionAction === 'approve') {
        await leaveApi.approve(decisionTarget.id, decisionComment);
        showToast('Leave request approved');
      } else {
        await leaveApi.reject(decisionTarget.id, decisionComment);
        showToast('Leave request rejected', 'warning');
      }
      setDecisionTarget(null);
      setDecisionComment('');
      await loadData();
    } catch (err) {
      showToast(extractErrorMessage(err), 'danger');
    }
  };

  const handleCancel = async (id) => {
    try {
      await leaveApi.cancel(id);
      showToast('Leave request cancelled');
      await loadData();
    } catch (err) {
      showToast(extractErrorMessage(err), 'danger');
    }
  };

  const handleCreateType = async (e) => {
    e.preventDefault();
    try {
      await leaveApi.createType({
        ...typeForm,
        defaultDaysPerYear: Number(typeForm.defaultDaysPerYear)
      });
      setTypeModal(false);
      setTypeForm({
        code: '',
        name: '',
        defaultDaysPerYear: 10,
        paid: true,
        carryForward: false,
        description: '',
        active: true
      });
      showToast('Leave type created');
      await loadData();
    } catch (err) {
      showToast(extractErrorMessage(err), 'danger');
    }
  };

  return (
    <div className="d-flex flex-column gap-4">
      {user?.employeeId && balances.length > 0 && (
        <div className="row g-3">
          {balances.map((b) => (
            <div className="col-sm-6 col-lg-3" key={b.id}>
              <div className="hrsp-card p-3 h-100">
                <div className="d-flex justify-content-between align-items-center mb-1">
                  <span className="fw-bold small">{b.leaveTypeName}</span>
                  <span className="badge text-bg-light border text-dark">{b.leaveTypeCode}</span>
                </div>
                <div className="fs-4 fw-bold text-primary tabular-nums">{b.remainingDays} days left</div>
                <div className="text-muted small">
                  Allocated: {b.allocatedDays} · Used: {b.usedDays}
                </div>
              </div>
            </div>
          ))}
        </div>
      )}

      <div className="hrsp-card p-3 p-md-4">
        <div className="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-3">
          <ul className="nav nav-pills">
            <li className="nav-item">
              <button className={`nav-link ${tab === 'requests' ? 'active' : ''}`} onClick={() => setTab('requests')}>
                Leave Requests
              </button>
            </li>
            {isAdminOrHr && (
              <li className="nav-item">
                <button className={`nav-link ${tab === 'types' ? 'active' : ''}`} onClick={() => setTab('types')}>
                  Leave Types ({leaveTypes.length})
                </button>
              </li>
            )}
          </ul>

          <div className="d-flex gap-2 align-items-center">
            {tab === 'requests' && (
              <select
                className="form-select form-select-sm"
                style={{ width: 150 }}
                value={statusFilter}
                onChange={(e) => setStatusFilter(e.target.value)}
              >
                <option value="">All Statuses</option>
                <option value="PENDING">Pending</option>
                <option value="APPROVED">Approved</option>
                <option value="REJECTED">Rejected</option>
                <option value="CANCELLED">Cancelled</option>
              </select>
            )}

            {user?.employeeId && tab === 'requests' && (
              <button
                className="btn btn-primary btn-sm fw-semibold"
                onClick={() => {
                  setApplyForm((f) => ({
                    ...f,
                    leaveTypeId: f.leaveTypeId || (leaveTypes.find((t) => t.active)?.id ?? '')
                  }));
                  setApplyModal(true);
                }}
              >
                <i className="bi bi-calendar-plus me-1" /> Apply for Leave
              </button>
            )}

            {isAdminOrHr && tab === 'types' && (
              <button className="btn btn-primary btn-sm fw-semibold" onClick={() => setTypeModal(true)}>
                <i className="bi bi-plus-lg me-1" /> New Leave Type
              </button>
            )}
          </div>
        </div>

        {loading ? (
          <div className="text-center py-5">
            <div className="spinner-border text-primary" />
          </div>
        ) : tab === 'requests' ? (
          <div className="table-responsive">
            <table className="table hrsp-table mb-0">
              <thead>
                <tr>
                  <th>Employee</th>
                  <th>Leave Type</th>
                  <th>Dates</th>
                  <th>Days</th>
                  <th>Reason</th>
                  <th>Status</th>
                  <th>Approver</th>
                  <th className="text-end">Actions</th>
                </tr>
              </thead>
              <tbody>
                {requests.length === 0 ? (
                  <tr>
                    <td colSpan={8} className="text-center text-muted py-4">
                      No leave requests found.
                    </td>
                  </tr>
                ) : (
                  requests.map((lr) => {
                    const isSelf = lr.employeeId === user?.employeeId;
                    return (
                      <tr key={lr.id}>
                        <td>
                          <div className="fw-semibold">{lr.employeeName}</div>
                          <div className="text-muted small">{lr.employeeCode}</div>
                        </td>
                        <td>
                          <span className="fw-medium">{lr.leaveTypeName}</span>
                        </td>
                        <td className="small">
                          {formatDate(lr.startDate)} – {formatDate(lr.endDate)}
                        </td>
                        <td className="tabular-nums fw-semibold">{lr.totalDays}</td>
                        <td className="small" style={{ maxWidth: 220 }}>
                          {lr.reason}
                        </td>
                        <td>
                          <StatusBadge value={lr.status} />
                        </td>
                        <td className="small">
                          {lr.approverName || '—'}
                          {lr.approverComment && (
                            <div className="text-muted" style={{ fontSize: '0.75rem' }}>
                              “{lr.approverComment}”
                            </div>
                          )}
                        </td>
                        <td className="text-end">
                          <div className="btn-group btn-group-sm">
                            {canReview && !isSelf && lr.status === 'PENDING' && (
                              <>
                                <button
                                  className="btn btn-outline-success"
                                  onClick={() => {
                                    setDecisionTarget(lr);
                                    setDecisionAction('approve');
                                    setDecisionComment('');
                                  }}
                                >
                                  Approve
                                </button>
                                <button
                                  className="btn btn-outline-danger"
                                  onClick={() => {
                                    setDecisionTarget(lr);
                                    setDecisionAction('reject');
                                    setDecisionComment('');
                                  }}
                                >
                                  Reject
                                </button>
                              </>
                            )}
                            {(isSelf || isAdminOrHr) &&
                              (lr.status === 'PENDING' || lr.status === 'APPROVED') && (
                                <button className="btn btn-outline-secondary" onClick={() => handleCancel(lr.id)}>
                                  Cancel
                                </button>
                              )}
                          </div>
                        </td>
                      </tr>
                    );
                  })
                )}
              </tbody>
            </table>
          </div>
        ) : (
          <div className="table-responsive">
            <table className="table hrsp-table mb-0">
              <thead>
                <tr>
                  <th>Code</th>
                  <th>Name</th>
                  <th>Default Days/Yr</th>
                  <th>Type</th>
                  <th>Carry Forward</th>
                  <th>Status</th>
                </tr>
              </thead>
              <tbody>
                {leaveTypes.map((lt) => (
                  <tr key={lt.id}>
                    <td>
                      <code>{lt.code}</code>
                    </td>
                    <td>
                      <div className="fw-semibold">{lt.name}</div>
                      <div className="text-muted small">{lt.description}</div>
                    </td>
                    <td className="tabular-nums">{lt.defaultDaysPerYear}</td>
                    <td>{lt.paid ? 'Paid' : 'Unpaid'}</td>
                    <td>{lt.carryForward ? 'Yes' : 'No'}</td>
                    <td>
                      <StatusBadge value={lt.active ? 'ACTIVE' : 'INACTIVE'} />
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>

      {/* Apply Leave Modal */}
      {applyModal && (
        <div className="modal d-block bg-dark bg-opacity-50" tabIndex="-1">
          <div className="modal-dialog modal-dialog-centered">
            <form className="modal-content" onSubmit={handleApply}>
              <div className="modal-header">
                <h5 className="modal-title fw-bold">Apply for Leave</h5>
                <button type="button" className="btn-close" onClick={() => setApplyModal(false)} />
              </div>
              <div className="modal-body">
                <div className="mb-3">
                  <label className="form-label small fw-semibold">Leave Type *</label>
                  <select
                    className="form-select"
                    required
                    value={applyForm.leaveTypeId}
                    onChange={(e) => setApplyForm({ ...applyForm, leaveTypeId: e.target.value })}
                  >
                    <option value="">Select Leave Type</option>
                    {leaveTypes
                      .filter((lt) => lt.active)
                      .map((lt) => (
                        <option key={lt.id} value={lt.id}>
                          {lt.name} ({lt.code})
                        </option>
                      ))}
                  </select>
                </div>
                <div className="row g-3 mb-3">
                  <div className="col-6">
                    <label className="form-label small fw-semibold">Start Date *</label>
                    <input
                      type="date"
                      className="form-control"
                      required
                      value={applyForm.startDate}
                      onChange={(e) => setApplyForm({ ...applyForm, startDate: e.target.value })}
                    />
                  </div>
                  <div className="col-6">
                    <label className="form-label small fw-semibold">End Date *</label>
                    <input
                      type="date"
                      className="form-control"
                      required
                      value={applyForm.endDate}
                      onChange={(e) => setApplyForm({ ...applyForm, endDate: e.target.value })}
                    />
                  </div>
                </div>
                <div className="mb-2">
                  <label className="form-label small fw-semibold">Reason *</label>
                  <textarea
                    className="form-control"
                    rows={3}
                    required
                    value={applyForm.reason}
                    onChange={(e) => setApplyForm({ ...applyForm, reason: e.target.value })}
                  />
                </div>
              </div>
              <div className="modal-footer">
                <button type="button" className="btn btn-light" onClick={() => setApplyModal(false)}>
                  Cancel
                </button>
                <button type="submit" className="btn btn-primary">
                  Submit Request
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Approve/Reject Modal */}
      {decisionTarget && (
        <div className="modal d-block bg-dark bg-opacity-50" tabIndex="-1">
          <div className="modal-dialog modal-dialog-centered">
            <form className="modal-content" onSubmit={submitDecision}>
              <div className="modal-header">
                <h5 className="modal-title fw-bold">
                  {decisionAction === 'approve' ? 'Approve Leave Request' : 'Reject Leave Request'}
                </h5>
                <button type="button" className="btn-close" onClick={() => setDecisionTarget(null)} />
              </div>
              <div className="modal-body">
                <p className="small">
                  <strong>{decisionTarget.employeeName}</strong> · {decisionTarget.leaveTypeName} (
                  {decisionTarget.totalDays} day(s): {formatDate(decisionTarget.startDate)} to{' '}
                  {formatDate(decisionTarget.endDate)})
                </p>
                <label className="form-label small fw-semibold">Comment / Note</label>
                <textarea
                  className="form-control"
                  rows={3}
                  value={decisionComment}
                  onChange={(e) => setDecisionComment(e.target.value)}
                  placeholder="Optional feedback..."
                />
              </div>
              <div className="modal-footer">
                <button type="button" className="btn btn-light" onClick={() => setDecisionTarget(null)}>
                  Cancel
                </button>
                <button
                  type="submit"
                  className={`btn ${decisionAction === 'approve' ? 'btn-success' : 'btn-danger'}`}
                >
                  Confirm {decisionAction === 'approve' ? 'Approval' : 'Rejection'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* New Leave Type Modal */}
      {typeModal && (
        <div className="modal d-block bg-dark bg-opacity-50" tabIndex="-1">
          <div className="modal-dialog modal-dialog-centered">
            <form className="modal-content" onSubmit={handleCreateType}>
              <div className="modal-header">
                <h5 className="modal-title fw-bold">Create Leave Type</h5>
                <button type="button" className="btn-close" onClick={() => setTypeModal(false)} />
              </div>
              <div className="modal-body">
                <div className="row g-3">
                  <div className="col-md-4">
                    <label className="form-label small fw-semibold">Code *</label>
                    <input
                      type="text"
                      className="form-control"
                      required
                      value={typeForm.code}
                      onChange={(e) => setTypeForm({ ...typeForm, code: e.target.value })}
                    />
                  </div>
                  <div className="col-md-8">
                    <label className="form-label small fw-semibold">Name *</label>
                    <input
                      type="text"
                      className="form-control"
                      required
                      value={typeForm.name}
                      onChange={(e) => setTypeForm({ ...typeForm, name: e.target.value })}
                    />
                  </div>
                  <div className="col-md-6">
                    <label className="form-label small fw-semibold">Days Per Year *</label>
                    <input
                      type="number"
                      min={0}
                      className="form-control"
                      required
                      value={typeForm.defaultDaysPerYear}
                      onChange={(e) => setTypeForm({ ...typeForm, defaultDaysPerYear: e.target.value })}
                    />
                  </div>
                  <div className="col-md-6 d-flex align-items-end gap-3 pb-1">
                    <div className="form-check">
                      <input
                        className="form-check-input"
                        type="checkbox"
                        checked={typeForm.paid}
                        onChange={(e) => setTypeForm({ ...typeForm, paid: e.target.checked })}
                      />
                      <label className="form-check-label small">Paid</label>
                    </div>
                    <div className="form-check">
                      <input
                        className="form-check-input"
                        type="checkbox"
                        checked={typeForm.carryForward}
                        onChange={(e) => setTypeForm({ ...typeForm, carryForward: e.target.checked })}
                      />
                      <label className="form-check-label small">Carry Fwd</label>
                    </div>
                  </div>
                  <div className="col-12">
                    <label className="form-label small fw-semibold">Description</label>
                    <input
                      type="text"
                      className="form-control"
                      value={typeForm.description}
                      onChange={(e) => setTypeForm({ ...typeForm, description: e.target.value })}
                    />
                  </div>
                </div>
              </div>
              <div className="modal-footer">
                <button type="button" className="btn btn-light" onClick={() => setTypeModal(false)}>
                  Cancel
                </button>
                <button type="submit" className="btn btn-primary">
                  Save Leave Type
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
