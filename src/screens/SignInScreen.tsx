import React, { useState } from 'react';
import { usePlacement } from '../context/PlacementContext';
import { ScreenId, UserRole } from '../types/placement';

const ROLE_EMAILS: Record<UserRole, string> = {
  student: 'ananya.nair@college.edu',
  officer: 'r.mehta@placement.college.edu',
  recruiter: 'talent@kinetixsystems.com',
  admin: 'sysadmin@college.edu',
};

const ROLE_OPTIONS: Array<{ role: UserRole; label: string }> = [
  { role: 'student', label: 'Student' },
  { role: 'officer', label: 'Placement Officer' },
  { role: 'recruiter', label: 'Recruiter' },
  { role: 'admin', label: 'Administrator' },
];

export const SignInScreen: React.FC = () => {
  const { signIn, navigateTo } = usePlacement();

  const [selectedRole, setSelectedRole] = useState<UserRole>('student');
  const [email, setEmail] = useState(ROLE_EMAILS.student);
  const [password, setPassword] = useState('••••••••••••');
  const [showPassword, setShowPassword] = useState(false);
  const [resetNotice, setResetNotice] = useState(false);
  const [authError, setAuthError] = useState<string | null>(null);

  const handleRoleSelect = (role: UserRole) => {
    setSelectedRole(role);
    setEmail(ROLE_EMAILS[role]);
    setAuthError(null);
  };

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    setAuthError(null);
    if (!email.trim() || !password.trim()) {
      setAuthError('Please enter your institutional email and password.');
      return;
    }
    const res = signIn(selectedRole, email);
    if (!res.ok && res.error) {
      setAuthError(res.error);
    }
  };

  const handleDirectJump = (role: UserRole, screen: ScreenId) => {
    const res = signIn(role, ROLE_EMAILS[role]);
    if (res.ok) {
      navigateTo(screen);
    } else if (res.error) {
      setAuthError(res.error);
    }
  };

  return (
    <main className="min-h-screen flex items-center justify-center p-6 bg-surface text-on-surface">
      <div className="w-full max-w-md bg-surface-container-lowest border border-outline-variant/60 rounded-lg p-8 shadow-sm flex flex-col gap-6">
        {/* Brand Header */}
        <header className="flex flex-col items-center text-center gap-3">
          <div className="w-12 h-12 rounded-md bg-primary text-on-primary flex items-center justify-center">
            <span className="material-symbols-outlined text-[24px]" aria-hidden="true">
              school
            </span>
          </div>
          <div>
            <h1 className="font-headline text-headline-lg text-on-surface">StudentHelp</h1>
            <p className="font-body text-body-md text-on-surface-variant mt-1">
              Campus Placement Management Portal
            </p>
          </div>
        </header>

        {/* Role Selector */}
        <div className="flex flex-col gap-2">
          <span className="font-label text-label-md text-on-surface-variant">
            Select workspace role
          </span>
          <div className="grid grid-cols-2 gap-2">
            {ROLE_OPTIONS.map((opt) => {
              const active = selectedRole === opt.role;
              return (
                <button
                  key={opt.role}
                  type="button"
                  onClick={() => handleRoleSelect(opt.role)}
                  aria-pressed={active}
                  className={`px-3.5 py-2 rounded-full font-label text-label-md transition-colors duration-state-change ease-state-change whitespace-nowrap ${
                    active
                      ? 'bg-primary text-on-primary'
                      : 'bg-surface-container-low border border-outline-variant text-on-surface-variant hover:text-on-surface'
                  }`}
                >
                  {opt.label}
                </button>
              );
            })}
          </div>
        </div>

        {/* Sign In Form */}
        <form onSubmit={handleSubmit} className="flex flex-col gap-4">
          <div className="flex flex-col gap-1.5">
            <div className="flex items-center justify-between gap-2">
              <label htmlFor="email" className="font-label text-label-md text-on-surface">
                Institutional Email
              </label>
              {selectedRole === 'recruiter' && (
                <div className="flex items-center gap-2 font-label text-label-sm">
                  <button
                    type="button"
                    onClick={() => setEmail('talent@kinetixsystems.com')}
                    className="text-primary hover:underline"
                  >
                    Approved (Kinetix)
                  </button>
                  <span className="text-outline">•</span>
                  <button
                    type="button"
                    onClick={() => setEmail('hr@heliosrobotics.in')}
                    className="text-secondary hover:underline"
                  >
                    Pending (Helios)
                  </button>
                </div>
              )}
            </div>
            <input
              id="email"
              type="email"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              required
              className="w-full rounded-md border border-outline-variant bg-surface-container-lowest px-3.5 py-2.5 text-body-md text-on-surface focus:border-primary focus:ring-1 focus:ring-primary focus:outline-none"
            />
          </div>

          <div className="flex flex-col gap-1.5">
            <div className="flex items-center justify-between">
              <label htmlFor="password" className="font-label text-label-md text-on-surface">
                Password
              </label>
              <button
                type="button"
                onClick={() => setResetNotice(true)}
                className="font-label text-label-sm text-primary hover:underline"
              >
                Reset password
              </button>
            </div>
            <div className="relative">
              <input
                id="password"
                type={showPassword ? 'text' : 'password'}
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                required
                className="w-full rounded-md border border-outline-variant bg-surface-container-lowest px-3.5 py-2.5 pr-10 text-body-md text-on-surface focus:border-primary focus:ring-1 focus:ring-primary focus:outline-none"
              />
              <button
                type="button"
                aria-label="Toggle password visibility"
                onClick={() => setShowPassword((v) => !v)}
                className="absolute inset-y-0 right-3 flex items-center text-on-surface-variant hover:text-on-surface"
              >
                <span className="material-symbols-outlined text-[18px]" aria-hidden="true">
                  {showPassword ? 'visibility_off' : 'visibility'}
                </span>
              </button>
            </div>
          </div>

          {resetNotice && (
            <p className="text-body-sm text-primary bg-primary-container/40 rounded-md px-3 py-2">
              Password reset instructions are sent to your institutional email.
            </p>
          )}

          {authError && (
            <p role="alert" className="text-body-sm text-on-error-container bg-error-container rounded-md px-3 py-2">
              {authError}
            </p>
          )}

          <button
            type="submit"
            className="w-full inline-flex items-center justify-center gap-2 px-5 py-3 rounded-full bg-primary text-on-primary hover:opacity-95 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-primary transition-colors duration-state-change ease-state-change mt-2"
          >
            <span className="font-label text-label-lg">Sign In to Workspace</span>
          </button>
        </form>

        {/* Direct Quick Links */}
        <footer className="pt-4 border-t border-outline-variant/50 flex flex-col gap-2 text-center">
          <p className="font-body text-body-sm text-on-surface-variant">Direct portal links:</p>
          <div className="flex flex-wrap items-center justify-center gap-3">
            <button
              type="button"
              onClick={() => handleDirectJump('student', 'student-dashboard')}
              className="font-label text-label-sm text-primary hover:underline"
            >
              Student
            </button>
            <button
              type="button"
              onClick={() => handleDirectJump('officer', 'placement-dashboard')}
              className="font-label text-label-sm text-primary hover:underline"
            >
              Officer
            </button>
            <button
              type="button"
              onClick={() => handleDirectJump('recruiter', 'company-workspace')}
              className="font-label text-label-sm text-primary hover:underline"
            >
              Recruiter
            </button>
            <button
              type="button"
              onClick={() => handleDirectJump('admin', 'user-administration')}
              className="font-label text-label-sm text-primary hover:underline"
            >
              Admin
            </button>
          </div>
        </footer>
      </div>
    </main>
  );
};
