import React, { useMemo, useState } from 'react';
import { usePlacement } from '../context/PlacementContext';

type FilterMode = 'all' | 'eligible' | 'closing';

export const StudentDashboardScreen: React.FC = () => {
  const {
    student,
    resume,
    jobs,
    applications,
    notifications,
    announcements,
    selectedCycle,
    evaluateEligibility,
    getStudentApplicationForJob,
    submitApplication,
    navigateTo,
    markNotificationRead,
    markAllNotificationsRead,
  } = usePlacement();

  const [filterMode, setFilterMode] = useState<FilterMode>('all');
  const [notifOpen, setNotifOpen] = useState(false);

  const studentApps = useMemo(
    () => applications.filter((a) => a.studentId === student.id),
    [applications, student.id],
  );

  const shortlistedApp = studentApps.find((a) => a.stage === 'Shortlisted' || a.stage === 'Selected');
  const shortlistedCount = studentApps.filter((a) => a.stage === 'Shortlisted').length;
  const unreadNotifs = notifications.filter((n) => n.unread).length;

  const filteredJobs = useMemo(() => {
    return jobs.filter((job) => {
      const elig = evaluateEligibility(job);
      if (filterMode === 'eligible') return elig.eligible;
      if (filterMode === 'closing') return job.closingSoon && job.status === 'Published';
      return true;
    });
  }, [jobs, filterMode, evaluateEligibility]);

  const latestAnnouncement = announcements[0];

  return (
    <main className="flex-1 w-full max-w-6xl mx-auto px-4 sm:px-8 pt-6 sm:pt-8 pb-24 flex flex-col gap-8">
      {/* Page Header */}
      <header className="flex flex-col sm:flex-row sm:items-end justify-between gap-4 relative">
        <div>
          <p className="font-label text-label-md text-primary uppercase tracking-wider mb-1">
            {selectedCycle} Placement Cycle
          </p>
          <h1 className="font-headline text-display-lg-mobile lg:text-headline-lg text-on-surface text-balance">
            Placement Workspace
          </h1>
          <p className="font-body text-body-md text-on-surface-variant mt-1 text-pretty">
            Track your verified eligibility, discover active campus roles, and follow application stages.
          </p>
        </div>

        <div className="flex items-center gap-3 shrink-0 relative">
          <button
            type="button"
            aria-label={`Notifications (${unreadNotifs} unread)`}
            aria-expanded={notifOpen}
            onClick={() => setNotifOpen((v) => !v)}
            className="relative inline-flex items-center justify-center w-10 h-10 rounded-full bg-surface-container-lowest border border-outline-variant text-on-surface-variant hover:bg-surface-container-low hover:text-on-surface focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-primary transition-colors duration-state-change ease-state-change"
          >
            <span className="material-symbols-outlined text-[20px]" aria-hidden="true">
              notifications
            </span>
            {unreadNotifs > 0 && (
              <span className="absolute -top-1 -right-1 min-w-[18px] h-[18px] px-1 rounded-full bg-secondary text-on-secondary font-label text-[10px] flex items-center justify-center tabular-nums">
                {unreadNotifs}
              </span>
            )}
          </button>

          <button
            type="button"
            onClick={() => navigateTo('resume-manager')}
            className="inline-flex items-center justify-center gap-2 px-5 py-2.5 rounded-full bg-primary text-on-primary hover:opacity-95 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-primary focus-visible:ring-offset-2 transition-colors duration-state-change ease-state-change whitespace-nowrap"
          >
            <span className="material-symbols-outlined text-[18px]" aria-hidden="true">
              upload_file
            </span>
            <span className="font-label text-label-lg">Update Resume</span>
          </button>

          {/* In-App Notifications Popover */}
          {notifOpen && (
            <div
              role="dialog"
              aria-label="In-app notifications"
              className="absolute right-0 top-12 z-40 w-80 sm:w-96 bg-surface-container-lowest border border-outline-variant/80 rounded-lg shadow-lg p-4 flex flex-col gap-3"
            >
              <div className="flex items-center justify-between pb-2 border-b border-outline-variant/40">
                <h2 className="font-title text-title-md text-on-surface">Notifications</h2>
                {unreadNotifs > 0 && (
                  <button
                    type="button"
                    onClick={markAllNotificationsRead}
                    className="font-label text-label-sm text-primary hover:underline"
                  >
                    Mark all read
                  </button>
                )}
              </div>
              <div className="flex flex-col gap-2 max-h-72 overflow-y-auto">
                {notifications.length === 0 ? (
                  <p className="font-body text-body-sm text-on-surface-variant py-4 text-center">
                    No notifications yet.
                  </p>
                ) : (
                  notifications.map((n) => (
                    <button
                      key={n.id}
                      type="button"
                      onClick={() => {
                        markNotificationRead(n.id);
                        setNotifOpen(false);
                        if (n.targetScreen) navigateTo(n.targetScreen);
                      }}
                      className={`text-left rounded-md p-3 border transition-colors ${
                        n.unread
                          ? 'bg-primary-container/25 border-primary/30'
                          : 'bg-surface-container-low border-outline-variant/40'
                      }`}
                    >
                      <div className="flex items-start justify-between gap-2">
                        <p className="font-label text-label-md text-on-surface">{n.title}</p>
                        <span className="font-body text-body-sm text-on-surface-variant shrink-0">
                          {n.timestamp}
                        </span>
                      </div>
                      <p className="font-body text-body-sm text-on-surface-variant mt-1">
                        {n.message}
                      </p>
                    </button>
                  ))
                )}
              </div>
            </div>
          )}
        </div>
      </header>

      {/* Top Readiness Bar (3-column stretch) */}
      <section
        aria-label="Placement readiness summary"
        className="grid grid-cols-1 md:grid-cols-3 gap-4 items-stretch"
      >
        {/* Academic Record */}
        <article className="h-full bg-surface-container-lowest border border-outline-variant/60 rounded-lg p-5 shadow-sm flex flex-col justify-between gap-3">
          <header className="flex items-start justify-between gap-3">
            <div>
              <p className="font-label text-label-md text-on-surface-variant">Academic Record</p>
              <h2 className="font-title text-headline-md text-on-surface tabular-nums mt-1">
                {student.cgpa.toFixed(2)} CGPA
              </h2>
            </div>
            <span
              role="status"
              className={`inline-flex items-center gap-1 px-2.5 py-1 rounded-full shrink-0 ${
                student.verified
                  ? 'bg-success-container text-on-success-container'
                  : 'bg-warning-container text-on-warning-container'
              }`}
            >
              <span className="material-symbols-outlined text-[14px]" aria-hidden="true">
                {student.verified ? 'verified' : 'pending'}
              </span>
              <span className="font-label text-label-sm">
                {student.verified ? 'Verified' : 'Pending'}
              </span>
            </span>
          </header>
          <p className="font-body text-body-sm text-on-surface-variant">
            {student.branchFull} • {student.activeBacklogs} active backlogs
          </p>
        </article>

        {/* Active Resume */}
        <article className="h-full bg-surface-container-lowest border border-outline-variant/60 rounded-lg p-5 shadow-sm flex flex-col justify-between gap-3">
          <header className="flex items-start justify-between gap-3">
            <div className="min-w-0">
              <p className="font-label text-label-md text-on-surface-variant">Active Resume</p>
              <h2 className="font-title text-title-md text-on-surface truncate mt-1">
                {resume.fileName}
              </h2>
            </div>
            <span className="material-symbols-outlined text-primary text-[22px] shrink-0" aria-hidden="true">
              task_alt
            </span>
          </header>
          <div className="flex items-center justify-between gap-2">
            <span className="font-body text-body-sm text-on-surface-variant">
              Updated {resume.uploadedAt}
            </span>
            <button
              type="button"
              onClick={() => navigateTo('resume-manager')}
              className="font-label text-label-md text-primary hover:underline"
            >
              Replace
            </button>
          </div>
        </article>

        {/* Active Applications */}
        <article className="h-full bg-surface-container-lowest border border-outline-variant/60 rounded-lg p-5 shadow-sm flex flex-col justify-between gap-3">
          <header className="flex items-start justify-between gap-3">
            <div className="min-w-0">
              <p className="font-label text-label-md text-on-surface-variant">Active Applications</p>
              <h2 className="font-title text-headline-md text-on-surface tabular-nums truncate mt-1">
                {studentApps.length} Submitted
              </h2>
            </div>
            <span
              role="status"
              className="inline-flex items-center gap-1 px-2.5 py-1 rounded-full bg-warning-container text-on-warning-container shrink-0"
            >
              <span className="material-symbols-outlined text-[14px]" aria-hidden="true">
                star
              </span>
              <span className="font-label text-label-sm">{shortlistedCount} Shortlisted</span>
            </span>
          </header>
          <p className="font-body text-body-sm text-on-surface-variant truncate">
            {shortlistedApp
              ? `Next round: ${shortlistedApp.companyName} (${shortlistedApp.stage})`
              : 'Track live application stages in My Applications'}
          </p>
        </article>
      </section>

      {/* Filterable Job Opportunities Section */}
      <section aria-label="Job opportunities" className="flex flex-col gap-5">
        <div className="flex flex-col md:flex-row md:items-center justify-between gap-4">
          <div className="flex items-center gap-3">
            <h2 className="font-headline text-headline-md text-on-surface">Job Opportunities</h2>
            <span className="px-2.5 py-0.5 rounded-full bg-surface-container text-on-surface-variant font-label text-label-md tabular-nums">
              {filteredJobs.length} {filteredJobs.length === 1 ? 'opening' : 'openings'}
            </span>
          </div>

          {/* Filter Chips */}
          <div className="flex flex-wrap items-center gap-2.5">
            {(
              [
                { id: 'all', label: 'All Openings' },
                { id: 'eligible', label: 'Eligible for Me' },
                { id: 'closing', label: 'Closing Soon' },
              ] as const
            ).map((chip) => {
              const active = filterMode === chip.id;
              return (
                <button
                  key={chip.id}
                  type="button"
                  aria-pressed={active}
                  onClick={() => setFilterMode(chip.id)}
                  className={`inline-flex items-center gap-1.5 px-4 py-1.5 rounded-full transition-colors duration-state-change ease-state-change focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-primary whitespace-nowrap ${
                    active
                      ? 'bg-primary text-on-primary'
                      : 'bg-surface-container-lowest border border-outline-variant text-on-surface-variant hover:bg-surface-container-low hover:text-on-surface'
                  }`}
                >
                  <span className="font-label text-label-md">{chip.label}</span>
                </button>
              );
            })}
          </div>
        </div>

        {/* Job Cards Grid */}
        {filteredJobs.length === 0 ? (
          <div className="bg-surface-container-lowest border border-outline-variant/60 rounded-lg p-8 text-center flex flex-col items-center gap-3">
            <p className="font-title text-title-md text-on-surface">
              No openings match this filter
            </p>
            <p className="font-body text-body-md text-on-surface-variant">
              Reset the filter to view all active campus opportunities.
            </p>
            <button
              type="button"
              onClick={() => setFilterMode('all')}
              className="px-4 py-2 rounded-full bg-primary text-on-primary font-label text-label-md"
            >
              Show All Openings
            </button>
          </div>
        ) : (
          <div className="grid grid-cols-1 md:grid-cols-2 gap-5 items-stretch">
            {filteredJobs.map((job) => {
              const existingApp = getStudentApplicationForJob(job.id);
              const elig = evaluateEligibility(job);

              const avatarBg =
                job.badgeTone === 'primary'
                  ? 'bg-primary-container text-on-primary-container'
                  : job.badgeTone === 'secondary'
                    ? 'bg-secondary-container text-on-secondary-container'
                    : 'bg-surface-container text-on-surface-variant';

              const statusBadge = existingApp
                ? {
                    label: existingApp.stage === 'Rejected' ? 'Not Selected' : existingApp.stage,
                    icon: existingApp.stage === 'Rejected' ? 'close' : 'task_alt',
                    cls:
                      existingApp.stage === 'Shortlisted' || existingApp.stage === 'Selected'
                        ? 'bg-success-container text-on-success-container'
                        : existingApp.stage === 'Rejected'
                          ? 'bg-error-container text-on-error-container'
                          : 'bg-surface-container-high text-on-surface',
                  }
                : {
                    label: elig.badgeLabel,
                    icon:
                      elig.tone === 'success'
                        ? 'check_circle'
                        : elig.tone === 'warning'
                          ? 'schedule'
                          : 'block',
                    cls:
                      elig.tone === 'success'
                        ? 'bg-success-container text-on-success-container'
                        : elig.tone === 'warning'
                          ? 'bg-warning-container text-on-warning-container'
                          : 'bg-error-container text-on-error-container',
                  };

              return (
                <article
                  key={job.id}
                  className="h-full bg-surface-container-lowest border border-outline-variant/60 rounded-lg p-6 shadow-sm flex flex-col justify-between gap-5"
                >
                  <div className="flex flex-col gap-4">
                    <header className="flex items-start justify-between gap-3">
                      <div className="flex items-start gap-3 min-w-0">
                        <div
                          className={`w-11 h-11 rounded-md flex items-center justify-center shrink-0 ${avatarBg}`}
                        >
                          <span className="font-title text-title-md">{job.companyCode}</span>
                        </div>
                        <div className="min-w-0">
                          <h3 className="font-title text-title-md text-on-surface truncate">
                            {job.title}
                          </h3>
                          <p className="font-body text-body-sm text-on-surface-variant mt-0.5 truncate">
                            {job.companyName} • {job.location}
                          </p>
                        </div>
                      </div>
                      <span
                        role="status"
                        className={`inline-flex items-center gap-1 px-2.5 py-1 rounded-full shrink-0 ${statusBadge.cls}`}
                      >
                        <span className="material-symbols-outlined text-[14px]" aria-hidden="true">
                          {statusBadge.icon}
                        </span>
                        <span className="font-label text-label-sm">{statusBadge.label}</span>
                      </span>
                    </header>

                    <div className="flex flex-wrap items-center gap-x-5 gap-y-2 bg-surface-container-low rounded-md px-4 py-3">
                      <div>
                        <span className="block font-label text-label-sm text-on-surface-variant">
                          Package
                        </span>
                        <span className="font-mono text-mono-md text-on-surface tabular-nums">
                          {job.packageLpa !== null ? `INR ${job.packageLpa.toFixed(1)} LPA` : 'Not provided'}
                        </span>
                      </div>
                      <div>
                        <span className="block font-label text-label-sm text-on-surface-variant">
                          Criteria
                        </span>
                        <span
                          className={`font-body text-body-sm ${
                            !elig.eligible && !existingApp ? 'text-error' : 'text-on-surface'
                          }`}
                        >
                          {!elig.eligible && !existingApp
                            ? elig.reason
                            : `Min ${job.minCgpa.toFixed(1)} CGPA • ${job.maxBacklogs} Backlogs • ${job.eligibleBranches.join('/')}`}
                        </span>
                      </div>
                    </div>
                  </div>

                  <footer className="flex items-center justify-between gap-3 pt-3 border-t border-outline-variant/40">
                    <span
                      className={`font-body text-body-sm tabular-nums ${
                        job.closingSoon ? 'text-secondary' : 'text-on-surface-variant'
                      }`}
                    >
                      {existingApp
                        ? `Applied ${existingApp.appliedDate}`
                        : `Closes ${job.deadline}`}
                    </span>

                    <div className="flex items-center gap-2">
                      {existingApp ? (
                        <button
                          type="button"
                          onClick={() => navigateTo('my-applications')}
                          className="inline-flex items-center justify-center px-5 py-2 rounded-full bg-surface-container-low text-on-surface border border-outline-variant hover:bg-surface-container focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-primary transition-colors duration-state-change ease-state-change shrink-0"
                        >
                          <span className="font-label text-label-lg">View Status</span>
                        </button>
                      ) : elig.eligible ? (
                        <button
                          type="button"
                          onClick={() => submitApplication(job.id)}
                          className="inline-flex items-center justify-center px-5 py-2 rounded-full bg-primary text-on-primary hover:opacity-95 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-primary transition-colors duration-state-change ease-state-change shrink-0"
                        >
                          <span className="font-label text-label-lg">Apply to Role</span>
                        </button>
                      ) : (
                        <button
                          type="button"
                          disabled
                          className="inline-flex items-center justify-center px-5 py-2 rounded-full bg-surface-container text-on-surface-variant border border-outline-variant/60 cursor-not-allowed shrink-0"
                        >
                          <span className="font-label text-label-lg">Criteria Unmet</span>
                        </button>
                      )}
                    </div>
                  </footer>
                </article>
              );
            })}
          </div>
        )}
      </section>

      {/* Application Status & Campus Announcements Strip */}
      <section
        aria-label="Application status and announcements"
        className="grid grid-cols-1 lg:grid-cols-3 gap-5 items-stretch"
      >
        {/* Recent Application Updates (2 columns) */}
        <div className="lg:col-span-2 bg-surface-container-lowest border border-outline-variant/60 rounded-lg p-6 shadow-sm flex flex-col gap-4">
          <div className="flex items-center justify-between gap-3">
            <h2 className="font-headline text-title-lg text-on-surface truncate">
              Recent Applications
            </h2>
            <button
              type="button"
              onClick={() => navigateTo('my-applications')}
              className="font-label text-label-md text-primary hover:underline shrink-0"
            >
              View all
            </button>
          </div>
          <div className="flex flex-col gap-3">
            {studentApps.slice(0, 2).map((app) => (
              <button
                key={app.id}
                type="button"
                onClick={() => navigateTo('my-applications')}
                className="text-left bg-surface-container-low hover:bg-surface-container border border-outline-variant/40 rounded-md px-4 py-3 flex items-center justify-between gap-4 transition-colors duration-state-change ease-state-change"
              >
                <div className="min-w-0">
                  <h3 className="font-title text-title-md text-on-surface truncate">
                    {app.jobTitle} — {app.companyName}
                  </h3>
                  <p className="font-body text-body-sm text-on-surface-variant mt-0.5 truncate">
                    {app.statusNote}
                  </p>
                </div>
                <span
                  className={`px-3 py-1 rounded-full font-label text-label-sm shrink-0 ${
                    app.stage === 'Shortlisted' || app.stage === 'Selected'
                      ? 'bg-success-container text-on-success-container'
                      : app.stage === 'Rejected'
                        ? 'bg-error-container text-on-error-container'
                        : 'bg-surface-container-high text-on-surface'
                  }`}
                >
                  {app.stage === 'Rejected' ? 'Not Selected' : app.stage}
                </span>
              </button>
            ))}
          </div>
        </div>

        {/* Placement Office Announcement (1 column) */}
        {latestAnnouncement && (
          <div className="bg-surface-container-low border border-outline-variant/50 rounded-lg p-6 flex flex-col justify-between gap-4">
            <div className="flex flex-col gap-2">
              <div className="flex items-center gap-2 text-secondary">
                <span className="material-symbols-outlined text-[18px]" aria-hidden="true">
                  campaign
                </span>
                <span className="font-label text-label-md">Placement Office Notice</span>
              </div>
              <h2 className="font-title text-title-md text-on-surface text-balance mt-1">
                {latestAnnouncement.title}
              </h2>
              <p className="font-body text-body-md text-on-surface-variant text-pretty">
                {latestAnnouncement.body}
              </p>
            </div>
            <span className="font-body text-body-sm text-on-surface-variant">
              Posted by {latestAnnouncement.postedBy} • {latestAnnouncement.postedAt}
            </span>
          </div>
        )}
      </section>
    </main>
  );
};
