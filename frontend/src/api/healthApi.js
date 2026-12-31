import axiosClient from './axiosClient';

/**
 * Calls the real Spring Boot GET /api/health endpoint.
 * Never returns mocked status data on failure.
 */
export async function fetchSystemHealth() {
  const response = await axiosClient.get('/health');
  return response.data;
}
