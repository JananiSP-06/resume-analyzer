import api from './api';

// --- Ephemeral / non-persisted checks (Phase 3-4) ---

export const parseResume = async (file) => {
  const formData = new FormData();
  formData.append('file', file);

  const response = await api.post('/resumes/parse', formData, {
    headers: { 'Content-Type': 'multipart/form-data' },
  });
  return response.data;
};

export const analyzeResume = async (file, jobDescription) => {
  const formData = new FormData();
  formData.append('file', file);
  formData.append('jobDescription', jobDescription);

  const response = await api.post('/resumes/analyze', formData, {
    headers: { 'Content-Type': 'multipart/form-data' },
  });
  return response.data;
};

// --- Persisted resume versions (Phase 5-6) ---

export const saveVersion = async (file, jobDescription, versionName, targetRole) => {
  const formData = new FormData();
  formData.append('file', file);
  formData.append('jobDescription', jobDescription);
  formData.append('versionName', versionName);
  if (targetRole) formData.append('targetRole', targetRole);

  const response = await api.post('/resumes/versions', formData, {
    headers: { 'Content-Type': 'multipart/form-data' },
  });
  return response.data;
};

export const listVersions = async () => {
  const response = await api.get('/resumes/versions');
  return response.data;
};

export const getVersion = async (id) => {
  const response = await api.get(`/resumes/versions/${id}`);
  return response.data;
};

export const setSkillGapResolved = async (skillGapId, resolved) => {
  const response = await api.patch(`/resumes/skill-gaps/${skillGapId}`, { resolved });
  return response.data;
};

// Downloads the PDF study roadmap for a saved version and returns it as a Blob.
export const downloadRoadmapPdf = async (versionId) => {
  const response = await api.get(`/resumes/versions/${versionId}/roadmap.pdf`, {
    responseType: 'blob',
  });
  return response.data;
};

// Compares two saved versions: baselineId (older) -> updatedId (newer).
export const compareVersions = async (baselineId, updatedId) => {
  const response = await api.get('/resumes/versions/compare', {
    params: { a: baselineId, b: updatedId },
  });
  return response.data;
};
