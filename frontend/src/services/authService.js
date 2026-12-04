import api from './api';

export const signup = async ({ email, password, fullName }) => {
  const response = await api.post('/auth/signup', { email, password, fullName });
  return response.data;
};

export const login = async ({ email, password }) => {
  const response = await api.post('/auth/login', { email, password });
  return response.data;
};

export const fetchCurrentUser = async () => {
  const response = await api.get('/auth/me');
  return response.data;
};
