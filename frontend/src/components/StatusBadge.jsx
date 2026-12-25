import React from 'react';

const STATUS_MAP = {
  ACTIVE: 'success',
  PRESENT: 'success',
  APPROVED: 'success',
  PAID: 'success',
  OPEN: 'success',
  HIRED: 'success',
  ACKNOWLEDGED: 'success',
  COMPLETED: 'success',
  VERIFIED: 'success',
  LATE: 'warning',
  PENDING: 'warning',
  HALF_DAY: 'warning',
  CHANGES_REQUESTED: 'warning',
  IN_PROGRESS: 'info',
  NOT_STARTED: 'secondary',
  DRAFT: 'secondary',
  ON_HOLD: 'warning',
  SCREENING: 'info',
  INTERVIEW: 'primary',
  OFFERED: 'info',
  PROCESSED: 'info',
  SUBMITTED: 'primary',
  ON_LEAVE: 'info',
  INACTIVE: 'secondary',
  CLOSED: 'secondary',
  CANCELLED: 'secondary',
  REJECTED: 'danger',
  ABSENT: 'danger',
  TERMINATED: 'danger',
  WITHDRAWN: 'secondary',
  SUPER_ADMIN: 'dark',
  HR_ADMIN: 'primary',
  MANAGER: 'info',
  EMPLOYEE: 'secondary'
};

export function StatusBadge({ value, label }) {
  if (!value) return null;
  const variant = STATUS_MAP[value] || 'secondary';
  const text = label || String(value).replace(/_/g, ' ');
  return (
    <span className={`badge rounded-pill text-bg-${variant} bg-opacity-75 fw-medium px-2 py-1`}>
      {text}
    </span>
  );
}
