import MetricCard from './MetricCard';
import MetricsChart from './MetricsChart';

function Dashboard({ metrics, history, range, setRange, loading }) {
    if (loading && !metrics) {
        return (
            <div className="loading">
                <div className="loading-spinner"></div>
                <p>Carregando métricas...</p>
            </div>
        );
    }

    const cpuUsage = metrics?.cpu_usage ?? 0;
    const ramUsage = metrics?.ram_usage ?? 0;
    const gpuTemp = metrics?.gpu_temp ?? null;

    return (
        <div>
            {/* Cards de Métricas */}
            <div className="metrics-grid">
                <MetricCard
                    type="cpu"
                    label="CPU"
                    value={cpuUsage}
                    unit="%"
                    icon="⚡"
                />
                <MetricCard
                    type="ram"
                    label="Memória RAM"
                    value={ramUsage}
                    unit="%"
                    icon="🧠"
                />
                {gpuTemp !== null && gpuTemp > 0 && (
                    <MetricCard
                        type="gpu"
                        label="GPU Temp"
                        value={gpuTemp}
                        unit="°C"
                        icon="🎮"
                    />
                )}
            </div>

            {/* Gráfico de Histórico */}
            <div className="chart-container">
                <div className="chart-header">
                    <h3 className="chart-title">📈 Histórico de Uso</h3>
                    <div className="chart-range-selector">
                        {['1h', '6h', '24h', '7d'].map((r) => (
                            <button
                                key={r}
                                className={`range-btn ${range === r ? 'active' : ''}`}
                                onClick={() => setRange(r)}
                            >
                                {r}
                            </button>
                        ))}
                    </div>
                </div>
                <MetricsChart data={history} />
            </div>
        </div>
    );
}

export default Dashboard;
