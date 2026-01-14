import { useState, useEffect, useCallback } from 'react';
import Dashboard from './components/Dashboard';
import { getDevices, getLatestMetrics, getMetricsHistory } from './services/api';

function App() {
    const [devices, setDevices] = useState([]);
    const [selectedDevice, setSelectedDevice] = useState(null);
    const [metrics, setMetrics] = useState(null);
    const [history, setHistory] = useState([]);
    const [range, setRange] = useState('1h');
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState(null);

    // Carrega lista de dispositivos
    useEffect(() => {
        async function loadDevices() {
            try {
                const deviceList = await getDevices();
                setDevices(deviceList);
                if (deviceList.length > 0 && !selectedDevice) {
                    setSelectedDevice(deviceList[0]);
                }
            } catch (err) {
                setError('Erro ao carregar dispositivos. Verifique se o backend está rodando.');
                console.error(err);
            }
        }
        loadDevices();
    }, []);

    // Carrega métricas quando dispositivo é selecionado
    const loadMetrics = useCallback(async () => {
        if (!selectedDevice) return;

        try {
            setLoading(true);
            const [latestData, historyData] = await Promise.all([
                getLatestMetrics(selectedDevice),
                getMetricsHistory(selectedDevice, range)
            ]);
            setMetrics(latestData);
            setHistory(historyData);
            setError(null);
        } catch (err) {
            setError('Erro ao carregar métricas.');
            console.error(err);
        } finally {
            setLoading(false);
        }
    }, [selectedDevice, range]);

    useEffect(() => {
        loadMetrics();
        // Polling a cada 5 segundos
        const interval = setInterval(loadMetrics, 5000);
        return () => clearInterval(interval);
    }, [loadMetrics]);

    return (
        <div className="app">
            <header className="header">
                <h1>🖥️ IoT Dashboard</h1>
                <div className="header-status">
                    <span className="status-dot"></span>
                    <span>Atualizando a cada 5s</span>
                </div>
            </header>

            {error && (
                <div className="error">
                    <p>{error}</p>
                </div>
            )}

            {devices.length > 0 && (
                <div className="device-selector">
                    {devices.map((device) => (
                        <button
                            key={device}
                            className={`device-btn ${selectedDevice === device ? 'active' : ''}`}
                            onClick={() => setSelectedDevice(device)}
                        >
                            {device}
                        </button>
                    ))}
                </div>
            )}

            {devices.length === 0 && !loading && !error && (
                <div className="empty-state">
                    <h3>Nenhum dispositivo encontrado</h3>
                    <p>Aguardando dados dos agentes IoT...</p>
                </div>
            )}

            {selectedDevice && (
                <Dashboard
                    metrics={metrics}
                    history={history}
                    range={range}
                    setRange={setRange}
                    loading={loading}
                />
            )}
        </div>
    );
}

export default App;
