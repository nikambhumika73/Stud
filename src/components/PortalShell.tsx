import React, { useState } from 'react';
import { usePlacement } from '../context/PlacementContext';
import { ScreenId } from '../types/placement';

interface NavItem {
  id: ScreenId;
  label: string;
  icon: string;
}

const STUDENT_NAV: NavItem[] = [
  { id: 'student-dashboard', label: 'Dashboard', icon: 'dashboard' },
  { id: 'student-profile', label: 'My Profile', icon: 'person' },
  { id: 'resume-manager', label: 'Resume', icon: 'description' },
  { id: 'job-opportunities', label: 'Job Opportunities', icon: 'work' },
  { id: 'my-applications', label: 'My Applications', icon: 'assignment_turned_in' },
];

const OPERATIONS_NAV: NavItem[] = [
  { id: 'placement-dashboard', label: 'Placement Overview', icon: 'analytics' },
  { id: 'company-workspace', label: 'Company Workspace', icon: 'apartment' },
  { id: 'job-editor', label: 'Job Editor', icon: 'edit_document' },
  { id: 'applicant-management', label: 'Applicants', icon: 'groups' },
  { id: 'placement-reports', label: 'Reports', icon: 'summarize' },
  { id: 'user-administration', label: 'Users & Roles', icon: 'manage_accounts' },
  { id: 'audit-log', label: 'Audit Log', icon: 'history' },
];

