import React, { useState } from 'react';
import { usePlacement } from '../context/PlacementContext';

export const ResumeManagerScreen: React.FC = () => {
  const { resume, student, replaceResume } = usePlacement();

  const [feedback, setFeedback] = useState<{ ok: boolean; message: string } | null>(null);
  const [previewOpen, setPreviewOpen] = useState(false);
  const [isDragging, setIsDragging] = useState(false);

  const handleFile = (file?: File | null) => {
    if (!file) return;
    const result = replaceResume(file);
    setFeedback(result);
  };

  return (
    <main className="flex-1 w-full max-w-5xl mx-auto px-4 sm:px-8 pt-6 sm:pt-8 pb-24 flex flex-col gap-8">
      <header>
        <p className="font-label text-label-md text-primary uppercase tracking-wider mb-1">
          Document Vault
        </p>
        <h1 className="font-headline text-display-lg-mobile lg:text-headline-lg text-on-surface">
          Resume Manager
        </h1>
        <p className="font-body text-body-md text-on-surface-variant mt-1">
          Your active resume is attached automatically to every new application. PDF only, maximum 2 MB.
        </p>
      </header>

      {/* Active Resume Card */}
      <section className="bg-surface-container-lowest border border-outline-variant/60 rounded-lg p-6 shadow-sm flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div className="flex items-center gap-4 min-w-0">
          <div className="w-12 h-12 rounded-md bg-primary-container text-on-primary-container flex items-center justify-center shrink-0">
            <span className="material-symbols-outlined text-[24px]" aria-hidden="true">
              picture_as_pdf
            </span>
          </div>
          <div className="min-w-0">
            <h2 className="font-title text-title-md text-on-surface truncate">
              {resume.fileName}
            </h2>
            <p className="font-body text-body-sm text-on-surface-variant mt-0.5">
              {resume.sizeLabel} • Uploaded {resume.uploadedAt} • Active for all applications
            </p>
          </div>
        </div>
        <div className="flex items-center gap-3 shrink-0">
          <button
            type="button"
            onClick={() => setPreviewOpen(true)}
            className="inline-flex items-center justify-center px-4 py-2 rounded-full bg-surface-container-low text-on-surface border border-outline-variant hover:bg-surface-container font-label text-label-md whitespace-nowrap"
          >
            Preview PDF
          </button>
          <label className="inline-flex items-center justify-center gap-2 px-5 py-2 rounded-full bg-primary text-on-primary hover:opacity-95 cursor-pointer font-label text-label-lg whitespace-nowrap">
            <span className="material-symbols-outlined text-[18px]" aria-hidden="true">
              upload_file
            </span>
            <span>Replace Resume</span>
            <input
              type="file"
              accept=".pdf,application/pdf"
              className="hidden"
              onChange={(e) => {
                handleFile(e.target.files?.[0]);
                e.target.value = '';
              }}
            />
          </label>
        </div>
      </section>

      {/* Upload Dropzone */}
      <section
        onDragOver={(e) => {
          e.preventDefault();
          setIsDragging(true);
        }}
        onDragLeave={() => setIsDragging(false)}
        onDrop={(e) => {
          e.preventDefault();
          setIsDragging(false);
          handleFile(e.dataTransfer.files?.[0]);
        }}
        className={`border border-dashed rounded-lg p-10 flex flex-col items-center text-center gap-3 transition-colors ${
          isDragging
            ? 'bg-primary-container/30 border-primary'
            : 'bg-surface-container-low border-outline-variant'
        }`}
      >
        <span className="material-symbols-outlined text-[36px] text-primary" aria-hidden="true">
          cloud_upload
        </span>
        <h3 className="font-title text-title-md text-on-surface">Upload a new resume version</h3>
        <p className="font-body text-body-sm text-on-surface-variant max-w-md">
          Accepted format: PDF (.pdf) up to 2 MB. Replacing your resume updates future applications; submitted applications keep their original snapshot.
        </p>

        <label className="mt-1 inline-flex items-center gap-2 px-4 py-2 rounded-full bg-surface-container-lowest border border-outline-variant text-on-surface hover:bg-surface-container cursor-pointer font-label text-label-md">
          <span>Choose PDF File</span>
          <input
            type="file"
            accept=".pdf,application/pdf"
            className="hidden"
            onChange={(e) => {
              handleFile(e.target.files?.[0]);
              e.target.value = '';
            }}
          />
        </label>

        {feedback && (
          <p
            role={feedback.ok ? 'status' : 'alert'}
            className={`text-label-md font-label mt-2 ${
              feedback.ok ? 'text-primary' : 'text-error'
            }`}
          >
            {feedback.message}
          </p>
        )}
      </section>

      {/* PDF Preview Modal */}
      {previewOpen && (
        <div
          role="dialog"
          aria-modal="true"
          aria-label="Resume preview"
          className="fixed inset-0 z-50 bg-inverse-surface/60 flex items-center justify-center p-4"
        >
          <div className="bg-surface-container-lowest border border-outline-variant rounded-lg shadow-xl w-full max-w-3xl max-h-[85vh] flex flex-col overflow-hidden">
            <header className="px-6 py-4 border-b border-outline-variant/60 flex items-center justify-between gap-4">
              <div className="min-w-0">
                <h2 className="font-title text-title-md text-on-surface truncate">
                  {resume.fileName}
                </h2>
                <p className="font-body text-body-sm text-on-surface-variant">
                  {resume.sizeLabel} • Uploaded {resume.uploadedAt}
                </p>
              </div>
              <button
                type="button"
                onClick={() => setPreviewOpen(false)}
                className="inline-flex items-center justify-center w-9 h-9 rounded-full bg-surface-container-low text-on-surface hover:bg-surface-container"
                aria-label="Close preview"
              >
                <span className="material-symbols-outlined text-[20px]" aria-hidden="true">
                  close
                </span>
              </button>
            </header>

            <div className="flex-1 overflow-y-auto p-6 bg-surface-container-low">
              {resume.previewUrl ? (
                <iframe
                  title={resume.fileName}
                  src={resume.previewUrl}
                  className="w-full h-[60vh] rounded-md border border-outline-variant bg-white"
                />
              ) : (
                <div className="bg-surface-container-lowest border border-outline-variant/60 rounded-md p-8 max-w-xl mx-auto shadow-sm flex flex-col gap-5">
                  <div className="border-b border-outline-variant/60 pb-4">
                    <h3 className="font-headline text-headline-md text-on-surface">
                      {student.fullName}
                    </h3>
                    <p className="font-body text-body-sm text-on-surface-variant mt-1">
                      {student.rollNo} • {student.email} • {student.phone}
                    </p>
                  </div>
                  <div>
                    <h4 className="font-label text-label-md text-primary uppercase tracking-wider">
                      Academic Summary
                    </h4>
                    <p className="font-body text-body-md text-on-surface mt-1">
                      {student.branchFull} — Class of {student.graduationYear} • CGPA{' '}
                      <span className="font-mono tabular-nums">{student.cgpa.toFixed(2)}</span>
                    </p>
                  </div>
                  <div>
                    <h4 className="font-label text-label-md text-primary uppercase tracking-wider">
                      Verified Technical Skills
                    </h4>
                    <p className="font-body text-body-md text-on-surface mt-1">
                      {student.skills.join(' • ')}
                    </p>
                  </div>
                  <p className="font-body text-body-sm text-on-surface-variant pt-4 border-t border-outline-variant/40">
                    Document snapshot verified for campus placement applications. Upload a new PDF anytime to replace this version.
                  </p>
                </div>
              )}
            </div>
          </div>
        </div>
      )}
    </main>
  );
};
