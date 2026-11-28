import { API_BASE_URL } from '../apiBaseUrl';
export { API_BASE_URL };

export async function authRequest(path, body) {
  let response;
  try {
    response = await fetch(`${API_BASE_URL}${path}`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', Accept: 'application/json' },
      body: JSON.stringify(body),
    });
  } catch {
    throw new Error('Cannot reach the Posteroids API. Check the backend address, service status, and its CORS_ALLOWED_ORIGINS setting.');
  }

  const contentType = response.headers.get('content-type') || '';
  if (!contentType.toLowerCase().includes('json')) {
    throw new Error('The API address returned a web page instead of account data. Set REACT_APP_API_BASE_URL to your backend URL ending in /api, then redeploy the frontend.');
  }
  const data = await response.json().catch(() => ({}));
  if (!response.ok) {
    const fieldError = Array.isArray(data.errors) ? data.errors[0]?.defaultMessage : null;
    const responseError = data.detail || data.message || data.error || data.title || fieldError;
    if (responseError) throw new Error(responseError);

    const statusMessages = {
      400: 'Check the name, email, and password, then try again.',
      401: 'The email or password is incorrect.',
      409: 'An account already exists for this email. Try signing in.',
      429: 'Too many attempts. Wait a moment and try again.',
    };
    throw new Error(statusMessages[response.status] || `Account request failed (HTTP ${response.status}). Check the backend service and its logs.`);
  }
  if (typeof data.token !== 'string' || !data.token || typeof data.email !== 'string' || !data.email) {
    throw new Error('The API did not return a valid account session. Please try again.');
  }
  return data;
}
