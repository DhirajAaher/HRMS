import React, { useCallback, useEffect, useState } from 'react';
import { employeeApi, payrollApi } from '../api/services';
import { extractErrorMessage } from '../api/axiosClient';
import { StatusBadge } from '../components/StatusBadge';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import { formatCurrency, formatDateTime, formatMonthYear } from '../utils/formatters';

export function PayrollPage() {
  const { user, companySettings, hasRole } = useAuth();
  const { showToast } = useToast();
  const isAdminOrHr = hasRole('SUPER_ADMIN', 'HR_ADMIN');
  const currency = companySettings?.currencyCode || 'INR';

  const now = new Date();
  const [tab, setTab] = useState(isAdminOrHr ? 'runs' : 'my-payslips');
  const [year, setYear] = useState(now.getFullYear());
  const [month, setMonth] = useState(now.getMonth() + 1);

  const [payrolls, setPayrolls] = useState([]);
  const [structures, setStructures] = useState([]);
  const [myPayslips, setMyPayslips] = useState([]);
  const [myStructure, setMyStructure] = useState(null);
  const [directory, setDirectory] = useState([]);
  const [loading, setLoading] = useState(true);

  const [selectedPayslip, setSelectedPayslip] = useState(null);

  const [ssModal, setSsModal] = useState(false);
  const [ssForm, setSsForm] = useState({
    employeeId: '',
    basicSalary: 50000,
    hra: 20000,
    transportAllowance: 3000,
    medicalAllowance: 2000,
    specialAllowance: 5000,
    providentFund: 6000,
    professionalTax: 200,
    taxDeduction: 3000,
    otherDeductions: 0,
    effectiveFrom: now.toISOString().slice(0, 10),
    active: true
  });

  const [singleModal, setSingleModal] = useState(false);
  const [singleForm, setSingleForm] = useState({
    employeeId: '',
    year: now.getFullYear(),
    month: now.getMonth() + 1,
    bonus: 0,
    notes: ''
  });

  const loadData = useCallback(async () => {
    setLoading(true);
    try {
      if (isAdminOrHr) {
        const [runs, ssList, dir] = await Promise.all([
          payrollApi.listPayrolls({ year, month }),
          payrollApi.salaryStructures(),
          employeeApi.directory()
        ]);
        setPayrolls(runs || []);
        setStructures(ssList || []);
        setDirectory(dir || []);
      }
      if (user?.employeeId) {
        const [mine, mySs] = await Promise.all([
          payrollApi.myPayslips(),
          payrollApi.mySalaryStructure().catch(() => null)
        ]);
        setMyPayslips(mine || []);
        setMyStructure(mySs);
      }
    } catch (err) {
      showToast(extractErrorMessage(err, 'Failed to load payroll data'), 'danger');
    } finally {
      setLoading(false);
    }
  }, [isAdminOrHr, month, showToast, user?.employeeId, year]);

  useEffect(() => {
    loadData();
  }, [loadData]);

  const handleBulkGenerate = async () => {
    try {
      const res = await payrollApi.generateBulk(year, month);
      showToast(`Generated ${res.createdCount} payroll record(s), skipped ${res.skippedCount} existing`);
      await loadData();
    } catch (err) {
      showToast(extractErrorMessage(err), 'danger');
    }
  };

  const handleSingleGenerate = async (e) => {
    e.preventDefault();
    try {
      await payrollApi.generateSingle({
        ...singleForm,
        employeeId: Number(singleForm.employeeId),
        year: Number(singleForm.year),
        month: Number(singleForm.month),
        bonus: Number(singleForm.bonus || 0)
      });
      setSingleModal(false);
      showToast('Payroll generated successfully');
      await loadData();
    } catch (err) {
      showToast(extractErrorMessage(err), 'danger');
    }
  };

  const handleMarkPaid = async (id) => {
    try {
      await payrollApi.markPaid(id);
      showToast('Payroll marked as paid & employee notified');
      await loadData();
    } catch (err) {
      showToast(extractErrorMessage(err), 'danger');
    }
  };

  const handleSaveStructure = async (e) => {
    e.preventDefault();
    try {
      await payrollApi.upsertSalaryStructure({
        ...ssForm,
        employeeId: Number(ssForm.employeeId),
        basicSalary: Number(ssForm.basicSalary),
        hra: Number(ssForm.hra || 0),
        transportAllowance: Number(ssForm.transportAllowance || 0),
        medicalAllowance: Number(ssForm.medicalAllowance || 0),
        specialAllowance: Number(ssForm.specialAllowance || 0),
        providentFund: Number(ssForm.providentFund || 0),
        professionalTax: Number(ssForm.professionalTax || 0),
        taxDeduction: Number(ssForm.taxDeduction || 0),
        otherDeductions: Number(ssForm.otherDeductions || 0)
      });
      setSsModal(false);
      showToast('Salary structure saved');
      await loadData();
    } catch (err) {
      showToast(extractErrorMessage(err), 'danger');
    }
  };

  const openPayslip = async (payslipId) => {
    try {
      const ps = await payrollApi.getPayslip(payslipId);
      setSelectedPayslip(ps);
    } catch (err) {
      showToast(extractErrorMessage(err), 'danger');
    }
  };

  const previewGross =
    Number(ssForm.basicSalary || 0) +
    Number(ssForm.hra || 0) +
    Number(ssForm.transportAllowance || 0) +
    Number(ssForm.medicalAllowance || 0) +
    Number(ssForm.specialAllowance || 0);
  const previewDed =
    Number(ssForm.providentFund || 0) +
    Number(ssForm.professionalTax || 0) +
    Number(ssForm.taxDeduction || 0) +
    Number(ssForm.otherDeductions || 0);

  return (
    <div className="d-flex flex-column gap-4">
      <div className="hrsp-card p-3 p-md-4">
        <div className="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-3 no-print">
          <ul className="nav nav-pills">
            {isAdminOrHr && (
              <>
                <li className="nav-item">
                  <button className={`nav-link ${tab === 'runs' ? 'active' : ''}`} onClick={() => setTab('runs')}>
                    Monthly Payroll
                  </button>
                </li>
                <li className="nav-item">
                  <button
                    className={`nav-link ${tab === 'structures' ? 'active' : ''}`}
                    onClick={() => setTab('structures')}
                  >
                    Salary Structures
                  </button>
                </li>
              </>
            )}
            {user?.employeeId && (
              <li className="nav-item">
                <button
                  className={`nav-link ${tab === 'my-payslips' ? 'active' : ''}`}
                  onClick={() => setTab('my-payslips')}
                >
                  My Salary &amp; Payslips
                </button>
              </li>
            )}
          </ul>

          {isAdminOrHr && tab === 'runs' && (
            <div className="d-flex flex-wrap gap-2 align-items-center">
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
              <button className="btn btn-outline-primary btn-sm" onClick={() => setSingleModal(true)}>
                + Single Payroll
              </button>
              <button className="btn btn-primary btn-sm fw-semibold" onClick={handleBulkGenerate}>
                <i className="bi bi-lightning-fill me-1" /> Run Monthly Batch
              </button>
            </div>
          )}

          {isAdminOrHr && tab === 'structures' && (
            <button
              className="btn btn-primary btn-sm fw-semibold"
              onClick={() => {
                setSsModal(true);
              }}
            >
              + Configure Salary Structure
            </button>
          )}
        </div>

        {loading ? (
          <div className="text-center py-5">
            <div className="spinner-border text-primary" />
          </div>
        ) : tab === 'runs' && isAdminOrHr ? (
          <div className="table-responsive">
            <table className="table hrsp-table mb-0">
              <thead>
                <tr>
                  <th>Employee</th>
                  <th>Period</th>
                  <th>Present / Work Days</th>
                  <th className="text-end">Gross</th>
                  <th className="text-end">Deductions</th>
                  <th className="text-end">Net Salary</th>
                  <th>Status</th>
                  <th className="text-end">Actions</th>
                </tr>
              </thead>
              <tbody>
                {payrolls.length === 0 ? (
                  <tr>
                    <td colSpan={8} className="text-center text-muted py-4">
                      No payroll records for {formatMonthYear(year, month)}. Click &ldquo;Run Monthly Batch&rdquo; to generate.
                    </td>
                  </tr>
                ) : (
                  payrolls.map((p) => (
                    <tr key={p.id}>
                      <td>
                        <div className="fw-semibold">{p.employeeName}</div>
                        <div className="text-muted small">
                          {p.employeeCode} · {p.departmentName || '—'}
                        </div>
                      </td>
                      <td>{formatMonthYear(p.year, p.month)}</td>
                      <td className="tabular-nums">
                        {p.presentDays} / {p.workingDays}
                        {p.unpaidLeaveDays > 0 && (
                          <span className="text-danger small ms-1">({p.unpaidLeaveDays} LOP)</span>
                        )}
                      </td>
                      <td className="text-end tabular-nums">{formatCurrency(p.grossSalary, currency)}</td>
                      <td className="text-end tabular-nums text-danger">{formatCurrency(p.totalDeductions, currency)}</td>
                      <td className="text-end tabular-nums fw-bold text-success">{formatCurrency(p.netSalary, currency)}</td>
                      <td>
                        <StatusBadge value={p.status} />
                      </td>
                      <td className="text-end">
                        <div className="btn-group btn-group-sm">
                          {p.payslipId && (
                            <button className="btn btn-outline-secondary" onClick={() => openPayslip(p.payslipId)}>
                              Payslip
                            </button>
                          )}
                          {p.status !== 'PAID' && (
                            <button className="btn btn-outline-success" onClick={() => handleMarkPaid(p.id)}>
                              Mark Paid
                            </button>
                          )}
                        </div>
                      </td>
                    </tr>
                  ))
                )}
              </tbody>
            </table>
          </div>
        ) : tab === 'structures' && isAdminOrHr ? (
          <div className="table-responsive">
            <table className="table hrsp-table mb-0">
              <thead>
                <tr>
                  <th>Employee</th>
                  <th className="text-end">Basic</th>
                  <th className="text-end">Allowances</th>
                  <th className="text-end">Gross Salary</th>
                  <th className="text-end">Deductions</th>
                  <th className="text-end">Net Salary</th>
                  <th className="text-end">Action</th>
                </tr>
              </thead>
              <tbody>
                {structures.map((s) => (
                  <tr key={s.id}>
                    <td>
                      <div className="fw-semibold">{s.employeeName}</div>
                      <div className="text-muted small">{s.employeeCode}</div>
                    </td>
                    <td className="text-end tabular-nums">{formatCurrency(s.basicSalary, currency)}</td>
                    <td className="text-end tabular-nums">
                      {formatCurrency(
                        Number(s.hra) + Number(s.transportAllowance) + Number(s.medicalAllowance) + Number(s.specialAllowance),
                        currency
                      )}
                    </td>
                    <td className="text-end tabular-nums fw-semibold">{formatCurrency(s.grossSalary, currency)}</td>
                    <td className="text-end tabular-nums text-danger">
                      {formatCurrency(
                        Number(s.providentFund) + Number(s.professionalTax) + Number(s.taxDeduction) + Number(s.otherDeductions),
                        currency
                      )}
                    </td>
                    <td className="text-end tabular-nums fw-bold text-success">{formatCurrency(s.netSalary, currency)}</td>
                    <td className="text-end">
                      <button
                        className="btn btn-sm btn-outline-primary"
                        onClick={() => {
                          setSsForm({
                            employeeId: s.employeeId,
                            basicSalary: s.basicSalary,
                            hra: s.hra,
                            transportAllowance: s.transportAllowance,
                            medicalAllowance: s.medicalAllowance,
                            specialAllowance: s.specialAllowance,
                            providentFund: s.providentFund,
                            professionalTax: s.professionalTax,
                            taxDeduction: s.taxDeduction,
                            otherDeductions: s.otherDeductions,
                            effectiveFrom: s.effectiveFrom,
                            active: s.active
                          });
                          setSsModal(true);
                        }}
                      >
                        Edit
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        ) : (
          <div className="row g-4">
            <div className="col-lg-5">
              <div className="p-3 rounded bg-light border h-100">
                <h6 className="fw-bold mb-3">My Compensation Structure</h6>
                {myStructure ? (
                  <div className="small d-flex flex-column gap-2">
                    <div className="d-flex justify-content-between">
                      <span className="text-muted">Basic Salary</span>
                      <span className="fw-semibold tabular-nums">{formatCurrency(myStructure.basicSalary, currency)}</span>
                    </div>
                    <div className="d-flex justify-content-between">
                      <span className="text-muted">HRA</span>
                      <span className="tabular-nums">{formatCurrency(myStructure.hra, currency)}</span>
                    </div>
                    <div className="d-flex justify-content-between">
                      <span className="text-muted">Transport &amp; Medical</span>
                      <span className="tabular-nums">
                        {formatCurrency(Number(myStructure.transportAllowance) + Number(myStructure.medicalAllowance), currency)}
                      </span>
                    </div>
                    <div className="d-flex justify-content-between">
                      <span className="text-muted">Special Allowance</span>
                      <span className="tabular-nums">{formatCurrency(myStructure.specialAllowance, currency)}</span>
                    </div>
                    <hr className="my-1" />
                    <div className="d-flex justify-content-between fw-bold">
                      <span>Gross Monthly Salary</span>
                      <span className="tabular-nums">{formatCurrency(myStructure.grossSalary, currency)}</span>
                    </div>
                    <div className="d-flex justify-content-between text-danger">
                      <span>Standard Deductions (PF, PT, TDS)</span>
                      <span className="tabular-nums">
                        -{' '}
                        {formatCurrency(
                          Number(myStructure.providentFund) +
                            Number(myStructure.professionalTax) +
                            Number(myStructure.taxDeduction) +
                            Number(myStructure.otherDeductions),
                          currency
                        )}
                      </span>
                    </div>
                    <hr className="my-1" />
                    <div className="d-flex justify-content-between fs-6 fw-bold text-success">
                      <span>Estimated Net Take-Home</span>
                      <span className="tabular-nums">{formatCurrency(myStructure.netSalary, currency)}</span>
                    </div>
                  </div>
                ) : (
                  <div className="text-muted small">Salary structure not configured yet.</div>
                )}
              </div>
            </div>

            <div className="col-lg-7">
              <h6 className="fw-bold mb-3">My Payslips</h6>
              {myPayslips.length === 0 ? (
                <div className="text-muted small py-4">No payslips issued yet.</div>
              ) : (
                <div className="table-responsive">
                  <table className="table hrsp-table mb-0">
                    <thead>
                      <tr>
                        <th>Payslip #</th>
                        <th>Period</th>
                        <th className="text-end">Gross</th>
                        <th className="text-end">Net Pay</th>
                        <th className="text-end">Action</th>
                      </tr>
                    </thead>
                    <tbody>
                      {myPayslips.map((ps) => (
                        <tr key={ps.id}>
                          <td>
                            <code>{ps.payslipNumber}</code>
                          </td>
                          <td>{formatMonthYear(ps.year, ps.month)}</td>
                          <td className="text-end tabular-nums">{formatCurrency(ps.grossSalary, currency)}</td>
                          <td className="text-end tabular-nums fw-bold text-success">
                            {formatCurrency(ps.netSalary, currency)}
                          </td>
                          <td className="text-end">
                            <button className="btn btn-sm btn-outline-primary" onClick={() => openPayslip(ps.id)}>
                              View Payslip
                            </button>
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              )}
            </div>
          </div>
        )}
      </div>

      {/* Payslip Viewer Modal */}
      {selectedPayslip && (
        <div className="modal d-block bg-dark bg-opacity-50" tabIndex="-1">
          <div className="modal-dialog modal-lg modal-dialog-centered">
            <div className="modal-content">
              <div className="modal-header no-print">
                <h5 className="modal-title fw-bold">Employee Payslip — {selectedPayslip.payslipNumber}</h5>
                <button type="button" className="btn-close" onClick={() => setSelectedPayslip(null)} />
              </div>
              <div className="modal-body p-4">
                <div className="d-flex justify-content-between align-items-start border-bottom pb-3 mb-3">
                  <div>
                    <h4 className="fw-bold mb-0">{companySettings?.companyName || 'BlissApex Technologies Pvt. Ltd.'}</h4>
                    <div className="text-muted small">{companySettings?.address}</div>
                  </div>
                  <div className="text-end">
                    <div className="fw-bold text-primary">{formatMonthYear(selectedPayslip.year, selectedPayslip.month)}</div>
                    <div className="small text-muted">Payslip #{selectedPayslip.payslipNumber}</div>
                  </div>
                </div>

                <div className="row g-2 small mb-4 bg-light p-3 rounded border">
                  <div className="col-sm-6">
                    <strong>Employee:</strong> {selectedPayslip.employeeName} ({selectedPayslip.employeeCode})
                  </div>
                  <div className="col-sm-6">
                    <strong>Department:</strong> {selectedPayslip.departmentName || '—'}
                  </div>
                  <div className="col-sm-6">
                    <strong>Designation:</strong> {selectedPayslip.designationTitle || '—'}
                  </div>
                  <div className="col-sm-6">
                    <strong>Generated:</strong> {formatDateTime(selectedPayslip.generatedAt)}
                  </div>
                </div>

                <div className="row g-3">
                  <div className="col-md-6">
                    <h6 className="fw-bold border-bottom pb-2">Earnings</h6>
                    <div className="small d-flex flex-column gap-1">
                      <div className="d-flex justify-content-between">
                        <span>Basic Salary</span>
                        <span className="tabular-nums">{formatCurrency(selectedPayslip.basicSalary, currency)}</span>
                      </div>
                      <div className="d-flex justify-content-between">
                        <span>HRA</span>
                        <span className="tabular-nums">{formatCurrency(selectedPayslip.hra, currency)}</span>
                      </div>
                      <div className="d-flex justify-content-between">
                        <span>Transport Allowance</span>
                        <span className="tabular-nums">{formatCurrency(selectedPayslip.transportAllowance, currency)}</span>
                      </div>
                      <div className="d-flex justify-content-between">
                        <span>Medical Allowance</span>
                        <span className="tabular-nums">{formatCurrency(selectedPayslip.medicalAllowance, currency)}</span>
                      </div>
                      <div className="d-flex justify-content-between">
                        <span>Special Allowance</span>
                        <span className="tabular-nums">{formatCurrency(selectedPayslip.specialAllowance, currency)}</span>
                      </div>
                      <div className="d-flex justify-content-between">
                        <span>Bonus</span>
                        <span className="tabular-nums">{formatCurrency(selectedPayslip.bonus, currency)}</span>
                      </div>
                      <hr className="my-1" />
                      <div className="d-flex justify-content-between fw-bold">
                        <span>Total Earnings (Gross)</span>
                        <span className="tabular-nums">{formatCurrency(selectedPayslip.grossSalary, currency)}</span>
                      </div>
                    </div>
                  </div>

                  <div className="col-md-6">
                    <h6 className="fw-bold border-bottom pb-2">Deductions</h6>
                    <div className="small d-flex flex-column gap-1">
                      <div className="d-flex justify-content-between">
                        <span>Provident Fund (PF)</span>
                        <span className="tabular-nums">{formatCurrency(selectedPayslip.providentFund, currency)}</span>
                      </div>
                      <div className="d-flex justify-content-between">
                        <span>Professional Tax</span>
                        <span className="tabular-nums">{formatCurrency(selectedPayslip.professionalTax, currency)}</span>
                      </div>
                      <div className="d-flex justify-content-between">
                        <span>Income Tax (TDS)</span>
                        <span className="tabular-nums">{formatCurrency(selectedPayslip.taxDeduction, currency)}</span>
                      </div>
                      <div className="d-flex justify-content-between">
                        <span>Other Deductions</span>
                        <span className="tabular-nums">{formatCurrency(selectedPayslip.otherDeductions, currency)}</span>
                      </div>
                      <div className="d-flex justify-content-between">
                        <span>Unpaid Leave (LOP)</span>
                        <span className="tabular-nums">{formatCurrency(selectedPayslip.unpaidLeaveDeduction, currency)}</span>
                      </div>
                      <hr className="my-1" />
                      <div className="d-flex justify-content-between fw-bold text-danger">
                        <span>Total Deductions</span>
                        <span className="tabular-nums">{formatCurrency(selectedPayslip.totalDeductions, currency)}</span>
                      </div>
                    </div>
                  </div>
                </div>

                <div className="mt-4 p-3 rounded bg-success bg-opacity-10 border border-success border-opacity-25 d-flex justify-content-between align-items-center">
                  <span className="fw-bold fs-6">Net Payable Amount</span>
                  <span className="fw-bold fs-4 text-success tabular-nums">
                    {formatCurrency(selectedPayslip.netSalary, currency)}
                  </span>
                </div>
              </div>
              <div className="modal-footer no-print">
                <button className="btn btn-outline-primary" onClick={() => window.print()}>
                  <i className="bi bi-printer me-1" /> Print / Save PDF
                </button>
                <button className="btn btn-secondary" onClick={() => setSelectedPayslip(null)}>
                  Close
                </button>
              </div>
            </div>
          </div>
        </div>
      )}

      {/* Salary Structure Modal */}
      {ssModal && (
        <div className="modal d-block bg-dark bg-opacity-50" tabIndex="-1">
          <div className="modal-dialog modal-lg modal-dialog-centered">
            <form className="modal-content" onSubmit={handleSaveStructure}>
              <div className="modal-header">
                <h5 className="modal-title fw-bold">Configure Employee Salary Structure</h5>
                <button type="button" className="btn-close" onClick={() => setSsModal(false)} />
              </div>
              <div className="modal-body">
                <div className="row g-3">
                  <div className="col-md-8">
                    <label className="form-label small fw-semibold">Employee *</label>
                    <select
                      className="form-select"
                      required
                      value={ssForm.employeeId}
                      onChange={(e) => setSsForm({ ...ssForm, employeeId: e.target.value })}
                    >
                      <option value="">Select Employee</option>
                      {directory.map((e) => (
                        <option key={e.id} value={e.id}>
                          {e.fullName} ({e.employeeCode})
                        </option>
                      ))}
                    </select>
                  </div>
                  <div className="col-md-4">
                    <label className="form-label small fw-semibold">Effective From *</label>
                    <input
                      type="date"
                      className="form-control"
                      required
                      value={ssForm.effectiveFrom}
                      onChange={(e) => setSsForm({ ...ssForm, effectiveFrom: e.target.value })}
                    />
                  </div>
                  {[
                    ['basicSalary', 'Basic Salary *'],
                    ['hra', 'HRA'],
                    ['transportAllowance', 'Transport Allowance'],
                    ['medicalAllowance', 'Medical Allowance'],
                    ['specialAllowance', 'Special Allowance'],
                    ['providentFund', 'Provident Fund'],
                    ['professionalTax', 'Professional Tax'],
                    ['taxDeduction', 'Tax (TDS)'],
                    ['otherDeductions', 'Other Deductions']
                  ].map(([field, label]) => (
                    <div className="col-md-4" key={field}>
                      <label className="form-label small fw-semibold">{label}</label>
                      <input
                        type="number"
                        min={0}
                        step="0.01"
                        className="form-control"
                        value={ssForm[field]}
                        onChange={(e) => setSsForm({ ...ssForm, [field]: e.target.value })}
                      />
                    </div>
                  ))}
                  <div className="col-12">
                    <div className="alert alert-light border d-flex justify-content-between mb-0 small fw-semibold">
                      <span>Preview Gross: {formatCurrency(previewGross, currency)}</span>
                      <span>Deductions: {formatCurrency(previewDed, currency)}</span>
                      <span className="text-success">Net: {formatCurrency(previewGross - previewDed, currency)}</span>
                    </div>
                  </div>
                </div>
              </div>
              <div className="modal-footer">
                <button type="button" className="btn btn-light" onClick={() => setSsModal(false)}>
                  Cancel
                </button>
                <button type="submit" className="btn btn-primary">
                  Save Salary Structure
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Single Payroll Modal */}
      {singleModal && (
        <div className="modal d-block bg-dark bg-opacity-50" tabIndex="-1">
          <div className="modal-dialog modal-dialog-centered">
            <form className="modal-content" onSubmit={handleSingleGenerate}>
              <div className="modal-header">
                <h5 className="modal-title fw-bold">Generate Individual Payroll</h5>
                <button type="button" className="btn-close" onClick={() => setSingleModal(false)} />
              </div>
              <div className="modal-body">
                <div className="row g-3">
                  <div className="col-12">
                    <label className="form-label small fw-semibold">Employee *</label>
                    <select
                      className="form-select"
                      required
                      value={singleForm.employeeId}
                      onChange={(e) => setSingleForm({ ...singleForm, employeeId: e.target.value })}
                    >
                      <option value="">Select Employee</option>
                      {directory.map((e) => (
                        <option key={e.id} value={e.id}>
                          {e.fullName} ({e.employeeCode})
                        </option>
                      ))}
                    </select>
                  </div>
                  <div className="col-4">
                    <label className="form-label small fw-semibold">Year</label>
                    <input
                      type="number"
                      className="form-control"
                      value={singleForm.year}
                      onChange={(e) => setSingleForm({ ...singleForm, year: e.target.value })}
                    />
                  </div>
                  <div className="col-4">
                    <label className="form-label small fw-semibold">Month</label>
                    <input
                      type="number"
                      min={1}
                      max={12}
                      className="form-control"
                      value={singleForm.month}
                      onChange={(e) => setSingleForm({ ...singleForm, month: e.target.value })}
                    />
                  </div>
                  <div className="col-4">
                    <label className="form-label small fw-semibold">Bonus</label>
                    <input
                      type="number"
                      min={0}
                      className="form-control"
                      value={singleForm.bonus}
                      onChange={(e) => setSingleForm({ ...singleForm, bonus: e.target.value })}
                    />
                  </div>
                  <div className="col-12">
                    <label className="form-label small fw-semibold">Notes</label>
                    <input
                      type="text"
                      className="form-control"
                      value={singleForm.notes}
                      onChange={(e) => setSingleForm({ ...singleForm, notes: e.target.value })}
                    />
                  </div>
                </div>
              </div>
              <div className="modal-footer">
                <button type="button" className="btn btn-light" onClick={() => setSingleModal(false)}>
                  Cancel
                </button>
                <button type="submit" className="btn btn-primary">
                  Generate Payroll
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
