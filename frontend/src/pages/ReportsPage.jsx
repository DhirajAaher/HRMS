import React, { useCallback, useEffect, useState } from 'react';
import { departmentApi, reportApi } from '../api/services';
import { extractErrorMessage } from '../api/axiosClient';
import { StatCard } from '../components/StatCard';
import { StatusBadge } from '../components/StatusBadge';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import { downloadCsv, formatCurrency, formatDate, formatMonthYear } from '../utils/formatters';

export function ReportsPage() {
  const { companySettings, hasRole } = useAuth();
  const { showToast } = useToast();
  const isAdminOrHr = hasRole('SUPER_ADMIN', 'HR_ADMIN');
  const currency = companySettings?.currencyCode || 'INR';

  const now = new Date();
  const [tab, setTab] = useState(isAdminOrHr ? 'employees' : 'attendance');
  const [year, setYear] = useState(now.getFullYear());
  const [month, setMonth] = useState(now.getMonth() + 1);
  const [departmentId, setDepartmentId] = useState('');
  const [departments, setDepartments] = useState([]);
  const [report, setReport] = useState(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    departmentApi.list({}).then((d) => setDepartments(d || [])).catch(() => {});
  }, []);

  const loadReport = useCallback(async () => {
    setLoading(true);
    try {
      const deptParam = departmentId || undefined;
      let data = null;
      if (tab === 'employees') data = await reportApi.employees({ departmentId: deptParam });
      else if (tab === 'attendance') data = await reportApi.attendance({ year, month, departmentId: deptParam });
      else if (tab === 'leaves') data = await reportApi.leaves({ departmentId: deptParam });
      else if (tab === 'payroll') data = await reportApi.payroll({ year, month, departmentId: deptParam });
      else if (tab === 'departments') data = await reportApi.departments();
      setReport(data);
    } catch (err) {
      showToast(extractErrorMessage(err, 'Failed to load report'), 'danger');
    } finally {
      setLoading(false);
    }
  }, [departmentId, month, showToast, tab, year]);

  useEffect(() => {
    loadReport();
  }, [loadReport]);

  const handleExportCsv = () => {
    const rows = report?.rows || [];
    if (rows.length === 0) {
      showToast('No rows available to export', 'warning');
      return;
    }
    if (tab === 'employees') {
      downloadCsv(
        'employees-report.csv',
        ['Code', 'Name', 'Email', 'Department', 'Designation', 'Joining Date', 'Status'],
        rows.map((r) => [r.employeeCode, r.fullName, r.email, r.departmentName, r.designationTitle, r.joiningDate, r.status])
      );
    } else if (tab === 'attendance') {
      downloadCsv(
        `attendance-${year}-${month}.csv`,
        ['Date', 'Code', 'Employee', 'Department', 'Check In', 'Check Out', 'Hours', 'Late', 'Status'],
        rows.map((r) => [r.attendanceDate, r.employeeCode, r.employeeName, r.departmentName, r.checkInTime, r.checkOutTime, r.workingHours, r.late, r.status])
      );
    } else if (tab === 'leaves') {
      downloadCsv(
        'leave-report.csv',
        ['Code', 'Employee', 'Leave Type', 'Start', 'End', 'Days', 'Status', 'Approver'],
        rows.map((r) => [r.employeeCode, r.employeeName, r.leaveTypeName, r.startDate, r.endDate, r.totalDays, r.status, r.approverName])
      );
    } else if (tab === 'payroll') {
      downloadCsv(
        `payroll-${year}-${month}.csv`,
        ['Code', 'Employee', 'Department', 'Year', 'Month', 'Gross', 'Deductions', 'Net', 'Status'],
        rows.map((r) => [r.employeeCode, r.employeeName, r.departmentName, r.year, r.month, r.grossSalary, r.totalDeductions, r.netSalary, r.status])
      );
    } else if (tab === 'departments') {
      downloadCsv(
        'department-report.csv',
        ['Code', 'Department', 'Manager', 'Active Employees', 'Active'],
        rows.map((r) => [r.code, r.name, r.managerName, r.employeeCount, r.active])
      );
    }
    showToast('Report exported as CSV');
  };

  return (
    <div className="d-flex flex-column gap-3">
      <div className="hrsp-card p-3 p-md-4">
        <div className="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-3">
          <ul className="nav nav-pills">
            {isAdminOrHr && (
              <li className="nav-item">
                <button className={`nav-link ${tab === 'employees' ? 'active' : ''}`} onClick={() => setTab('employees')}>
                  Employees
                </button>
              </li>
            )}
            <li className="nav-item">
              <button className={`nav-link ${tab === 'attendance' ? 'active' : ''}`} onClick={() => setTab('attendance')}>
                Attendance
              </button>
            </li>
            <li className="nav-item">
              <button className={`nav-link ${tab === 'leaves' ? 'active' : ''}`} onClick={() => setTab('leaves')}>
                Leaves
              </button>
            </li>
            {isAdminOrHr && (
              <>
                <li className="nav-item">
                  <button className={`nav-link ${tab === 'payroll' ? 'active' : ''}`} onClick={() => setTab('payroll')}>
                    Payroll
                  </button>
                </li>
                <li className="nav-item">
                  <button
                    className={`nav-link ${tab === 'departments' ? 'active' : ''}`}
                    onClick={() => setTab('departments')}
                  >
                    Departments
                  </button>
                </li>
              </>
            )}
          </ul>

          <div className="d-flex flex-wrap gap-2 align-items-center">
            {(tab === 'attendance' || tab === 'payroll') && (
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

            {tab !== 'departments' && isAdminOrHr && (
              <select
                className="form-select form-select-sm"
                style={{ width: 165 }}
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

            <button className="btn btn-outline-primary btn-sm fw-semibold" onClick={handleExportCsv}>
              <i className="bi bi-download me-1" /> Export CSV
            </button>
          </div>
        </div>

        {loading || !report ? (
          <div className="text-center py-5">
            <div className="spinner-border text-primary" />
          </div>
        ) : (
          <>
            {tab === 'employees' && (
              <>
                <div className="row g-3 mb-3">
                  <div className="col-md-4">
                    <StatCard title="Total Employees" value={report.totalCount} icon="bi-people" color="primary" />
                  </div>
                  <div className="col-md-4">
                    <StatCard title="Active" value={report.activeCount} icon="bi-person-check" color="success" />
                  </div>
                  <div className="col-md-4">
                    <StatCard title="Inactive / On Leave" value={report.inactiveCount + report.onLeaveCount} icon="bi-person-dash" color="warning" />
                  </div>
                </div>
                <div className="table-responsive">
                  <table className="table hrsp-table mb-0">
                    <thead>
                      <tr>
                        <th>Code</th>
                        <th>Employee</th>
                        <th>Department</th>
                        <th>Designation</th>
                        <th>Joined</th>
                        <th>Status</th>
                      </tr>
                    </thead>
                    <tbody>
                      {(report.rows || []).map((r) => (
                        <tr key={r.id}>
                          <td><code>{r.employeeCode}</code></td>
                          <td>{r.fullName}</td>
                          <td>{r.departmentName || '—'}</td>
                          <td>{r.designationTitle || '—'}</td>
                          <td>{formatDate(r.joiningDate)}</td>
                          <td><StatusBadge value={r.status} /></td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              </>
            )}

            {tab === 'attendance' && (
              <>
                <div className="row g-3 mb-3">
                  <div className="col-md-3">
                    <StatCard title="Total Records" value={report.summary?.totalRecords || 0} icon="bi-calendar3" color="primary" />
                  </div>
                  <div className="col-md-3">
                    <StatCard title="Present" value={report.summary?.presentDays || 0} icon="bi-check-circle" color="success" />
                  </div>
                  <div className="col-md-3">
                    <StatCard title="Late" value={report.summary?.lateDays || 0} icon="bi-alarm" color="warning" />
                  </div>
                  <div className="col-md-3">
                    <StatCard title="Total Hours" value={report.summary?.totalWorkingHours || 0} icon="bi-clock" color="info" />
                  </div>
                </div>
                <div className="table-responsive">
                  <table className="table hrsp-table mb-0">
                    <thead>
                      <tr>
                        <th>Date</th>
                        <th>Employee</th>
                        <th>Check In</th>
                        <th>Check Out</th>
                        <th>Hours</th>
                        <th>Status</th>
                      </tr>
                    </thead>
                    <tbody>
                      {(report.rows || []).map((r) => (
                        <tr key={r.id}>
                          <td>{formatDate(r.attendanceDate)}</td>
                          <td>{r.employeeName} ({r.employeeCode})</td>
                          <td>{r.checkInTime || '—'}</td>
                          <td>{r.checkOutTime || '—'}</td>
                          <td>{r.workingHours ?? '—'}</td>
                          <td><StatusBadge value={r.status} /></td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              </>
            )}

            {tab === 'leaves' && (
              <>
                <div className="row g-3 mb-3">
                  <div className="col-md-3">
                    <StatCard title="Total Requests" value={report.totalRequests} icon="bi-journal-text" color="primary" />
                  </div>
                  <div className="col-md-3">
                    <StatCard title="Pending" value={report.pendingCount} icon="bi-hourglass-split" color="warning" />
                  </div>
                  <div className="col-md-3">
                    <StatCard title="Approved" value={report.approvedCount} icon="bi-check2-circle" color="success" />
                  </div>
                  <div className="col-md-3">
                    <StatCard title="Approved Days" value={report.totalApprovedDays} icon="bi-calendar-check" color="info" />
                  </div>
                </div>
                <div className="table-responsive">
                  <table className="table hrsp-table mb-0">
                    <thead>
                      <tr>
                        <th>Employee</th>
                        <th>Leave Type</th>
                        <th>Range</th>
                        <th>Days</th>
                        <th>Status</th>
                      </tr>
                    </thead>
                    <tbody>
                      {(report.rows || []).map((r) => (
                        <tr key={r.id}>
                          <td>{r.employeeName} ({r.employeeCode})</td>
                          <td>{r.leaveTypeName}</td>
                          <td>{formatDate(r.startDate)} – {formatDate(r.endDate)}</td>
                          <td>{r.totalDays}</td>
                          <td><StatusBadge value={r.status} /></td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              </>
            )}

            {tab === 'payroll' && (
              <>
                <div className="row g-3 mb-3">
                  <div className="col-md-3">
                    <StatCard title="Records" value={report.totalRecords} subtitle={`${report.paidCount} paid`} icon="bi-receipt" color="primary" />
                  </div>
                  <div className="col-md-3">
                    <StatCard title="Total Gross" value={formatCurrency(report.totalGross, currency)} icon="bi-cash" color="info" />
                  </div>
                  <div className="col-md-3">
                    <StatCard title="Deductions" value={formatCurrency(report.totalDeductions, currency)} icon="bi-dash-circle" color="danger" />
                  </div>
                  <div className="col-md-3">
                    <StatCard title="Total Net Pay" value={formatCurrency(report.totalNet, currency)} icon="bi-wallet2" color="success" />
                  </div>
                </div>
                <div className="table-responsive">
                  <table className="table hrsp-table mb-0">
                    <thead>
                      <tr>
                        <th>Employee</th>
                        <th>Period</th>
                        <th className="text-end">Gross</th>
                        <th className="text-end">Deductions</th>
                        <th className="text-end">Net Salary</th>
                        <th>Status</th>
                      </tr>
                    </thead>
                    <tbody>
                      {(report.rows || []).map((r) => (
                        <tr key={r.id}>
                          <td>{r.employeeName} ({r.employeeCode})</td>
                          <td>{formatMonthYear(r.year, r.month)}</td>
                          <td className="text-end tabular-nums">{formatCurrency(r.grossSalary, currency)}</td>
                          <td className="text-end tabular-nums text-danger">{formatCurrency(r.totalDeductions, currency)}</td>
                          <td className="text-end tabular-nums fw-bold">{formatCurrency(r.netSalary, currency)}</td>
                          <td><StatusBadge value={r.status} /></td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              </>
            )}

            {tab === 'departments' && (
              <div className="table-responsive">
                <table className="table hrsp-table mb-0">
                  <thead>
                    <tr>
                      <th>Code</th>
                      <th>Department</th>
                      <th>Manager</th>
                      <th>Active Staff</th>
                      <th>Status</th>
                    </tr>
                  </thead>
                  <tbody>
                    {(report.rows || []).map((r) => (
                      <tr key={r.id}>
                        <td><code>{r.code}</code></td>
                        <td className="fw-semibold">{r.name}</td>
                        <td>{r.managerName || '—'}</td>
                        <td className="tabular-nums fw-bold">{r.employeeCount}</td>
                        <td><StatusBadge value={r.active ? 'ACTIVE' : 'INACTIVE'} /></td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </>
        )}
      </div>
    </div>
  );
}
