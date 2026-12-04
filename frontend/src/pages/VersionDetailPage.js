import React, { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { getVersion, setSkillGapResolved, downloadRoadmapPdf } from '../services/resumeService';
import { youtubeSearchUrl, courseSearchUrl } from '../utils/links';
import './VersionDetailPage.css';

function ScoreBar({ label, score, max }) {
  const percent = max ? Math.round((score / max) * 100) : 0;
  return (
    <div className="score-bar-row">
      <div className="score-bar-label">
        <span>{label}</span>
        <span>{score}/{max}</span>
      </div>
      <div className="score-bar-track">
        <div className="score-bar-fill" style={{ width: `${percent}%` }} />
      </div>
    </div>
  );
}

export default function VersionDetailPage() {
  const { id } = useParams();
  const [version, setVersion] = useState(null);
  const [error, setError] = useState('');
  const [togglingId, setTogglingId] = useState(null);
  const [downloading, setDownloading] = useState(false);
  const [downloadError, setDownloadError] = useState('');

  useEffect(() => {
    getVersion(id)
      .then(setVersion)
      .catch((err) => setError(err.response?.data?.message || 'Could not load this resume version'));
  }, [id]);

  const handleToggle = async (gap) => {
    setTogglingId(gap.id);
    try {
      const updated = await setSkillGapResolved(gap.id, !gap.resolved);
      setVersion((prev) => ({
        ...prev,
        skillGaps: prev.skillGaps.map((g) => (g.id === updated.id ? updated : g)),
      }));
    } catch {
      // silently ignore — UI simply won't reflect the toggle
    } finally {
      setTogglingId(null);
    }
  };

  const handleDownloadRoadmap = async () => {
    setDownloading(true);
    setDownloadError('');
    try {
      const blob = await downloadRoadmapPdf(id);
      const url = window.URL.createObjectURL(blob);
      const link = document.createElement('a');
      const safeName = (version.versionName || 'roadmap').replace(/[^A-Za-z0-9._-]+/g, '_');
      link.href = url;
      link.download = `${safeName}-roadmap.pdf`;
      document.body.appendChild(link);
      link.click();
      link.remove();
      window.URL.revokeObjectURL(url);
    } catch {
      setDownloadError('Could not download the roadmap. Please try again.');
    } finally {
      setDownloading(false);
    }
  };

  if (error) {
    return (
      <div className="page-shell">
        <p><Link to="/dashboard">&larr; Back to dashboard</Link></p>
        <div className="card dash-error">{error}</div>
      </div>
    );
  }

  if (!version) {
    return <div className="page-loading">Loading report…</div>;
  }

  const finalPercent = version.finalMax ? Math.round((version.finalScore / version.finalMax) * 100) : 0;
  const gaps = version.skillGaps || [];
  const resolvedCount = gaps.filter((g) => g.resolved).length;

  return (
    <div className="page-shell version-detail">
      <p><Link to="/dashboard">&larr; Back to dashboard</Link></p>

      <div className="vd-header">
        <div>
          <h1>{version.versionName}</h1>
          <p className="vd-meta">
            {version.targetRole ? `${version.targetRole} · ` : ''}
            {version.originalFilename}
          </p>
        </div>
        <div className="vd-final-score">
          <span className="vd-final-value">{finalPercent}%</span>
          <span className="vd-final-label">{version.finalScore} / {version.finalMax}</span>
        </div>
      </div>

      <div className="card vd-breakdown">
        <span className="section-title">Score breakdown</span>
        <ScoreBar label="Formatting" score={version.formattingScore} max={version.formattingMax} />
        <ScoreBar label="Keyword match" score={version.keywordMatchScore} max={version.keywordMatchMax} />
        <ScoreBar label="Content quality" score={version.contentQualityScore} max={version.contentQualityMax} />
      </div>

      <div className="vd-grid">
        <div className="card">
          <span className="section-title">Formatting</span>
          <ul className="vd-stat-list">
            <li>Pages: {version.pageCount}</li>
            <li>Word count: {version.wordCount}</li>
            <li>Multi-column layout: {version.multiColumnDetected ? 'Yes' : 'No'}</li>
            <li>Embedded images: {version.embeddedImagesDetected ? 'Yes' : 'No'}</li>
            <li>
              Missing sections:{' '}
              {version.missingSections?.length ? version.missingSections.join(', ') : 'None'}
            </li>
          </ul>
          {version.formattingIssues?.length > 0 && (
            <>
              <span className="section-title" style={{ marginTop: 16 }}>Issues</span>
              <ul className="vd-issue-list">
                {version.formattingIssues.map((issue, i) => (
                  <li key={i}>{issue}</li>
                ))}
              </ul>
            </>
          )}
        </div>

        <div className="card">
          <span className="section-title">Content</span>
          <p className="overall-impression">{version.overallImpression}</p>

          {version.matchedKeywords?.length > 0 && (
            <>
              <span className="section-title" style={{ marginTop: 12 }}>Matched keywords</span>
              <div className="chips">
                {version.matchedKeywords.map((kw) => (
                  <span className="chip chip-matched" key={kw}>{kw}</span>
                ))}
              </div>
            </>
          )}
        </div>
      </div>

      {version.weakBullets?.length > 0 && (
        <div className="card vd-block">
          <span className="section-title">Bullet points worth strengthening</span>
          {version.weakBullets.map((b, i) => (
            <div className="weak-bullet" key={i}>
              <p className="original">"{b.original}"</p>
              <p className="reason">{b.reason}</p>
              <p className="suggestion">→ {b.suggestion}</p>
            </div>
          ))}
        </div>
      )}

      {gaps.length > 0 && (
        <div className="card vd-block">
          <div className="vd-gap-header">
            <span className="section-title" style={{ margin: 0 }}>
              Skill gap checklist
            </span>
            <span className="badge badge-neutral">{resolvedCount}/{gaps.length} resolved</span>
          </div>

          <div className="vd-roadmap-actions">
            <button
              type="button"
              className="btn btn-secondary"
              onClick={handleDownloadRoadmap}
              disabled={downloading}
            >
              {downloading ? 'Preparing PDF…' : 'Download roadmap (PDF)'}
            </button>
            {downloadError && <span className="vd-roadmap-error">{downloadError}</span>}
          </div>

          <div className="gap-list">
            {gaps.map((gap) => (
              <div className={`gap-item ${gap.resolved ? 'gap-item-resolved' : ''}`} key={gap.id}>
                <label className="gap-checkbox">
                  <input
                    type="checkbox"
                    checked={gap.resolved}
                    disabled={togglingId === gap.id}
                    onChange={() => handleToggle(gap)}
                  />
                  <span className="gap-skill">{gap.skill}</span>
                </label>
                <p className="rec-time">{gap.estimatedLearningTime}</p>
                <p className="gap-project">{gap.miniProjectIdea}</p>
                <div className="rec-links">
                  <a href={youtubeSearchUrl(gap.youtubeSearchQuery)} target="_blank" rel="noreferrer">
                    Watch on YouTube
                  </a>
                  <a href={courseSearchUrl(gap.courseSuggestion)} target="_blank" rel="noreferrer">
                    {gap.courseSuggestion}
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