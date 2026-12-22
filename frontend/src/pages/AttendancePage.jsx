import React, { useCallback, useEffect, useState } from 'react';
import { attendanceApi, departmentApi, employeeApi } from '../api/services';
import { extractErrorMessage } from '../api/axiosClient';
import { StatCard } from '../components/StatCard';
import { StatusBadge } from '../components/StatusBadge';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import { formatDate } from '../utils/formatters';

export function AttendancePage() {
  const { user, hasRole } = useAuth();
  const { showToast } = useToast();
  const isAdminOrHr = hasRole('SUPER_ADMIN', 'HR_ADMIN');

  const now = new Date();
  const [tab, setTab] = useState('daily');
  const [todayAtt, setTodayAtt] = useState(null);
  const [remarks, setRemarks] = useState('');
  const [busy, setBusy] = useState(false);

  const [dailyDate, setDailyDate] = useState(now.toISOString().slice(0, 10));
  const [departmentId, setDepartmentId] = useState('');
  const [dailyRows, setDailyRows] = useState([]);

  const [year, setYear] = useState(now.getFullYear());
  const [month, setMonth] = useState(now.getMonth() + 1);
  const [monthlyRows, setMonthlyRows] = useState([]);
  const [summary, setSummary] = useState(null);

  const [departments, setDepartments] = useState([]);
  const [directory, setDirectory] = useState([]);

  const [manualModal, setManualModal] = useState(false);
  const [manualForm, setManualForm] = useState({
    employeeId: '',
    attendanceDate: now.toISOString().slice(0, 10),
    checkInTime: '09:30',
    checkOutTime: '18:30',
    status: 'PRESENT',
    remarks: ''
  });

  const loadRefs = useCallback(async () => {
    try {
      const depts = await departmentApi.list({ active: true });
      setDepartments(depts || []);
      if (isAdminOrHr) {
        const dir = await employeeApi.directory();
        setDirectory(dir || []);
      }
    } catch {
      // ignore
    }
  }, [isAdminOrHr]);

  const loadAttendance = useCallback(async () => {
    try {
      if (user?.employeeId) {
        const mine = await attendanceApi.myToday();
        setTodayAtt(mine);
      }
      if (tab === 'daily') {
        const rows = await attendanceApi.daily({
          date: dailyDate,
          departmentId: departmentId || undefined
        });
        setDailyRows(rows || []);
      } else {
        const [rows, sum] = await Promise.all([
          attendanceApi.monthly({ year, month, departmentId: departmentId || undefined }),
          attendanceApi.summary({ year, month, departmentId: departmentId || undefined })
        ]);
        setMonthlyRows(rows || []);
        setSummary(sum);
      }
    } catch (err) {
      showToast(extractErrorMessage(err, 'Failed to load attendance'), 'danger');
    }
  }, [dailyDate, departmentId, month, showToast, tab, user?.employeeId, year]);

  useEffect(() => {
    loadRefs();
  }, [loadRefs]);

  useEffect(() => {
    loadAttendance();
  }, [loadAttendance]);

  const handleCheckIn = async () => {
    setBusy(true);
    try {
      await attendanceApi.checkIn(remarks);
      setRemarks('');
      showToast('Checked in successfully');
      await loadAttendance();
    } catch (err) {
      showToast(extractErrorMessage(err), 'danger');
    } finally {
      setBusy(false);
    }
  };

  const handleCheckOut = async () => {
    setBusy(true);
    try {
      await attendanceApi.checkOut(remarks);
      setRemarks('');
      showToast('Checked out successfully');
      await loadAttendance();
    } catch (err) {
      showToast(extractErrorMessage(err), 'danger');
    } finally {
      setBusy(false);
    }
  };

  const handleSaveManual = async (e) => {
    e.preventDefault();
    try {
      await attendanceApi.recordManual({
        ...manualForm,
        employeeId: Number(manualForm.employeeId),
        checkInTime: manualForm.checkInTime || null,
        checkOutTime: manualForm.checkOutTime || null
      });
      setManualModal(false);
      showToast('Manual attendance recorded');
      await loadAttendance();
    } catch (err) {
      showToast(extractErrorMessage(err), 'danger');
    }
  };

  return (
    <div className="d-flex flex-column gap-4">
      {user?.employeeId && (
        <div className="hrsp-card p-3 p-md-4">
          <div className="row g-3 align-items-center">
            <div className="col-lg-5">
              <h5 className="fw-bold mb-1">Daily Check-In / Check-Out</h5>
              <div className="text-muted small">
                {todayAtt ? (
                  <>
                    Status: <StatusBadge value={todayAtt.status} /> · In:{' '}
                    <strong>{todayAtt.checkInTime || '—'}</strong> · Out:{' '}
                    <strong>{todayAtt.checkOutTime || '—'}</strong>
                    {todayAtt.workingHours ? ` · ${todayAtt.workingHours} hrs` : ''}
                  </>
                ) : (
                  'You have not checked in today yet.'
                )}
              </div>
            </div>
            <div className="col-lg-4">
              <input
                type="text"
                className="form-control"
                placeholder="Optional note (e.g. Working from HQ)..."
                value={remarks}
                onChange={(e) => setRemarks(e.target.value)}
              />
            </div>
            <div className="col-lg-3 text-lg-end">
              {!todayAtt?.checkInTime ? (
                <button className="btn btn-success w-100 fw-semibold" disabled={busy} onClick={handleCheckIn}>
                  <i className="bi bi-box-arrow-in-right me-2" /> Check In Now
                </button>
              ) : !todayAtt?.checkOutTime ? (
                <button className="btn btn-danger w-100 fw-semibold" disabled={busy} onClick={handleCheckOut}>
                  <i className="bi bi-box-arrow-right me-2" /> Check Out Now
                </button>
              ) : (
                <button className="btn btn-outline-success w-100" disabled>
                  <i className="bi bi-check-circle me-1" /> Completed Today
                </button>
              )}
            </div>
          </div>
        </div>
      )}

      <div className="hrsp-card p-3 p-md-4">
        <div className="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-3">
          <ul className="nav nav-pills">
            <li className="nav-item">
              <button className={`nav-link ${tab === 'daily' ? 'active' : ''}`} onClick={() => setTab('daily')}>
                Daily Attendance
              </button>
            </li>
            <li className="nav-item">
              <button className={`nav-link ${tab === 'monthly' ? 'active' : ''}`} onClick={() => setTab('monthly')}>
                Monthly History &amp; Summary
              </button>
            </li>
          </ul>

          <div className="d-flex flex-wrap gap-2 align-items-center">
            {tab === 'daily' ? (
              <input
                type="date"
                className="form-control form-control-sm"
                style={{ width: 160 }}
                value={dailyDate}
                onChange={(e) => setDailyDate(e.target.value)}
              />
            ) : (
              <>
                <select
                  className="form-select form-select-sm"
                  style={{ width: 110 }}
                  value={month}
                  onChange={(e) => setMonth(Number(e.target.value))}
                >
                  {Array.from({ length: 12 }, (_, i) => i + 1).map((m) => (
                    <option key={m} value={m}>
                      {new Date(2026, m - 1, 1).toLocaleString('en-IN', { month: 'short' })}
                    </option>
                  ))}
                </select>
                <input
                  type="number"
                  className="form-control form-control-sm"
                  style={{ width: 90 }}
                  value={year}
                  onChange={(e) => setYear(Number(e.target.value))}
                />
              </>
            )}

            {hasRole('SUPER_ADMIN', 'HR_ADMIN', 'MANAGER') && (
              <select
                className="form-select form-select-sm"
                style={{ width: 170 }}
                value={departmentId}
                onChange={(e) => setDepartmentId(e.target.value)}
              >
                <option value="">All Departments</option>
                {departments.map((d) => (
                  <option key={d.id} value={d.id}>
                    {d.name}
                  </option>
                ))}
              </select>
            )}

            {isAdminOrHr && (
              <button className="btn btn-primary btn-sm" onClick={() => setManualModal(true)}>
                <i className="bi bi-pencil-square me-1" /> Manual Entry
              </button>
            )}
          </div>
        </div>

        {tab === 'monthly' && summary && (
          <div className="row g-3 mb-3">
            <div className="col-6 col-md-3">
              <StatCard title="Present Days" value={summary.presentDays} icon="bi-check-circle" color="success" />
            </div>
            <div className="col-6 col-md-3">
              <StatCard title="Late Arrivals" value={summary.lateDays} icon="bi-alarm" color="warning" />
            </div>
            <div className="col-6 col-md-3">
              <StatCard title="Half Days / Absent" value={`${summary.halfDays} / ${summary.absentDays}`} icon="bi-exclamation-triangle" color="danger" />
            </div>
            <div className="col-6 col-md-3">
              <StatCard
                title="Total Hours"
                value={summary.totalWorkingHours}
                subtitle={`Avg ${summary.averageWorkingHours} hrs/day`}
                icon="bi-clock"
                color="primary"
              />
            </div>
          </div>
        )}

        <div className="table-responsive">
          <table className="table hrsp-table mb-0">
            <thead>
              <tr>
                <th>Date</th>
                <th>Employee</th>
                <th>Department</th>
                <th>Check In</th>
                <th>Check Out</th>
                <th>Hours</th>
                <th>Late</th>
                <th>Status</th>
              </tr>
            </thead>
            <tbody>
              {(tab === 'daily' ? dailyRows : monthlyRows).length === 0 ? (
                <tr>
                  <td colSpan={8} className="text-center text-muted py-4">
                    No attendance records for the selected period.
                  </td>
                </tr>
              ) : (
                (tab === 'daily' ? dailyRows : monthlyRows).map((row) => (
                  <tr key={row.id}>
                    <td>{formatDate(row.attendanceDate)}</td>
                    <td>
                      <div className="fw-semibold">{row.employeeName}</div>
                      <div className="text-muted small">{row.employeeCode}</div>
                    </td>
                    <td>{row.departmentName || '—'}</td>
                    <td className="tabular-nums">{row.checkInTime || '—'}</td>
                    <td className="tabular-nums">{row.checkOutTime || '—'}</td>
                    <td className="tabular-nums fw-semibold">{row.workingHours ?? '—'}</td>
                    <td>{row.late ? <span className="text-warning fw-semibold">{row.lateMinutes}m</span> : 'No'}</td>
                    <td>
                      <StatusBadge value={row.status} />
                    </td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
      </div>

      {manualModal && (
        <div className="modal d-block bg-dark bg-opacity-50" tabIndex="-1">
          <div className="modal-dialog modal-dialog-centered">
            <form className="modal-content" onSubmit={handleSaveManual}>
              <div className="modal-header">
                <h5 className="modal-title fw-bold">Manual Attendance Entry</h5>
                <button type="button" className="btn-close" onClick={() => setManualModal(false)} />
              </div>
              <div className="modal-body">
                <div className="row g-3">
                  <div className="col-12">
                    <label className="form-label small fw-semibold">Employee *</label>
                    <select
                      className="form-select"
                      required
                      value={manualForm.employeeId}
                      onChange={(e) => setManualForm({ ...manualForm, employeeId: e.target.value })}
                    >
                      <option value="">Select Employee</option>
                      {directory.map((e) => (
                        <option key={e.id} value={e.id}>
                          {e.fullName} ({e.employeeCode})
                        </option>
                      ))}
                    </select>
                  </div>
                  <div className="col-md-6">
                    <label className="form-label small fw-semibold">Date *</label>
                    <input
                      type="date"
                      className="form-control"
                      required
                      value={manualForm.attendanceDate}
                      onChange={(e) => setManualForm({ ...manualForm, attendanceDate: e.target.value })}
                    />
                  </div>
                  <div className="col-md-6">
                    <label className="form-label small fw-semibold">Status *</label>
                    <select
                      className="form-select"
                      value={manualForm.status}
                      onChange={(e) => setManualForm({ ...manualForm, status: e.target.value })}
                    >
                      <option value="PRESENT">Present</option>
                      <option value="LATE">Late</option>
                      <option value="HALF_DAY">Half Day</option>
                      <option value="ABSENT">Absent</option>
                      <option value="ON_LEAVE">On Leave</option>
                    </select>
                  </div>
                  <div className="col-md-6">
                    <label className="form-label small fw-semibold">Check In Time</label>
                    <input
                      type="time"
                      className="form-control"
                      value={manualForm.checkInTime}
                      onChange={(e) => setManualForm({ ...manualForm, checkInTime: e.target.value })}
                    />
                  </div>
                  <div className="col-md-6">
                    <label className="form-label small fw-semibold">Check Out Time</label>
                    <input
                      type="time"
                      className="form-control"
                      value={manualForm.checkOutTime}
                      onChange={(e) => setManualForm({ ...manualForm, checkOutTime: e.target.value })}
                    />
                  </div>
                  <div className="col-12">
                    <label className="form-label small fw-semibold">Remarks</label>
                    <input
                      type="text"
                      className="form-control"
                      value={manualForm.remarks}
                      onChange={(e) => setManualForm({ ...manualForm, remarks: e.target.value })}
                    />
                  </div>
                </div>
              </div>
              <div className="modal-footer">
                <button type="button" className="btn btn-light" onClick={() => setManualModal(false)}>
                  Cancel
                </button>
                <button type="submit" className="btn btn-primary">
                  Save Record
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
