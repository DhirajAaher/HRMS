import React, { useCallback, useEffect, useState } from 'react';
import {
  ArcElement,
  BarElement,
  CategoryScale,
  Chart as ChartJS,
  Legend,
  LinearScale,
  Tooltip
} from 'chart.js';
import { Bar, Doughnut } from 'react-chartjs-2';
import { Link } from 'react-router-dom';
import { attendanceApi, dashboardApi } from '../api/services';
import { extractErrorMessage } from '../api/axiosClient';
import { StatCard } from '../components/StatCard';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import { formatCurrency, formatDateTime, roleLabel } from '../utils/formatters';

ChartJS.register(CategoryScale, LinearScale, BarElement, ArcElement, Tooltip, Legend);

export function DashboardPage() {
  const { user, companySettings, hasRole } = useAuth();
  const { showToast } = useToast();
  const [data, setData] = useState(null);
  const [todayAtt, setTodayAtt] = useState(null);
  const [loading, setLoading] = useState(true);
  const [actionBusy, setActionBusy] = useState(false);

  const loadDashboard = useCallback(async () => {
    try {
      const [dash, myAtt] = await Promise.all([
        dashboardApi.getDashboard(),
        user?.employeeId ? attendanceApi.myToday().catch(() => null) : Promise.resolve(null)
      ]);
      setData(dash);
      setTodayAtt(myAtt);
    } catch (err) {
      showToast(extractErrorMessage(err, 'Failed to load dashboard'), 'danger');
    } finally {
      setLoading(false);
    }
  }, [showToast, user?.employeeId]);

  useEffect(() => {
    loadDashboard();
  }, [loadDashboard]);

  const handleCheckIn = async () => {
    setActionBusy(true);
    try {
      await attendanceApi.checkIn('');
      showToast('Checked in successfully!');
      await loadDashboard();
    } catch (err) {
      showToast(extractErrorMessage(err, 'Check-in failed'), 'danger');
    } finally {
      setActionBusy(false);
    }
  };

  const handleCheckOut = async () => {
    setActionBusy(true);
    try {
      await attendanceApi.checkOut('');
      showToast('Checked out successfully!');
      await loadDashboard();
    } catch (err) {
      showToast(extractErrorMessage(err, 'Check-out failed'), 'danger');
    } finally {
      setActionBusy(false);
    }
  };

  if (loading || !data) {
    return (
      <div className="d-flex justify-content-center py-5">
        <div className="spinner-border text-primary" />
      </div>
    );
  }

  const currency = companySettings?.currencyCode || 'INR';
  const isAdminOrHr = hasRole('SUPER_ADMIN', 'HR_ADMIN');
  const isManager = hasRole('MANAGER');

  const trendChartData = {
    labels: (data.attendanceTrend || []).map((t) => t.label),
    datasets: [
      {
        label: 'Present',
        data: (data.attendanceTrend || []).map((t) => t.present),
        backgroundColor: '#10b981',
        borderRadius: 4
      },
      {
        label: 'Late',
        data: (data.attendanceTrend || []).map((t) => t.late),
        backgroundColor: '#f59e0b',
        borderRadius: 4
      },
      {
        label: 'Absent',
        data: (data.attendanceTrend || []).map((t) => t.absent),
        backgroundColor: '#ef4444',
        borderRadius: 4
      }
    ]
  };

  const deptChartData = {
    labels: (data.departmentStats || []).map((d) => d.departmentName),
    datasets: [
      {
        data: (data.departmentStats || []).map((d) => d.employeeCount),
        backgroundColor: ['#2563eb', '#4f46e5', '#10b981', '#f59e0b', '#06b6d4', '#8b5cf6']
      }
    ]
  };

  return (
    <div className="d-flex flex-column gap-4">
      <div className="hrsp-card p-3 p-md-4 d-flex flex-wrap align-items-center justify-content-between gap-3">
        <div>
          <span className="badge text-bg-primary bg-opacity-10 text-primary mb-1">
            {roleLabel(user?.role)} Portal
          </span>
          <h4 className="fw-bold mb-1">Good day, {user?.fullName}</h4>
          <p className="text-muted small mb-0">
            {user?.designationTitle ? `${user.designationTitle} · ` : ''}
            {user?.departmentName || 'BlissApex Corporate'}
          </p>
        </div>

        {user?.employeeId && (
          <div className="d-flex flex-wrap align-items-center gap-2">
            {!todayAtt?.checkInTime ? (
              <button
                className="btn btn-success fw-semibold px-3"
                disabled={actionBusy}
                onClick={handleCheckIn}
              >
                <i className="bi bi-box-arrow-in-right me-2" />
                Check In Today
              </button>
            ) : !todayAtt?.checkOutTime ? (
              <div className="d-flex align-items-center gap-2">
                <span className="badge text-bg-light border text-dark py-2 px-3">
                  Checked in at <strong>{todayAtt.checkInTime}</strong>
                </span>
                <button
                  className="btn btn-outline-danger fw-semibold px-3"
                  disabled={actionBusy}
                  onClick={handleCheckOut}
                >
                  <i className="bi bi-box-arrow-right me-2" />
                  Check Out
                </button>
              </div>
            ) : (
              <span className="badge text-bg-success bg-opacity-10 text-success border border-success border-opacity-25 py-2 px-3">
                <i className="bi bi-check-circle-fill me-1" />
                Shift completed ({todayAtt.workingHours} hrs)
              </span>
            )}
            <Link to="/leaves" className="btn btn-outline-primary">
              <i className="bi bi-calendar-plus me-1" /> Apply Leave
            </Link>
            <Link to="/onboarding" className="btn btn-outline-secondary">
              <i className="bi bi-file-earmark-check me-1" /> Onboarding
            </Link>
          </div>
        )}
      </div>

      {/* Role-Based KPI Row */}
      {isAdminOrHr && (
        <div className="row g-3">
          <div className="col-sm-6 col-xl-3">
            <StatCard
              title="Total Employees"
              value={data.totalEmployees}
              subtitle={`${data.activeEmployees} active · ${data.totalDepartments} departments`}
              icon="bi-people-fill"
              color="primary"
            />
          </div>
          <div className="col-sm-6 col-xl-3">
            <StatCard
              title="Present Today"
              value={data.presentToday}
              subtitle={`${data.lateToday} late · ${data.absentToday} absent/unmarked`}
              icon="bi-person-check-fill"
              color="success"
            />
          </div>
          <div className="col-sm-6 col-xl-3">
            <StatCard
              title="Pending Leaves"
              value={data.pendingLeaveRequests}
              subtitle={`${data.openJobOpenings} open jobs · ${data.activeApplications} candidates`}
              icon="bi-calendar2-week-fill"
              color="warning"
            />
          </div>
          <div className="col-sm-6 col-xl-3">
            <StatCard
              title="Monthly Payroll"
              value={formatCurrency(data.currentMonthPayrollTotal, currency)}
              subtitle={`${data.currentMonthPayrollCount} processed · ${data.currentMonthPaidCount} paid`}
              icon="bi-cash-stack"
              color="info"
            />
          </div>
        </div>
      )}

      {isManager && (
        <div className="row g-3">
          <div className="col-sm-6 col-xl-3">
            <StatCard
              title="Assigned Team"
              value={data.totalEmployees}
              subtitle={`${data.activeEmployees} active members`}
              icon="bi-people-fill"
              color="primary"
            />
          </div>
          <div className="col-sm-6 col-xl-3">
            <StatCard
              title="Team Present Today"
              value={data.presentToday}
              subtitle={`${data.lateToday} late · ${data.absentToday} absent`}
              icon="bi-person-check-fill"
              color="success"
            />
          </div>
          <div className="col-sm-6 col-xl-3">
            <StatCard
              title="Team Leave Requests"
              value={data.pendingLeaveRequests}
              subtitle="Awaiting your decision"
              icon="bi-calendar2-check"
              color="warning"
            />
          </div>
          <div className="col-sm-6 col-xl-3">
            <StatCard
              title="Unread Alerts"
              value={data.unreadNotifications}
              subtitle="Notifications & updates"
              icon="bi-bell-fill"
              color="info"
            />
          </div>
        </div>
      )}

      {!isAdminOrHr && !isManager && (
        <div className="row g-3">
          <div className="col-sm-6 col-xl-3">
            <StatCard
              title="Today's Attendance"
              value={data.checkedInToday ? (data.checkedOutToday ? 'Completed' : 'Checked In') : 'Not Marked'}
              subtitle={
                data.todayCheckInTime
                  ? `In: ${data.todayCheckInTime}${data.todayCheckOutTime ? ` · Out: ${data.todayCheckOutTime}` : ''}`
                  : 'Click Check In above'
              }
              icon="bi-clock-fill"
              color="primary"
            />
          </div>
          <div className="col-sm-6 col-xl-3">
            <StatCard
              title="Available Leave Balance"
              value={`${data.totalRemainingLeaveDays} days`}
              subtitle={`${data.pendingLeaveRequests} pending request(s)`}
              icon="bi-calendar-check-fill"
              color="success"
            />
          </div>
          <div className="col-sm-6 col-xl-3">
            <StatCard
              title="Latest Net Salary"
              value={data.latestNetSalary ? formatCurrency(data.latestNetSalary, currency) : '—'}
              subtitle={data.latestPayslipPeriod ? `Period: ${data.latestPayslipPeriod}` : 'No payslip yet'}
              icon="bi-wallet2"
              color="info"
            />
          </div>
          <div className="col-sm-6 col-xl-3">
            <StatCard
              title="Notifications"
              value={data.unreadNotifications}
              subtitle="Unread announcements & alerts"
              icon="bi-bell-fill"
              color="warning"
            />
          </div>
        </div>
      )}

      {/* Charts + Activity */}
      <div className="row g-3">
        <div className={isAdminOrHr && (data.departmentStats || []).length > 0 ? 'col-lg-7' : 'col-lg-8'}>
          <div className="hrsp-card p-3 p-md-4 h-100">
            <div className="d-flex justify-content-between align-items-center mb-3">
              <h6 className="fw-bold mb-0">7-Day Attendance Overview</h6>
              <Link to="/attendance" className="small text-decoration-none">
                View Attendance <i className="bi bi-arrow-right" />
              </Link>
            </div>
            <div style={{ height: 260 }}>
              <Bar
                data={trendChartData}
                options={{
                  responsive: true,
                  maintainAspectRatio: false,
                  plugins: { legend: { position: 'bottom' } },
                  scales: { x: { stacked: true }, y: { stacked: true, beginAtZero: true, ticks: { precision: 0 } } }
                }}
              />
            </div>
          </div>
        </div>

        {isAdminOrHr && (data.departmentStats || []).length > 0 ? (
          <div className="col-lg-5">
            <div className="hrsp-card p-3 p-md-4 h-100">
              <div className="d-flex justify-content-between align-items-center mb-3">
                <h6 className="fw-bold mb-0">Employees by Department</h6>
                <Link to="/organization" className="small text-decoration-none">
                  Manage <i className="bi bi-arrow-right" />
                </Link>
              </div>
              <div style={{ height: 260 }} className="d-flex align-items-center justify-content-center">
                <Doughnut
                  data={deptChartData}
                  options={{
                    responsive: true,
                    maintainAspectRatio: false,
                    plugins: { legend: { position: 'bottom' } }
                  }}
                />
              </div>
            </div>
          </div>
        ) : (
          <div className="col-lg-4">
            <div className="hrsp-card p-3 p-md-4 h-100">
              <div className="d-flex justify-content-between align-items-center mb-3">
                <h6 className="fw-bold mb-0">Recent Updates</h6>
                <Link to="/notifications" className="small text-decoration-none">
                  All
                </Link>
              </div>
              {(data.recentActivities || []).length === 0 ? (
                <div className="text-muted small py-4 text-center">No recent updates yet.</div>
              ) : (
                <div className="d-flex flex-column gap-2">
                  {data.recentActivities.map((act, idx) => (
                    <div key={idx} className="p-2 rounded bg-light border">
                      <div className="small fw-semibold">{act.title}</div>
                      <div className="text-muted" style={{ fontSize: '0.78rem' }}>
                        {act.subtitle}
                      </div>
                    </div>
                  ))}
                </div>
              )}
            </div>
          </div>
        )}
      </div>

      {isAdminOrHr && (
        <div className="row g-3">
          <div className="col-lg-6">
            <div className="hrsp-card p-3 p-md-4 h-100">
              <h6 className="fw-bold mb-3">Department Attendance Snapshot</h6>
              <div className="table-responsive">
                <table className="table hrsp-table mb-0">
                  <thead>
                    <tr>
                      <th>Department</th>
                      <th>Code</th>
                      <th className="text-end">Active Staff</th>
                      <th className="text-end">Present Today</th>
                    </tr>
                  </thead>
                  <tbody>
                    {(data.departmentStats || []).map((d) => (
                      <tr key={d.departmentId}>
                        <td className="fw-medium">{d.departmentName}</td>
                        <td>
                          <code>{d.departmentCode}</code>
                        </td>
                        <td className="text-end tabular-nums">{d.employeeCount}</td>
                        <td className="text-end tabular-nums text-success fw-semibold">{d.presentToday}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </div>
          </div>

          <div className="col-lg-6">
            <div className="hrsp-card p-3 p-md-4 h-100">
              <div className="d-flex justify-content-between align-items-center mb-3">
                <h6 className="fw-bold mb-0">Recent System Activity</h6>
                {hasRole('SUPER_ADMIN') && (
                  <Link to="/admin" className="small text-decoration-none">
                    Full Audit Log
                  </Link>
                )}
              </div>
              {(data.recentActivities || []).length === 0 ? (
                <div className="text-muted small py-4 text-center">No activity logged yet.</div>
              ) : (
                <div className="list-group list-group-flush">
                  {data.recentActivities.slice(0, 6).map((act, idx) => (
                    <div key={idx} className="list-group-item px-0 py-2">
                      <div className="d-flex justify-content-between align-items-center">
                        <span className="small fw-semibold">{act.title}</span>
                        <span className="text-muted" style={{ fontSize: '0.72rem' }}>
                          {formatDateTime(act.timestamp)}
                        </span>
                      </div>
                      <div className="text-muted" style={{ fontSize: '0.78rem' }}>
                        {act.subtitle}
                      </div>
                    </div>
                  ))}
                </div>
              )}
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
