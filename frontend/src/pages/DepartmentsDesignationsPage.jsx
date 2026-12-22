import React, { useCallback, useEffect, useState } from 'react';
import { departmentApi, designationApi, employeeApi } from '../api/services';
import { extractErrorMessage } from '../api/axiosClient';
import { StatusBadge } from '../components/StatusBadge';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';

export function DepartmentsDesignationsPage() {
  const { hasRole } = useAuth();
  const { showToast } = useToast();
  const canManage = hasRole('SUPER_ADMIN', 'HR_ADMIN');

  const [tab, setTab] = useState('departments');
  const [departments, setDepartments] = useState([]);
  const [designations, setDesignations] = useState([]);
  const [directory, setDirectory] = useState([]);
  const [loading, setLoading] = useState(true);

  const [deptModal, setDeptModal] = useState(false);
  const [editingDeptId, setEditingDeptId] = useState(null);
  const [deptForm, setDeptForm] = useState({ code: '', name: '', description: '', managerId: '', active: true });

  const [desigModal, setDesigModal] = useState(false);
  const [editingDesigId, setEditingDesigId] = useState(null);
  const [desigForm, setDesigForm] = useState({
    code: '',
    title: '',
    level: 'Mid',
    description: '',
    departmentId: '',
    active: true
  });

  const loadAll = useCallback(async () => {
    setLoading(true);
    try {
      const [depts, desigs, dir] = await Promise.all([
        departmentApi.list({}),
        designationApi.list({}),
        employeeApi.directory()
      ]);
      setDepartments(depts || []);
      setDesignations(desigs || []);
      setDirectory(dir || []);
    } catch (err) {
      showToast(extractErrorMessage(err, 'Failed to load organization data'), 'danger');
    } finally {
      setLoading(false);
    }
  }, [showToast]);

  useEffect(() => {
    loadAll();
  }, [loadAll]);

  const openDeptModal = (dept = null) => {
    if (dept) {
      setEditingDeptId(dept.id);
      setDeptForm({
        code: dept.code,
        name: dept.name,
        description: dept.description || '',
        managerId: dept.managerId || '',
        active: dept.active
      });
    } else {
      setEditingDeptId(null);
      setDeptForm({ code: '', name: '', description: '', managerId: '', active: true });
    }
    setDeptModal(true);
  };

  const saveDept = async (e) => {
    e.preventDefault();
    try {
      const payload = { ...deptForm, managerId: deptForm.managerId ? Number(deptForm.managerId) : null };
      if (editingDeptId) {
        await departmentApi.update(editingDeptId, payload);
        showToast('Department updated');
      } else {
        await departmentApi.create(payload);
        showToast('Department created');
      }
      setDeptModal(false);
      await loadAll();
    } catch (err) {
      showToast(extractErrorMessage(err), 'danger');
    }
  };

  const openDesigModal = (desig = null) => {
    if (desig) {
      setEditingDesigId(desig.id);
      setDesigForm({
        code: desig.code,
        title: desig.title,
        level: desig.level || 'Mid',
        description: desig.description || '',
        departmentId: desig.departmentId || '',
        active: desig.active
      });
    } else {
      setEditingDesigId(null);
      setDesigForm({ code: '', title: '', level: 'Mid', description: '', departmentId: '', active: true });
    }
    setDesigModal(true);
  };

  const saveDesig = async (e) => {
    e.preventDefault();
    try {
      const payload = { ...desigForm, departmentId: desigForm.departmentId ? Number(desigForm.departmentId) : null };
      if (editingDesigId) {
        await designationApi.update(editingDesigId, payload);
        showToast('Designation updated');
      } else {
        await designationApi.create(payload);
        showToast('Designation created');
      }
      setDesigModal(false);
      await loadAll();
    } catch (err) {
      showToast(extractErrorMessage(err), 'danger');
    }
  };

  return (
    <div className="hrsp-card p-3 p-md-4">
      <div className="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-3">
        <ul className="nav nav-pills">
          <li className="nav-item">
            <button
              className={`nav-link ${tab === 'departments' ? 'active' : ''}`}
              onClick={() => setTab('departments')}
            >
              Departments ({departments.length})
            </button>
          </li>
          <li className="nav-item">
            <button
              className={`nav-link ${tab === 'designations' ? 'active' : ''}`}
              onClick={() => setTab('designations')}
            >
              Designations ({designations.length})
            </button>
          </li>
        </ul>

        {canManage && (
          <button
            className="btn btn-primary btn-sm fw-semibold"
            onClick={() => (tab === 'departments' ? openDeptModal() : openDesigModal())}
          >
            <i className="bi bi-plus-lg me-1" />
            {tab === 'departments' ? 'New Department' : 'New Designation'}
          </button>
        )}
      </div>

      {loading ? (
        <div className="text-center py-5">
          <div className="spinner-border text-primary" />
        </div>
      ) : tab === 'departments' ? (
        <div className="table-responsive">
          <table className="table hrsp-table mb-0">
            <thead>
              <tr>
                <th>Code</th>
                <th>Department</th>
                <th>Manager</th>
                <th>Active Employees</th>
                <th>Status</th>
                {canManage && <th className="text-end">Actions</th>}
              </tr>
            </thead>
            <tbody>
              {departments.map((d) => (
                <tr key={d.id}>
                  <td>
                    <code>{d.code}</code>
                  </td>
                  <td>
                    <div className="fw-semibold">{d.name}</div>
                    <div className="text-muted small">{d.description}</div>
                  </td>
                  <td>{d.managerName || '—'}</td>
                  <td className="tabular-nums fw-semibold">{d.employeeCount}</td>
                  <td>
                    <StatusBadge value={d.active ? 'ACTIVE' : 'INACTIVE'} />
                  </td>
                  {canManage && (
                    <td className="text-end">
                      <button className="btn btn-sm btn-outline-primary" onClick={() => openDeptModal(d)}>
                        Edit
                      </button>
                    </td>
                  )}
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      ) : (
        <div className="table-responsive">
          <table className="table hrsp-table mb-0">
            <thead>
              <tr>
                <th>Code</th>
                <th>Title</th>
                <th>Level</th>
                <th>Department</th>
                <th>Status</th>
                {canManage && <th className="text-end">Actions</th>}
              </tr>
            </thead>
            <tbody>
              {designations.map((d) => (
                <tr key={d.id}>
                  <td>
                    <code>{d.code}</code>
                  </td>
                  <td>
                    <div className="fw-semibold">{d.title}</div>
                    <div className="text-muted small">{d.description}</div>
                  </td>
                  <td>{d.level || '—'}</td>
                  <td>{d.departmentName || 'All Departments'}</td>
                  <td>
                    <StatusBadge value={d.active ? 'ACTIVE' : 'INACTIVE'} />
                  </td>
                  {canManage && (
                    <td className="text-end">
                      <button className="btn btn-sm btn-outline-primary" onClick={() => openDesigModal(d)}>
                        Edit
                      </button>
                    </td>
                  )}
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      {deptModal && (
        <div className="modal d-block bg-dark bg-opacity-50" tabIndex="-1">
          <div className="modal-dialog modal-dialog-centered">
            <form className="modal-content" onSubmit={saveDept}>
              <div className="modal-header">
                <h5 className="modal-title fw-bold">{editingDeptId ? 'Edit Department' : 'New Department'}</h5>
                <button type="button" className="btn-close" onClick={() => setDeptModal(false)} />
              </div>
              <div className="modal-body">
                <div className="row g-3">
                  <div className="col-md-4">
                    <label className="form-label small fw-semibold">Code *</label>
                    <input
                      type="text"
                      className="form-control"
                      required
                      value={deptForm.code}
                      onChange={(e) => setDeptForm({ ...deptForm, code: e.target.value })}
                    />
                  </div>
                  <div className="col-md-8">
                    <label className="form-label small fw-semibold">Department Name *</label>
                    <input
                      type="text"
                      className="form-control"
                      required
                      value={deptForm.name}
                      onChange={(e) => setDeptForm({ ...deptForm, name: e.target.value })}
                    />
                  </div>
                  <div className="col-12">
                    <label className="form-label small fw-semibold">Department Manager</label>
                    <select
                      className="form-select"
                      value={deptForm.managerId}
                      onChange={(e) => setDeptForm({ ...deptForm, managerId: e.target.value })}
                    >
                      <option value="">Unassigned</option>
                      {directory.map((emp) => (
                        <option key={emp.id} value={emp.id}>
                          {emp.fullName} ({emp.employeeCode})
                        </option>
                      ))}
                    </select>
                  </div>
                  <div className="col-12">
                    <label className="form-label small fw-semibold">Description</label>
                    <textarea
                      className="form-control"
                      rows={2}
                      value={deptForm.description}
                      onChange={(e) => setDeptForm({ ...deptForm, description: e.target.value })}
                    />
                  </div>
                  <div className="col-12">
                    <div className="form-check form-switch">
                      <input
                        className="form-check-input"
                        type="checkbox"
                        checked={deptForm.active}
                        onChange={(e) => setDeptForm({ ...deptForm, active: e.target.checked })}
                      />
                      <label className="form-check-label small">Department is Active</label>
                    </div>
                  </div>
                </div>
              </div>
              <div className="modal-footer">
                <button type="button" className="btn btn-light" onClick={() => setDeptModal(false)}>
                  Cancel
                </button>
                <button type="submit" className="btn btn-primary">
                  Save Department
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {desigModal && (
        <div className="modal d-block bg-dark bg-opacity-50" tabIndex="-1">
          <div className="modal-dialog modal-dialog-centered">
            <form className="modal-content" onSubmit={saveDesig}>
              <div className="modal-header">
                <h5 className="modal-title fw-bold">{editingDesigId ? 'Edit Designation' : 'New Designation'}</h5>
                <button type="button" className="btn-close" onClick={() => setDesigModal(false)} />
              </div>
              <div className="modal-body">
                <div className="row g-3">
                  <div className="col-md-4">
                    <label className="form-label small fw-semibold">Code *</label>
                    <input
                      type="text"
                      className="form-control"
                      required
                      value={desigForm.code}
                      onChange={(e) => setDesigForm({ ...desigForm, code: e.target.value })}
                    />
                  </div>
                  <div className="col-md-8">
                    <label className="form-label small fw-semibold">Title *</label>
                    <input
                      type="text"
                      className="form-control"
                      required
                      value={desigForm.title}
                      onChange={(e) => setDesigForm({ ...desigForm, title: e.target.value })}
                    />
                  </div>
                  <div className="col-md-6">
                    <label className="form-label small fw-semibold">Level</label>
                    <select
                      className="form-select"
                      value={desigForm.level}
                      onChange={(e) => setDesigForm({ ...desigForm, level: e.target.value })}
                    >
                      <option value="Junior">Junior</option>
                      <option value="Mid">Mid</option>
                      <option value="Senior">Senior</option>
                      <option value="Lead">Lead</option>
                      <option value="Manager">Manager</option>
                      <option value="Executive">Executive</option>
                    </select>
                  </div>
                  <div className="col-md-6">
                    <label className="form-label small fw-semibold">Department</label>
                    <select
                      className="form-select"
                      value={desigForm.departmentId}
                      onChange={(e) => setDesigForm({ ...desigForm, departmentId: e.target.value })}
                    >
                      <option value="">All Departments</option>
                      {departments.map((d) => (
                        <option key={d.id} value={d.id}>
                          {d.name}
                        </option>
                      ))}
                    </select>
                  </div>
                  <div className="col-12">
                    <label className="form-label small fw-semibold">Description</label>
                    <textarea
                      className="form-control"
                      rows={2}
                      value={desigForm.description}
                      onChange={(e) => setDesigForm({ ...desigForm, description: e.target.value })}
                    />
                  </div>
                </div>
              </div>
              <div className="modal-footer">
                <button type="button" className="btn btn-light" onClick={() => setDesigModal(false)}>
                  Cancel
                </button>
                <button type="submit" className="btn btn-primary">
                  Save Designation
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
