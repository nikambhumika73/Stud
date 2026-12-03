import React, { useState } from 'react';
import { usePlacement } from '../context/PlacementContext';

export const StudentProfileScreen: React.FC = () => {
  const { student, institutionSettings, updateStudentProfile } = usePlacement();

  const canEditAcademics = !institutionSettings.lockVerifiedAcademics && !student.verified;

  const [fullName, setFullName] = useState(student.fullName);
  const [email, setEmail] = useState(student.email);
  const [phone, setPhone] = useState(student.phone);
  const [cgpaDraft, setCgpaDraft] = useState(student.cgpa.toFixed(2));
  const [backlogsDraft, setBacklogsDraft] = useState(String(student.activeBacklogs));
  const [branchDraft, setBranchDraft] = useState(student.branch);
  const [skills, setSkills] = useState<string[]>(student.skills);
  const [newSkill, setNewSkill] = useState('');
  const [saveStatus, setSaveStatus] = useState(false);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);

  const handleAddSkill = () => {
    const trimmed = newSkill.trim();
    if (!trimmed) return;
    if (skills.some((s) => s.toLowerCase() === trimmed.toLowerCase())) {
      setNewSkill('');
      return;
    }
    const updated = [...skills, trimmed];
    setSkills(updated);
    setNewSkill('');
    updateStudentProfile({ skills: updated });
  };

  const handleRemoveSkill = (skillToRemove: string) => {
    const updated = skills.filter((s) => s !== skillToRemove);
    setSkills(updated);
    updateStudentProfile({ skills: updated });
  };

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    setErrorMsg(null);
    if (!fullName.trim() || !email.trim() || !phone.trim()) {
      setErrorMsg('Full Name, College Email, and Phone Number are required.');
      return;
    }

    if (canEditAcademics) {
      const parsedCgpa = Number(cgpaDraft);
      const parsedBacklogs = Number(backlogsDraft);
      if (Number.isNaN(parsedCgpa) || parsedCgpa < 0 || parsedCgpa > 10) {
        setErrorMsg('CGPA must be within valid institutional range (0.00 to 10.00).');
        return;
      }
      if (!Number.isInteger(parsedBacklogs) || parsedBacklogs < 0) {
        setErrorMsg('Active backlogs must be 0 or a positive whole number.');
        return;
      }
      updateStudentProfile({
        fullName: fullName.trim(),
        email: email.trim(),
        phone: phone.trim(),
        skills,
        cgpa: parsedCgpa,
        activeBacklogs: parsedBacklogs,
        branch: branchDraft,
      });
    } else {
      updateStudentProfile({
        fullName: fullName.trim(),
        email: email.trim(),
        phone: phone.trim(),
        skills,
      });
    }

    setSaveStatus(true);
    window.setTimeout(() => setSaveStatus(false), 2600);
  };

  return (
    <main className="flex-1 w-full max-w-5xl mx-auto px-4 sm:px-8 pt-6 sm:pt-8 pb-24 flex flex-col gap-8">
      <header className="flex flex-col sm:flex-row sm:items-end justify-between gap-4">
        <div>
          <p className="font-label text-label-md text-primary uppercase tracking-wider mb-1">
            Student Record
          </p>
          <h1 className="font-headline text-display-lg-mobile lg:text-headline-lg text-on-surface">
            My Profile
          </h1>
          <p className="font-body text-body-md text-on-surface-variant mt-1">
            Verified academic fields are locked by the Placement Office; personal contact and skills can be updated anytime.
          </p>
        </div>
        <span
          role="status"
          className={`inline-flex items-center gap-1.5 px-3 py-1.5 rounded-full shrink-0 ${
            student.verified
              ? 'bg-success-container text-on-success-container'
              : 'bg-warning-container text-on-warning-container'
          }`}
        >
          <span className="material-symbols-outlined text-[16px]" aria-hidden="true">
            {student.verified ? 'verified' : 'pending'}
          </span>
          <span className="font-label text-label-md">
            {student.verified ? 'Academic Record Verified' : 'Pending Verification'}
          </span>
        </span>
      </header>

      {/* Academic Details (Locked/Verified or Editable if Policy Allows) */}
      <section className="bg-surface-container-lowest border border-outline-variant/60 rounded-lg p-6 shadow-sm flex flex-col gap-5">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <h2 className="font-headline text-title-lg text-on-surface">Academic Details</h2>
          <span className="font-label text-label-sm text-on-surface-variant flex items-center gap-1">
            <span className="material-symbols-outlined text-[16px]" aria-hidden="true">
              {canEditAcademics ? 'edit' : 'lock'}
            </span>
            {canEditAcademics
              ? 'Unverified draft editable under institution policy'
              : `Verified by Placement Officer (${student.verifiedBy})`}
          </span>
        </div>

        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
          <div className="bg-surface-container-low rounded-md p-4">
            <span className="block font-label text-label-sm text-on-surface-variant">
              University ID
            </span>
            <span className="font-mono text-mono-md text-on-surface tabular-nums mt-1 block">
              {student.rollNo}
            </span>
          </div>
          <div className="bg-surface-container-low rounded-md p-4">
            <label htmlFor="profile-cgpa" className="block font-label text-label-sm text-on-surface-variant">
              CGPA
            </label>
            {canEditAcademics ? (
              <input
                id="profile-cgpa"
                type="number"
                step="0.01"
                value={cgpaDraft}
                onChange={(e) => setCgpaDraft(e.target.value)}
                className="w-full mt-1 rounded-md border border-outline-variant bg-surface-container-lowest px-2.5 py-1 font-mono text-mono-md text-on-surface"
              />
            ) : (
              <span className="font-mono text-mono-md text-on-surface tabular-nums mt-1 block">
                {student.cgpa.toFixed(2)} / 10.0
              </span>
            )}
          </div>
          <div className="bg-surface-container-low rounded-md p-4">
            <label htmlFor="profile-branch" className="block font-label text-label-sm text-on-surface-variant">
              Department / Branch
            </label>
            {canEditAcademics ? (
              <select
                id="profile-branch"
                value={branchDraft}
                onChange={(e) => setBranchDraft(e.target.value)}
                className="w-full mt-1 rounded-md border border-outline-variant bg-surface-container-lowest px-2.5 py-1 text-body-md text-on-surface"
              >
                <option value="CSE">CSE</option>
                <option value="ISE">ISE</option>
                <option value="ECE">ECE</option>
                <option value="EEE">EEE</option>
              </select>
            ) : (
              <span className="font-title text-title-md text-on-surface mt-1 block">
                B.Tech {student.branch}
              </span>
            )}
          </div>
          <div className="bg-surface-container-low rounded-md p-4">
            <label htmlFor="profile-backlogs" className="block font-label text-label-sm text-on-surface-variant">
              Active Backlogs
            </label>
            {canEditAcademics ? (
              <input
                id="profile-backlogs"
                type="number"
                value={backlogsDraft}
                onChange={(e) => setBacklogsDraft(e.target.value)}
                className="w-full mt-1 rounded-md border border-outline-variant bg-surface-container-lowest px-2.5 py-1 font-mono text-mono-md text-on-surface"
              />
            ) : (
              <span className="font-mono text-mono-md text-on-surface tabular-nums mt-1 block">
                {student.activeBacklogs}
              </span>
            )}
          </div>
        </div>
      </section>

      {/* Personal Details Form */}
      <form
        onSubmit={handleSubmit}
        className="bg-surface-container-lowest border border-outline-variant/60 rounded-lg p-6 shadow-sm flex flex-col gap-5"
      >
        <h2 className="font-headline text-title-lg text-on-surface">
          Personal &amp; Contact Information
        </h2>

        {errorMsg && (
          <p role="alert" className="text-body-sm text-on-error-container bg-error-container rounded-md px-3.5 py-2">
            {errorMsg}
          </p>
        )}

        <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
          <div className="flex flex-col gap-1.5">
            <label htmlFor="full-name" className="font-label text-label-md text-on-surface">
              Full Name
            </label>
            <input
              id="full-name"
              type="text"
              value={fullName}
              onChange={(e) => setFullName(e.target.value)}
              required
              className="rounded-md border border-outline-variant bg-surface-container-lowest px-3.5 py-2 text-body-md text-on-surface focus:border-primary focus:ring-1 focus:ring-primary focus:outline-none"
            />
          </div>

          <div className="flex flex-col gap-1.5">
            <label htmlFor="stu-email" className="font-label text-label-md text-on-surface">
              College Email
            </label>
            <input
              id="stu-email"
              type="email"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              required
              className="rounded-md border border-outline-variant bg-surface-container-lowest px-3.5 py-2 text-body-md text-on-surface focus:border-primary focus:ring-1 focus:ring-primary focus:outline-none"
            />
          </div>

          <div className="flex flex-col gap-1.5">
            <label htmlFor="phone" className="font-label text-label-md text-on-surface">
              Phone Number
            </label>
            <input
              id="phone"
              type="tel"
              value={phone}
              onChange={(e) => setPhone(e.target.value)}
              required
              className="rounded-md border border-outline-variant bg-surface-container-lowest px-3.5 py-2 text-body-md text-on-surface focus:border-primary focus:ring-1 focus:ring-primary focus:outline-none"
            />
          </div>

          <div className="flex flex-col gap-1.5">
            <label htmlFor="grad-year" className="font-label text-label-md text-on-surface">
              Graduation Year
            </label>
            <input
              id="grad-year"
              type="text"
              value={student.graduationYear}
              readOnly
              className="rounded-md border border-outline-variant/60 bg-surface-container-low px-3.5 py-2 text-body-md text-on-surface-variant"
            />
          </div>
        </div>

        {/* Skills & Certifications */}
        <div className="flex flex-col gap-3 pt-2">
          <span className="font-label text-label-md text-on-surface">
            Skills &amp; Certifications
          </span>
          <div className="flex flex-wrap items-center gap-2">
            {skills.map((skill) => (
              <span
                key={skill}
                className="inline-flex items-center gap-1.5 px-3.5 py-1.5 rounded-full bg-surface-container-low text-on-surface font-label text-label-md"
              >
                <span>{skill}</span>
                <button
                  type="button"
                  aria-label={`Remove ${skill}`}
                  onClick={() => handleRemoveSkill(skill)}
                  className="text-on-surface-variant hover:text-error inline-flex items-center"
                >
                  <span className="material-symbols-outlined text-[15px]" aria-hidden="true">
                    close
                  </span>
                </button>
              </span>
            ))}
          </div>

          <div className="flex items-center gap-2 max-w-md mt-1">
            <input
              type="text"
              value={newSkill}
              onChange={(e) => setNewSkill(e.target.value)}
              onKeyDown={(e) => {
                if (e.key === 'Enter') {
                  e.preventDefault();
                  handleAddSkill();
                }
              }}
              placeholder="Add skill or certification..."
              className="flex-1 rounded-md border border-outline-variant bg-surface-container-lowest px-3.5 py-2 text-body-sm text-on-surface focus:border-primary focus:ring-1 focus:ring-primary focus:outline-none"
            />
            <button
              type="button"
              onClick={handleAddSkill}
              className="px-4 py-2 rounded-full bg-surface-container-low border border-outline-variant text-on-surface hover:bg-surface-container font-label text-label-md whitespace-nowrap"
            >
              Add Skill
            </button>
          </div>
        </div>

        <div className="flex items-center justify-end gap-3 pt-3 border-t border-outline-variant/40">
          {saveStatus && (
            <span className="text-label-md text-primary font-label">Changes saved</span>
          )}
          <button
            type="submit"
            className="inline-flex items-center justify-center px-5 py-2.5 rounded-full bg-primary text-on-primary hover:opacity-95 transition-colors duration-state-change ease-state-change"
          >
            <span className="font-label text-label-lg">Save Profile Changes</span>
          </button>
        </div>
      </form>
    </main>
  );
};
