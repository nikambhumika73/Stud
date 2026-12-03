import React, { useMemo, useState } from 'react';
import { usePlacement } from '../context/PlacementContext';

export const JobEditorScreen: React.FC = () => {
  const { companies, currentRole, currentRecruiterCompanyId, publishJob, navigateTo } =
    usePlacement();

  const availableCompanies = useMemo(() => {
    if (currentRole === 'recruiter') {
      return companies.filter((c) => c.id === currentRecruiterCompanyId);
    }
    return companies;
  }, [companies, currentRole, currentRecruiterCompanyId]);

  const [companyId, setCompanyId] = useState<string>(
    availableCompanies[0]?.id || 'comp-kinetix',
  );
  const [title, setTitle] = useState('Associate Software Engineer');
  const [packageRaw, setPackageRaw] = useState('12.5');
  const [minCgpa, setMinCgpa] = useState('7.5');
  const [maxBacklogs, setMaxBacklogs] = useState('0');
  const [branches, setBranches] = useState('CSE, ISE, AI & ML');
  const [location, setLocation] = useState('Bengaluru');
  const [deadline, setDeadline] = useState('22 Dec 2026');
  const [description, setDescription] = useState(
    'Build scalable backend services in Java and Spring Boot, collaborate on REST API design, and participate in automated testing.',
  );
  const [feedback, setFeedback] = useState<{ ok: boolean; message: string } | null>(null);

  const selectedCompany = companies.find((c) => c.id === companyId);

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    const parsedPkg = packageRaw.trim()
      ? Number(packageRaw.replace(/[^0-9.]/g, ''))
      : null;

    const result = publishJob({
      companyId,
      title,
      location,
      packageLpa: parsedPkg !== null && !Number.isNaN(parsedPkg) ? parsedPkg : null,
      minCgpa: Number(minCgpa) || 0,
      maxBacklogs: Math.max(0, Math.floor(Number(maxBacklogs) || 0)),
      eligibleBranches: branches
        .split(',')
        .map((b) => b.trim())
        .filter(Boolean),
      deadline,
      description,
    });
    setFeedback(result);
  };

  return (
    <main className="flex-1 w-full max-w-4xl mx-auto px-4 sm:px-8 pt-6 sm:pt-8 pb-24 flex flex-col gap-8">
      <header>
        <p className="font-label text-label-md text-primary uppercase tracking-wider mb-1">
          Opportunity &amp; Eligibility
        </p>
        <h1 className="font-headline text-display-lg-mobile lg:text-headline-lg text-on-surface">
          Job Editor
        </h1>
      </header>

      <form
        onSubmit={handleSubmit}
        className="bg-surface-container-lowest border border-outline-variant/60 rounded-lg p-6 shadow-sm flex flex-col gap-5"
      >
        <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
          <div className="flex flex-col gap-1.5">
            <label htmlFor="job-company" className="font-label text-label-md text-on-surface">
              Company
            </label>
            <select
              id="job-company"
              value={companyId}
              onChange={(e) => {
                setCompanyId(e.target.value);
                setFeedback(null);
              }}
              className="rounded-md border border-outline-variant bg-surface-container-lowest px-3.5 py-2 text-body-md text-on-surface"
            >
              {availableCompanies.map((c) => (
                <option key={c.id} value={c.id}>
                  {c.name} ({c.approvalStatus})
                </option>
              ))}
            </select>
          </div>

          <div className="flex flex-col gap-1.5">
            <label htmlFor="job-title" className="font-label text-label-md text-on-surface">
              Role Title
            </label>
            <input
              id="job-title"
              type="text"
              value={title}
              onChange={(e) => setTitle(e.target.value)}
              required
              className="rounded-md border border-outline-variant bg-surface-container-lowest px-3.5 py-2 text-body-md text-on-surface"
            />
          </div>

          <div className="flex flex-col gap-1.5">
            <label htmlFor="job-pkg" className="font-label text-label-md text-on-surface">
              Salary Package (INR LPA)
            </label>
            <input
              id="job-pkg"
              type="text"
              value={packageRaw}
              onChange={(e) => setPackageRaw(e.target.value)}
              placeholder="e.g. 12.5"
              className="rounded-md border border-outline-variant bg-surface-container-lowest px-3.5 py-2 text-body-md text-on-surface"
            />
          </div>

          <div className="flex flex-col gap-1.5">
            <label htmlFor="job-deadline" className="font-label text-label-md text-on-surface">
              Application Deadline
            </label>
            <input
              id="job-deadline"
              type="text"
              value={deadline}
              onChange={(e) => setDeadline(e.target.value)}
              required
              className="rounded-md border border-outline-variant bg-surface-container-lowest px-3.5 py-2 text-body-md text-on-surface"
            />
          </div>

          <div className="flex flex-col gap-1.5">
            <label htmlFor="job-cgpa" className="font-label text-label-md text-on-surface">
              Minimum CGPA
            </label>
            <input
              id="job-cgpa"
              type="number"
              step="0.1"
              min="0"
              max="10"
              value={minCgpa}
              onChange={(e) => setMinCgpa(e.target.value)}
              required
              className="rounded-md border border-outline-variant bg-surface-container-lowest px-3.5 py-2 text-body-md text-on-surface"
            />
          </div>

          <div className="flex flex-col gap-1.5">
            <label htmlFor="job-backlogs" className="font-label text-label-md text-on-surface">
              Max Active Backlogs
            </label>
            <input
              id="job-backlogs"
              type="number"
              min="0"
              value={maxBacklogs}
              onChange={(e) => setMaxBacklogs(e.target.value)}
              required
              className="rounded-md border border-outline-variant bg-surface-container-lowest px-3.5 py-2 text-body-md text-on-surface"
            />
          </div>
        </div>

        <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
          <div className="flex flex-col gap-1.5">
            <label htmlFor="job-branches" className="font-label text-label-md text-on-surface">
              Eligible Branches
            </label>
            <input
              id="job-branches"
              type="text"
              value={branches}
              onChange={(e) => setBranches(e.target.value)}
              required
              className="rounded-md border border-outline-variant bg-surface-container-lowest px-3.5 py-2 text-body-md text-on-surface"
            />
          </div>

          <div className="flex flex-col gap-1.5">
            <label htmlFor="job-location" className="font-label text-label-md text-on-surface">
              Work Location
            </label>
            <input
              id="job-location"
              type="text"
              value={location}
              onChange={(e) => setLocation(e.target.value)}
              required
              className="rounded-md border border-outline-variant bg-surface-container-lowest px-3.5 py-2 text-body-md text-on-surface"
            />
          </div>
        </div>

        <div className="flex flex-col gap-1.5">
          <label htmlFor="job-desc" className="font-label text-label-md text-on-surface">
            Role Description
          </label>
          <textarea
            id="job-desc"
            rows={4}
            value={description}
            onChange={(e) => setDescription(e.target.value)}
            required
            className="rounded-md border border-outline-variant bg-surface-container-lowest px-3.5 py-2 text-body-md text-on-surface"
          />
        </div>

        {selectedCompany && selectedCompany.approvalStatus !== 'Approved' && (
          <p role="alert" className="font-label text-label-md text-on-warning-container bg-warning-container rounded-md px-4 py-2.5">
            {selectedCompany.name} is currently {selectedCompany.approvalStatus}. Company approval is required before publishing openings.
          </p>
        )}

        <div className="flex flex-wrap items-center justify-between gap-3 pt-3 border-t border-outline-variant/40">
          {feedback ? (
            <span
              role="status"
              className={`font-label text-label-md ${
                feedback.ok ? 'text-primary' : 'text-error'
              }`}
            >
              {feedback.message}
            </span>
          ) : (
            <span />
          )}

          <div className="flex items-center gap-3 ml-auto">
            <button
              type="button"
              onClick={() => navigateTo('company-workspace')}
              className="px-5 py-2.5 rounded-full bg-surface-container-low border border-outline-variant text-on-surface font-label text-label-md"
            >
              Cancel
            </button>
            <button
              type="submit"
              className="px-5 py-2.5 rounded-full bg-primary text-on-primary hover:opacity-95 font-label text-label-lg whitespace-nowrap"
            >
              Publish Opportunity
            </button>
          </div>
        </div>
      </form>
    </main>
  );
};
