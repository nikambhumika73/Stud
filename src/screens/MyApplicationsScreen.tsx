import React, { useMemo, useState } from 'react';
import { usePlacement } from '../context/PlacementContext';

export const MyApplicationsScreen: React.FC = () => {
  const { applications, student, institutionSettings, withdrawApplication, navigateTo } =
    usePlacement();
  const [expandedId, setExpandedId] = useState<string | null>(null);

  const studentApps = useMemo(
    () => applications.filter((a) => a.studentId === student.id),
    [applications, student.id],
  );

  return (
    <main className="flex-1 w-full max-w-5xl mx-auto px-4 sm:px-8 pt-6 sm:pt-8 pb-24 flex flex-col gap-8">
      <header className="flex flex-col sm:flex-row sm:items-end justify-between gap-4">
        <div>
          <p className="font-label text-label-md text-primary uppercase tracking-wider mb-1">
            Application History
          </p>
          <h1 className="font-headline text-display-lg-mobile lg:text-headline-lg text-on-surface">
            My Applications
          </h1>
        </div>
        <button
          type="button"
          onClick={() => navigateTo('job-opportunities')}
          className="inline-flex items-center justify-center px-5 py-2.5 rounded-full bg-primary text-on-primary hover:opacity-95 font-label text-label-lg shrink-0 whitespace-nowrap"
        >
          Browse More Jobs
        </button>
      </header>

      {studentApps.length === 0 ? (
        <section className="bg-surface-container-lowest border border-outline-variant/60 rounded-lg p-10 text-center flex flex-col items-center gap-3">
          <h2 className="font-title text-title-md text-on-surface">No applications yet</h2>
          <p className="font-body text-body-md text-on-surface-variant">
            Discover active openings matching your CGPA and branch to submit your first application.
          </p>
          <button
            type="button"
            onClick={() => navigateTo('job-opportunities')}
            className="px-5 py-2.5 rounded-full bg-primary text-on-primary font-label text-label-lg"
          >
            Browse Job Opportunities
          </button>
        </section>
      ) : (
        <section className="bg-surface-container-lowest border border-outline-variant/60 rounded-lg shadow-sm overflow-hidden">
          <div className="overflow-x-auto">
            <table className="w-full text-left border-collapse">
              <thead>
                <tr className="bg-surface-container-low border-b border-outline-variant/60">
                  <th className="px-5 py-3.5 font-label text-label-md text-on-surface-variant">
                    Role &amp; Company
                  </th>
                  <th className="px-5 py-3.5 font-label text-label-md text-on-surface-variant">
                    Applied Date
                  </th>
                  <th className="px-5 py-3.5 font-label text-label-md text-on-surface-variant">
                    Package
                  </th>
                  <th className="px-5 py-3.5 font-label text-label-md text-on-surface-variant">
                    Current Status
                  </th>
                  <th className="px-5 py-3.5 font-label text-label-md text-on-surface-variant text-right">
                    Actions
                  </th>
                </tr>
              </thead>
              <tbody className="divide-y divide-outline-variant/40">
                {studentApps.map((app) => {
                  const isExpanded = expandedId === app.id;
                  const stageLabel = app.stage === 'Rejected' ? 'Not Selected' : app.stage;
                  const stageCls =
                    app.stage === 'Shortlisted' || app.stage === 'Selected'
                      ? 'bg-success-container text-on-success-container'
                      : app.stage === 'Rejected'
                        ? 'bg-error-container text-on-error-container'
                        : 'bg-surface-container-high text-on-surface';
                  const canWithdraw =
                    institutionSettings.allowApplicationWithdrawal && app.stage === 'Applied';

                  return (
                    <React.Fragment key={app.id}>
                      <tr>
                        <td className="px-5 py-4">
                          <p className="font-title text-title-md text-on-surface">{app.jobTitle}</p>
                          <p className="font-body text-body-sm text-on-surface-variant">
                            {app.companyName} • {app.location}
                          </p>
                        </td>
                        <td className="px-5 py-4 font-body text-body-md text-on-surface-variant tabular-nums">
                          {app.appliedDate}
                        </td>
                        <td className="px-5 py-4 font-mono text-mono-md text-on-surface tabular-nums">
                          {app.packageLpa !== null ? `INR ${app.packageLpa.toFixed(1)} LPA` : 'Not provided'}
                        </td>
                        <td className="px-5 py-4">
                          <span
                            className={`px-3 py-1 rounded-full font-label text-label-sm ${stageCls}`}
                          >
                            {stageLabel}
                          </span>
                        </td>
                        <td className="px-5 py-4 text-right">
                          <div className="inline-flex items-center justify-end gap-3">
                            {canWithdraw && (
                              <button
                                type="button"
                                onClick={() => withdrawApplication(app.id)}
                                className="font-label text-label-sm text-error hover:underline"
                              >
                                Withdraw
                              </button>
                            )}
                            <button
                              type="button"
                              onClick={() => setExpandedId(isExpanded ? null : app.id)}
                              className="font-label text-label-sm text-primary hover:underline"
                            >
                              {isExpanded ? 'Hide Timeline' : 'View Timeline'}
                            </button>
                          </div>
                        </td>
                      </tr>
                      {isExpanded && (
                        <tr className="bg-surface-container-low/70">
                          <td colSpan={5} className="px-5 py-4">
                            <p className="font-label text-label-sm text-on-surface-variant mb-2">
                              Status History • Resume snapshot: {app.resumeFileName}
                              {app.stage !== 'Applied' && ' • Withdrawal locked after screening cutoff'}
                            </p>
                            <div className="flex flex-col gap-1.5">
                              {app.history.map((h, idx) => (
                                <div
                                  key={idx}
                                  className="flex flex-wrap items-center gap-3 text-body-sm text-on-surface"
                                >
                                  <span className="font-mono text-on-surface-variant tabular-nums">
                                    {h.timestamp}
                                  </span>
                                  <span className="font-label text-label-sm text-primary">
                                    {h.stage === 'Rejected' ? 'Not Selected' : h.stage}
                                  </span>
                                  <span className="text-on-surface-variant">by {h.actor}</span>
                                </div>
                              ))}
                            </div>
                          </td>
                        </tr>
                      )}
                    </React.Fragment>
                  );
                })}
              </tbody>
            </table>
          </div>
        </section>
      )}
    </main>
  );
};
