import React, { useMemo, useState } from 'react';
import { usePlacement } from '../context/PlacementContext';

export const PlacementReportsScreen: React.FC = () => {
  const {
    cycles,
    selectedCycle,
    setSelectedCycle,
    exportPlacementCsv,
    currentRole,
    institutionSettings,
  } = usePlacement();

  const [branchFilter, setBranchFilter] = useState('ALL');
  const [exportedBanner, setExportedBanner] = useState(false);

  const cycle = cycles[selectedCycle];

  const records = useMemo(() => {
    const list = cycle?.placementRecords || [];
    if (branchFilter === 'ALL') return list;
    return list.filter((r) => r.branch === branchFilter);
  }, [cycle, branchFilter]);

  const companySummary = useMemo(() => {
    const map = new Map<string, { companyName: string; offers: number; maxPkg: number | null }>();
    for (const r of records) {
      const existing = map.get(r.companyName) || {
        companyName: r.companyName,
        offers: 0,
        maxPkg: null,
      };
      existing.offers += 1;
      if (r.packageLpa !== null) {
        existing.maxPkg = existing.maxPkg === null ? r.packageLpa : Math.max(existing.maxPkg, r.packageLpa);
      }
      map.set(r.companyName, existing);
    }
    return Array.from(map.values());
  }, [records]);

  if (currentRole === 'recruiter') {
    return (
      <main className="flex-1 w-full max-w-4xl mx-auto px-4 sm:px-8 pt-10 pb-24">
        <div className="bg-surface-container-lowest border border-outline-variant/60 rounded-lg p-8 text-center flex flex-col items-center gap-3">
          <span className="material-symbols-outlined text-[36px] text-error" aria-hidden="true">
            lock
          </span>
          <h1 className="font-headline text-headline-md text-on-surface">
            Institutional Reports Restricted
          </h1>
          <p className="font-body text-body-md text-on-surface-variant max-w-md">
            Campus-wide placement reports are accessible only to Placement Officers and Administrators.
          </p>
        </div>
      </main>
    );
  }

  const handleExport = () => {
    exportPlacementCsv(selectedCycle, branchFilter);
    setExportedBanner(true);
  };

  const selectedDeptMetrics =
    branchFilter === 'ALL'
      ? { placed: cycle?.basePlacedStudents || 0, total: cycle?.eligibleStudents || 0 }
      : (() => {
          const d = cycle?.departments.find((item) => item.code === branchFilter);
          return { placed: d?.placed || 0, total: d?.total || 0 };
        })();

  const placementPercentage =
    selectedDeptMetrics.total > 0
      ? ((selectedDeptMetrics.placed / selectedDeptMetrics.total) * 100).toFixed(1)
      : null;

  return (
    <main className="flex-1 w-full max-w-6xl mx-auto px-4 sm:px-8 pt-6 sm:pt-8 pb-24 flex flex-col gap-8">
      <header className="flex flex-col sm:flex-row sm:items-end justify-between gap-4">
        <div>
          <p className="font-label text-label-md text-primary uppercase tracking-wider mb-1">
            Institutional Records
          </p>
          <h1 className="font-headline text-display-lg-mobile lg:text-headline-lg text-on-surface">
            Placement Reports
          </h1>
        </div>
        <div className="flex flex-wrap items-center gap-3">
          <select
            aria-label="Filter report cycle"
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

          <select
            aria-label="Filter by department"
            value={branchFilter}
            onChange={(e) => setBranchFilter(e.target.value)}
            className="rounded-full border border-outline-variant bg-surface-container-lowest px-4 py-2 font-label text-label-md text-on-surface"
          >
            <option value="ALL">All Departments</option>
            <option value="CSE">CSE</option>
            <option value="ISE">ISE</option>
            <option value="ECE">ECE</option>
          </select>

          <button
            type="button"
            onClick={handleExport}
            className="inline-flex items-center gap-2 px-5 py-2.5 rounded-full bg-primary text-on-primary hover:opacity-95 font-label text-label-lg shrink-0 whitespace-nowrap"
          >
            <span className="material-symbols-outlined text-[18px]" aria-hidden="true">
              download
            </span>
            <span>Export CSV Summary</span>
          </button>
        </div>
      </header>

      {exportedBanner && (
        <p className="px-4 py-2.5 rounded-md bg-success-container text-on-success-container font-label text-label-md">
          Placement cycle report exported and logged in Audit Log.
        </p>
      )}

      {/* Documented Formula & Cohort Denominator (FR-DASH-02) */}
      <section className="grid grid-cols-1 md:grid-cols-3 gap-4">
        <article className="bg-surface-container-lowest border border-outline-variant/60 rounded-lg p-5 shadow-sm">
          <p className="font-label text-label-md text-on-surface-variant">Placement Percentage</p>
          <p className="font-title text-headline-md text-primary tabular-nums mt-1">
            {placementPercentage !== null ? `${placementPercentage}%` : 'No cycle data'}
          </p>
          <p className="font-body text-body-sm text-on-surface-variant mt-2">
            Formula: {institutionSettings.placementDenominatorRule}
          </p>
        </article>
        <article className="bg-surface-container-lowest border border-outline-variant/60 rounded-lg p-5 shadow-sm">
          <p className="font-label text-label-md text-on-surface-variant">Cohort Denominator</p>
          <p className="font-mono text-headline-md text-on-surface tabular-nums mt-1">
            {selectedDeptMetrics.placed} / {selectedDeptMetrics.total}
          </p>
          <p className="font-body text-body-sm text-on-surface-variant mt-2">
            {branchFilter === 'ALL' ? 'All eligible branches' : `${branchFilter} verified cohort`}
          </p>
        </article>
        <article className="bg-surface-container-lowest border border-outline-variant/60 rounded-lg p-5 shadow-sm">
          <p className="font-label text-label-md text-on-surface-variant">Package Benchmark</p>
          <p className="font-mono text-headline-md text-on-surface tabular-nums mt-1">
            {cycle && cycle.eligibleStudents > 0
              ? `INR ${cycle.avgPackageLpa.toFixed(1)} LPA`
              : '—'}
          </p>
          <p className="font-body text-body-sm text-on-surface-variant mt-2">
            {cycle && cycle.eligibleStudents > 0
              ? `Highest: INR ${cycle.highestPackageLpa.toFixed(1)} LPA`
              : 'No verified salary records'}
          </p>
        </article>
      </section>

      {/* Company-Wise Placement Summary (FR-DASH-03) */}
      {companySummary.length > 0 && (
        <section className="bg-surface-container-lowest border border-outline-variant/60 rounded-lg p-6 shadow-sm flex flex-col gap-4">
          <h2 className="font-headline text-title-lg text-on-surface">
            Company-Wise Verified Summary
          </h2>
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-3">
            {companySummary.map((item) => (
              <div
                key={item.companyName}
                className="bg-surface-container-low rounded-md px-4 py-3 flex items-center justify-between gap-3"
              >
                <div>
                  <p className="font-title text-title-md text-on-surface">{item.companyName}</p>
                  <p className="font-body text-body-sm text-on-surface-variant">
                    {item.offers} verified {item.offers === 1 ? 'offer' : 'offers'}
                  </p>
                </div>
                <span className="font-mono text-label-md text-primary tabular-nums">
                  {item.maxPkg !== null ? `INR ${item.maxPkg.toFixed(1)} LPA` : 'Not provided'}
                </span>
              </div>
            ))}
          </div>
        </section>
      )}

      <section className="bg-surface-container-lowest border border-outline-variant/60 rounded-lg shadow-sm overflow-hidden">
        <div className="overflow-x-auto">
          <table className="w-full text-left border-collapse">
            <thead>
              <tr className="bg-surface-container-low border-b border-outline-variant/60">
                <th className="px-5 py-3.5 font-label text-label-md text-on-surface-variant">
                  Student
                </th>
                <th className="px-5 py-3.5 font-label text-label-md text-on-surface-variant">
                  Company &amp; Role
                </th>
                <th className="px-5 py-3.5 font-label text-label-md text-on-surface-variant">
                  Package
                </th>
                <th className="px-5 py-3.5 font-label text-label-md text-on-surface-variant">
                  Outcome
                </th>
              </tr>
            </thead>
            <tbody className="divide-y divide-outline-variant/40">
              {records.length === 0 ? (
                <tr>
                  <td colSpan={4} className="px-5 py-10 text-center font-body text-body-md text-on-surface-variant">
                    No placement records match the selected cycle and department filter.
                  </td>
                </tr>
              ) : (
                records.map((rec) => (
                  <tr key={rec.id}>
                    <td className="px-5 py-4 font-title text-title-md text-on-surface">
                      {rec.studentName} ({rec.branch})
                    </td>
                    <td className="px-5 py-4 font-body text-body-md text-on-surface-variant">
                      {rec.companyName} • {rec.jobTitle}
                    </td>
                    <td className="px-5 py-4 font-mono text-mono-md text-on-surface tabular-nums">
                      {rec.packageLpa !== null ? `INR ${rec.packageLpa.toFixed(1)} LPA` : 'Not provided'}
                    </td>
                    <td className="px-5 py-4">
                      <span className="px-3 py-1 rounded-full bg-success-container text-on-success-container font-label text-label-sm">
                        {rec.outcome}
                      </span>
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
