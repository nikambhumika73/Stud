/**
 * @license
 * SPDX-License-Identifier: Apache-2.0
 */

import React from 'react';
import { PortalShell } from './components/PortalShell';
import { PlacementProvider, usePlacement } from './context/PlacementContext';
import { ApplicantManagementScreen } from './screens/ApplicantManagementScreen';
import { AuditLogScreen } from './screens/AuditLogScreen';
import { CompanyWorkspaceScreen } from './screens/CompanyWorkspaceScreen';
import { JobEditorScreen } from './screens/JobEditorScreen';
import { JobOpportunitiesScreen } from './screens/JobOpportunitiesScreen';
import { MyApplicationsScreen } from './screens/MyApplicationsScreen';
import { PlacementDashboardScreen } from './screens/PlacementDashboardScreen';
import { PlacementReportsScreen } from './screens/PlacementReportsScreen';
import { ResumeManagerScreen } from './screens/ResumeManagerScreen';
import { SignInScreen } from './screens/SignInScreen';
import { StudentDashboardScreen } from './screens/StudentDashboardScreen';
import { StudentProfileScreen } from './screens/StudentProfileScreen';
import { UserAdministrationScreen } from './screens/UserAdministrationScreen';

const SessionExpiryModal: React.FC = () => {
  const { currentUserEmail, reauthenticate, signOut } = usePlacement();
  const [password, setPassword] = React.useState('••••••••••••');
  const [error, setError] = React.useState<string | null>(null);

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    const res = reauthenticate(password);
    if (!res.ok && res.error) {
      setError(res.error);
    }
  };

  return (
    <div
      role="dialog"
      aria-modal="true"
      aria-labelledby="session-expired-title"
      className="fixed inset-0 z-50 bg-on-surface/50 backdrop-blur-xs flex items-center justify-center p-4"
    >
      <div className="w-full max-w-md bg-surface-container-lowest border border-outline-variant/60 rounded-lg p-6 shadow-xl flex flex-col gap-4">
        <div className="flex items-start gap-3">
          <div className="w-10 h-10 rounded-md bg-warning-container text-on-warning-container flex items-center justify-center shrink-0">
            <span className="material-symbols-outlined text-[20px]" aria-hidden="true">
              lock_clock
            </span>
          </div>
          <div>
            <h2 id="session-expired-title" className="font-headline text-title-lg text-on-surface">
              Session Expired
            </h2>
            <p className="font-body text-body-sm text-on-surface-variant mt-1">
              Your session timed out for security. Re-authenticate as {currentUserEmail} to continue without losing your page state.
            </p>
          </div>
        </div>

        <form onSubmit={handleSubmit} className="flex flex-col gap-3">
          <div className="flex flex-col gap-1">
            <label htmlFor="reauth-password" className="font-label text-label-md text-on-surface">
              Institutional Password
            </label>
            <input
              id="reauth-password"
              type="password"
              value={password}
              onChange={(e) => {
                setPassword(e.target.value);
                setError(null);
              }}
              required
              className="w-full rounded-md border border-outline-variant bg-surface-container-lowest px-3.5 py-2 text-body-md text-on-surface focus:border-primary focus:ring-1 focus:ring-primary focus:outline-none"
            />
          </div>
          {error && (
            <p role="alert" className="text-body-sm text-on-error-container bg-error-container rounded-md px-3 py-2">
              {error}
            </p>
          )}
          <div className="flex items-center justify-end gap-2 pt-2">
            <button
              type="button"
              onClick={signOut}
              className="px-4 py-2 rounded-full bg-surface-container-low border border-outline-variant text-on-surface font-label text-label-md"
            >
              Sign Out
            </button>
            <button
              type="submit"
              className="px-5 py-2 rounded-full bg-primary text-on-primary font-label text-label-md hover:opacity-95"
            >
              Verify &amp; Resume
            </button>
          </div>
        </form>
      </div>
    </div>
  );
};

const PortalRouter: React.FC = () => {
  const { activeScreen, isAuthenticated, sessionExpired } = usePlacement();

  if (!isAuthenticated || activeScreen === 'sign-in') {
    return <SignInScreen />;
  }

  let screenNode: React.ReactNode;
  switch (activeScreen) {
    case 'student-dashboard':
      screenNode = (
        <PortalShell variant="student">
          <StudentDashboardScreen />
        </PortalShell>
      );
      break;
    case 'student-profile':
      screenNode = (
        <PortalShell variant="student">
          <StudentProfileScreen />
        </PortalShell>
      );
      break;
    case 'resume-manager':
      screenNode = (
        <PortalShell variant="student">
          <ResumeManagerScreen />
        </PortalShell>
      );
      break;
    case 'job-opportunities':
      screenNode = (
        <PortalShell variant="student">
          <JobOpportunitiesScreen />
        </PortalShell>
      );
      break;
    case 'my-applications':
      screenNode = (
        <PortalShell variant="student">
          <MyApplicationsScreen />
        </PortalShell>
      );
      break;
    case 'placement-dashboard':
      screenNode = (
        <PortalShell variant="operations">
          <PlacementDashboardScreen />
        </PortalShell>
      );
      break;
    case 'company-workspace':
      screenNode = (
        <PortalShell variant="operations">
          <CompanyWorkspaceScreen />
        </PortalShell>
      );
      break;
    case 'job-editor':
      screenNode = (
        <PortalShell variant="operations">
          <JobEditorScreen />
        </PortalShell>
      );
      break;
    case 'applicant-management':
      screenNode = (
        <PortalShell variant="operations">
          <ApplicantManagementScreen />
        </PortalShell>
      );
      break;
    case 'placement-reports':
      screenNode = (
        <PortalShell variant="operations">
          <PlacementReportsScreen />
        </PortalShell>
      );
      break;
    case 'user-administration':
      screenNode = (
        <PortalShell variant="operations">
          <UserAdministrationScreen />
        </PortalShell>
      );
      break;
    case 'audit-log':
      screenNode = (
        <PortalShell variant="operations">
          <AuditLogScreen />
        </PortalShell>
      );
      break;
    default:
      screenNode = <SignInScreen />;
  }

  return (
    <>
      {screenNode}
      {sessionExpired && <SessionExpiryModal />}
    </>
  );
};

export default function App() {
  return (
    <PlacementProvider>
      <PortalRouter />
    </PlacementProvider>
  );
}
