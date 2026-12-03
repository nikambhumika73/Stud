import React, { useEffect, useMemo, useState } from 'react';
import { usePlacement } from '../context/PlacementContext';

export const CompanyWorkspaceScreen: React.FC = () => {
  const {
    companies,
    jobs,
    applications,
    currentRole,
    currentRecruiterCompanyId,
    updateCompanyProfile,
    toggleJobStatus,
    navigateTo,
  } = usePlacement();

  const visibleCompanies = useMemo(() => {
    if (currentRole === 'recruiter') {
      return companies.filter((c) => c.id === currentRecruiterCompanyId);
    }
    return companies;
  }, [companies, currentRole, currentRecruiterCompanyId]);

  const [selectedCompanyId, setSelectedCompanyId] = useState<string>(
    visibleCompanies[0]?.id || 'comp-kinetix',
  );

  const activeCompany =
    visibleCompanies.find((c) => c.id === selectedCompanyId) || visibleCompanies[0];

  const [industry, setIndustry] = useState(activeCompany?.industry || '');
  const [headquarters, setHeadquarters] = useState(activeCompany?.headquarters || '');
  const [contact, setContact] = useState(
    activeCompany ? `${activeCompany.primaryRecruiter} (${activeCompany.recruiterEmail})` : '',
  );

  useEffect(() => {
    if (activeCompany) {
      setIndustry(activeCompany.industry);
      setHeadquarters(activeCompany.headquarters);
      setContact(`${activeCompany.primaryRecruiter} (${activeCompany.recruiterEmail})`);
    }
  }, [activeCompany]);

  const companyJobs = useMemo(
    () => jobs.filter((j) => j.companyId === activeCompany?.id),
    [jobs, activeCompany],
  );

  const handleSaveCompany = (e: React.FormEvent) => {
    e.preventDefault();
    if (!activeCompany) return;
    updateCompanyProfile(activeCompany.id, {
      industry: industry.trim(),
      headquarters: headquarters.trim(),
      primaryRecruiter: contact.split('(')[0].trim() || activeCompany.primaryRecruiter,
    });
  };

  if (!activeCompany) {
    return null;
  }

  const approvalBadgeCls =
    activeCompany.approvalStatus === 'Approved'
      ? 'bg-success-container text-on-success-container'
      : activeCompany.approvalStatus === 'Pending'
        ? 'bg-warning-container text-on-warning-container'
        : 'bg-error-container text-on-error-container';

  return (
    <main className="flex-1 w-full max-w-5xl mx-auto px-4 sm:px-8 pt-6 sm:pt-8 pb-24 flex flex-col gap-8">
      <header className="flex flex-col sm:flex-row sm:items-end justify-between gap-4">
        <div>
          <p className="font-label text-label-md text-primary uppercase tracking-wider mb-1">
            Recruiter Partner
          </p>
          <h1 className="font-headline text-display-lg-mobile lg:text-headline-lg text-on-surface">
            Company Workspace
          </h1>
        </div>

        <div className="flex flex-wrap items-center gap-3">
          {visibleCompanies.length > 1 && (
            <select
              aria-label="Select company"
              value={activeCompany.id}
              onChange={(e) => setSelectedCompanyId(e.target.value)}
              className="rounded-full border border-outline-variant bg-surface-container-lowest px-4 py-2 font-label text-label-md text-on-surface"
            >
              {visibleCompanies.map((c) => (
                <option key={c.id} value={c.id}>
                  {c.name}
                </option>
              ))}
            </select>
          )}
          <span className={`px-3 py-1.5 rounded-full font-label text-label-md ${approvalBadgeCls}`}>
            {activeCompany.approvalStatus === 'Approved'
              ? 'Approved Partner'
              : activeCompany.approvalStatus}
          </span>
          <button
            type="button"
            onClick={() => navigateTo('job-editor')}
            className="inline-flex items-center justify-center px-5 py-2.5 rounded-full bg-primary text-on-primary hover:opacity-95 font-label text-label-lg whitespace-nowrap"
          >
            Post New Job
          </button>
        </div>
      </header>

      <form
        onSubmit={handleSaveCompany}
        className="bg-surface-container-lowest border border-outline-variant/60 rounded-lg p-6 shadow-sm flex flex-col gap-5"
      >
        <div className="flex items-center justify-between gap-3">
          <h2 className="font-headline text-title-lg text-on-surface">{activeCompany.name}</h2>
          <button
            type="submit"
            className="px-4 py-1.5 rounded-full bg-surface-container-low border border-outline-variant text-on-surface hover:bg-surface-container font-label text-label-md"
          >
            Save Profile
          </button>
        </div>
        <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
          <div className="flex flex-col gap-1.5">
            <label htmlFor="co-industry" className="font-label text-label-md text-on-surface">
              Industry
            </label>
            <input
              id="co-industry"
              type="text"
              value={industry}
              onChange={(e) => setIndustry(e.target.value)}
              className="rounded-md border border-outline-variant bg-surface-container-lowest px-3.5 py-2 text-body-md text-on-surface"
            />
          </div>
          <div className="flex flex-col gap-1.5">
            <label htmlFor="co-hq" className="font-label text-label-md text-on-surface">
              Headquarters
            </label>
            <input
              id="co-hq"
              type="text"
              value={headquarters}
              onChange={(e) => setHeadquarters(e.target.value)}
              className="rounded-md border border-outline-variant bg-surface-container-lowest px-3.5 py-2 text-body-md text-on-surface"
            />
          </div>
          <div className="flex flex-col gap-1.5">
            <label htmlFor="co-contact" className="font-label text-label-md text-on-surface">
              Primary Recruiter
            </label>
            <input
              id="co-contact"
              type="text"
              value={contact}
              onChange={(e) => setContact(e.target.value)}
              className="rounded-md border border-outline-variant bg-surface-container-lowest px-3.5 py-2 text-body-md text-on-surface"
            />
          </div>
          <div className="flex flex-col gap-1.5">
            <label htmlFor="co-status" className="font-label text-label-md text-on-surface">
              Approval Status
            </label>
            <input
              id="co-status"
              type="text"
              value={activeCompany.approvalNote}
              readOnly
              className="rounded-md border border-outline-variant/60 bg-surface-container-low px-3.5 py-2 text-body-md text-on-surface-variant"
            />
          </div>
        </div>
      </form>

      <section className="bg-surface-container-lowest border border-outline-variant/60 rounded-lg p-6 shadow-sm flex flex-col gap-4">
        <div className="flex items-center justify-between">
          <h2 className="font-headline text-title-lg text-on-surface">Active Company Openings</h2>
          <button
            type="button"
            onClick={() => navigateTo('applicant-management')}
            className="font-label text-label-md text-primary hover:underline"
          >
            Review Applicants
          </button>
        </div>

        {companyJobs.length === 0 ? (
          <div className="bg-surface-container-low rounded-md px-4 py-6 text-center">
            <p className="font-body text-body-md text-on-surface-variant">
              No active openings posted for {activeCompany.name}.
            </p>
          </div>
        ) : (
          <div className="flex flex-col gap-3">
            {companyJobs.map((job) => {
              const count = applications.filter((a) => a.jobId === job.id).length;
              return (
                <div
                  key={job.id}
                  className="bg-surface-container-low rounded-md px-4 py-3 flex flex-col sm:flex-row sm:items-center justify-between gap-4"
                >
                  <div>
                    <div className="flex items-center gap-2">
                      <p className="font-title text-title-md text-on-surface">{job.title}</p>
                      {job.status === 'Closed' && (
                        <span className="px-2 py-0.5 rounded-full bg-error-container text-on-error-container font-label text-label-sm">
                          Closed
                        </span>
                      )}
                    </div>
                    <p className="font-body text-body-sm text-on-surface-variant">
                      {job.packageLpa !== null ? `INR ${job.packageLpa.toFixed(1)} LPA` : 'Not provided'} •{' '}
                      {count} Applicants • Closes {job.deadline}
                    </p>
                  </div>
                  <div className="flex items-center gap-2 shrink-0">
                    <button
                      type="button"
                      onClick={() => toggleJobStatus(job.id)}
                      className="px-3.5 py-1.5 rounded-full bg-surface-container-lowest border border-outline-variant text-on-surface font-label text-label-sm hover:bg-surface-container"
                    >
                      {job.status === 'Published' ? 'Close Job' : 'Reopen'}
                    </button>
                    <button
                      type="button"
                      onClick={() => navigateTo('applicant-management')}
                      className="px-4 py-1.5 rounded-full bg-primary text-on-primary font-label text-label-md shrink-0 whitespace-nowrap"
                    >
                      View Applicants
                    </button>
                  </div>
                </div>
              );
            })}
          </div>
        )}
      </section>
    </main>
  );
};
