import React, { useEffect, useState } from 'react';
import { NavLink, Outlet, useLocation, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { notificationApi } from '../api/services';
import { getInitials, roleLabel } from '../utils/formatters';

const NAV_GROUPS = [
  {
    section: 'Workspace',
    items: [
      { to: '/dashboard', label: 'Dashboard', icon: 'bi-grid-1x2-fill', roles: ['SUPER_ADMIN', 'HR_ADMIN', 'MANAGER', 'EMPLOYEE'] },
      { to: '/my-profile', label: 'My Profile', icon: 'bi-person-badge', roles: ['SUPER_ADMIN', 'HR_ADMIN', 'MANAGER', 'EMPLOYEE'] },
      { to: '/onboarding', label: 'Onboarding & Docs', icon: 'bi-file-earmark-check-fill', roles: ['SUPER_ADMIN', 'HR_ADMIN', 'MANAGER', 'EMPLOYEE'] },
      { to: '/notifications', label: 'Notifications', icon: 'bi-bell-fill', roles: ['SUPER_ADMIN', 'HR_ADMIN', 'MANAGER', 'EMPLOYEE'], showBadge: true }
    ]
  },
  {
    section: 'People & Organization',
    items: [
      { to: '/employees', label: 'Employees', icon: 'bi-people-fill', roles: ['SUPER_ADMIN', 'HR_ADMIN', 'MANAGER'] },
      { to: '/organization', label: 'Departments & Roles', icon: 'bi-diagram-3-fill', roles: ['SUPER_ADMIN', 'HR_ADMIN', 'MANAGER'] }
    ]
  },
  {
    section: 'Time & Leave',
    items: [
      { to: '/attendance', label: 'Attendance', icon: 'bi-clock-history', roles: ['SUPER_ADMIN', 'HR_ADMIN', 'MANAGER', 'EMPLOYEE'] },
      { to: '/leaves', label: 'Leave Management', icon: 'bi-calendar2-check-fill', roles: ['SUPER_ADMIN', 'HR_ADMIN', 'MANAGER', 'EMPLOYEE'] }
    ]
  },
  {
    section: 'Compensation & Talent',
    items: [
      { to: '/payroll', label: 'Payroll & Payslips', icon: 'bi-cash-stack', roles: ['SUPER_ADMIN', 'HR_ADMIN', 'MANAGER', 'EMPLOYEE'] },
      { to: '/recruitment', label: 'Recruitment', icon: 'bi-briefcase-fill', roles: ['SUPER_ADMIN', 'HR_ADMIN', 'MANAGER'] },
      { to: '/performance', label: 'Performance', icon: 'bi-graph-up-arrow', roles: ['SUPER_ADMIN', 'HR_ADMIN', 'MANAGER', 'EMPLOYEE'] }
    ]
  },
  {
    section: 'Analytics & System',
    items: [
      { to: '/reports', label: 'HR Reports', icon: 'bi-file-earmark-bar-graph-fill', roles: ['SUPER_ADMIN', 'HR_ADMIN', 'MANAGER'] },
      { to: '/admin', label: 'Admin & Settings', icon: 'bi-shield-lock-fill', roles: ['SUPER_ADMIN'] }
    ]
  }
];

const PAGE_TITLES = {
  '/dashboard': 'Dashboard Overview',
  '/my-profile': 'My Profile & Security',
  '/onboarding': 'Onboarding & Document Management',
  '/notifications': 'Notifications & Announcements',
  '/employees': 'Employee Directory',
  '/organization': 'Departments & Designations',
  '/attendance': 'Attendance Tracking',
  '/leaves': 'Leave Management',
  '/payroll': 'Payroll & Payslips',
  '/recruitment': 'Recruitment & ATS',
  '/performance': 'Performance Reviews',
  '/reports': 'HR Analytics & Reports',
  '/admin': 'System Administration'
};

export function Layout() {
  const { user, companySettings, logout } = useAuth();
  const [sidebarOpen, setSidebarOpen] = useState(false);
  const [unreadCount, setUnreadCount] = useState(0);
  const navigate = useNavigate();
  const location = useLocation();

  useEffect(() => {
    let active = true;
    const fetchUnread = async () => {
      try {
        const res = await notificationApi.unreadCount();
        if (active) setUnreadCount(res?.unreadCount || 0);
      } catch {
        // ignore
      }
    };
    fetchUnread();
    const timer = setInterval(fetchUnread, 30000);
    return () => {
      active = false;
      clearInterval(timer);
    };
  }, [location.pathname]);

  const handleLogout = async () => {
    await logout();
    navigate('/login');
  };

  const pageTitle = PAGE_TITLES[location.pathname] || 'BlissApex HRSP';

  return (
    <div className="hrsp-shell">
      {sidebarOpen && (
        <div
          className="hrsp-sidebar-backdrop d-lg-none"
          onClick={() => setSidebarOpen(false)}
        />
      )}

      <aside className={`hrsp-sidebar no-print ${sidebarOpen ? 'show' : ''}`}>
        <div className="hrsp-sidebar-brand d-flex align-items-center justify-content-between">
          <div className="d-flex align-items-center gap-2">
            <img src="/logo.png" alt="BlissApex Logo"
              style={{ width: 60, height: 60, objectFit: 'contain', borderRadius: 8 }}
            />
            <div>
              <div className="text-white fw-bold lh-sm" style={{ fontSize: '0.95rem' }}>
                BlissApex HRSP
              </div>
              <div className="text-secondary" style={{ fontSize: '0.72rem' }}>
                Enterprise HRMS
              </div>
            </div>
          </div>
          <button
            className="btn btn-sm btn-link text-light d-lg-none p-0"
            onClick={() => setSidebarOpen(false)}
          >
            <i className="bi bi-x-lg" />
          </button>
        </div>

        <nav className="hrsp-nav">
          {NAV_GROUPS.map((group) => {
            const visibleItems = group.items.filter((item) => item.roles.includes(user?.role));
            if (visibleItems.length === 0) return null;
            return (
              <div key={group.section} className="mb-2">
                <div className="hrsp-nav-section">{group.section}</div>
                {visibleItems.map((item) => (
                  <NavLink
                    key={item.to}
                    to={item.to}
                    onClick={() => setSidebarOpen(false)}
                    className={({ isActive }) => `hrsp-nav-link ${isActive ? 'active' : ''}`}
                  >
                    <i className={`bi ${item.icon}`} />
                    <span className="flex-grow-1">{item.label}</span>
                    {item.showBadge && unreadCount > 0 && (
                      <span className="badge rounded-pill text-bg-danger">{unreadCount}</span>
                    )}
                  </NavLink>
                ))}
              </div>
            );
          })}
        </nav>

        <div className="p-3 border-top border-secondary border-opacity-25">
          <div className="d-flex align-items-center gap-2 mb-2">
            <div className="hrsp-avatar">{getInitials(user?.fullName)}</div>
            <div className="overflow-hidden">
              <div className="text-white small fw-semibold text-truncate">{user?.fullName}</div>
              <div className="text-secondary text-truncate" style={{ fontSize: '0.72rem' }}>
                {roleLabel(user?.role)}
              </div>
            </div>
          </div>
          <button
            className="btn btn-outline-light btn-sm w-100 d-flex align-items-center justify-content-center gap-2"
            onClick={handleLogout}
          >
            <i className="bi bi-box-arrow-right" />
            <span>Sign Out</span>
          </button>
        </div>
      </aside>

      <div className="hrsp-main">
        <header className="hrsp-topbar d-flex align-items-center justify-content-between no-print">
          <div className="d-flex align-items-center gap-3">
            <button
              className="btn btn-light btn-sm d-lg-none border"
              onClick={() => setSidebarOpen(true)}
            >
              <i className="bi bi-list fs-5" />
            </button>
            <div>
              <h1 className="h5 mb-0 fw-bold">{pageTitle}</h1>
              <div className="text-muted small d-none d-sm-block">
                {companySettings?.companyName || 'BlissApex Technologies Pvt. Ltd.'}
              </div>
            </div>
          </div>

          <div className="d-flex align-items-center gap-2 gap-md-3">
            <button
              className="btn btn-light btn-sm position-relative border"
              onClick={() => navigate('/notifications')}
              title="Notifications"
            >
              <i className="bi bi-bell" />
              {unreadCount > 0 && (
                <span className="position-absolute top-0 start-100 translate-middle badge rounded-pill bg-danger">
                  {unreadCount}
                </span>
              )}
            </button>

            <div className="d-none d-md-flex align-items-center gap-2 ps-2 border-start">
              <div className="text-end">
                <div className="small fw-semibold lh-sm">{user?.fullName}</div>
                <div className="text-muted" style={{ fontSize: '0.72rem' }}>
                  {user?.employeeCode ? `${user.employeeCode} · ` : ''}
                  {roleLabel(user?.role)}
                </div>
              </div>
              <button
                className="btn btn-sm btn-outline-primary rounded-pill px-3"
                onClick={() => navigate('/my-profile')}
              >
                Profile
              </button>
            </div>
          </div>
        </header>

        <main className="hrsp-content">
          <Outlet />
        </main>
      </div>
    </div>
  );
}
