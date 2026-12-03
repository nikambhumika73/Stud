import React, { useMemo, useState } from 'react';
import { usePlacement } from '../context/PlacementContext';

export const JobOpportunitiesScreen: React.FC = () => {
  const {
    jobs,
    resume,
    evaluateEligibility,
    getStudentApplicationForJob,
    submitApplication,
    navigateTo,
  } = usePlacement();

  const [searchQuery, setSearchQuery] = useState('');
  const [selectedJobId, setSelectedJobId] = useState<string>(jobs[0]?.id || '');

  const filteredJobs = useMemo(() => {
    const q = searchQuery.trim().toLowerCase();
    if (!q) return jobs;
    return jobs.filter(
      (j) =>
        j.title.toLowerCase().includes(q) ||
        j.companyName.toLowerCase().includes(q) ||
        j.location.toLowerCase().includes(q),
    );
  }, [jobs, searchQuery]);

  const activeJob =
    filteredJobs.find((j) => j.id === selectedJobId) || filteredJobs[0] || null;

  const activeElig = activeJob ? evaluateEligibility(activeJob) : null;
  const activeExistingApp = activeJob ? getStudentApplicationForJob(activeJob.id) : undefined;

  return (
    <main className="flex-1 w-full max-w-6xl mx-auto px-4 sm:px-8 pt-6 sm:pt-8 pb-24 flex flex-col gap-6">
      <header className="flex flex-col sm:flex-row sm:items-end justify-between gap-4">
        <div>
          <p className="font-label text-label-md text-primary uppercase tracking-wider mb-1">
            Campus Openings
          </p>
          <h1 className="font-headline text-display-lg-mobile lg:text-headline-lg text-on-surface">
            Job Opportunities
          </h1>
        </div>
        <div className="flex items-center gap-2 w-full sm:w-auto">
          <input
            type="search"
            value={searchQuery}
            onChange={(e) => setSearchQuery(e.target.value)}
            placeholder="Search role or company..."
            className="w-full sm:w-72 rounded-full border border-outline-variant bg-surface-container-lowest px-4 py-2 text-body-md text-on-surface focus:border-primary focus:ring-1 focus:ring-primary focus:outline-none"
          />
          {searchQuery && (
            <button
              type="button"
              onClick={() => setSearchQuery('')}
              className="px-3.5 py-2 rounded-full bg-surface-container-low border border-outline-variant font-label text-label-sm text-on-surface-variant hover:text-on-surface whitespace-nowrap"
            >
              Reset
            </button>
          )}
        </div>
      </header>

      {filteredJobs.length === 0 ? (
        <section className="bg-surface-container-lowest border border-outline-variant/60 rounded-lg p-10 text-center flex flex-col items-center gap-3">
          <h2 className="font-title text-title-md text-on-surface">No matching job openings</h2>
          <p className="font-body text-body-md text-on-surface-variant">
            No opportunities matched "{searchQuery}". Clear the search to view all openings.
          </p>
          <button
            type="button"
            onClick={() => setSearchQuery('')}
            className="px-5 py-2 rounded-full bg-primary text-on-primary font-label text-label-md"
          >
            Reset Search
          </button>
        </section>
      ) : (
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 items-start">
          {/* Left List */}
          <div className="lg:col-span-5 flex flex-col gap-3">
            {filteredJobs.map((job) => {
              const isSelected = activeJob?.id === job.id;
              const existingApp = getStudentApplicationForJob(job.id);
              const elig = evaluateEligibility(job);

              const badgeText = existingApp
                ? existingApp.stage === 'Rejected'
                  ? 'Not Selected'
                  : existingApp.stage
                : elig.badgeLabel === 'Branch Unmet' ||
                    elig.badgeLabel === 'CGPA Unmet' ||
                    elig.badgeLabel === 'Backlog Unmet'
                  ? 'Unmet'
                  : elig.badgeLabel;

              const badgeCls = existingApp
                ? existingApp.stage === 'Rejected'
                  ? 'bg-error-container text-on-error-container'
                  : 'bg-success-container text-on-success-container'
                : elig.tone === 'success'
                  ? 'bg-success-container text-on-success-container'
                  : elig.tone === 'warning'
                    ? 'bg-warning-container text-on-warning-container'
                    : 'bg-error-container text-on-error-container';

              return (
                <button
                  key={job.id}
                  type="button"
                  onClick={() => setSelectedJobId(job.id)}
                  className={`text-left bg-surface-container-lowest rounded-lg p-4 flex items-start justify-between gap-3 transition-colors ${
                    isSelected
                      ? 'border-2 border-primary'
                      : 'border border-outline-variant/60 hover:bg-surface-container-low'
                  }`}
                >
                  <div className="min-w-0">
                    <h2 className="font-title text-title-md text-on-surface truncate">
                      {job.title}
                    </h2>
                    <p className="font-body text-body-sm text-on-surface-variant truncate">
                      {job.companyName} •{' '}
                      {job.packageLpa !== null ? `INR ${job.packageLpa.toFixed(1)} LPA` : 'Not provided'}
                    </p>
                  </div>
                  <span
                    className={`px-2.5 py-1 rounded-full font-label text-label-sm shrink-0 ${badgeCls}`}
                  >
                    {badgeText}
                  </span>
                </button>
              );
            })}
          </div>

          {/* Right Detail Panel */}
          {activeJob && activeElig && (
            <section className="lg:col-span-7 bg-surface-container-lowest border border-outline-variant/60 rounded-lg p-6 shadow-sm flex flex-col gap-5">
              <header className="flex items-start justify-between gap-4 pb-4 border-b border-outline-variant/40">
                <div>
                  <h2 className="font-headline text-headline-md text-on-surface">
                    {activeJob.title}
                  </h2>
                  <p className="font-body text-body-md text-on-surface-variant mt-1">
                    {activeJob.companyName} • {activeJob.location} • {activeJob.employmentType}
                  </p>
                </div>
                <span
                  className={`px-3 py-1 rounded-full font-label text-label-md shrink-0 ${
                    activeExistingApp
                      ? activeExistingApp.stage === 'Rejected'
                        ? 'bg-error-container text-on-error-container'
                        : 'bg-success-container text-on-success-container'
                      : activeElig.tone === 'success'
                        ? 'bg-success-container text-on-success-container'
                        : activeElig.tone === 'warning'
                          ? 'bg-warning-container text-on-warning-container'
                          : 'bg-error-container text-on-error-container'
                  }`}
                >
                  {activeExistingApp
                    ? activeExistingApp.stage === 'Rejected'
                      ? 'Not Selected'
                      : activeExistingApp.stage
                    : activeElig.badgeLabel}
                </span>
              </header>

              <div className="grid grid-cols-3 gap-3 bg-surface-container-low rounded-md p-4">
                <div>
                  <span className="block font-label text-label-sm text-on-surface-variant">
                    Package
                  </span>
                  <span className="font-mono text-mono-md text-on-surface tabular-nums">
                    {activeJob.packageLpa !== null
                      ? `INR ${activeJob.packageLpa.toFixed(1)} LPA`
                      : 'Not provided'}
                  </span>
                </div>
                <div>
                  <span className="block font-label text-label-sm text-on-surface-variant">
                    Min CGPA
                  </span>
                  <span className="font-mono text-mono-md text-on-surface tabular-nums">
                    {activeJob.minCgpa.toFixed(2)}
                  </span>
                </div>
                <div>
                  <span className="block font-label text-label-sm text-on-surface-variant">
                    Deadline
                  </span>
                  <span className="font-body text-body-sm text-on-surface tabular-nums">
                    {activeJob.deadline}
                  </span>
                </div>
              </div>

              <div className="flex flex-col gap-2">
                <h3 className="font-title text-title-md text-on-surface">Eligibility &amp; Role Summary</h3>
                <p className="font-body text-body-sm text-on-surface-variant">
                  Branches: {activeJob.eligibleBranches.join(', ')} • Max Active Backlogs:{' '}
                  {activeJob.maxBacklogs}
                </p>
                {!activeElig.eligible && !activeExistingApp && (
                  <p className="font-label text-label-md text-error bg-error-container/50 rounded-md px-3 py-2">
                    Unmet criterion: {activeElig.reason}
                  </p>
                )}
                <p className="font-body text-body-md text-on-surface-variant text-pretty mt-1">
                  {activeJob.description}
                </p>
              </div>

              <footer className="flex flex-wrap items-center justify-between gap-3 pt-4 border-t border-outline-variant/40">
                <span className="font-body text-body-sm text-on-surface-variant">
                  Resume: {resume.fileName}
                </span>

                {activeExistingApp ? (
                  <button
                    type="button"
                    onClick={() => navigateTo('my-applications')}
                    className="inline-flex items-center justify-center px-6 py-2.5 rounded-full bg-success-container text-on-success-container font-label text-label-lg whitespace-nowrap"
                  >
                    Applied ({activeExistingApp.stage})
                  </button>
                ) : activeElig.eligible ? (
                  <button
                    type="button"
                    onClick={() => submitApplication(activeJob.id)}
                    className="inline-flex items-center justify-center px-6 py-2.5 rounded-full bg-primary text-on-primary hover:opacity-95 font-label text-label-lg whitespace-nowrap"
                  >
                    Apply to Role
                  </button>
                ) : (
                  <button
                    type="button"
                    disabled
                    className="inline-flex items-center justify-center px-6 py-2.5 rounded-full bg-surface-container text-on-surface-variant border border-outline-variant/60 cursor-not-allowed font-label text-label-lg whitespace-nowrap"
                  >
                    Criteria Unmet
                  </button>
                )}
              </footer>
            </section>
          )}
        </div>
      )}
    </main>
  );
};
