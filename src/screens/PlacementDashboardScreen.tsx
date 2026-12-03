import React, { useState } from 'react';
import { usePlacement } from '../context/PlacementContext';

export const PlacementDashboardScreen: React.FC = () => {
  const {
    cycles,
    selectedCycle,
    setSelectedCycle,
    companies,
    jobs,
    student,
    verifyStudentAcademic,
    publishAnnouncement,
    navigateTo,
    currentRole,
  } = usePlacement();

  const cycleMetrics = cycles[selectedCycle];
  const approvedCompaniesCount =
    selectedCycle === '2026–27'
      ? cycleMetrics.baseApprovedCompanies +
        (companies.filter((c) => c.approvalStatus === 'Approved').length - 4)
      : cycleMetrics.baseApprovedCompanies;

  const activeJobsCount =
    selectedCycle === '2026–27'
      ? cycleMetrics.baseActiveJobs +
        (jobs.filter((j) => j.status === 'Published').length - 4)
      : cycleMetrics.baseActiveJobs;

  const placedPct =
    cycleMetrics.eligibleStudents > 0
      ? ((cycleMetrics.basePlacedStudents / cycleMetrics.eligibleStudents) * 100).toFixed(1)
      : null;

  const [cgpaInput, setCgpaInput] = useState(student.cgpa.toFixed(2));
  const [backlogsInput, setBacklogsInput] = useState(String(student.activeBacklogs));
  const [branchInput, setBranchInput] = useState(student.branch);
  const [verifiedInput, setVerifiedInput] = useState(student.verified);

  const [annTitle, setAnnTitle] = useState('');
  const [annBody, setAnnBody] = useState('');

  const handleVerifySubmit = (e: React.FormEvent) => {
    e.preventDefault();
    const parsedCgpa = Math.min(10, Math.max(0, Number(cgpaInput) || 0));
    const parsedBacklogs = Math.max(0, Math.floor(Number(backlogsInput) || 0));
    verifyStudentAcademic(parsedCgpa, parsedBacklogs, branchInput, verifiedInput);
  };

  const handleAnnouncementSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!annTitle.trim() || !annBody.trim()) return;
    publishAnnouncement(annTitle, annBody);
    setAnnTitle('');
    setAnnBody('');
  };

  return (
    <main className="flex-1 w-full max-w-6xl mx-auto px-4 sm:px-8 pt-6 sm:pt-8 pb-24 flex flex-col gap-8">
      <header className="flex flex-col sm:flex-row sm:items-end justify-between gap-4">
        <div>
          <p className="font-label text-label-md text-primary uppercase tracking-wider mb-1">
            {currentRole === 'admin' ? 'Administrator' : 'Placement Officer'} • {selectedCycle}
          </p>
          <h1 className="font-headline text-display-lg-mobile lg:text-headline-lg text-on-surface">
            Placement Dashboard
          </h1>
        </div>
        <div className="flex flex-wrap items-center gap-3 shrink-0">
          <label className="sr-only" htmlFor="cycle-select">
            Placement Cycle
          </label>
          <select
            id="cycle-select"
            value={selectedCycle}
            onChange={(e) => setSelectedCycle(e.target.value)}
            className="rounded-full border border-outline-variant bg-surface-container-lowest px-4 py-2 font-label text-label-md text-on-surface"
          >
            {Object.keys(cycles).map((c) => (
              <option key={c} value={c}>
                Cycle {c}
              </option>
            ))}
          </select>
          <button
            type="button"
            onClick={() => navigateTo('placement-reports')}
            className="inline-flex items-center justify-center px-5 py-2.5 rounded-full bg-primary text-on-primary hover:opacity-95 font-label text-label-lg whitespace-nowrap"
          >
            Generate Report
          </button>
        </div>
      </header>

      {/* Empty State when a cycle has no placement data (TC-14) */}
      {cycleMetrics.eligibleStudents === 0 ? (
        <section className="bg-surface-container-lowest border border-outline-variant/60 rounded-lg p-10 text-center flex flex-col items-center gap-3">
          <span className="material-symbols-outlined text-[36px] text-on-surface-variant" aria-hidden="true">
            calendar_today
          </span>
          <h2 className="font-title text-title-md text-on-surface">
            No placement data for Cycle {selectedCycle}
          </h2>
          <p className="font-body text-body-md text-on-surface-variant max-w-md">
            This cycle has not started yet. Switch back to Cycle 2026–27 or 2025–26 to view verified metrics and department progress.
          </p>
          <button
            type="button"
            onClick={() => setSelectedCycle('2026–27')}
            className="mt-1 px-5 py-2 rounded-full bg-primary text-on-primary font-label text-label-md"
          >
            View Active Cycle 2026–27
          </button>
        </section>
      ) : (
        <>
          {/* 4 Cycle KPIs */}
          <section className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4 items-stretch">
            <article className="bg-surface-container-lowest border border-outline-variant/60 rounded-lg p-5 shadow-sm">
              <p className="font-label text-label-md text-on-surface-variant">Eligible Students</p>
              <p className="font-title text-headline-md text-on-surface tabular-nums mt-1">
                {cycleMetrics.eligibleStudents}
              </p>
              <p className="font-body text-body-sm text-on-surface-variant mt-2">
                Verified records
              </p>
            </article>
            <article className="bg-surface-container-lowest border border-outline-variant/60 rounded-lg p-5 shadow-sm">
              <p className="font-label text-label-md text-on-surface-variant">
                Approved Companies
              </p>
              <p className="font-title text-headline-md text-on-surface tabular-nums mt-1">
                {approvedCompaniesCount}
              </p>
              <p className="font-body text-body-sm text-on-surface-variant mt-2">
                {activeJobsCount} active jobs
              </p>
            </article>
            <article className="bg-surface-container-lowest border border-outline-variant/60 rounded-lg p-5 shadow-sm">
              <p className="font-label text-label-md text-on-surface-variant">Students Placed</p>
              <p className="font-title text-headline-md text-primary tabular-nums mt-1">
                {cycleMetrics.basePlacedStudents} ({placedPct}%)
              </p>
              <p className="font-body text-body-sm text-on-surface-variant mt-2">
                Verified outcomes
              </p>
            </article>
            <article className="bg-surface-container-lowest border border-outline-variant/60 rounded-lg p-5 shadow-sm">
              <p className="font-label text-label-md text-on-surface-variant">Average Package</p>
              <p className="font-mono text-headline-md text-on-surface tabular-nums mt-1">
                INR {cycleMetrics.avgPackageLpa.toFixed(1)} LPA
              </p>
              <p className="font-body text-body-sm text-on-surface-variant mt-2">
                Highest: INR {cycleMetrics.highestPackageLpa.toFixed(1)} LPA
              </p>
            </article>
          </section>

          {/* Department Breakdown */}
          <section className="bg-surface-container-lowest border border-outline-variant/60 rounded-lg p-6 shadow-sm flex flex-col gap-4">
            <h2 className="font-headline text-title-lg text-on-surface">
              Department-Wise Placement Progress
            </h2>
            <div className="flex flex-col gap-4">
              {cycleMetrics.departments.map((dept) => {
                const pct = Math.min(100, (dept.placed / dept.total) * 100);
                return (
                  <div key={dept.code}>
                    <div className="flex justify-between font-label text-label-md mb-1.5">
                      <span>{dept.name}</span>
                      <span className="font-mono tabular-nums">
                        {dept.placed} / {dept.total} ({pct.toFixed(1)}%)
                      </span>
                    </div>
                    <div className="w-full h-2.5 rounded-full bg-surface-container-low overflow-hidden">
                      <div
                        className={`h-full rounded-full ${
                          dept.tone === 'primary' ? 'bg-primary' : 'bg-secondary'
                        }`}
                        style={{ width: `${pct}%` }}
                      />
                    </div>
                  </div>
                );
              })}
            </div>
          </section>
        </>
      )}

      {/* Officer Tools: Student Record Verification & Announcements */}
      {currentRole !== 'recruiter' && (
        <section className="grid grid-cols-1 lg:grid-cols-2 gap-6">
          <form
            onSubmit={handleVerifySubmit}
            className="bg-surface-container-lowest border border-outline-variant/60 rounded-lg p-6 shadow-sm flex flex-col gap-4"
          >
            <div>
              <h2 className="font-headline text-title-lg text-on-surface">
                Student Academic Verification
              </h2>
              <p className="font-body text-body-sm text-on-surface-variant mt-0.5">
                {student.fullName} ({student.rollNo}) • Updates evaluate live eligibility rules
              </p>
            </div>
            <div className="grid grid-cols-3 gap-3">
              <div className="flex flex-col gap-1">
                <label htmlFor="ver-cgpa" className="font-label text-label-sm text-on-surface">
                  CGPA
                </label>
                <input
                  id="ver-cgpa"
                  type="number"
                  step="0.01"
                  min="0"
                  max="10"
                  value={cgpaInput}
                  onChange={(e) => setCgpaInput(e.target.value)}
                  className="rounded-md border border-outline-variant bg-surface-container-lowest px-3 py-1.5 font-mono text-body-md text-on-surface"
                />
              </div>
              <div className="flex flex-col gap-1">
                <label htmlFor="ver-backlogs" className="font-label text-label-sm text-on-surface">
                  Backlogs
                </label>
                <input
                  id="ver-backlogs"
                  type="number"
                  min="0"
                  value={backlogsInput}
                  onChange={(e) => setBacklogsInput(e.target.value)}
                  className="rounded-md border border-outline-variant bg-surface-container-lowest px-3 py-1.5 font-mono text-body-md text-on-surface"
                />
              </div>
              <div className="flex flex-col gap-1">
                <label htmlFor="ver-branch" className="font-label text-label-sm text-on-surface">
                  Branch
                </label>
                <select
                  id="ver-branch"
                  value={branchInput}
                  onChange={(e) => setBranchInput(e.target.value)}
                  className="rounded-md border border-outline-variant bg-surface-container-lowest px-3 py-1.5 text-body-md text-on-surface"
                >
                  <option value="CSE">CSE</option>
                  <option value="ISE">ISE</option>
                  <option value="ECE">ECE</option>
                  <option value="EEE">EEE</option>
                </select>
              </div>
            </div>
            <div className="flex items-center justify-between pt-2">
              <label className="inline-flex items-center gap-2 font-label text-label-md text-on-surface">
                <input
                  type="checkbox"
                  checked={verifiedInput}
                  onChange={(e) => setVerifiedInput(e.target.checked)}
                  className="rounded border-outline-variant text-primary focus:ring-primary"
                />
                <span>Academic record verified</span>
              </label>
              <button
                type="submit"
                className="px-4 py-2 rounded-full bg-primary text-on-primary font-label text-label-md hover:opacity-95"
              >
                Save Verification
              </button>
            </div>
          </form>

          <form
            onSubmit={handleAnnouncementSubmit}
            className="bg-surface-container-lowest border border-outline-variant/60 rounded-lg p-6 shadow-sm flex flex-col gap-4"
          >
            <div>
              <h2 className="font-headline text-title-lg text-on-surface">
                Publish Placement Notice
              </h2>
              <p className="font-body text-body-sm text-on-surface-variant mt-0.5">
                Displays directly on the Student Placement Workspace
              </p>
            </div>
            <input
              type="text"
              value={annTitle}
              onChange={(e) => setAnnTitle(e.target.value)}
              placeholder="Notice headline (e.g. FinBridge Aptitude Test)"
              className="rounded-md border border-outline-variant bg-surface-container-lowest px-3.5 py-2 text-body-md text-on-surface"
            />
            <textarea
              rows={2}
              value={annBody}
              onChange={(e) => setAnnBody(e.target.value)}
              placeholder="Schedule, venue, and eligible branches..."
              className="rounded-md border border-outline-variant bg-surface-container-lowest px-3.5 py-2 text-body-md text-on-surface"
            />
            <div className="flex justify-end">
              <button
                type="submit"
                className="px-4 py-2 rounded-full bg-surface-container-low border border-outline-variant text-on-surface hover:bg-surface-container font-label text-label-md"
              >
                Publish Notice
              </button>
            </div>
          </form>
        </section>
      )}
    </main>
  );
};
