import React, { useEffect, useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { compareVersions } from '../services/resumeService';
import './ComparePage.css';

function formatDate(iso) {
  if (!iso) return '';
  return new Date(iso).toLocaleDateString(undefined, { month: 'short', day: 'numeric', year: 'numeric' });
}

function deltaClass(delta) {
  if (delta > 0) return 'delta-up';
  if (delta < 0) return 'delta-down';
  return 'delta-flat';
}

function deltaText(delta) {
  if (delta > 0) return `+${delta}`;
  return `${delta}`; // negatives already carry "-", zero shows "0"
}

function VersionCard({ role, version }) {
  const percent = version.finalMax ? Math.round((version.finalScore / version.finalMax) * 100) : 0;
  return (
    <div className="card cmp-version">
      <span className="section-title">{role}</span>
      <h3>{version.versionName}</h3>
      <p className="cmp-meta">
        {version.targetRole ? `${version.targetRole} · ` : ''}
        {formatDate(version.createdAt)}
      </p>
      <div className="cmp-score">
        {version.finalScore}
        <span className="cmp-score-max"> / {version.finalMax} ({percent}%)</span>
      </div>
    </div>
  );
}

function MetricRow({ metric }) {
  const base = metric.max ? Math.round((metric.baselineScore / metric.max) * 100) : 0;
  const upd = metric.max ? Math.round((metric.updatedScore / metric.max) * 100) : 0;
  return (
    <div className="cmp-metric">
      <div className="cmp-metric-head">
        <span className="cmp-metric-label">{metric.label}</span>
        <span className="cmp-metric-values">
          {metric.baselineScore} → {metric.updatedScore} / {metric.max}
        </span>
        <span className={`cmp-delta ${deltaClass(metric.delta)}`}>{deltaText(metric.delta)}</span>
      </div>
      <div className="cmp-track" title="Baseline">
        <div className="cmp-fill cmp-fill-base" style={{ width: `${base}%` }} />
      </div>
      <div className="cmp-track" title="Updated">
        <div className="cmp-fill cmp-fill-upd" style={{ width: `${upd}%` }} />
      </div>
    </div>
  );
}

function ChipGroup({ title, items, variant }) {
  return (
    <div className="cmp-chip-group">
      <span className="cmp-chip-title">
        {title} <span className="cmp-chip-count">({items.length})</span>
      </span>
      {items.length === 0 ? (
        <p className="cmp-none">None</p>
      ) : (
        <div className="cmp-chips">
          {items.map((item) => (
            <span className={`cmp-chip cmp-chip-${variant}`} key={item}>{item}</span>
          ))}
        </div>
      )}
    </div>
  );
}

export default function ComparePage() {
  const [params] = useSearchParams();
  const a = params.get('a');
  const b = params.get('b');
  const [result, setResult] = useState(null);
  const [error, setError] = useState('');

  useEffect(() => {
    if (!a || !b) {
      setError('Pick two versions on the dashboard to compare.');
      return;
    }
    setResult(null);
    setError('');
    compareVersions(a, b)
      .then(setResult)
      .catch((err) => setError(err.response?.data?.message || 'Could not compare these versions'));
  }, [a, b]);

  if (error) {
    return (
      <div className="page-shell">
        <p><Link to="/dashboard">&larr; Back to dashboard</Link></p>
        <div className="card dash-error">{error}</div>
      </div>
    );
  }

  if (!result) {
    return <div className="page-loading">Comparing versions…</div>;
  }

  const overall = result.metrics[0];
  const { skillGapProgress: gaps } = result;

  return (
    <div className="page-shell compare-page">
      <p><Link to="/dashboard">&larr; Back to dashboard</Link></p>

      <div className="cmp-header">
        <h1>Version comparison</h1>
        <span className={`cmp-delta cmp-delta-big ${deltaClass(overall.delta)}`}>
          {deltaText(overall.delta)} points overall
        </span>
      </div>

      {!result.sameTargetRole && (
        <div className="card cmp-note">
          These versions target different roles, so keyword changes may reflect a different job
          description rather than a change to your resume.
        </div>
      )}

      <div className="cmp-versions">
        <VersionCard role="Baseline" version={result.baseline} />
        <VersionCard role="Updated" version={result.updated} />
      </div>

      <div className="card cmp-block">
        <span className="section-title">Score breakdown</span>
        <p className="cmp-legend">
          <span className="cmp-swatch cmp-fill-base" /> Baseline
          <span className="cmp-swatch cmp-fill-upd" /> Updated
        </p>
        {result.metrics.map((m) => (
          <MetricRow metric={m} key={m.label} />
        ))}
      </div>

      <div className="card cmp-block">
        <span className="section-title">Matched keywords</span>
        <ChipGroup title="Gained" items={result.matchedKeywords.added} variant="added" />
        <ChipGroup title="Lost" items={result.matchedKeywords.removed} variant="removed" />
        <ChipGroup title="Unchanged" items={result.matchedKeywords.unchanged} variant="same" />
      </div>

      <div className="card cmp-block">
        <span className="section-title">Missing skills</span>
        <ChipGroup title="Newly missing" items={result.missingSkills.added} variant="removed" />
        <ChipGroup title="No longer missing" items={result.missingSkills.removed} variant="added" />
        <ChipGroup title="Still missing" items={result.missingSkills.unchanged} variant="same" />
      </div>

      <div className="card cmp-block">
        <span className="section-title">Skill gap checklist</span>
        <p className="cmp-gap-line">
          Baseline: {gaps.baselineResolved}/{gaps.baselineTotal} resolved
          &nbsp;·&nbsp;
          Updated: {gaps.updatedResolved}/{gaps.updatedTotal} resolved
        </p>
      </div>
    </div>
  );
}
