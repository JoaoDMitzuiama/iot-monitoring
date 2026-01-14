import {
    Chart as ChartJS,
    CategoryScale,
    LinearScale,
    PointElement,
    LineElement,
    Title,
    Tooltip,
    Legend,
    Filler,
} from 'chart.js';
import { Line } from 'react-chartjs-2';

ChartJS.register(
    CategoryScale,
    LinearScale,
    PointElement,
    LineElement,
    Title,
    Tooltip,
    Legend,
    Filler
);

function MetricsChart({ data }) {
    if (!data || data.length === 0) {
        return (
            <div className="empty-state" style={{ minHeight: '200px' }}>
                <p>Aguardando dados históricos...</p>
            </div>
        );
    }

    // Formata timestamps para exibição
    const labels = data.map((point) => {
        const date = new Date(point.timestamp);
        return date.toLocaleTimeString('pt-BR', {
            hour: '2-digit',
            minute: '2-digit'
        });
    });

    const chartData = {
        labels,
        datasets: [
            {
                label: 'CPU %',
                data: data.map((p) => p.cpu_usage ?? 0),
                borderColor: '#4361ee',
                backgroundColor: 'rgba(67, 97, 238, 0.1)',
                fill: true,
                tension: 0.4,
                pointRadius: 2,
                pointHoverRadius: 6,
            },
            {
                label: 'RAM %',
                data: data.map((p) => p.ram_usage ?? 0),
                borderColor: '#7b2cbf',
                backgroundColor: 'rgba(123, 44, 191, 0.1)',
                fill: true,
                tension: 0.4,
                pointRadius: 2,
                pointHoverRadius: 6,
            },
        ],
    };

    // Adiciona GPU se existir dados
    const hasGpuData = data.some((p) => p.gpu_temp && p.gpu_temp > 0);
    if (hasGpuData) {
        chartData.datasets.push({
            label: 'GPU Temp °C',
            data: data.map((p) => p.gpu_temp ?? 0),
            borderColor: '#ff6b35',
            backgroundColor: 'rgba(255, 107, 53, 0.1)',
            fill: true,
            tension: 0.4,
            pointRadius: 2,
            pointHoverRadius: 6,
            yAxisID: 'y1',
        });
    }

    const options = {
        responsive: true,
        maintainAspectRatio: false,
        interaction: {
            mode: 'index',
            intersect: false,
        },
        plugins: {
            legend: {
                position: 'top',
                labels: {
                    color: '#a0a0a0',
                    usePointStyle: true,
                    padding: 20,
                },
            },
            tooltip: {
                backgroundColor: 'rgba(22, 33, 62, 0.95)',
                titleColor: '#eaeaea',
                bodyColor: '#a0a0a0',
                borderColor: 'rgba(67, 97, 238, 0.5)',
                borderWidth: 1,
                padding: 12,
                cornerRadius: 8,
            },
        },
        scales: {
            x: {
                grid: {
                    color: 'rgba(255, 255, 255, 0.05)',
                },
                ticks: {
                    color: '#a0a0a0',
                    maxTicksLimit: 10,
                },
            },
            y: {
                min: 0,
                max: 100,
                grid: {
                    color: 'rgba(255, 255, 255, 0.05)',
                },
                ticks: {
                    color: '#a0a0a0',
                    callback: (value) => `${value}%`,
                },
            },
            ...(hasGpuData && {
                y1: {
                    position: 'right',
                    min: 0,
                    max: 100,
                    grid: {
                        drawOnChartArea: false,
                    },
                    ticks: {
                        color: '#ff6b35',
                        callback: (value) => `${value}°C`,
                    },
                },
            }),
        },
    };

    return (
        <div style={{ height: '300px' }}>
            <Line data={chartData} options={options} />
        </div>
    );
}

export default MetricsChart;
