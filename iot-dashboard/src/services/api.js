import axios from 'axios';

// Base URL - usa proxy em desenvolvimento
const API_BASE = '/api/metrics';

const api = axios.create({
    baseURL: API_BASE,
    timeout: 10000,
});

/**
 * Busca lista de dispositivos ativos
 */
export async function getDevices() {
    const response = await api.get('/devices');
    return response.data;
}

/**
 * Busca métricas mais recentes de um dispositivo
 */
export async function getLatestMetrics(deviceId) {
    const response = await api.get(`/latest/${deviceId}`);
    return response.data;
}

/**
 * Busca histórico de métricas para gráficos
 * @param {string} deviceId 
 * @param {string} range - 1h, 6h, 24h, 7d
 */
export async function getMetricsHistory(deviceId, range = '1h') {
    const response = await api.get(`/history/${deviceId}`, {
        params: { range }
    });
    return response.data;
}

export default api;
