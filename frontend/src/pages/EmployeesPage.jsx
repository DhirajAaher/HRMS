import React, { useCallback, useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { departmentApi, designationApi, employeeApi } from '../api/services';
import { extractErrorMessage } from '../api/axiosClient';
import { StatusBadge } from '../components/StatusBadge';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import { formatDate, getInitials } from '../utils/formatters';

const EMPTY_FORM = {
  employeeCode: '',
  firstName: '',
  lastName: '',
  email: '',
  phone: '',
  dateOfBirth: '',
  gender: 'PREFER_NOT_TO_SAY',
  address: '',
  emergencyContactName: '',
  emergencyContactPhone: '',
  nationalId: '',
  bankAccountNumber: '',
  ifscCode: '',
  joiningDate: new Date().toISOString().slice(0, 10),
  employmentType: 'FULL_TIME',
  status: 'ACTIVE',
  workLocation: 'Bengaluru HQ',
  departmentId: '',
  designationId: '',
  managerId: '',
  createUserAccount: true,
  hasLinkedUser: false,
  originalRole: 'EMPLOYEE',
  username: '',
  password: '',
  role: 'EMPLOYEE'
};

export function EmployeesPage() {
  const { hasRole } = useAuth();
  const { showToast } = useToast();
  const navigate = useNavigate();
  const canManage = hasRole('SUPER_ADMIN', 'HR_ADMIN');

  const [employees, setEmployees] = useState([]);
  const [departments, setDepartments] = useState([]);
  const [designations, setDesignations] = useState([]);
  const [directory, setDirectory] = useState([]);
  const [loading, setLoading] = useState(true);

  const [filters, setFilters] = useState({ q: '', departmentId: '', status: '' });
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(1);

  const [showFormModal, setShowFormModal] = useState(false);
  const [editingId, setEditingId] = useState(null);
  const [form, setForm] = useState(EMPTY_FORM);
  const [saving, setSaving] = useState(false);

  const [viewEmployee, setViewEmployee] = useState(null);

  const loadReferenceData = useCallback(async () => {
    try {
      const [depts, desigs, dir] = await Promise.all([
        departmentApi.list({}),
        designationApi.list({}),
        employeeApi.directory()
      ]);
      setDepartments(depts || []);
      setDesignations(desigs || []);
      setDirectory(dir || []);
    } catch {
      // ignore
    }
  }, []);

  const loadEmployees = useCallback(async () => {
    setLoading(true);
    try {
      const res = await employeeApi.search({
        q: filters.q || undefined,
        departmentId: filters.departmentId || undefined,
        status: filters.status || undefined,
        page,
        size: 10
      });
      setEmployees(res.content || []);
      setTotalPages(Math.max(1, res.totalPages || 1));
    } catch (err) {
      showToast(extractErrorMessage(err, 'Failed to fetch employees'), 'danger');
    } finally {
      setLoading(false);
    }
  }, [filters, page, showToast]);

  useEffect(() => {
    loadReferenceData();
  }, [loadReferenceData]);

  useEffect(() => {
    loadEmployees();
  }, [loadEmployees]);

  const openCreate = () => {
    setEditingId(null);
    setForm(EMPTY_FORM);
    setShowFormModal(true);
  };

  const openEdit = async (emp) => {
    try {
      const detail = await employeeApi.getById(emp.id);
      setEditingId(emp.id);
      setForm({
        employeeCode: detail.employeeCode || '',
        firstName: detail.firstName || '',
        lastName: detail.lastName || '',
        email: detail.email || '',
        phone: detail.phone || '',
        dateOfBirth: detail.dateOfBirth || '',
        gender: detail.gender || 'PREFER_NOT_TO_SAY',
        address: detail.address || '',
        emergencyContactName: detail.emergencyContactName || '',
        emergencyContactPhone: detail.emergencyContactPhone || '',
        nationalId: detail.nationalId || '',
        bankAccountNumber: detail.bankAccountNumber || '',
        ifscCode: detail.ifscCode || '',
        joiningDate: detail.joiningDate || '',
        employmentType: detail.employmentType || 'FULL_TIME',
        status: detail.status || 'ACTIVE',
        workLocation: detail.workLocation || '',
        departmentId: detail.departmentId || '',
        designationId: detail.designationId || '',
        managerId: detail.managerId || '',
        createUserAccount: false,
        hasLinkedUser: Boolean(detail.userId),
        originalRole: detail.userRole || 'EMPLOYEE',
        username: detail.username || '',
        password: '',
        role: detail.userRole || 'EMPLOYEE'
      });
      setShowFormModal(true);
    } catch (err) {
      showToast(extractErrorMessage(err, 'Failed to load employee details'), 'danger');
    }
  };

  const handleView = async (id) => {
    try {
      const detail = await employeeApi.getById(id);
      setViewEmployee(detail);
    } catch (err) {
      showToast(extractErrorMessage(err), 'danger');
    }
  };

  const handleSave = async (e) => {
    e.preventDefault();
    setSaving(true);
    try {
      const canUpdateLinkedRole =
        Boolean(editingId && form.hasLinkedUser) &&
        (hasRole('SUPER_ADMIN') || form.originalRole !== 'SUPER_ADMIN');
      const payload = {
        ...form,
        dateOfBirth: form.dateOfBirth || null,
        departmentId: form.departmentId ? Number(form.departmentId) : null,
        designationId: form.designationId ? Number(form.designationId) : null,
        managerId: form.managerId ? Number(form.managerId) : null,
        createUserAccount: (!editingId || !form.hasLinkedUser) && form.createUserAccount,
        updateUserRole: canUpdateLinkedRole
      };
      if (editingId) {
        await employeeApi.update(editingId, payload);
        showToast('Employee record updated');
      } else {
        await employeeApi.create(payload);
        showToast('Employee added successfully');
      }
      setShowFormModal(false);
      await Promise.all([loadEmployees(), loadReferenceData()]);
    } catch (err) {
      showToast(extractErrorMessage(err, 'Failed to save employee'), 'danger');
    } finally {
      setSaving(false);
    }
  };

  const handleToggleStatus = async (emp) => {
    try {
      if (emp.status === 'ACTIVE') {
        await employeeApi.deactivate(emp.id);
        showToast(`${emp.fullName} deactivated`);
      } else {
        await employeeApi.activate(emp.id);
        showToast(`${emp.fullName} activated`);
      }
      await loadEmployees();
    } catch (err) {
      showToast(extractErrorMessage(err), 'danger');
    }
  };

  return (
    <div className="d-flex flex-column gap-3">
      <div className="hrsp-card p-3">
        <div className="row g-2 align-items-end">
          <div className="col-md-4">
            <label className="form-label small text-muted mb-1">Search Employee</label>
            <input
              type="text"
              className="form-control"
              placeholder="Name, code, or email..."
              value={filters.q}
              onChange={(e) => {
                setPage(0);
                setFilters({ ...filters, q: e.target.value });
              }}
            />
          </div>
          <div className="col-md-3">
            <label className="form-label small text-muted mb-1">Department</label>
            <select
              className="form-select"
              value={filters.departmentId}
              onChange={(e) => {
                setPage(0);
                setFilters({ ...filters, departmentId: e.target.value });
              }}
            >
              <option value="">All Departments</option>
              {departments.map((d) => (
                <option key={d.id} value={d.id}>
                  {d.name}
                </option>
              ))}
            </select>
          </div>
          <div className="col-md-3">
            <label className="form-label small text-muted mb-1">Status</label>
            <select
              className="form-select"
              value={filters.status}
              onChange={(e) => {
                setPage(0);
                setFilters({ ...filters, status: e.target.value });
              }}
            >
              <option value="">All Statuses</option>
              <option value="ACTIVE">Active</option>
              <option value="ON_LEAVE">On Leave</option>
              <option value="INACTIVE">Inactive</option>
              <option value="TERMINATED">Terminated</option>
            </select>
          </div>
          <div className="col-md-2 text-md-end">
            {canManage && (
              <button className="btn btn-primary w-100 fw-semibold" onClick={openCreate}>
                <i className="bi bi-person-plus-fill me-1" /> Add
              </button>
            )}
          </div>
        </div>
      </div>

      <div className="hrsp-card overflow-hidden">
        <div className="table-responsive">
          <table className="table hrsp-table mb-0">
            <thead>
              <tr>
                <th>Employee</th>
                <th>Code</th>
                <th>Department</th>
                <th>Designation</th>
                <th>Manager</th>
                <th>Status</th>
                <th className="text-end">Actions</th>
              </tr>
            </thead>
            <tbody>
              {loading ? (
                <tr>
                  <td colSpan={7} className="text-center py-4">
                    <div className="spinner-border spinner-border-sm text-primary" />
                  </td>
                </tr>
              ) : employees.length === 0 ? (
                <tr>
                  <td colSpan={7} className="text-center py-4 text-muted">
                    No matching employees found.
                  </td>
                </tr>
              ) : (
                employees.map((emp) => (
                  <tr key={emp.id}>
                    <td>
                      <div className="d-flex align-items-center gap-2">
                        <span className="hrsp-avatar">{getInitials(emp.fullName)}</span>
                        <div>
                          <div className="fw-semibold">{emp.fullName}</div>
                          <div className="text-muted small">{emp.email}</div>
                        </div>
                      </div>
                    </td>
                    <td>
                      <code>{emp.employeeCode}</code>
                    </td>
                    <td>{emp.departmentName || '—'}</td>
                    <td>{emp.designationTitle || '—'}</td>
                    <td>{emp.managerName || '—'}</td>
                    <td>
                      <StatusBadge value={emp.status} />
                    </td>
                    <td className="text-end">
                      <div className="btn-group btn-group-sm">
                        <button
                          className="btn btn-outline-secondary"
                          onClick={() => handleView(emp.id)}
                          title="View Details"
                        >
                          <i className="bi bi-eye" />
                        </button>
                        {canManage && (
                          <>
                            <button
                              className="btn btn-outline-primary"
                              onClick={() => openEdit(emp)}
                              title="Edit"
                            >
                              <i className="bi bi-pencil" />
                            </button>
                            <button
                              className={`btn ${
                                emp.status === 'ACTIVE' ? 'btn-outline-danger' : 'btn-outline-success'
                              }`}
                              onClick={() => handleToggleStatus(emp)}
                              title={emp.status === 'ACTIVE' ? 'Deactivate' : 'Activate'}
                            >
                              <i className={`bi ${emp.status === 'ACTIVE' ? 'bi-person-slash' : 'bi-person-check'}`} />
                            </button>
                          </>
                        )}
                      </div>
                    </td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>

        <div className="p-3 border-top d-flex justify-content-between align-items-center">
          <span className="text-muted small">
            Page {page + 1} of {totalPages}
          </span>
          <div className="btn-group btn-group-sm">
            <button
              className="btn btn-outline-secondary"
              disabled={page <= 0}
              onClick={() => setPage((p) => p - 1)}
            >
              Previous
            </button>
            <button
              className="btn btn-outline-secondary"
              disabled={page + 1 >= totalPages}
              onClick={() => setPage((p) => p + 1)}
            >
              Next
            </button>
          </div>
        </div>
      </div>

      {/* View Modal */}
      {viewEmployee && (
        <div className="modal d-block bg-dark bg-opacity-50" tabIndex="-1">
          <div className="modal-dialog modal-lg modal-dialog-centered">
            <div className="modal-content">
              <div className="modal-header">
                <h5 className="modal-title fw-bold">
                  {viewEmployee.fullName} ({viewEmployee.employeeCode})
                </h5>
                <button type="button" className="btn-close" onClick={() => setViewEmployee(null)} />
              </div>
              <div className="modal-body">
                <div className="row g-3 small">
                  <div className="col-sm-6">
                    <div className="text-muted">Email</div>
                    <div className="fw-medium">{viewEmployee.email}</div>
                  </div>
                  <div className="col-sm-6">
                    <div className="text-muted">Phone</div>
                    <div className="fw-medium">{viewEmployee.phone || '—'}</div>
                  </div>
                  <div className="col-sm-6">
                    <div className="text-muted">Department &amp; Designation</div>
                    <div className="fw-medium">
                      {viewEmployee.departmentName || '—'} · {viewEmployee.designationTitle || '—'}
                    </div>
                  </div>
                  <div className="col-sm-6">
                    <div className="text-muted">Reporting Manager</div>
                    <div className="fw-medium">{viewEmployee.managerName || '—'}</div>
                  </div>
                  <div className="col-sm-6">
                    <div className="text-muted">Joining Date</div>
                    <div className="fw-medium">{formatDate(viewEmployee.joiningDate)}</div>
                  </div>
                  <div className="col-sm-6">
                    <div className="text-muted">Status &amp; Type</div>
                    <div className="d-flex gap-2 align-items-center">
                      <StatusBadge value={viewEmployee.status} />
                      <span>{viewEmployee.employmentType}</span>
                    </div>
                  </div>
                  <div className="col-sm-6">
                    <div className="text-muted">National ID</div>
                    <div className="fw-medium">{viewEmployee.nationalId || '—'}</div>
                  </div>
                  <div className="col-sm-6">
                    <div className="text-muted">Bank Account</div>
                    <div className="fw-medium">{viewEmployee.bankAccountNumber || '—'}</div>
                  </div>
                  <div className="col-sm-6">
                    <div className="text-muted">Login Account &amp; Role</div>
                    <div className="fw-medium">
                      {viewEmployee.username ? (
                        <>
                          <code>{viewEmployee.username}</code> · <StatusBadge value={viewEmployee.userRole} />
                        </>
                      ) : (
                        'No linked login'
                      )}
                    </div>
                  </div>
                  <div className="col-12">
                    <div className="text-muted">Address</div>
                    <div className="fw-medium">{viewEmployee.address || '—'}</div>
                  </div>
                </div>
              </div>
              <div className="modal-footer">
                {canManage && (
                  <button
                    className="btn btn-outline-primary"
                    onClick={() => {
                      const targetId = viewEmployee.id;
                      setViewEmployee(null);
                      navigate(`/onboarding?employeeId=${targetId}`);
                    }}
                  >
                    <i className="bi bi-file-earmark-check me-1" /> Onboarding &amp; Drive Docs
                  </button>
                )}
                <button className="btn btn-secondary" onClick={() => setViewEmployee(null)}>
                  Close
                </button>
              </div>
            </div>
          </div>
        </div>
      )}

      {/* Create / Edit Modal */}
      {showFormModal && (
        <div className="modal d-block bg-dark bg-opacity-50" tabIndex="-1">
          <div className="modal-dialog modal-lg modal-dialog-scrollable">
            <form className="modal-content" onSubmit={handleSave}>
              <div className="modal-header">
                <h5 className="modal-title fw-bold">
                  {editingId ? 'Update Employee' : 'Onboard New Employee'}
                </h5>
                <button type="button" className="btn-close" onClick={() => setShowFormModal(false)} />
              </div>
              <div className="modal-body">
                <div className="row g-3">
                  <div className="col-md-4">
                    <label className="form-label small fw-semibold">Employee Code *</label>
                    <input
                      type="text"
                      className="form-control"
                      required
                      placeholder="EMP-0007"
                      value={form.employeeCode}
                      onChange={(e) => setForm({ ...form, employeeCode: e.target.value })}
                    />
                  </div>
                  <div className="col-md-4">
                    <label className="form-label small fw-semibold">First Name *</label>
                    <input
                      type="text"
                      className="form-control"
                      required
                      value={form.firstName}
                      onChange={(e) => setForm({ ...form, firstName: e.target.value })}
                    />
                  </div>
                  <div className="col-md-4">
                    <label className="form-label small fw-semibold">Last Name *</label>
                    <input
                      type="text"
                      className="form-control"
                      required
                      value={form.lastName}
                      onChange={(e) => setForm({ ...form, lastName: e.target.value })}
                    />
                  </div>

                  <div className="col-md-6">
                    <label className="form-label small fw-semibold">Corporate Email *</label>
                    <input
                      type="email"
                      className="form-control"
                      required
                      value={form.email}
                      onChange={(e) => setForm({ ...form, email: e.target.value })}
                    />
                  </div>
                  <div className="col-md-3">
                    <label className="form-label small fw-semibold">Phone</label>
                    <input
                      type="text"
                      className="form-control"
                      value={form.phone}
                      onChange={(e) => setForm({ ...form, phone: e.target.value })}
                    />
                  </div>
                  <div className="col-md-3">
                    <label className="form-label small fw-semibold">Joining Date *</label>
                    <input
                      type="date"
                      className="form-control"
                      required
                      value={form.joiningDate}
                      onChange={(e) => setForm({ ...form, joiningDate: e.target.value })}
                    />
                  </div>

                  <div className="col-md-4">
                    <label className="form-label small fw-semibold">Department</label>
                    <select
                      className="form-select"
                      value={form.departmentId}
                      onChange={(e) => setForm({ ...form, departmentId: e.target.value })}
                    >
                      <option value="">Select Department</option>
                      {departments.map((d) => (
                        <option key={d.id} value={d.id}>
                          {d.name}
                        </option>
                      ))}
                    </select>
                  </div>
                  <div className="col-md-4">
                    <label className="form-label small fw-semibold">Designation</label>
                    <select
                      className="form-select"
                      value={form.designationId}
                      onChange={(e) => setForm({ ...form, designationId: e.target.value })}
                    >
                      <option value="">Select Designation</option>
                      {designations.map((d) => (
                        <option key={d.id} value={d.id}>
                          {d.title}
                        </option>
                      ))}
                    </select>
                  </div>
                  <div className="col-md-4">
                    <label className="form-label small fw-semibold">Reporting Manager</label>
                    <select
                      className="form-select"
                      value={form.managerId}
                      onChange={(e) => setForm({ ...form, managerId: e.target.value })}
                    >
                      <option value="">No Manager</option>
                      {directory
                        .filter((d) => d.id !== editingId)
                        .map((d) => (
                          <option key={d.id} value={d.id}>
                            {d.fullName} ({d.employeeCode})
                          </option>
                        ))}
                    </select>
                  </div>

                  <div className="col-md-4">
                    <label className="form-label small fw-semibold">Employment Type</label>
                    <select
                      className="form-select"
                      value={form.employmentType}
                      onChange={(e) => setForm({ ...form, employmentType: e.target.value })}
                    >
                      <option value="FULL_TIME">Full Time</option>
                      <option value="PART_TIME">Part Time</option>
                      <option value="CONTRACT">Contract</option>
                      <option value="INTERN">Intern</option>
                    </select>
                  </div>
                  <div className="col-md-4">
                    <label className="form-label small fw-semibold">Status</label>
                    <select
                      className="form-select"
                      value={form.status}
                      onChange={(e) => setForm({ ...form, status: e.target.value })}
                    >
                      <option value="ACTIVE">Active</option>
                      <option value="ON_LEAVE">On Leave</option>
                      <option value="INACTIVE">Inactive</option>
                      <option value="TERMINATED">Terminated</option>
                    </select>
                  </div>
                  <div className="col-md-4">
                    <label className="form-label small fw-semibold">Work Location</label>
                    <input
                      type="text"
                      className="form-control"
                      value={form.workLocation}
                      onChange={(e) => setForm({ ...form, workLocation: e.target.value })}
                    />
                  </div>

                  <div className="col-md-4">
                    <label className="form-label small fw-semibold">National ID / PAN</label>
                    <input
                      type="text"
                      className="form-control"
                      value={form.nationalId}
                      onChange={(e) => setForm({ ...form, nationalId: e.target.value })}
                    />
                  </div>
                  <div className="col-md-4">
                    <label className="form-label small fw-semibold">Bank Account No.</label>
                    <input
                      type="text"
                      className="form-control"
                      value={form.bankAccountNumber}
                      onChange={(e) => setForm({ ...form, bankAccountNumber: e.target.value })}
                    />
                  </div>
                  <div className="col-md-4">
                    <label className="form-label small fw-semibold">IFSC / Routing Code</label>
                    <input
                      type="text"
                      className="form-control"
                      value={form.ifscCode}
                      onChange={(e) => setForm({ ...form, ifscCode: e.target.value })}
                    />
                  </div>

                  {editingId && form.hasLinkedUser ? (
                    <div className="col-12 pt-2 border-top">
                      <div className="small fw-semibold mb-2">Linked Login Account</div>
                      <div className="row g-2 bg-light p-2 rounded border">
                        <div className="col-md-6">
                          <label className="form-label small">Username</label>
                          <input type="text" className="form-control form-control-sm" value={form.username} disabled />
                        </div>
                        <div className="col-md-6">
                          <label className="form-label small">System Role</label>
                          <select
                            className="form-select form-select-sm"
                            value={form.role}
                            disabled={!hasRole('SUPER_ADMIN') && form.originalRole === 'SUPER_ADMIN'}
                            onChange={(e) => setForm({ ...form, role: e.target.value })}
                          >
                            <option value="EMPLOYEE">Employee</option>
                            <option value="MANAGER">Manager</option>
                            <option value="HR_ADMIN">HR Admin</option>
                            {(hasRole('SUPER_ADMIN') || form.originalRole === 'SUPER_ADMIN') && (
                              <option value="SUPER_ADMIN">Super Admin</option>
                            )}
                          </select>
                        </div>
                      </div>
                    </div>
                  ) : (
                    <div className="col-12 pt-2 border-top">
                      <div className="form-check form-switch mb-2">
                        <input
                          className="form-check-input"
                          type="checkbox"
                          id="createUserAccountSwitch"
                          checked={form.createUserAccount}
                          onChange={(e) => setForm({ ...form, createUserAccount: e.target.checked })}
                        />
                        <label className="form-check-label small fw-semibold" htmlFor="createUserAccountSwitch">
                          Create login account automatically for this employee
                        </label>
                      </div>
                      {form.createUserAccount && (
                        <div className="row g-2 bg-light p-2 rounded border">
                          <div className="col-md-4">
                            <label className="form-label small">Username</label>
                            <input
                              type="text"
                              className="form-control form-control-sm"
                              placeholder="defaults to emp code"
                              value={form.username}
                              onChange={(e) => setForm({ ...form, username: e.target.value })}
                            />
                          </div>
                          <div className="col-md-4">
                            <label className="form-label small">Initial Password</label>
                            <input
                              type="password"
                              className="form-control form-control-sm"
                              placeholder="Welcome@123"
                              value={form.password}
                              onChange={(e) => setForm({ ...form, password: e.target.value })}
                            />
                          </div>
                          <div className="col-md-4">
                            <label className="form-label small">System Role</label>
                            <select
                              className="form-select form-select-sm"
                              value={form.role}
                              onChange={(e) => setForm({ ...form, role: e.target.value })}
                            >
                              <option value="EMPLOYEE">Employee</option>
                              <option value="MANAGER">Manager</option>
                              <option value="HR_ADMIN">HR Admin</option>
                              {hasRole('SUPER_ADMIN') && <option value="SUPER_ADMIN">Super Admin</option>}
                            </select>
                          </div>
                        </div>
                      )}
                    </div>
                  )}
                </div>
              </div>
              <div className="modal-footer">
                <button type="button" className="btn btn-light" onClick={() => setShowFormModal(false)}>
                  Cancel
                </button>
                <button type="submit" className="btn btn-primary" disabled={saving}>
                  {saving ? 'Saving...' : editingId ? 'Update Employee' : 'Create Employee'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
