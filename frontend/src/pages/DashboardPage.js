import React, { useEffect, useMemo, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import {
  ResponsiveContainer,
  LineChart,
  Line,
  XAxis,
  YAxis,
  CartesianGrid,
  Tooltip,
} from 'recharts';
import { useAuth } from '../context/AuthContext';
import { listVersions } from '../services/resumeService';
import './DashboardPage.css';
import './ComparePage.css';

function scoreBadgeClass(percent) {
  if (percent >= 75) return 'badge-success';
  if (percent >= 50) return 'badge-warning';
  return 'badge-danger';
}

function formatDate(iso) {
  if (!iso) return '';
  return new Date(iso).toLocaleDateString(undefined, {
    month: 'short',
    day: 'numeric',
    year: 'numeric',
  });
}

export default function DashboardPage() {
  const { user } = useAuth();
  const [versions, setVersions] = useState(null);
  const [error, setError] = useState('');
  const navigate = useNavigate();
  const [baselineId, setBaselineId] = useState('');
  const [updatedId, setUpdatedId] = useState('');

  useEffect(() => {
    listVersions()
      .then((list) => {
        setVersions(list);
        if (list.length >= 2) {
          setUpdatedId(list[0].id);
          setBaselineId(list[1].id);
        }
      })
      .catch((err) => setError(err.response?.data?.message || 'Could not load your resume versions'));
  }, []);

  const chartData = useMemo(() => {
    if (!versions) return [];
    return [...versions]
      .sort((a, b) => new Date(a.createdAt) - new Date(b.createdAt))
      .map((v) => ({
        name: v.versionName,
        date: formatDate(v.createdAt),
        score: v.finalMax ? Math.round((v.finalScore / v.finalMax) * 100) : 0,
      }));
  }, [versions]);

  const latest = versions && versions.length > 0 ? versions[0] : null;

  return (
    <div className="page-shell">
      <div className="dash-header">
        <div>
          <h1>Welcome back, {user?.fullName || user?.email}</h1>
          <p className="dash-sub">
            Track how your resume score improves across every version and role you tailor it for.
          </p>
        </div>
        <Link to="/upload" className="btn btn-primary">+ New analysis</Link>
      </div>

      {error && <div className="card dash-error">{error}</div>}

      {!versions && !error && <div className="page-loading">Loading your resume history…</div>}

      {versions && versions.length === 0 && (
        <div className="card empty-state">
          <h3>No resume versions yet</h3>
          <p>Upload a resume and a job description to get your first ATS score.</p>
          <Link to="/upload" className="btn btn-primary">Analyze your resume</Link>
        </div>
      )}

      {versions && versions.length > 0 && (
        <>
          <div className="dash-stats">
            <div className="card stat-card">
              <span className="section-title">Latest score</span>
              <div className="stat-value">
                {latest.finalScore}
                <span className="stat-max">/ {latest.finalMax}</span>
              </div>
              <span className="stat-label">{latest.versionName}</span>
            </div>
            <div className="card stat-card">
              <span className="section-title">Versions tracked</span>
              <div className="stat-value">{versions.length}</div>
              <span className="stat-label">across all target roles</span>
            </div>
          </div>

          {chartData.length > 1 && (
            <div className="card chart-card">
              <span className="section-title">Score trend</span>
              <ResponsiveContainer width="100%" height={220}>
                <LineChart data={chartData} margin={{ top: 8, right: 16, left: -16, bottom: 0 }}>
                  <CartesianGrid strokeDasharray="3 3" stroke="var(--color-border)" />
                  <XAxis dataKey="date" tick={{ fontSize: 12 }} stroke="var(--color-text-faint)" />
                  <YAxis domain={[0, 100]} tick={{ fontSize: 12 }} stroke="var(--color-text-faint)" />
                  <Tooltip
                    formatter={(value) => [`${value}%`, 'Score']}
                    contentStyle={{ borderRadius: 8, border: '1px solid var(--color-border)' }}
                  />
                  <Line
                    type="monotone"
                    dataKey="score"
                    stroke="var(--color-primary)"
                    strokeWidth={2.5}
                    dot={{ r: 4 }}
                    activeDot={{ r: 6 }}
                  />
                </LineChart>
              </ResponsiveContainer>
            </div>
          )}


          {versions.length >= 2 && (
            <div className="card cmp-picker">
              <label>
                Baseline (older)
                <select value={baselineId} onChange={(e) => setBaselineId(e.target.value)}>
                  {versions.map((v) => (
                    <option value={v.id} key={v.id}>{v.versionName} · {formatDate(v.createdAt)}</option>
                  ))}
                </select>
              </label>
              <label>
                Updated (newer)
                <select value={updatedId} onChange={(e) => setUpdatedId(e.target.value)}>
                  {versions.map((v) => (
                    <option value={v.id} key={v.id}>{v.versionName} · {formatDate(v.createdAt)}</option>
                  ))}
                </select>
              </label>
              <button
                type="button"
                className="btn btn-secondary"
                disabled={!baselineId || !updatedId || baselineId === updatedId}
                onClick={() => navigate(`/compare?a=${baselineId}&b=${updatedId}`)}
              >
                Compare versions
              </button>
              {baselineId && baselineId === updatedId && (
                <span className="cmp-picker-error">Pick two different versions.</span>
              )}
            </div>
          )}

          <span className="section-title" style={{ marginTop: 32, display: 'block' }}>
            All versions
          </span>
          <div className="version-list">
            {versions.map((v) => {
              const percent = v.finalMax ? Math.round((v.finalScore / v.finalMax) * 100) : 0;
              return (
                <Link to={`/versions/${v.id}`} className="card version-card" key={v.id}>
                  <div className="version-card-main">
                    <h3>{v.versionName}</h3>
                    <p className="version-meta">
                      {v.targetRole ? `${v.targetRole} · ` : ''}
                      {formatDate(v.createdAt)}
                    </p>
                  </div>
                  <div className={`badge ${scoreBadgeClass(percent)}`}>
                    {v.finalScore}/{v.finalMax} ({percent}%)
                  </div>
                </Link>
              );
            })}
          </div>
        </>
      )}
    </div>
  );
}