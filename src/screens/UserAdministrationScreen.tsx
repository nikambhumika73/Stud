import React, { useState } from 'react';
import { usePlacement } from '../context/PlacementContext';
import { UserRole } from '../types/placement';

export const UserAdministrationScreen: React.FC = () => {
  const {
    companies,
    users,
    currentRole,
    institutionSettings,
    decideCompanyApproval,
    createUser,
    toggleUserActive,
    updateUserRole,
    updateInstitutionSettings,
    triggerSessionExpiry,
    navigateTo,
  } = usePlacement();

  const [showAddForm, setShowAddForm] = useState(false);
  const [newName, setNewName] = useState('');
  const [newEmail, setNewEmail] = useState('');
  const [newRole, setNewRole] = useState<UserRole>('student');
  const [newRollNo, setNewRollNo] = useState('');
  const [createFeedback, setCreateFeedback] = useState<{ ok: boolean; message: string } | null>(
    null,
  );

  if (currentRole === 'recruiter') {
    return (
      <main className="flex-1 w-full max-w-4xl mx-auto px-4 sm:px-8 pt-10 pb-24">
        <div className="bg-surface-container-lowest border border-outline-variant/60 rounded-lg p-8 text-center flex flex-col items-center gap-3">
          <span className="material-symbols-outlined text-[36px] text-error" aria-hidden="true">
            lock
          </span>
          <h1 className="font-headline text-headline-md text-on-surface">
            Administrator Access Required
          </h1>
          <p className="font-body text-body-md text-on-surface-variant max-w-md">
            User governance and company approvals are restricted to Administrators and Placement Officers.
          </p>
        </div>
      </main>
    );
  }

  const handleCreateUser = (e: React.FormEvent) => {
    e.preventDefault();
    const res = createUser({
      name: newName,
      email: newEmail,
      role: newRole,
      rollNo: newRole === 'student' ? newRollNo : undefined,
    });
    setCreateFeedback(res);
    if (res.ok) {
      setNewName('');
      setNewEmail('');
      setNewRollNo('');
    }
  };

  const pendingAndRecentCompanies = companies.filter(
    (c) => c.id === 'comp-helios' || c.approvalStatus === 'Pending',
  );

  return (
    <main className="flex-1 w-full max-w-6xl mx-auto px-4 sm:px-8 pt-6 sm:pt-8 pb-24 flex flex-col gap-8">
      <header className="flex flex-col sm:flex-row sm:items-end justify-between gap-4">
        <div>
          <p className="font-label text-label-md text-primary uppercase tracking-wider mb-1">
            System Governance
          </p>
          <h1 className="font-headline text-display-lg-mobile lg:text-headline-lg text-on-surface">
            User Administration
          </h1>
        </div>
        <div className="flex items-center gap-3 shrink-0">
          <button
            type="button"
            onClick={() => setShowAddForm((v) => !v)}
            className="px-5 py-2.5 rounded-full bg-primary text-on-primary hover:opacity-95 font-label text-label-md whitespace-nowrap"
          >
            {showAddForm ? 'Close Form' : 'Add User'}
          </button>
          <button
            type="button"
            onClick={() => navigateTo('audit-log')}
            className="px-5 py-2.5 rounded-full bg-surface-container-low border border-outline-variant text-on-surface font-label text-label-md whitespace-nowrap"
          >
            View Audit Log
          </button>
        </div>
      </header>

      {/* Create User Form */}
      {showAddForm && (
        <form
          onSubmit={handleCreateUser}
          className="bg-surface-container-lowest border border-outline-variant/60 rounded-lg p-6 shadow-sm flex flex-col gap-4"
        >
          <h2 className="font-headline text-title-lg text-on-surface">Provision User Account</h2>
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
            <input
              type="text"
              value={newName}
              onChange={(e) => setNewName(e.target.value)}
              placeholder="Full Name"
              required
              className="rounded-md border border-outline-variant bg-surface-container-lowest px-3.5 py-2 text-body-md text-on-surface"
            />
            <input
              type="email"
              value={newEmail}
              onChange={(e) => setNewEmail(e.target.value)}
              placeholder="Institutional Email"
              required
              className="rounded-md border border-outline-variant bg-surface-container-lowest px-3.5 py-2 text-body-md text-on-surface"
            />
            <select
              value={newRole}
              onChange={(e) => setNewRole(e.target.value as UserRole)}
              className="rounded-md border border-outline-variant bg-surface-container-lowest px-3.5 py-2 text-body-md text-on-surface"
            >
              <option value="student">Student</option>
              <option value="officer">Placement Officer</option>
              <option value="recruiter">Recruiter</option>
              <option value="admin">Administrator</option>
            </select>
            {newRole === 'student' && (
              <input
                type="text"
                value={newRollNo}
                onChange={(e) => setNewRollNo(e.target.value)}
                placeholder="University ID (e.g. 1RV23CS042)"
                className="rounded-md border border-outline-variant bg-surface-container-lowest px-3.5 py-2 text-body-md text-on-surface"
              />
            )}
          </div>
          <div className="flex items-center justify-between">
            {createFeedback ? (
              <p
                role="status"
                className={`font-label text-label-md ${
                  createFeedback.ok ? 'text-primary' : 'text-error'
                }`}
              >
                {createFeedback.message}
              </p>
            ) : (
              <span />
            )}
            <button
              type="submit"
              className="px-5 py-2 rounded-full bg-primary text-on-primary font-label text-label-md"
            >
              Create Account
            </button>
          </div>
        </form>
      )}

      {/* Pending Company Approvals */}
      <section className="bg-surface-container-lowest border border-outline-variant/60 rounded-lg p-6 shadow-sm flex flex-col gap-4">
        <h2 className="font-headline text-title-lg text-on-surface">
          Pending Recruiter Approvals
        </h2>
        <div className="flex flex-col gap-3">
          {pendingAndRecentCompanies.map((company) => (
            <div
              key={company.id}
              className="bg-surface-container-low rounded-md px-4 py-3 flex flex-col sm:flex-row sm:items-center justify-between gap-4"
            >
              <div>
                <p className="font-title text-title-md text-on-surface">{company.name}</p>
                <p className="font-body text-body-sm text-on-surface-variant">
                  Submitted by {company.primaryRecruiter} ({company.recruiterEmail}) •{' '}
                  {company.submittedAt}
                </p>
              </div>
              <div className="flex items-center gap-2 shrink-0">
                {company.approvalStatus === 'Pending' ? (
                  <>
                    <button
                      type="button"
                      onClick={() => decideCompanyApproval(company.id, 'Approved')}
                      className="px-4 py-1.5 rounded-full bg-primary text-on-primary font-label text-label-md"
                    >
                      Approve
                    </button>
                    <button
                      type="button"
                      onClick={() => decideCompanyApproval(company.id, 'Rejected')}
                      className="px-4 py-1.5 rounded-full bg-surface-container-lowest border border-outline-variant text-on-surface font-label text-label-md"
                    >
                      Reject
                    </button>
                  </>
                ) : (
                  <span
                    className={`px-3 py-1 rounded-full font-label text-label-sm ${
                      company.approvalStatus === 'Approved'
                        ? 'bg-success-container text-on-success-container'
                        : 'bg-error-container text-on-error-container'
                    }`}
                  >
                    {company.approvalStatus}
                  </span>
                )}
              </div>
            </div>
          ))}
        </div>
      </section>

      {/* Role Directory */}
      <section className="bg-surface-container-lowest border border-outline-variant/60 rounded-lg shadow-sm overflow-hidden">
        <div className="overflow-x-auto">
          <table className="w-full text-left border-collapse">
            <thead>
              <tr className="bg-surface-container-low border-b border-outline-variant/60">
                <th className="px-5 py-3.5 font-label text-label-md text-on-surface-variant">
                  User
                </th>
                <th className="px-5 py-3.5 font-label text-label-md text-on-surface-variant">
                  Role
                </th>
                <th className="px-5 py-3.5 font-label text-label-md text-on-surface-variant">
                  Account State
                </th>
                <th className="px-5 py-3.5 font-label text-label-md text-on-surface-variant text-right">
                  Actions
                </th>
              </tr>
            </thead>
            <tbody className="divide-y divide-outline-variant/40">
              {users.map((u) => (
                <tr key={u.id}>
                  <td className="px-5 py-4 font-title text-title-md text-on-surface">
                    {u.name} ({u.email})
                  </td>
                  <td className="px-5 py-4">
                    <select
                      aria-label={`Role for ${u.name}`}
                      value={u.role}
                      onChange={(e) => updateUserRole(u.id, e.target.value as UserRole)}
                      className="rounded-full border border-outline-variant bg-surface-container-lowest px-3 py-1 font-body text-body-sm text-on-surface"
                    >
                      <option value="student">Student</option>
                      <option value="officer">Placement Officer</option>
                      <option value="recruiter">Recruiter</option>
                      <option value="admin">Administrator</option>
                    </select>
                  </td>
                  <td className="px-5 py-4">
                    <span
                      className={`px-3 py-1 rounded-full font-label text-label-sm ${
                        u.active
                          ? 'bg-success-container text-on-success-container'
                          : 'bg-error-container text-on-error-container'
                      }`}
                    >
                      {u.active ? 'Active' : 'Deactivated'}
                    </span>
                  </td>
                  <td className="px-5 py-4 text-right">
                    <button
                      type="button"
                      onClick={() => toggleUserActive(u.id)}
                      className="font-label text-label-sm text-primary hover:underline"
                    >
                      {u.active ? 'Deactivate' : 'Activate'}
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </section>

      {/* Institution Policies & Session Governance (FR-AUTH-05, FR-STU-02, FR-APP-08) */}
      <section className="bg-surface-container-lowest border border-outline-variant/60 rounded-lg p-6 shadow-sm flex flex-col gap-5">
        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
          <div>
            <h2 className="font-headline text-title-lg text-on-surface">
              Institution Policies &amp; Session Governance
            </h2>
            <p className="font-body text-body-sm text-on-surface-variant mt-0.5">
              Tenant {institutionSettings.institutionId} • {institutionSettings.institutionName} ({institutionSettings.planTier})
            </p>
          </div>
          <button
            type="button"
            onClick={triggerSessionExpiry}
            className="px-4 py-2 rounded-full bg-surface-container-low border border-outline-variant text-on-surface hover:bg-surface-container font-label text-label-md whitespace-nowrap shrink-0"
          >
            Simulate Session Expiry
          </button>
        </div>

        <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
          <label className="bg-surface-container-low rounded-md p-4 flex items-start gap-3 cursor-pointer">
            <input
              type="checkbox"
              checked={institutionSettings.lockVerifiedAcademics}
              onChange={(e) =>
                updateInstitutionSettings({ lockVerifiedAcademics: e.target.checked })
              }
              className="mt-1 rounded border-outline-variant text-primary focus:ring-primary"
            />
            <div>
              <span className="block font-title text-title-md text-on-surface">
                Lock Verified Academics
              </span>
              <span className="block font-body text-body-sm text-on-surface-variant mt-0.5">
                Restrict CGPA, backlogs, and branch edits to Placement Officers.
              </span>
            </div>
          </label>

          <label className="bg-surface-container-low rounded-md p-4 flex items-start gap-3 cursor-pointer">
            <input
              type="checkbox"
              checked={institutionSettings.allowApplicationWithdrawal}
              onChange={(e) =>
                updateInstitutionSettings({ allowApplicationWithdrawal: e.target.checked })
              }
              className="mt-1 rounded border-outline-variant text-primary focus:ring-primary"
            />
            <div>
              <span className="block font-title text-title-md text-on-surface">
                Allow Application Withdrawal
              </span>
              <span className="block font-body text-body-sm text-on-surface-variant mt-0.5">
                Students may withdraw while status is Applied before shortlisting.
              </span>
            </div>
          </label>

          <div className="bg-surface-container-low rounded-md p-4 flex flex-col gap-1.5">
            <label htmlFor="session-timeout" className="font-title text-title-md text-on-surface">
              Idle Session Timeout
            </label>
            <select
              id="session-timeout"
              value={institutionSettings.sessionTimeoutMinutes}
              onChange={(e) =>
                updateInstitutionSettings({ sessionTimeoutMinutes: Number(e.target.value) })
              }
              className="rounded-md border border-outline-variant bg-surface-container-lowest px-3 py-1.5 font-body text-body-sm text-on-surface"
            >
              <option value={5}>5 minutes</option>
              <option value={15}>15 minutes (Standard)</option>
              <option value={30}>30 minutes</option>
              <option value={60}>60 minutes</option>
            </select>
          </div>
        </div>
      </section>
    </main>
  );
};
