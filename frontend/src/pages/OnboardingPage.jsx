import React, { useCallback, useEffect, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { departmentApi, onboardingApi } from '../api/services';
import { extractErrorMessage } from '../api/axiosClient';
import { StatCard } from '../components/StatCard';
import { StatusBadge } from '../components/StatusBadge';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import { formatDate, formatDateTime } from '../utils/formatters';

const DOCUMENT_TYPES = [
  { value: 'GOVERNMENT_ID', label: 'Government ID (Aadhaar / Voter ID)' },
  { value: 'PAN_TAX_CARD', label: 'PAN / Tax ID Card' },
  { value: 'PASSPORT', label: 'Passport' },
  { value: 'RESUME', label: 'Resume / CV' },
  { value: 'OFFER_LETTER', label: 'Signed Offer Letter' },
  { value: 'EDUCATION_CERTIFICATE', label: 'Education Certificate' },
  { value: 'EXPERIENCE_LETTER', label: 'Prior Experience / Relieving Letter' },
  { value: 'BANK_PROOF', label: 'Bank Account Proof / Cancelled Cheque' },
  { value: 'PHOTO', label: 'Passport Size Photo' },
  { value: 'OTHER', label: 'Other Supporting Document' }
];

const formatBytes = (bytes) => {
  if (!bytes) return '0 B';
  if (bytes < 1024) return `${bytes} B`;
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`;
  return `${(bytes / (1024 * 1024)).toFixed(2)} MB`;
};

export function OnboardingPage() {
  const { user, hasRole } = useAuth();
  const { showToast } = useToast();
  const [searchParams, setSearchParams] = useSearchParams();
  const isAdminOrHr = hasRole('SUPER_ADMIN', 'HR_ADMIN');

  const [tab, setTab] = useState(
    isAdminOrHr && (searchParams.get('employeeId') || !user?.employeeId) ? 'hr-review' : 'my-onboarding'
  );
  const [loading, setLoading] = useState(true);

  // My Onboarding state
  const [myProfile, setMyProfile] = useState(null);
  const [stepsForm, setStepsForm] = useState({
    phone: '',
    dateOfBirth: '',
    gender: 'PREFER_NOT_TO_SAY',
    address: '',
    emergencyContactName: '',
    emergencyContactPhone: '',
    nationalId: '',
    bankAccountNumber: '',
    ifscCode: '',
    policyAcknowledged: false,
    employeeNotes: ''
  });
  const [savingSteps, setSavingSteps] = useState(false);
  const [submittingOnboarding, setSubmittingOnboarding] = useState(false);

  // Upload state
  const [uploadForm, setUploadForm] = useState({
    documentType: 'GOVERNMENT_ID',
    title: '',
    file: null
  });
  const [uploading, setUploading] = useState(false);

  // HR Review state
  const [summaries, setSummaries] = useState([]);
  const [departments, setDepartments] = useState([]);
  const [hrFilters, setHrFilters] = useState({ q: '', status: '', departmentId: '' });
  const [reviewDetail, setReviewDetail] = useState(null);
  const [hrComments, setHrComments] = useState('');
  const [docDecisionTarget, setDocDecisionTarget] = useState(null);
  const [docDecisionStatus, setDocDecisionStatus] = useState('VERIFIED');
  const [docDecisionComment, setDocDecisionComment] = useState('');

  const syncFormFromProfile = (profile) => {
    setStepsForm({
      phone: profile.phone || '',
      dateOfBirth: profile.dateOfBirth || '',
      gender: profile.gender || 'PREFER_NOT_TO_SAY',
      address: profile.address || '',
      emergencyContactName: profile.emergencyContactName || '',
      emergencyContactPhone: profile.emergencyContactPhone || '',
      nationalId: profile.nationalId || '',
      bankAccountNumber: profile.bankAccountNumber || '',
      ifscCode: profile.ifscCode || '',
      policyAcknowledged: Boolean(profile.policyAcknowledged),
      employeeNotes: profile.employeeNotes || ''
    });
  };

  const loadMyOnboarding = useCallback(async () => {
    if (!user?.employeeId) return;
    const data = await onboardingApi.me();
    setMyProfile(data);
    syncFormFromProfile(data);
  }, [user?.employeeId]);

  const loadHrList = useCallback(async () => {
    if (!isAdminOrHr) return;
    const [list, depts] = await Promise.all([
      onboardingApi.listEmployees({
        q: hrFilters.q || undefined,
        status: hrFilters.status || undefined,
        departmentId: hrFilters.departmentId || undefined
      }),
      departmentApi.list({})
    ]);
    setSummaries(list || []);
    setDepartments(depts || []);
  }, [hrFilters, isAdminOrHr]);

  const loadAll = useCallback(async () => {
    setLoading(true);
    try {
      await Promise.all([
        user?.employeeId ? loadMyOnboarding() : Promise.resolve(),
        isAdminOrHr ? loadHrList() : Promise.resolve()
      ]);
    } catch (err) {
      showToast(extractErrorMessage(err, 'Failed to load onboarding data'), 'danger');
    } finally {
      setLoading(false);
    }
  }, [isAdminOrHr, loadHrList, loadMyOnboarding, showToast, user?.employeeId]);

  useEffect(() => {
    loadAll();
  }, [loadAll]);

  const openEmployeeReview = useCallback(
    async (employeeId) => {
      try {
        const detail = await onboardingApi.getEmployee(employeeId);
        setReviewDetail(detail);
        setHrComments(detail.hrComments || '');
      } catch (err) {
        showToast(extractErrorMessage(err, 'Failed to load employee onboarding'), 'danger');
      }
    },
    [showToast]
  );

  useEffect(() => {
    const empParam = searchParams.get('employeeId');
    if (isAdminOrHr && empParam) {
      setTab('hr-review');
      openEmployeeReview(Number(empParam));
      setSearchParams({}, { replace: true });
    }
  }, [isAdminOrHr, openEmployeeReview, searchParams, setSearchParams]);

  const handleSaveSteps = async (e) => {
    e.preventDefault();
    setSavingSteps(true);
    try {
      const updated = await onboardingApi.updateSteps({
        ...stepsForm,
        dateOfBirth: stepsForm.dateOfBirth || null
      });
      setMyProfile(updated);
      syncFormFromProfile(updated);
      showToast('Onboarding details saved');
    } catch (err) {
      showToast(extractErrorMessage(err, 'Failed to save onboarding steps'), 'danger');
    } finally {
      setSavingSteps(false);
    }
  };

  const handleUploadDocument = async (e) => {
    e.preventDefault();
    if (!uploadForm.file) {
      showToast('Please choose a PDF or image file to upload', 'warning');
      return;
    }
    setUploading(true);
    try {
      await onboardingApi.uploadDocument(uploadForm.documentType, uploadForm.title, uploadForm.file);
      setUploadForm({ documentType: 'GOVERNMENT_ID', title: '', file: null });
      const fileInput = document.getElementById('onboardingDocFile');
      if (fileInput) fileInput.value = '';
      showToast('Document uploaded securely to Google Drive');
      await loadMyOnboarding();
    } catch (err) {
      showToast(extractErrorMessage(err, 'Failed to upload document'), 'danger');
    } finally {
      setUploading(false);
    }
  };

  const handleDeleteDocument = async (docId) => {
    try {
      await onboardingApi.deleteDocument(docId);
      showToast('Document removed');
      await loadMyOnboarding();
    } catch (err) {
      showToast(extractErrorMessage(err), 'danger');
    }
  };

  const handleSubmitOnboarding = async () => {
    setSubmittingOnboarding(true);
    try {
      const updated = await onboardingApi.submit();
      setMyProfile(updated);
      showToast('Onboarding submitted for HR review!');
    } catch (err) {
      showToast(extractErrorMessage(err), 'danger');
    } finally {
      setSubmittingOnboarding(false);
    }
  };

  const handleOpenDriveLink = async (docId) => {
    try {
      const res = await onboardingApi.getDocumentLink(docId);
      if (res?.driveWebViewLink) {
        window.open(res.driveWebViewLink, '_blank', 'noopener,noreferrer');
      }
    } catch (err) {
      showToast(extractErrorMessage(err, 'Unable to open Google Drive link'), 'danger');
    }
  };

  const handleDownloadDoc = async (doc) => {
    try {
      const res = await onboardingApi.downloadDocument(doc.id);
      const url = URL.createObjectURL(res.data);
      const link = document.createElement('a');
      link.href = url;
      link.download = doc.originalFileName || 'document';
      document.body.appendChild(link);
      link.click();
      document.body.removeChild(link);
      URL.revokeObjectURL(url);
    } catch (err) {
      showToast(extractErrorMessage(err, 'Download failed'), 'danger');
    }
  };

  const handleVerifyDocument = async (e) => {
    e.preventDefault();
    try {
      await onboardingApi.verifyDocument(docDecisionTarget.id, {
        status: docDecisionStatus,
        comments: docDecisionComment
      });
      setDocDecisionTarget(null);
      setDocDecisionComment('');
      showToast(`Document marked as ${docDecisionStatus}`);
      if (reviewDetail) {
        await openEmployeeReview(reviewDetail.employeeId);
      }
      await loadHrList();
    } catch (err) {
      showToast(extractErrorMessage(err), 'danger');
    }
  };

  const handleHrOnboardingReview = async (status) => {
    try {
      const updated = await onboardingApi.reviewEmployee(reviewDetail.employeeId, {
        status,
        hrComments
      });
      setReviewDetail(updated);
      showToast(`Onboarding updated to ${status}`);
      await loadHrList();
    } catch (err) {
      showToast(extractErrorMessage(err), 'danger');
    }
  };

  const isCompleted = myProfile?.status === 'COMPLETED';
  const submittedCount = summaries.filter((s) => s.status === 'SUBMITTED').length;
  const inProgressCount = summaries.filter((s) => s.status === 'IN_PROGRESS' || s.status === 'CHANGES_REQUESTED').length;
  const completedCount = summaries.filter((s) => s.status === 'COMPLETED').length;

  return (
    <div className="d-flex flex-column gap-4">
      <div className="hrsp-card p-3 p-md-4">
        <div className="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-3">
          <ul className="nav nav-pills">
            {user?.employeeId && (
              <li className="nav-item">
                <button
                  className={`nav-link ${tab === 'my-onboarding' ? 'active' : ''}`}
                  onClick={() => setTab('my-onboarding')}
                >
                  My Onboarding &amp; Documents
                </button>
              </li>
            )}
            {isAdminOrHr && (
              <li className="nav-item">
                <button
                  className={`nav-link ${tab === 'hr-review' ? 'active' : ''}`}
                  onClick={() => setTab('hr-review')}
                >
                  HR Onboarding &amp; Document Review ({summaries.length})
                </button>
              </li>
            )}
          </ul>
        </div>

        {loading ? (
          <div className="text-center py-5">
            <div className="spinner-border text-primary" />
          </div>
        ) : tab === 'my-onboarding' && myProfile ? (
          <div className="d-flex flex-column gap-4">
            {/* Progress Header */}
            <div className="p-3 rounded bg-light border">
              <div className="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-2">
                <div>
                  <h6 className="fw-bold mb-1">
                    Onboarding Checklist — {myProfile.employeeName} ({myProfile.employeeCode})
                  </h6>
                  <div className="text-muted small">
                    Complete your personal details, tax/bank information, upload verification documents to Google
                    Drive, and acknowledge company policies.
                  </div>
                </div>
                <div className="d-flex align-items-center gap-2">
                  <StatusBadge value={myProfile.status} />
                  <span className="fw-bold text-primary tabular-nums">{myProfile.completionPercentage}%</span>
                </div>
              </div>

              <div className="progress mb-3" style={{ height: 10 }}>
                <div
                  className={`progress-bar ${isCompleted ? 'bg-success' : 'bg-primary'}`}
                  style={{ width: `${myProfile.completionPercentage}%` }}
                />
              </div>

              <div className="row g-2 small">
                {[
                  ['Personal & Emergency Info', myProfile.personalInfoCompleted],
                  ['National ID & Bank Details', myProfile.bankTaxInfoCompleted],
                  ['Documents Uploaded', myProfile.documentsUploaded],
                  ['Policy Acknowledged', myProfile.policyAcknowledged]
                ].map(([label, done]) => (
                  <div className="col-sm-6 col-lg-3" key={label}>
                    <div className={`p-2 rounded border ${done ? 'bg-success bg-opacity-10 border-success border-opacity-25' : 'bg-white'}`}>
                      <i className={`bi ${done ? 'bi-check-circle-fill text-success' : 'bi-circle text-muted'} me-2`} />
                      <span className="fw-medium">{label}</span>
                    </div>
                  </div>
                ))}
              </div>

              {myProfile.hrComments && (
                <div className={`alert mt-3 mb-0 py-2 small ${myProfile.status === 'CHANGES_REQUESTED' ? 'alert-warning' : 'alert-info'}`}>
                  <strong>HR Review Note ({myProfile.reviewedBy || 'HR'}):</strong> {myProfile.hrComments}
                </div>
              )}

              {!myProfile.driveConfigured && (
                <div className="alert alert-warning mt-3 mb-0 py-2 small">
                  <i className="bi bi-cloud-slash me-2" />
                  Google Drive storage is currently disabled (`GOOGLE_DRIVE_ENABLED=false`). Contact your administrator to enable Google Drive credentials before uploading documents.
                </div>
              )}
            </div>

            {/* Step 1, 2, 4 Form */}
            <form onSubmit={handleSaveSteps} className="border rounded p-3 p-md-4">
              <h6 className="fw-bold mb-3">1. Personal, Emergency &amp; Bank Details</h6>
              <div className="row g-3">
                <div className="col-md-4">
                  <label className="form-label small fw-semibold">Phone Number *</label>
                  <input
                    type="text"
                    className="form-control"
                    disabled={isCompleted}
                    value={stepsForm.phone}
                    onChange={(e) => setStepsForm({ ...stepsForm, phone: e.target.value })}
                  />
                </div>
                <div className="col-md-4">
                  <label className="form-label small fw-semibold">Date of Birth</label>
                  <input
                    type="date"
                    className="form-control"
                    disabled={isCompleted}
                    value={stepsForm.dateOfBirth}
                    onChange={(e) => setStepsForm({ ...stepsForm, dateOfBirth: e.target.value })}
                  />
                </div>
                <div className="col-md-4">
                  <label className="form-label small fw-semibold">Gender</label>
                  <select
                    className="form-select"
                    disabled={isCompleted}
                    value={stepsForm.gender}
                    onChange={(e) => setStepsForm({ ...stepsForm, gender: e.target.value })}
                  >
                    <option value="PREFER_NOT_TO_SAY">Prefer not to say</option>
                    <option value="MALE">Male</option>
                    <option value="FEMALE">Female</option>
                    <option value="OTHER">Other</option>
                  </select>
                </div>
                <div className="col-md-6">
                  <label className="form-label small fw-semibold">Current Address *</label>
                  <input
                    type="text"
                    className="form-control"
                    disabled={isCompleted}
                    value={stepsForm.address}
                    onChange={(e) => setStepsForm({ ...stepsForm, address: e.target.value })}
                  />
                </div>
                <div className="col-md-3">
                  <label className="form-label small fw-semibold">Emergency Contact Name *</label>
                  <input
                    type="text"
                    className="form-control"
                    disabled={isCompleted}
                    value={stepsForm.emergencyContactName}
                    onChange={(e) => setStepsForm({ ...stepsForm, emergencyContactName: e.target.value })}
                  />
                </div>
                <div className="col-md-3">
                  <label className="form-label small fw-semibold">Emergency Contact Phone *</label>
                  <input
                    type="text"
                    className="form-control"
                    disabled={isCompleted}
                    value={stepsForm.emergencyContactPhone}
                    onChange={(e) => setStepsForm({ ...stepsForm, emergencyContactPhone: e.target.value })}
                  />
                </div>

                <div className="col-12 pt-2 border-top">
                  <h6 className="fw-bold mb-2">2. Tax &amp; Banking Information</h6>
                </div>
                <div className="col-md-4">
                  <label className="form-label small fw-semibold">National ID / PAN *</label>
                  <input
                    type="text"
                    className="form-control"
                    disabled={isCompleted}
                    value={stepsForm.nationalId}
                    onChange={(e) => setStepsForm({ ...stepsForm, nationalId: e.target.value })}
                  />
                </div>
                <div className="col-md-4">
                  <label className="form-label small fw-semibold">Bank Account Number *</label>
                  <input
                    type="text"
                    className="form-control"
                    disabled={isCompleted}
                    value={stepsForm.bankAccountNumber}
                    onChange={(e) => setStepsForm({ ...stepsForm, bankAccountNumber: e.target.value })}
                  />
                </div>
                <div className="col-md-4">
                  <label className="form-label small fw-semibold">IFSC / Routing Code *</label>
                  <input
                    type="text"
                    className="form-control"
                    disabled={isCompleted}
                    value={stepsForm.ifscCode}
                    onChange={(e) => setStepsForm({ ...stepsForm, ifscCode: e.target.value })}
                  />
                </div>

                <div className="col-12 pt-2 border-top">
                  <label className="form-label small fw-semibold">Additional Notes for HR (Optional)</label>
                  <textarea
                    className="form-control"
                    rows={2}
                    disabled={isCompleted}
                    value={stepsForm.employeeNotes}
                    onChange={(e) => setStepsForm({ ...stepsForm, employeeNotes: e.target.value })}
                  />
                </div>

                <div className="col-12">
                  <div className="form-check">
                    <input
                      className="form-check-input"
                      type="checkbox"
                      id="policyAckCheck"
                      disabled={isCompleted}
                      checked={stepsForm.policyAcknowledged}
                      onChange={(e) => setStepsForm({ ...stepsForm, policyAcknowledged: e.target.checked })}
                    />
                    <label className="form-check-label small fw-medium" htmlFor="policyAckCheck">
                      I confirm that all information and uploaded documents are authentic and I acknowledge BlissApex company &amp; confidentiality policies.
                    </label>
                  </div>
                </div>
              </div>

              {!isCompleted && (
                <div className="d-flex flex-wrap gap-2 mt-3">
                  <button type="submit" className="btn btn-outline-primary" disabled={savingSteps}>
                    {savingSteps ? 'Saving...' : 'Save Progress'}
                  </button>
                  <button
                    type="button"
                    className="btn btn-primary fw-semibold"
                    disabled={submittingOnboarding}
                    onClick={handleSubmitOnboarding}
                  >
                    {submittingOnboarding ? 'Submitting...' : 'Submit Onboarding for HR Review'}
                  </button>
                </div>
              )}
            </form>

            {/* Step 3: Documents Upload & List */}
            <div className="border rounded p-3 p-md-4">
              <div className="d-flex justify-content-between align-items-center mb-3">
                <div>
                  <h6 className="fw-bold mb-0">3. Verification Documents (Secured in Google Drive)</h6>
                  <div className="text-muted small">
                    Allowed: PDF, JPG, PNG, WEBP up to 10 MB. Stored privately — visible only to you, HR Admin, and Super Admin.
                  </div>
                </div>
              </div>

              {!isCompleted && (
                <form onSubmit={handleUploadDocument} className="row g-2 align-items-end bg-light p-3 rounded border mb-3">
                  <div className="col-md-4">
                    <label className="form-label small fw-semibold">Document Type *</label>
                    <select
                      className="form-select form-select-sm"
                      value={uploadForm.documentType}
                      onChange={(e) => setUploadForm({ ...uploadForm, documentType: e.target.value })}
                    >
                      {DOCUMENT_TYPES.map((dt) => (
                        <option key={dt.value} value={dt.value}>
                          {dt.label}
                        </option>
                      ))}
                    </select>
                  </div>
                  <div className="col-md-3">
                    <label className="form-label small fw-semibold">Document Label (Optional)</label>
                    <input
                      type="text"
                      className="form-control form-control-sm"
                      placeholder="e.g. Aadhaar Front/Back"
                      value={uploadForm.title}
                      onChange={(e) => setUploadForm({ ...uploadForm, title: e.target.value })}
                    />
                  </div>
                  <div className="col-md-3">
                    <label className="form-label small fw-semibold">Select File *</label>
                    <input
                      id="onboardingDocFile"
                      type="file"
                      className="form-control form-control-sm"
                      accept=".pdf,.jpg,.jpeg,.png,.webp"
                      onChange={(e) => setUploadForm({ ...uploadForm, file: e.target.files?.[0] || null })}
                    />
                  </div>
                  <div className="col-md-2">
                    <button
                      type="submit"
                      className="btn btn-success btn-sm w-100 fw-semibold"
                      disabled={uploading || !myProfile.driveConfigured}
                    >
                      {uploading ? 'Uploading...' : 'Upload to Drive'}
                    </button>
                  </div>
                </form>
              )}

              <div className="table-responsive">
                <table className="table hrsp-table mb-0">
                  <thead>
                    <tr>
                      <th>Document</th>
                      <th>File Name</th>
                      <th>Size</th>
                      <th>Uploaded</th>
                      <th>Status</th>
                      <th className="text-end">Actions</th>
                    </tr>
                  </thead>
                  <tbody>
                    {(myProfile.documents || []).length === 0 ? (
                      <tr>
                        <td colSpan={6} className="text-center text-muted py-4">
                          No documents uploaded yet.
                        </td>
                      </tr>
                    ) : (
                      (myProfile.documents || []).map((doc) => (
                        <tr key={doc.id}>
                          <td>
                            <div className="fw-semibold">{doc.title}</div>
                            <div className="text-muted small">{doc.documentType.replace(/_/g, ' ')}</div>
                          </td>
                          <td className="small">{doc.originalFileName}</td>
                          <td className="small tabular-nums">{formatBytes(doc.fileSizeBytes)}</td>
                          <td className="small">{formatDateTime(doc.createdAt)}</td>
                          <td>
                            <StatusBadge value={doc.verificationStatus} />
                            {doc.reviewerComments && (
                              <div className="text-muted small mt-1">“{doc.reviewerComments}”</div>
                            )}
                          </td>
                          <td className="text-end">
                            <div className="btn-group btn-group-sm">
                              <button
                                className="btn btn-outline-primary"
                                onClick={() => handleOpenDriveLink(doc.id)}
                                title="Open in Google Drive"
                              >
                                <i className="bi bi-google me-1" /> Drive
                              </button>
                              <button
                                className="btn btn-outline-secondary"
                                onClick={() => handleDownloadDoc(doc)}
                                title="Download"
                              >
                                <i className="bi bi-download" />
                              </button>
                              {!isCompleted && doc.verificationStatus !== 'VERIFIED' && (
                                <button
                                  className="btn btn-outline-danger"
                                  onClick={() => handleDeleteDocument(doc.id)}
                                  title="Delete"
                                >
                                  <i className="bi bi-trash" />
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
            </div>
          </div>
        ) : isAdminOrHr ? (
          <div className="d-flex flex-column gap-3">
            <div className="row g-3">
              <div className="col-sm-6 col-lg-3">
                <StatCard title="Total Employees" value={summaries.length} icon="bi-people-fill" color="primary" />
              </div>
              <div className="col-sm-6 col-lg-3">
                <StatCard title="Awaiting HR Review" value={submittedCount} icon="bi-hourglass-split" color="warning" />
              </div>
              <div className="col-sm-6 col-lg-3">
                <StatCard title="In Progress / Updates" value={inProgressCount} icon="bi-pencil-square" color="info" />
              </div>
              <div className="col-sm-6 col-lg-3">
                <StatCard title="Completed" value={completedCount} icon="bi-patch-check-fill" color="success" />
              </div>
            </div>

            <div className="row g-2 align-items-end">
              <div className="col-md-5">
                <label className="form-label small text-muted mb-1">Search Employee</label>
                <input
                  type="text"
                  className="form-control"
                  placeholder="Name, code, or email..."
                  value={hrFilters.q}
                  onChange={(e) => setHrFilters({ ...hrFilters, q: e.target.value })}
                />
              </div>
              <div className="col-md-4">
                <label className="form-label small text-muted mb-1">Department</label>
                <select
                  className="form-select"
                  value={hrFilters.departmentId}
                  onChange={(e) => setHrFilters({ ...hrFilters, departmentId: e.target.value })}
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
                <label className="form-label small text-muted mb-1">Onboarding Status</label>
                <select
                  className="form-select"
                  value={hrFilters.status}
                  onChange={(e) => setHrFilters({ ...hrFilters, status: e.target.value })}
                >
                  <option value="">All Statuses</option>
                  <option value="NOT_STARTED">Not Started</option>
                  <option value="IN_PROGRESS">In Progress</option>
                  <option value="SUBMITTED">Submitted</option>
                  <option value="CHANGES_REQUESTED">Changes Requested</option>
                  <option value="COMPLETED">Completed</option>
                </select>
              </div>
            </div>

            <div className="table-responsive">
              <table className="table hrsp-table mb-0">
                <thead>
                  <tr>
                    <th>Employee</th>
                    <th>Department</th>
                    <th>Progress</th>
                    <th>Documents</th>
                    <th>Status</th>
                    <th>Submitted</th>
                    <th className="text-end">Action</th>
                  </tr>
                </thead>
                <tbody>
                  {summaries.length === 0 ? (
                    <tr>
                      <td colSpan={7} className="text-center text-muted py-4">
                        No onboarding records match your filters.
                      </td>
                    </tr>
                  ) : (
                    summaries.map((s) => (
                      <tr key={s.employeeId}>
                        <td>
                          <div className="fw-semibold">{s.employeeName}</div>
                          <div className="text-muted small">
                            <code>{s.employeeCode}</code> · {s.email}
                          </div>
                        </td>
                        <td>{s.departmentName || '—'}</td>
                        <td style={{ minWidth: 140 }}>
                          <div className="d-flex align-items-center gap-2">
                            <div className="progress flex-grow-1" style={{ height: 7 }}>
                              <div
                                className={`progress-bar ${s.status === 'COMPLETED' ? 'bg-success' : 'bg-primary'}`}
                                style={{ width: `${s.completionPercentage}%` }}
                              />
                            </div>
                            <span className="small fw-semibold tabular-nums">{s.completionPercentage}%</span>
                          </div>
                        </td>
                        <td className="small tabular-nums">
                          {s.totalDocuments} total ({s.verifiedDocuments} verified
                          {s.pendingDocuments > 0 ? `, ${s.pendingDocuments} pending` : ''})
                        </td>
                        <td>
                          <StatusBadge value={s.status} />
                        </td>
                        <td className="small">{formatDateTime(s.submittedAt)}</td>
                        <td className="text-end">
                          <button
                            className="btn btn-sm btn-outline-primary fw-semibold"
                            onClick={() => openEmployeeReview(s.employeeId)}
                          >
                            Review &amp; Drive Docs
                          </button>
                        </td>
                      </tr>
                    ))
                  )}
                </tbody>
              </table>
            </div>
          </div>
        ) : (
          <div className="alert alert-info mb-0 small">
            No employee profile is linked to your account yet.
          </div>
        )}
      </div>

      {/* HR Review & Documents Modal */}
      {reviewDetail && (
        <div className="modal d-block bg-dark bg-opacity-50" tabIndex="-1">
          <div className="modal-dialog modal-xl modal-dialog-scrollable">
            <div className="modal-content">
              <div className="modal-header">
                <div>
                  <h5 className="modal-title fw-bold mb-0">
                    Onboarding &amp; Documents — {reviewDetail.employeeName} ({reviewDetail.employeeCode})
                  </h5>
                  <div className="small text-muted">
                    {reviewDetail.departmentName || '—'} · Joined {formatDate(reviewDetail.joiningDate)}
                  </div>
                </div>
                <button type="button" className="btn-close" onClick={() => setReviewDetail(null)} />
              </div>

              <div className="modal-body d-flex flex-column gap-4">
                <div className="row g-3 small bg-light p-3 rounded border">
                  <div className="col-md-3">
                    <div className="text-muted">Onboarding Status</div>
                    <div className="mt-1">
                      <StatusBadge value={reviewDetail.status} /> ({reviewDetail.completionPercentage}%)
                    </div>
                  </div>
                  <div className="col-md-3">
                    <div className="text-muted">Phone &amp; Location</div>
                    <div className="fw-medium">{reviewDetail.phone || '—'}</div>
                  </div>
                  <div className="col-md-3">
                    <div className="text-muted">National ID / PAN</div>
                    <div className="fw-medium">{reviewDetail.nationalId || '—'}</div>
                  </div>
                  <div className="col-md-3">
                    <div className="text-muted">Bank Account / IFSC</div>
                    <div className="fw-medium">
                      {reviewDetail.bankAccountNumber
                        ? `${reviewDetail.bankAccountNumber} (${reviewDetail.ifscCode || '—'})`
                        : '—'}
                    </div>
                  </div>
                  <div className="col-md-6">
                    <div className="text-muted">Address</div>
                    <div className="fw-medium">{reviewDetail.address || '—'}</div>
                  </div>
                  <div className="col-md-6">
                    <div className="text-muted">Emergency Contact</div>
                    <div className="fw-medium">
                      {reviewDetail.emergencyContactName
                        ? `${reviewDetail.emergencyContactName} (${reviewDetail.emergencyContactPhone || '—'})`
                        : '—'}
                    </div>
                  </div>
                </div>

                <div>
                  <h6 className="fw-bold mb-2">Uploaded Documents in Google Drive</h6>
                  <div className="table-responsive">
                    <table className="table hrsp-table mb-0">
                      <thead>
                        <tr>
                          <th>Document</th>
                          <th>File Name</th>
                          <th>Size</th>
                          <th>Google Drive Link</th>
                          <th>Status</th>
                          <th className="text-end">Verify</th>
                        </tr>
                      </thead>
                      <tbody>
                        {(reviewDetail.documents || []).length === 0 ? (
                          <tr>
                            <td colSpan={6} className="text-center text-muted py-4">
                              Employee has not uploaded any documents yet.
                            </td>
                          </tr>
                        ) : (
                          (reviewDetail.documents || []).map((doc) => (
                            <tr key={doc.id}>
                              <td>
                                <div className="fw-semibold">{doc.title}</div>
                                <div className="text-muted small">{doc.documentType.replace(/_/g, ' ')}</div>
                              </td>
                              <td className="small">{doc.originalFileName}</td>
                              <td className="small tabular-nums">{formatBytes(doc.fileSizeBytes)}</td>
                              <td>
                                <div className="d-flex gap-1">
                                  <button
                                    className="btn btn-sm btn-outline-primary"
                                    onClick={() => handleOpenDriveLink(doc.id)}
                                  >
                                    <i className="bi bi-box-arrow-up-right me-1" />
                                    Open Google Drive
                                  </button>
                                  <button
                                    className="btn btn-sm btn-outline-secondary"
                                    onClick={() => handleDownloadDoc(doc)}
                                    title="Secure Backend Download"
                                  >
                                    <i className="bi bi-download" />
                                  </button>
                                </div>
                              </td>
                              <td>
                                <StatusBadge value={doc.verificationStatus} />
                                {doc.reviewerComments && (
                                  <div className="text-muted small mt-1">“{doc.reviewerComments}”</div>
                                )}
                              </td>
                              <td className="text-end">
                                <div className="btn-group btn-group-sm">
                                  <button
                                    className="btn btn-outline-success"
                                    onClick={() => {
                                      setDocDecisionTarget(doc);
                                      setDocDecisionStatus('VERIFIED');
                                      setDocDecisionComment('');
                                    }}
                                  >
                                    Verify
                                  </button>
                                  <button
                                    className="btn btn-outline-danger"
                                    onClick={() => {
                                      setDocDecisionTarget(doc);
                                      setDocDecisionStatus('REJECTED');
                                      setDocDecisionComment('');
                                    }}
                                  >
                                    Reject
                                  </button>
                                </div>
                              </td>
                            </tr>
                          ))
                        )}
                      </tbody>
                    </table>
                  </div>
                </div>

                <div className="border-top pt-3">
                  <label className="form-label small fw-semibold">HR Review Comments</label>
                  <textarea
                    className="form-control"
                    rows={2}
                    placeholder="Enter feedback if requesting changes, or approval note..."
                    value={hrComments}
                    onChange={(e) => setHrComments(e.target.value)}
                  />
                </div>
              </div>

              <div className="modal-footer justify-content-between">
                <button className="btn btn-light" onClick={() => setReviewDetail(null)}>
                  Close
                </button>
                <div className="d-flex gap-2">
                  <button
                    className="btn btn-outline-warning"
                    onClick={() => handleHrOnboardingReview('CHANGES_REQUESTED')}
                  >
                    Request Changes
                  </button>
                  <button
                    className="btn btn-success fw-semibold"
                    onClick={() => handleHrOnboardingReview('COMPLETED')}
                  >
                    <i className="bi bi-check-circle me-1" /> Mark Onboarding Completed
                  </button>
                </div>
              </div>
            </div>
          </div>
        </div>
      )}

      {/* Verify / Reject Document Modal */}
      {docDecisionTarget && (
        <div className="modal d-block bg-dark bg-opacity-50" style={{ zIndex: 1060 }} tabIndex="-1">
          <div className="modal-dialog modal-dialog-centered">
            <form className="modal-content" onSubmit={handleVerifyDocument}>
              <div className="modal-header">
                <h5 className="modal-title fw-bold">
                  {docDecisionStatus === 'VERIFIED' ? 'Verify Document' : 'Reject Document'}
                </h5>
                <button type="button" className="btn-close" onClick={() => setDocDecisionTarget(null)} />
              </div>
              <div className="modal-body">
                <p className="small mb-2">
                  <strong>{docDecisionTarget.title}</strong> ({docDecisionTarget.originalFileName})
                </p>
                <label className="form-label small fw-semibold">
                  {docDecisionStatus === 'REJECTED' ? 'Rejection Reason *' : 'Verification Note (Optional)'}
                </label>
                <textarea
                  className="form-control"
                  rows={3}
                  required={docDecisionStatus === 'REJECTED'}
                  value={docDecisionComment}
                  onChange={(e) => setDocDecisionComment(e.target.value)}
                />
              </div>
              <div className="modal-footer">
                <button type="button" className="btn btn-light" onClick={() => setDocDecisionTarget(null)}>
                  Cancel
                </button>
                <button
                  type="submit"
                  className={`btn ${docDecisionStatus === 'VERIFIED' ? 'btn-success' : 'btn-danger'}`}
                >
                  Confirm {docDecisionStatus === 'VERIFIED' ? 'Verification' : 'Rejection'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
