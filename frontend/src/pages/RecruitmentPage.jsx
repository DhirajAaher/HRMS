import React, { useCallback, useEffect, useState } from 'react';
import { departmentApi, designationApi, recruitmentApi } from '../api/services';
import { extractErrorMessage } from '../api/axiosClient';
import { StatusBadge } from '../components/StatusBadge';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import { formatDate, formatDateTime } from '../utils/formatters';

export function RecruitmentPage() {
  const { hasRole } = useAuth();
  const { showToast } = useToast();
  const canManage = hasRole('SUPER_ADMIN', 'HR_ADMIN');

  const [tab, setTab] = useState('jobs');
  const [jobs, setJobs] = useState([]);
  const [candidates, setCandidates] = useState([]);
  const [applications, setApplications] = useState([]);
  const [departments, setDepartments] = useState([]);
  const [designations, setDesignations] = useState([]);
  const [loading, setLoading] = useState(true);

  const [jobModal, setJobModal] = useState(false);
  const [jobForm, setJobForm] = useState({
    jobCode: '',
    title: '',
    departmentId: '',
    designationId: '',
    employmentType: 'FULL_TIME',
    location: 'Bengaluru HQ',
    experienceRange: '2-5 Years',
    salaryRange: '',
    openingsCount: 1,
    description: '',
    requirements: '',
    status: 'OPEN',
    closingDate: ''
  });

  const [candModal, setCandModal] = useState(false);
  const [candForm, setCandForm] = useState({
    fullName: '',
    email: '',
    phone: '',
    currentCompany: '',
    totalExperienceYears: 2,
    skills: '',
    source: 'LinkedIn',
    notes: ''
  });

  const [appModal, setAppModal] = useState(false);
  const [appForm, setAppForm] = useState({ jobOpeningId: '', candidateId: '', interviewerNotes: '' });

  const loadAll = useCallback(async () => {
    setLoading(true);
    try {
      const [jobsData, candsData, appsData, depts, desigs] = await Promise.all([
        recruitmentApi.jobs({}),
        recruitmentApi.candidates({}),
        recruitmentApi.applications({}),
        departmentApi.list({ active: true }),
        designationApi.list({ active: true })
      ]);
      setJobs(jobsData || []);
      setCandidates(candsData || []);
      setApplications(appsData || []);
      setDepartments(depts || []);
      setDesignations(desigs || []);
    } catch (err) {
      showToast(extractErrorMessage(err, 'Failed to load recruitment data'), 'danger');
    } finally {
      setLoading(false);
    }
  }, [showToast]);

  useEffect(() => {
    loadAll();
  }, [loadAll]);

  const handleSaveJob = async (e) => {
    e.preventDefault();
    try {
      await recruitmentApi.createJob({
        ...jobForm,
        departmentId: jobForm.departmentId ? Number(jobForm.departmentId) : null,
        designationId: jobForm.designationId ? Number(jobForm.designationId) : null,
        openingsCount: Number(jobForm.openingsCount || 1),
        closingDate: jobForm.closingDate || null
      });
      setJobModal(false);
      showToast('Job opening posted');
      await loadAll();
    } catch (err) {
      showToast(extractErrorMessage(err), 'danger');
    }
  };

  const handleSaveCandidate = async (e) => {
    e.preventDefault();
    try {
      await recruitmentApi.createCandidate({
        ...candForm,
        totalExperienceYears: candForm.totalExperienceYears ? Number(candForm.totalExperienceYears) : null
      });
      setCandModal(false);
      showToast('Candidate registered');
      await loadAll();
    } catch (err) {
      showToast(extractErrorMessage(err), 'danger');
    }
  };

  const handleCreateApplication = async (e) => {
    e.preventDefault();
    try {
      await recruitmentApi.createApplication({
        jobOpeningId: Number(appForm.jobOpeningId),
        candidateId: Number(appForm.candidateId),
        interviewerNotes: appForm.interviewerNotes
      });
      setAppModal(false);
      showToast('Application linked');
      await loadAll();
    } catch (err) {
      showToast(extractErrorMessage(err), 'danger');
    }
  };

  const handleStatusChange = async (appId, status) => {
    try {
      await recruitmentApi.updateApplicationStatus(appId, { status });
      showToast(`Application moved to ${status}`);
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
            <button className={`nav-link ${tab === 'jobs' ? 'active' : ''}`} onClick={() => setTab('jobs')}>
              Job Openings ({jobs.length})
            </button>
          </li>
          <li className="nav-item">
            <button
              className={`nav-link ${tab === 'applications' ? 'active' : ''}`}
              onClick={() => setTab('applications')}
            >
              Applications ({applications.length})
            </button>
          </li>
          <li className="nav-item">
            <button
              className={`nav-link ${tab === 'candidates' ? 'active' : ''}`}
              onClick={() => setTab('candidates')}
            >
              Candidates ({candidates.length})
            </button>
          </li>
        </ul>

        {canManage && (
          <div className="d-flex gap-2">
            {tab === 'jobs' && (
              <button className="btn btn-primary btn-sm fw-semibold" onClick={() => setJobModal(true)}>
                + Post Job Opening
              </button>
            )}
            {tab === 'candidates' && (
              <button className="btn btn-primary btn-sm fw-semibold" onClick={() => setCandModal(true)}>
                + Register Candidate
              </button>
            )}
            {tab === 'applications' && (
              <button className="btn btn-primary btn-sm fw-semibold" onClick={() => setAppModal(true)}>
                + New Application
              </button>
            )}
          </div>
        )}
      </div>

      {loading ? (
        <div className="text-center py-5">
          <div className="spinner-border text-primary" />
        </div>
      ) : tab === 'jobs' ? (
        <div className="row g-3">
          {jobs.map((j) => (
            <div className="col-md-6" key={j.id}>
              <div className="p-3 rounded border h-100 d-flex flex-column justify-content-between">
                <div>
                  <div className="d-flex justify-content-between align-items-start mb-2">
                    <div>
                      <code className="small">{j.jobCode}</code>
                      <h6 className="fw-bold mb-0">{j.title}</h6>
                    </div>
                    <StatusBadge value={j.status} />
                  </div>
                  <div className="text-muted small mb-2">
                    {j.departmentName || 'General'} · {j.location || 'Hybrid'} · {j.experienceRange || 'Any'}
                  </div>
                  <p className="small mb-2">{j.description}</p>
                </div>
                <div className="d-flex justify-content-between align-items-center pt-2 border-top small text-muted">
                  <span>Openings: {j.openingsCount} · Applications: {j.applicationCount}</span>
                  <span>Closing: {formatDate(j.closingDate)}</span>
                </div>
              </div>
            </div>
          ))}
        </div>
      ) : tab === 'applications' ? (
        <div className="table-responsive">
          <table className="table hrsp-table mb-0">
            <thead>
              <tr>
                <th>Candidate</th>
                <th>Job Opening</th>
                <th>Skills</th>
                <th>Applied</th>
                <th>Stage</th>
                {canManage && <th className="text-end">Update Stage</th>}
              </tr>
            </thead>
            <tbody>
              {applications.map((a) => (
                <tr key={a.id}>
                  <td>
                    <div className="fw-semibold">{a.candidateName}</div>
                    <div className="text-muted small">{a.candidateEmail}</div>
                  </td>
                  <td>
                    <div className="fw-medium">{a.jobTitle}</div>
                    <div className="text-muted small">{a.jobCode}</div>
                  </td>
                  <td className="small" style={{ maxWidth: 200 }}>
                    {a.candidateSkills || '—'}
                  </td>
                  <td className="small">{formatDateTime(a.appliedAt)}</td>
                  <td>
                    <StatusBadge value={a.status} />
                  </td>
                  {canManage && (
                    <td className="text-end">
                      <select
                        className="form-select form-select-sm d-inline-block"
                        style={{ width: 145 }}
                        value={a.status}
                        onChange={(e) => handleStatusChange(a.id, e.target.value)}
                      >
                        <option value="APPLIED">APPLIED</option>
                        <option value="SCREENING">SCREENING</option>
                        <option value="INTERVIEW">INTERVIEW</option>
                        <option value="OFFERED">OFFERED</option>
                        <option value="HIRED">HIRED</option>
                        <option value="REJECTED">REJECTED</option>
                      </select>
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
                <th>Name</th>
                <th>Contact</th>
                <th>Experience</th>
                <th>Skills</th>
                <th>Source</th>
              </tr>
            </thead>
            <tbody>
              {candidates.map((c) => (
                <tr key={c.id}>
                  <td className="fw-semibold">{c.fullName}</td>
                  <td className="small">
                    <div>{c.email}</div>
                    <div className="text-muted">{c.phone}</div>
                  </td>
                  <td className="small">
                    {c.totalExperienceYears != null ? `${c.totalExperienceYears} yrs` : '—'} ·{' '}
                    {c.currentCompany || '—'}
                  </td>
                  <td className="small">{c.skills || '—'}</td>
                  <td>{c.source || '—'}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      {/* Job Modal */}
      {jobModal && (
        <div className="modal d-block bg-dark bg-opacity-50" tabIndex="-1">
          <div className="modal-dialog modal-lg modal-dialog-centered">
            <form className="modal-content" onSubmit={handleSaveJob}>
              <div className="modal-header">
                <h5 className="modal-title fw-bold">Create Job Opening</h5>
                <button type="button" className="btn-close" onClick={() => setJobModal(false)} />
              </div>
              <div className="modal-body">
                <div className="row g-3">
                  <div className="col-md-4">
                    <label className="form-label small fw-semibold">Job Code *</label>
                    <input
                      type="text"
                      className="form-control"
                      required
                      placeholder="JOB-103"
                      value={jobForm.jobCode}
                      onChange={(e) => setJobForm({ ...jobForm, jobCode: e.target.value })}
                    />
                  </div>
                  <div className="col-md-8">
                    <label className="form-label small fw-semibold">Job Title *</label>
                    <input
                      type="text"
                      className="form-control"
                      required
                      value={jobForm.title}
                      onChange={(e) => setJobForm({ ...jobForm, title: e.target.value })}
                    />
                  </div>
                  <div className="col-md-4">
                    <label className="form-label small fw-semibold">Department</label>
                    <select
                      className="form-select"
                      value={jobForm.departmentId}
                      onChange={(e) => setJobForm({ ...jobForm, departmentId: e.target.value })}
                    >
                      <option value="">Any</option>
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
                      value={jobForm.designationId}
                      onChange={(e) => setJobForm({ ...jobForm, designationId: e.target.value })}
                    >
                      <option value="">Any</option>
                      {designations.map((d) => (
                        <option key={d.id} value={d.id}>
                          {d.title}
                        </option>
                      ))}
                    </select>
                  </div>
                  <div className="col-md-4">
                    <label className="form-label small fw-semibold">Openings</label>
                    <input
                      type="number"
                      min={1}
                      className="form-control"
                      value={jobForm.openingsCount}
                      onChange={(e) => setJobForm({ ...jobForm, openingsCount: e.target.value })}
                    />
                  </div>
                  <div className="col-md-6">
                    <label className="form-label small fw-semibold">Location</label>
                    <input
                      type="text"
                      className="form-control"
                      value={jobForm.location}
                      onChange={(e) => setJobForm({ ...jobForm, location: e.target.value })}
                    />
                  </div>
                  <div className="col-md-6">
                    <label className="form-label small fw-semibold">Experience Range</label>
                    <input
                      type="text"
                      className="form-control"
                      value={jobForm.experienceRange}
                      onChange={(e) => setJobForm({ ...jobForm, experienceRange: e.target.value })}
                    />
                  </div>
                  <div className="col-12">
                    <label className="form-label small fw-semibold">Description *</label>
                    <textarea
                      className="form-control"
                      rows={3}
                      required
                      value={jobForm.description}
                      onChange={(e) => setJobForm({ ...jobForm, description: e.target.value })}
                    />
                  </div>
                </div>
              </div>
              <div className="modal-footer">
                <button type="button" className="btn btn-light" onClick={() => setJobModal(false)}>
                  Cancel
                </button>
                <button type="submit" className="btn btn-primary">
                  Publish Job
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Candidate Modal */}
      {candModal && (
        <div className="modal d-block bg-dark bg-opacity-50" tabIndex="-1">
          <div className="modal-dialog modal-dialog-centered">
            <form className="modal-content" onSubmit={handleSaveCandidate}>
              <div className="modal-header">
                <h5 className="modal-title fw-bold">Register Candidate</h5>
                <button type="button" className="btn-close" onClick={() => setCandModal(false)} />
              </div>
              <div className="modal-body">
                <div className="row g-3">
                  <div className="col-12">
                    <label className="form-label small fw-semibold">Full Name *</label>
                    <input
                      type="text"
                      className="form-control"
                      required
                      value={candForm.fullName}
                      onChange={(e) => setCandForm({ ...candForm, fullName: e.target.value })}
                    />
                  </div>
                  <div className="col-md-6">
                    <label className="form-label small fw-semibold">Email *</label>
                    <input
                      type="email"
                      className="form-control"
                      required
                      value={candForm.email}
                      onChange={(e) => setCandForm({ ...candForm, email: e.target.value })}
                    />
                  </div>
                  <div className="col-md-6">
                    <label className="form-label small fw-semibold">Phone</label>
                    <input
                      type="text"
                      className="form-control"
                      value={candForm.phone}
                      onChange={(e) => setCandForm({ ...candForm, phone: e.target.value })}
                    />
                  </div>
                  <div className="col-md-6">
                    <label className="form-label small fw-semibold">Current Company</label>
                    <input
                      type="text"
                      className="form-control"
                      value={candForm.currentCompany}
                      onChange={(e) => setCandForm({ ...candForm, currentCompany: e.target.value })}
                    />
                  </div>
                  <div className="col-md-6">
                    <label className="form-label small fw-semibold">Experience (Years)</label>
                    <input
                      type="number"
                      step="0.5"
                      min={0}
                      className="form-control"
                      value={candForm.totalExperienceYears}
                      onChange={(e) => setCandForm({ ...candForm, totalExperienceYears: e.target.value })}
                    />
                  </div>
                  <div className="col-12">
                    <label className="form-label small fw-semibold">Skills</label>
                    <input
                      type="text"
                      className="form-control"
                      placeholder="Java, Spring Boot, React, SQL"
                      value={candForm.skills}
                      onChange={(e) => setCandForm({ ...candForm, skills: e.target.value })}
                    />
                  </div>
                </div>
              </div>
              <div className="modal-footer">
                <button type="button" className="btn btn-light" onClick={() => setCandModal(false)}>
                  Cancel
                </button>
                <button type="submit" className="btn btn-primary">
                  Save Candidate
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Application Modal */}
      {appModal && (
        <div className="modal d-block bg-dark bg-opacity-50" tabIndex="-1">
          <div className="modal-dialog modal-dialog-centered">
            <form className="modal-content" onSubmit={handleCreateApplication}>
              <div className="modal-header">
                <h5 className="modal-title fw-bold">Create Job Application</h5>
                <button type="button" className="btn-close" onClick={() => setAppModal(false)} />
              </div>
              <div className="modal-body">
                <div className="mb-3">
                  <label className="form-label small fw-semibold">Open Job *</label>
                  <select
                    className="form-select"
                    required
                    value={appForm.jobOpeningId}
                    onChange={(e) => setAppForm({ ...appForm, jobOpeningId: e.target.value })}
                  >
                    <option value="">Select Job Opening</option>
                    {jobs
                      .filter((j) => j.status === 'OPEN')
                      .map((j) => (
                        <option key={j.id} value={j.id}>
                          {j.jobCode} - {j.title}
                        </option>
                      ))}
                  </select>
                </div>
                <div className="mb-3">
                  <label className="form-label small fw-semibold">Candidate *</label>
                  <select
                    className="form-select"
                    required
                    value={appForm.candidateId}
                    onChange={(e) => setAppForm({ ...appForm, candidateId: e.target.value })}
                  >
                    <option value="">Select Candidate</option>
                    {candidates.map((c) => (
                      <option key={c.id} value={c.id}>
                        {c.fullName} ({c.email})
                      </option>
                    ))}
                  </select>
                </div>
                <div className="mb-2">
                  <label className="form-label small fw-semibold">Initial Notes</label>
                  <textarea
                    className="form-control"
                    rows={2}
                    value={appForm.interviewerNotes}
                    onChange={(e) => setAppForm({ ...appForm, interviewerNotes: e.target.value })}
                  />
                </div>
              </div>
              <div className="modal-footer">
                <button type="button" className="btn btn-light" onClick={() => setAppModal(false)}>
                  Cancel
                </button>
                <button type="submit" className="btn btn-primary">
                  Submit Application
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
