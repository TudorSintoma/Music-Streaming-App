import userRepository from "./UserRepository";

const API_URL = process.env.REACT_APP_API_URL || "http://localhost:8080";

// fetch() for the backend: adds the base URL and the signed-in user's token.
export default function apiFetch(path, options = {}) {
    const token = userRepository.getJwtToken();
    const headers = { ...options.headers };
    if (token && !headers.Authorization) {
        headers.Authorization = `Bearer ${token}`;
    }
    return fetch(API_URL + path, { ...options, headers });
}
