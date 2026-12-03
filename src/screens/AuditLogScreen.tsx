import React, { useMemo, useState } from 'react';
import { usePlacement } from '../context/PlacementContext';

export const AuditLogScreen: React.FC = () => {
  const { auditEvents, currentRole } = usePlacement();

  const [actionFilter, setActionFilter] = useState('ALL');
  const [searchQuery, setSearchQuery] = useState('');

  const filteredEvents = useMemo(() => {
    const q = searchQuery.trim().toLowerCase();
    return auditEvents.filter((ev) => {
      const matchesAction = actionFilter === 'ALL' || ev.action === actionFilter;
      const matchesQuery =
        !q ||
        ev.actor.toLowerCase().includes(q) ||
        ev.targetRecord.toLowerCase().includes(q) ||
        ev.details.toLowerCase().includes(q);
      return matchesAction && matchesQuery;
    });
  }, [auditEvents, actionFilter, searchQuery]);

  if (currentRole === 'recruiter') {
    return (
      <main className="flex-1 w-full max-w-4xl mx-auto px-4 sm:px-8 pt-10 pb-24">
        <div className="bg-surface-container-lowest border border-outline-variant/60 rounded-lg p-8 text-center flex flex-col items-center gap-3">
          <span className="material-symbols-outlined text-[36px] text-error" aria-hidden="true">
            lock
          </span>
          <h1 className="font-headline text-headline-md text-on-surface">
            Audit Log Restricted
          </h1>
          <p className="font-body text-body-md text-on-surface-variant max-w-md">
            Security and compliance audit logs are restricted to Administrators and Placement Staff.
          </p>
        </div>
      </main>
    );
  }

  return (
    <main className="flex-1 w-full max-w-6xl mx-auto px-4 sm:px-8 pt-6 sm:pt-8 pb-24 flex flex-col gap-8">
      <header className="flex flex-col sm:flex-row sm:items-end justify-between gap-4">
        <div>
          <p className="font-label text-label-md text-primary uppercase tracking-wider mb-1">
            Security &amp; Compliance
          </p>
          <h1 className="font-headline text-display-lg-mobile lg:text-headline-lg text-on-surface">
            Audit Log
          </h1>
        </div>

        <div className="flex flex-wrap items-center gap-3">
          <select
            aria-label="Filter by action"
            value={actionFilter}
            onChange={(e) => setActionFilter(e.target.value)}
            className="rounded-full border border-outline-variant bg-surface-container-lowest px-4 py-2 font-label text-label-md text-on-surface"
          >
            <option value="ALL">All Actions</option>
            <option value="UPDATE_STATUS">UPDATE_STATUS</option>
            <option value="APPROVE_COMPANY">APPROVE_COMPANY</option>
            <option value="REJECT_COMPANY">REJECT_COMPANY</option>
            <option value="EXPORT_REPORT">EXPORT_REPORT</option>
            <option value="PUBLISH_JOB">PUBLISH_JOB</option>
            <option value="CLOSE_JOB">CLOSE_JOB</option>
            <option value="USER_ADMIN">USER_ADMIN</option>
            <option value="VERIFY_STUDENT">VERIFY_STUDENT</option>
            <option value="POLICY_UPDATE">POLICY_UPDATE</option>
            <option value="SUBMIT_APPLICATION">SUBMIT_APPLICATION</option>
            <option value="WITHDRAW_APPLICATION">WITHDRAW_APPLICATION</option>
            <option value="UPLOAD_RESUME">UPLOAD_RESUME</option>
          </select>

          <input
            type="search"
            value={searchQuery}
            onChange={(e) => setSearchQuery(e.target.value)}
            placeholder="Search actor or record..."
            className="rounded-full border border-outline-variant bg-surface-container-lowest px-4 py-2 text-body-md text-on-surface"
          />
        </div>
      </header>

      <section className="bg-surface-container-lowest border border-outline-variant/60 rounded-lg shadow-sm overflow-hidden">
        <div className="overflow-x-auto">
          <table className="w-full text-left border-collapse">
            <thead>
              <tr className="bg-surface-container-low border-b border-outline-variant/60">
                <th className="px-5 py-3.5 font-label text-label-md text-on-surface-variant">
                  Timestamp
                </th>
                <th className="px-5 py-3.5 font-label text-label-md text-on-surface-variant">
                  Actor
                </th>
                <th className="px-5 py-3.5 font-label text-label-md text-on-surface-variant">
                  Action
                </th>
                <th className="px-5 py-3.5 font-label text-label-md text-on-surface-variant">
                  Target Record
                </th>
              </tr>
            </thead>
            <tbody className="divide-y divide-outline-variant/40">
              {filteredEvents.length === 0 ? (
                <tr>
                  <td colSpan={4} className="px-5 py-10 text-center font-body text-body-md text-on-surface-variant">
                    No audit events match the selected filters.
                  </td>
                </tr>
              ) : (
                filteredEvents.map((ev) => (
                  <tr key={ev.id}>
                    <td className="px-5 py-4 font-mono text-body-sm text-on-surface-variant tabular-nums whitespace-nowrap">
                      {ev.timestamp}
                    </td>
                    <td className="px-5 py-4 font-body text-body-md text-on-surface">{ev.actor}</td>
                    <td className="px-5 py-4">
                      <span
                        className={`px-2.5 py-1 rounded-full font-mono text-label-sm ${
                          ev.action === 'APPROVE_COMPANY'
                            ? 'bg-success-container text-on-success-container'
                            : ev.action === 'REJECT_COMPANY'
                              ? 'bg-error-container text-on-error-container'
                              : 'bg-surface-container-low text-on-surface'
                        }`}
                      >
                        {ev.action}
                      </span>
                    </td>
                    <td className="px-5 py-4">
                      <p className="font-body text-body-md text-on-surface-variant">
                        {ev.targetRecord}
                      </p>
                      <p className="font-body text-body-sm text-on-surface-variant/80">
                        {ev.details}
                      </p>
                    </td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
      </section>
    </main>
  );
};
