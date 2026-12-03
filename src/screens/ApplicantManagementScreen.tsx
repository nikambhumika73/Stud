import React, { useMemo, useState } from 'react';
import { usePlacement } from '../context/PlacementContext';
import { ApplicationStage } from '../types/placement';

const STAGES: ApplicationStage[] = ['Applied', 'Shortlisted', 'Selected', 'Rejected'];

export const ApplicantManagementScreen: React.FC = () => {
  const {
    applications,
    companies,
    jobs,
    currentRole,
    currentRecruiterCompanyId,
    updateApplicationStage,
    exportShortlistCsv,
  } = usePlacement();

  const [jobFilter, setJobFilter] = useState<string>('ALL');
  const [searchQuery, setSearchQuery] = useState('');

  // Enforce company-ownership isolation for recruiters (TC-10)
  const scopedApplications = useMemo(() => {
    const base =
      currentRole === 'recruiter'
        ? applications.filter((a) => a.companyId === currentRecruiterCompanyId)
        : applications;

    return base.filter((app) => {
      const matchesJob = jobFilter === 'ALL' || app.jobId === jobFilter;
      const q = searchQuery.trim().toLowerCase();
      const matchesQuery =
        !q ||
        app.studentName.toLowerCase().includes(q) ||
        app.studentRollNo.toLowerCase().includes(q) ||
        app.jobTitle.toLowerCase().includes(q);
      return matchesJob && matchesQuery;
    });
  }, [applications, currentRole, currentRecruiterCompanyId, jobFilter, searchQuery]);

  const scopedJobs = useMemo(() => {
    return currentRole === 'recruiter'
      ? jobs.filter((j) => j.companyId === currentRecruiterCompanyId)
      : jobs;
  }, [jobs, currentRole, currentRecruiterCompanyId]);

  const activeRecruiterCompany = companies.find((c) => c.id === currentRecruiterCompanyId);
  const headerSubtitle =
    currentRole === 'recruiter'
      ? `${activeRecruiterCompany?.name || 'Company Partner'} • Company-Scoped Candidates`
      : 'Institution-Wide Applicant Review';

  return (
    <main className="flex-1 w-full max-w-6xl mx-auto px-4 sm:px-8 pt-6 sm:pt-8 pb-24 flex flex-col gap-8">
      <header className="flex flex-col sm:flex-row sm:items-end justify-between gap-4">
        <div>
          <p className="font-label text-label-md text-primary uppercase tracking-wider mb-1">
            {headerSubtitle}
          </p>
          <h1 className="font-headline text-display-lg-mobile lg:text-headline-lg text-on-surface">
            Applicant Management
          </h1>
        </div>

        <button
          type="button"
          onClick={() => exportShortlistCsv(jobFilter)}
          className="px-5 py-2.5 rounded-full bg-surface-container-low border border-outline-variant text-on-surface hover:bg-surface-container font-label text-label-md whitespace-nowrap shrink-0"
        >
          Export Shortlist
        </button>
      </header>

      {/* Filter Bar */}
      <div className="flex flex-col sm:flex-row items-stretch sm:items-center gap-3">
        <select
          aria-label="Filter by job opening"
          value={jobFilter}
          onChange={(e) => setJobFilter(e.target.value)}
          className="rounded-full border border-outline-variant bg-surface-container-lowest px-4 py-2 font-label text-label-md text-on-surface"
        >
          <option value="ALL">All Permitted Openings</option>
          {scopedJobs.map((j) => (
            <option key={j.id} value={j.id}>
              {j.companyName} — {j.title}
            </option>
          ))}
        </select>

        <input
          type="search"
          value={searchQuery}
          onChange={(e) => setSearchQuery(e.target.value)}
          placeholder="Filter by candidate name or roll no..."
          className="flex-1 max-w-sm rounded-full border border-outline-variant bg-surface-container-lowest px-4 py-2 text-body-md text-on-surface"
        />
      </div>

      <section className="bg-surface-container-lowest border border-outline-variant/60 rounded-lg shadow-sm overflow-hidden">
        <div className="overflow-x-auto">
          <table className="w-full text-left border-collapse">
            <thead>
              <tr className="bg-surface-container-low border-b border-outline-variant/60">
                <th className="px-5 py-3.5 font-label text-label-md text-on-surface-variant">
                  Candidate
                </th>
                <th className="px-5 py-3.5 font-label text-label-md text-on-surface-variant">
                  Role
                </th>
                <th className="px-5 py-3.5 font-label text-label-md text-on-surface-variant">
                  CGPA
                </th>
                <th className="px-5 py-3.5 font-label text-label-md text-on-surface-variant">
                  Branch
                </th>
                <th className="px-5 py-3.5 font-label text-label-md text-on-surface-variant">
                  Stage
                </th>
                <th className="px-5 py-3.5 font-label text-label-md text-on-surface-variant">
                  Update
                </th>
              </tr>
            </thead>
            <tbody className="divide-y divide-outline-variant/40">
              {scopedApplications.length === 0 ? (
                <tr>
                  <td colSpan={6} className="px-5 py-10 text-center font-body text-body-md text-on-surface-variant">
                    No applicants match the selected filters.
                  </td>
                </tr>
              ) : (
                scopedApplications.map((app) => {
                  const pillCls =
                    app.stage === 'Shortlisted' || app.stage === 'Selected'
                      ? 'bg-success-container text-on-success-container'
                      : app.stage === 'Rejected'
                        ? 'bg-error-container text-on-error-container'
                        : 'bg-surface-container-high text-on-surface';

                  const recruiterLockedFinal =
                    currentRole === 'recruiter' && app.stage === 'Selected';

                  return (
                    <tr key={app.id}>
                      <td className="px-5 py-4">
                        <p className="font-title text-title-md text-on-surface">{app.studentName}</p>
                        <p className="font-mono text-body-sm text-on-surface-variant tabular-nums">
                          {app.studentRollNo} • {app.resumeFileName}
                        </p>
                      </td>
                      <td className="px-5 py-4">
                        <p className="font-body text-body-md text-on-surface">{app.jobTitle}</p>
                        <p className="font-body text-body-sm text-on-surface-variant">
                          {app.companyName}
                        </p>
                      </td>
                      <td className="px-5 py-4 font-mono text-mono-md text-on-surface tabular-nums">
                        {app.studentCgpa.toFixed(2)}
                      </td>
                      <td className="px-5 py-4 font-body text-body-md text-on-surface">
                        {app.studentBranch}
                      </td>
                      <td className="px-5 py-4">
                        <span className={`px-3 py-1 rounded-full font-label text-label-sm ${pillCls}`}>
                          {app.stage}
                        </span>
                      </td>
                      <td className="px-5 py-4">
                        {recruiterLockedFinal ? (
                          <span className="font-label text-label-sm text-on-surface-variant inline-flex items-center gap-1">
                            <span className="material-symbols-outlined text-[14px]" aria-hidden="true">
                              lock
                            </span>
                            Verified by Officer
                          </span>
                        ) : (
                          <select
                            aria-label={`Update status for ${app.studentName}`}
                            value={app.stage}
                            onChange={(e) =>
                              updateApplicationStage(app.id, e.target.value as ApplicationStage)
                            }
                            className="rounded-full border border-outline-variant bg-surface-container-lowest px-3 py-1 text-label-sm font-label"
                          >
                            {STAGES.map((st) => (
                              <option
                                key={st}
                                value={st}
                                disabled={currentRole === 'recruiter' && st === 'Selected'}
                              >
                                {currentRole === 'recruiter' && st === 'Selected'
                                  ? 'Selected (Officer only)'
                                  : st}
                              </option>
                            ))}
                          </select>
                        )}
                      </td>
                    </tr>
                  );
                })
              )}
            </tbody>
          </table>
        </div>
      </section>
    </main>
  );
};
