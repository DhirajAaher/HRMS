import React from 'react';

export function StatCard({ title, value, subtitle, icon, color = 'primary' }) {
  return (
    <div className="hrsp-card hrsp-stat-card p-3 h-100">
      <div className="d-flex justify-content-between align-items-start">
        <div>
          <div className="text-muted small fw-medium mb-1">{title}</div>
          <div className="fs-4 fw-bold tabular-nums mb-1">{value}</div>
          {subtitle && <div className="text-muted" style={{ fontSize: '0.78rem' }}>{subtitle}</div>}
        </div>
        <div className={`hrsp-stat-icon bg-${color} bg-opacity-10 text-${color}`}>
          <i className={`bi ${icon}`} />
        </div>
      </div>
    </div>
  );
}
