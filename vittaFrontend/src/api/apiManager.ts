import axios from 'axios';

const BASE_URL = process.env.EXPO_PUBLIC_API_URL;

if (!BASE_URL) {
  throw new Error("EXPO_PUBLIC_API_URL não definida. Crie o arquivo vittaFrontend/.env a partir do .env.example.");
}

export const apiManager = axios.create({
  baseURL: BASE_URL,
  responseType: 'json',
  headers: {
    'Content-Type': 'application/json',
  },
});

apiManager.interceptors.response.use(
  (response) => response,
  async (error) => {
    if (error.response && (error.response.status === 403 || error.response.status === 401)) {
      console.error("Sessão expirada ou inválida. Deslogando...");
      
    }
    return Promise.reject(error);
  }
);

export default apiManager;