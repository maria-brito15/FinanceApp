import axios from 'axios';

/**
 * Shared HTTP client.
 *
 * - Authentication is an HttpOnly session cookie, so every request must send credentials.
 * - CSRF protection uses the double-submit pattern: the server sets an XSRF-TOKEN cookie and
 *   expects its value back in the X-XSRF-TOKEN header on state-changing requests.
 */
const api = axios.create({
  baseURL: process.env.REACT_APP_API_URL || 'http://localhost:8080',
  withCredentials: true,
  withXSRFToken: true,
  xsrfCookieName: 'XSRF-TOKEN',
  xsrfHeaderName: 'X-XSRF-TOKEN',
});

let onUnauthorized = () => {};

/** Registers the callback invoked when an authenticated call comes back 401 (expired session). */
export function setUnauthorizedHandler(handler) {
  onUnauthorized = handler;
}

api.interceptors.response.use(
  (response) => response,
  (error) => {
    const url = error.config?.url || '';
    // 401 from the public /auth/* endpoints means "wrong credentials/link", not "session expired".
    const isCredentialCheck = url.startsWith('/auth/');
    if (error.response?.status === 401 && !isCredentialCheck) {
      onUnauthorized();
    }
    return Promise.reject(error);
  }
);

/** Extracts a user-facing message (and field errors) from a failed request. */
export function parseError(error, fallback = 'Algo deu errado. Tente novamente.') {
  if (!error.response) {
    return { message: 'Não foi possível conectar ao servidor.', fieldErrors: {} };
  }
  const data = error.response.data;
  return {
    message: (data && data.error) || fallback,
    fieldErrors: (data && data.fieldErrors) || {},
  };
}

export default api;
