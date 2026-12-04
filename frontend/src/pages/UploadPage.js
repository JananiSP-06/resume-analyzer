import React, { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { parseResume, analyzeResume, saveVersion } from '../services/resumeService';
import { youtubeSearchUrl, courseSearchUrl } from '../utils/links';
import './UploadPage.css';

export default function UploadPage() {
  const navigate = useNavigate();
  const [file, setFile] = useState(null);
  const [jobDescription, setJobDescription] = useState('');
  const [versionName, setVersionName] = useState('');
  const [targetRole, setTargetRole] = useState('');
  const [result, setResult] = useState(null);
  const [error, setError] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [saving, setSaving] = useState(false);

  const hasJobDescription = jobDescription.trim().length > 0;

  const handleFileChange = (e) => {
    setResult(null);
    setError('');
    setFile(e.target.files[0] || null);
  };

  const handlePreview = async (e) => {
    e.preventDefault();
    if (!file) return;

    setError('');
    setSubmitting(true);
    setResult(null);

    try {
      if (hasJobDescription) {
        const data = await analyzeResume(file, jobDescription.trim());
        setResult(data); // { formatting, content, skillRecommendations }
      } else {
        const data = await parseResume(file);
        setResult({ formatting: data, content: null, skillRecommendations: [] });
      }
    } catch (err) {
      setError(err.response?.data?.message || 'Could not analyze this file');
    } finally {
      setSubmitting(false);
    }
  };

  const handleSave = async (e) => {
    e.preventDefault();
    if (!file || !hasJobDescription || !versionName.trim()) return;

    setError('');
    setSaving(true);
    try {
      const detail = await saveVersion(file, jobDescription.trim(), versionName.trim(), targetRole.trim());
      navigate(`/versions/${detail.id}`);
    } catch (err) {
      setError(err.response?.data?.message || 'Could not save this version');
      setSaving(false);
    }
  };

  const formatting = result?.formatting;
  const content = result?.content;
  const recommendations = result?.skillRecommendations || [];

  return (
    <div className="page-shell upload-page">
      <p><Link to="/dashboard">&larr; Back to dashboard</Link></p>
      <h1>Analyze a resume</h1>
      <p className="hint">
        PDF only, up to 10MB. Leave the job description blank for a quick
        formatting-only check, or paste one in to unlock keyword matching,
        skill-gap recommendations, and the option to save this as a tracked
        version.
      </p>

      <form onSubmit={handlePreview} className="card upload-form-full">
        <div className="field">
          <label>Resume (PDF)</label>
          <input type="file" accept="application/pdf" onChange={handleFileChange} />
        </div>

        <div className="field">
          <label>Job description (optional, but required to save a version)</label>
          <textarea
            className="jd-textarea"
            placeholder="Paste the job description here..."
            value={jobDescription}
            onChange={(e) => setJobDescription(e.target.value)}
            rows={6}
          />
        </div>

        <button type="submit" className="btn btn-primary" disabled={!file || submitting}>
          {submitting ? <span className="spinner" /> : null}
          {submitting ? 'Analyzing…' : hasJobDescription ? 'Preview analysis' : 'Check formatting'}
        </button>
      </form>

      {error && <p className="upload-error">{error}</p>}
      {(submitting || saving) && (
        <p className="hint">
          The AI analysis is a single request, but it can take up to a minute when Google's servers
          are busy. Please keep this tab open.
        </p>
      )}

      {result && hasJobDescription && !content?.aiUnavailable && (
        <form onSubmit={handleSave} className="card save-version-form">
          <span className="section-title">Save this as a tracked version</span>
          <p className="hint" style={{ margin: '0 0 12px' }}>
            Saving stores the PDF, the full score breakdown, and each missing
            skill as a checklist item you can track over time.
          </p>
          <div className="save-version-row">
            <div className="field">
              <label>Version name</label>
              <input
                type="text"
                placeholder='e.g. "Cisco SDE v2"'
                value={versionName}
                onChange={(e) => setVersionName(e.target.value)}
                required
              />
            </div>
            <div className="field">
              <label>Target role (optional)</label>
              <input
                type="text"
                placeholder="e.g. SDE, Data Analyst, PM"
                value={targetRole}
                onChange={(e) => setTargetRole(e.target.value)}
              />
            </div>
          </div>
          <button type="submit" className="btn btn-primary btn-block" disabled={saving || !versionName.trim()}>
            {saving ? <span className="spinner" /> : null}
            {saving ? 'Saving…' : 'Save version & view full report'}
          </button>
        </form>
      )}

      {formatting && (
        <div className="card result-card">
          <div className="score-row">
            <span className="score-value">{formatting.formattingScore}</span>
            <span className="score-max">/ {formatting.formattingMax} formatting</span>
          </div>

          <ul className="stat-list">
            <li>Pages: {formatting.pageCount}</li>
            <li>Word count: {formatting.wordCount}</li>
            <li>Distinct fonts: {formatting.distinctFontCount}</li>
            <li>Multi-column layout: {formatting.multiColumnDetected ? 'Yes' : 'No'}</li>
            <li>Embedded images: {formatting.embeddedImagesDetected ? 'Yes' : 'No'}</li>
            <li>
              Missing sections:{' '}
              {formatting.missingSections.length ? formatting.missingSections.join(', ') : 'None'}
            </li>
          </ul>

          {formatting.issues.length > 0 && (
            <div className="issues">
              <h3>Formatting issues</h3>
              <ul>
                {formatting.issues.map((issue, i) => (
                  <li key={i}>{issue}</li>
                ))}
              </ul>
            </div>
          )}
        </div>
      )}

      {content?.aiUnavailable && (
        <p className="ai-fallback-notice">
          The AI service is overloaded right now, so this is only a rough keyword estimate. Wait a minute and
          press "Preview analysis" again for the full result. Saving a version is disabled until then.
        </p>
      )}

      {content && (
        <div className="card result-card content-section">
          <div className="score-row">
            <span className="score-value">{content.keywordMatchPercent}%</span>
            <span className="score-max">keyword match</span>
          </div>

          <p className="overall-impression">{content.overallImpression}</p>

          {content.matchedKeywords?.length > 0 && (
            <div className="chip-group">
              <h3>Matched keywords</h3>
              <div className="chips">
                {content.matchedKeywords.map((kw) => (
                  <span className="chip chip-matched" key={kw}>{kw}</span>
                ))}
              </div>
            </div>
          )}

          {content.missingSkills?.length > 0 && (
            <div className="chip-group">
              <h3>Missing skills</h3>
              <div className="chips">
                {content.missingSkills.map((kw) => (
                  <span className="chip chip-missing" key={kw}>{kw}</span>
                ))}
              </div>
            </div>
          )}

          {content.weakBullets?.length > 0 && (
            <div className="weak-bullets">
              <h3>Bullet points worth strengthening</h3>
              {content.weakBullets.map((b, i) => (
                <div className="weak-bullet" key={i}>
                  <p className="original">"{b.original}"</p>
                  <p className="reason">{b.reason}</p>
                  <p className="suggestion">→ {b.suggestion}</p>
                </div>
              ))}
            </div>
          )}
        </div>
      )}

      {recommendations.length > 0 && (
        <div className="card result-card">
          <h3>Close the gap</h3>
          <div className="recommendation-list">
            {recommendations.map((rec) => (
              <div className="recommendation-card" key={rec.skill}>
                <h4>{rec.skill}</h4>
                <p className="rec-time">{rec.estimatedLearningTime}</p>
                <p>{rec.miniProjectIdea}</p>
                <div className="rec-links">
                  <a href={youtubeSearchUrl(rec.youtubeSearchQuery)} target="_blank" rel="noreferrer">
                    Watch on YouTube
                  </a>
                  <a href={courseSearchUrl(rec.courseSuggestion)} target="_blank" rel="noreferrer">
                    {rec.courseSuggestion}
                  </a>
                </div>
              </div>
            ))}
          </div>
        </div>
      )}
    </div>
  );
}