export const PortalShell: React.FC<{
  variant: 'student' | 'operations';
  children: React.ReactNode;
}> = ({ variant, children }) => {
  const {
    activeScreen,
    navigateTo,
    signOut,
    student,
    currentRole,
    currentActorName,
    selectedCycle,
    notifications,
    toastMessage,
  } = usePlacement();

  const [mobileMenuOpen, setMobileMenuOpen] = useState(false);

  const navItems = variant === 'student' ? STUDENT_NAV : OPERATIONS_NAV;
  const unreadCount = notifications.filter((n) => n.unread).length;

  const roleSubtitle =
    variant === 'student'
      ? `Cycle ${selectedCycle}`
      : currentRole === 'recruiter'
        ? 'Recruiter Partner'
        : currentRole === 'admin'
          ? 'Administrator'
          : 'Staff & Recruiter';

  const initials = student.fullName
    .split(' ')
    .map((p) => p[0])
    .join('')
    .slice(0, 2)
    .toUpperCase();

  const handleNavClick = (id: ScreenId) => {
    setMobileMenuOpen(false);
    navigateTo(id);
  };

  return (
    <div className="min-h-screen flex flex-col lg:flex-row bg-surface text-on-surface">
      {/* Persistent Desktop Sidebar */}
      <aside className="hidden lg:flex lg:flex-col lg:w-64 lg:shrink-0 min-h-screen bg-surface-container-lowest border-r border-outline-variant/60 justify-between p-5 sticky top-0 h-screen">
        <div className="flex flex-col gap-8">
          {/* Brand Mark */}
          <div className="flex items-center gap-3 px-2">
            <div className="w-9 h-9 rounded-md bg-primary text-on-primary flex items-center justify-center shrink-0">
              <span className="material-symbols-outlined text-[20px]" aria-hidden="true">
                school
              </span>
            </div>
            <div className="min-w-0">
              <p className="font-title text-title-md text-on-surface leading-none truncate">
                StudentHelp
              </p>
              <p className="font-body text-body-sm text-on-surface-variant mt-1 truncate">
                {roleSubtitle}
              </p>
            </div>
          </div>

          {/* Primary Navigation */}
          <nav
            aria-label={
              variant === 'student' ? 'Student portal navigation' : 'Operations navigation'
            }
            className="flex flex-col gap-1"
          >
            {navItems.map((item) => {
              const isActive = activeScreen === item.id;
              return (
                <button
                  key={item.id}
                  type="button"
                  onClick={() => handleNavClick(item.id)}
                  aria-current={isActive ? 'page' : undefined}
                  className={`flex items-center gap-3 px-3.5 py-2.5 rounded-full text-left transition-colors duration-state-change ease-state-change whitespace-nowrap ${
                    isActive
                      ? 'bg-primary text-on-primary'
                      : 'text-on-surface-variant hover:bg-surface-container-low hover:text-on-surface'
                  }`}
                >
                  <span
                    className="material-symbols-outlined text-[20px] shrink-0"
                    style={isActive ? { fontVariationSettings: "'FILL' 1" } : undefined}
                    aria-hidden="true"
                  >
                    {item.icon}
                  </span>
                  <span className="font-label text-label-lg truncate">{item.label}</span>
                </button>
              );
            })}
          </nav>
        </div>

        {/* Identity & Sign Out Block */}
        <div className="pt-4 border-t border-outline-variant/50 flex flex-col gap-3 px-2">
          {variant === 'student' ? (
            <div className="flex items-center gap-3">
              <div className="w-10 h-10 rounded-full bg-primary-container text-on-primary-container flex items-center justify-center shrink-0">
                <span className="font-label text-label-lg">{initials}</span>
              </div>
              <div className="min-w-0">
                <p className="font-label text-label-lg text-on-surface truncate">
                  {student.fullName}
                </p>
                <p className="font-mono text-mono-md text-on-surface-variant tabular-nums truncate">
                  {student.rollNo}
                </p>
              </div>
            </div>
          ) : (
            <div className="flex items-center gap-3">
              <div className="w-9 h-9 rounded-full bg-primary-container text-on-primary-container flex items-center justify-center shrink-0">
                <span className="material-symbols-outlined text-[18px]" aria-hidden="true">
                  badge
                </span>
              </div>
              <div className="min-w-0">
                <p className="font-label text-label-md text-on-surface truncate">
                  {currentActorName}
                </p>
                <p className="font-body text-body-sm text-on-surface-variant capitalize">
                  {currentRole === 'officer' ? 'Placement Officer' : currentRole}
                </p>
              </div>
            </div>
          )}

          <button
            type="button"
            onClick={signOut}
            className="font-label text-label-sm text-on-surface-variant hover:text-primary flex items-center gap-1.5 text-left"
          >
            <span className="material-symbols-outlined text-[16px]" aria-hidden="true">
              logout
            </span>
            <span>Switch Role / Sign Out</span>
          </button>
        </div>
      </aside>

      {/* Main Workspace */}
      <div className="flex-1 flex flex-col min-w-0">
        {/* Mobile Top Bar */}
        <header className="lg:hidden flex items-center justify-between px-4 py-3 bg-surface-container-lowest border-b border-outline-variant/60 sticky top-0 z-30">
          <div className="flex items-center gap-2.5">
            <div className="w-8 h-8 rounded-md bg-primary text-on-primary flex items-center justify-center">
              <span className="material-symbols-outlined text-[18px]" aria-hidden="true">
                school
              </span>
            </div>
            <span className="font-title text-title-md text-on-surface">StudentHelp</span>
          </div>
          <div className="flex items-center gap-2">
            {variant === 'student' && unreadCount > 0 && (
              <span className="px-2.5 py-1 rounded-full bg-primary-container text-on-primary-container font-label text-label-sm tabular-nums">
                {unreadCount} new
              </span>
            )}
            <button
              type="button"
              aria-label="Toggle navigation menu"
              aria-expanded={mobileMenuOpen}
              onClick={() => setMobileMenuOpen((v) => !v)}
              className="inline-flex items-center justify-center w-10 h-10 rounded-full bg-surface-container-lowest border border-outline-variant text-on-surface-variant hover:bg-surface-container-low"
            >
              <span className="material-symbols-outlined text-[20px]" aria-hidden="true">
                {mobileMenuOpen ? 'close' : 'menu'}
              </span>
            </button>
          </div>
        </header>

        {/* Mobile Nav Drawer */}
        {mobileMenuOpen && (
          <nav
            aria-label="Mobile navigation"
            className="lg:hidden bg-surface-container-lowest border-b border-outline-variant/60 px-4 py-3 flex flex-col gap-1"
          >
            {navItems.map((item) => {
              const isActive = activeScreen === item.id;
              return (
                <button
                  key={item.id}
                  type="button"
                  onClick={() => handleNavClick(item.id)}
                  className={`px-3 py-2 rounded-full font-label text-label-md text-left flex items-center gap-2.5 ${
                    isActive
                      ? 'bg-primary text-on-primary'
                      : 'text-on-surface-variant hover:bg-surface-container-low'
                  }`}
                >
                  <span className="material-symbols-outlined text-[18px]" aria-hidden="true">
                    {item.icon}
                  </span>
                  <span>{item.label}</span>
                </button>
              );
            })}
            <button
              type="button"
              onClick={() => {
                setMobileMenuOpen(false);
                signOut();
              }}
              className="mt-2 pt-2 border-t border-outline-variant/40 px-3 py-2 text-left font-label text-label-md text-on-surface-variant hover:text-primary flex items-center gap-2"
            >
              <span className="material-symbols-outlined text-[18px]" aria-hidden="true">
                logout
              </span>
              <span>Switch Role / Sign Out</span>
            </button>
          </nav>
        )}

        {children}
      </div>

      {/* Global Confirmation Toast */}
      {toastMessage && (
        <div
          role="status"
          aria-live="polite"
          className="fixed bottom-6 right-6 z-50 bg-inverse-surface text-inverse-on-surface px-5 py-3 rounded-full shadow-lg flex items-center gap-2.5"
        >
          <span className="material-symbols-outlined text-[18px]" aria-hidden="true">
            check_circle
          </span>
          <span className="font-label text-label-md">{toastMessage}</span>
        </div>
      )}
    </div>
  );
};
