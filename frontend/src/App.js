import React, { useEffect, useState } from 'react';
import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom';
import { AuthProvider } from './context/AuthContext';
import ProtectedRoute from './components/ProtectedRoute';
import Navbar from './components/Navbar';
import LoginPage from './pages/LoginPage';
import SignupPage from './pages/SignupPage';
import DashboardPage from './pages/DashboardPage';
import UploadPage from './pages/UploadPage';
import VersionDetailPage from './pages/VersionDetailPage';
import ComparePage from './pages/ComparePage';
import { checkHealth } from './services/healthService';
import './App.css';

function Home() {
  const [status, setStatus] = useState('checking...');

  useEffect(() => {
    checkHealth()
      .then((data) => setStatus(`Backend: ${data.status} · Mongo: ${data.mongo}`))
      .catch(() => setStatus('Backend unreachable — is Spring Boot running on :8080?'));
  }, []);

  return (
    <div className="landing">
      <div className="landing-card">
        <span className="landing-eyebrow">AI-Powered</span>
        <h1>Resume Analyzer</h1>
        <p className="landing-sub">
          Upload a resume and a job description to get a transparent ATS
          score, a skill-gap breakdown, and a study plan to close it — all
          tracked across every version you save.
        </p>
        <div className="landing-actions">
          <a className="btn btn-primary" href="/signup">Get started</a>
          <a className="btn btn-secondary" href="/login">Log in</a>
        </div>
        <p className="landing-status">{status}</p>
      </div>
    </div>
  );
}

function AppShell() {
  return (
    <>
      <Navbar />
      <Routes>
        <Route path="/" element={<Home />} />
        <Route path="/login" element={<LoginPage />} />
        <Route path="/signup" element={<SignupPage />} />
        <Route
          path="/dashboard"
          element={
            <ProtectedRoute>
              <DashboardPage />
            </ProtectedRoute>
          }
        />
        <Route
          path="/upload"
          element={
            <ProtectedRoute>
              <UploadPage />
            </ProtectedRoute>
          }
        />
        <Route
          path="/versions/:id"
          element={
            <ProtectedRoute>
              <VersionDetailPage />
            </ProtectedRoute>
          }
        />
        <Route
          path="/compare"
          element={
            <ProtectedRoute>
              <ComparePage />
            </ProtectedRoute>
          }
        />
        <Route path="*" element={<Navigate to="/" replace />} />
      </Routes>
    </>
  );
}

function App() {
  return (
    <AuthProvider>
      <BrowserRouter>
        <AppShell />
      </BrowserRouter>
    </AuthProvider>
  );
}

export default App;