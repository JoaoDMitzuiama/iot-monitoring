function MetricCard({ type, label, value, unit, icon }) {
    const displayValue = typeof value === 'number' ? value.toFixed(1) : value;
    const percentage = type !== 'gpu' ? Math.min(value, 100) : (value / 100) * 100;

    // Define cor baseada no valor para CPU e RAM
    const getBarColor = () => {
        if (type === 'gpu') return null; // GPU usa gradiente padrão
        if (value >= 90) return '#ef233c';
        if (value >= 70) return '#ff6b35';
        return null; // Usa gradiente padrão
    };

    const barStyle = getBarColor()
        ? { width: `${percentage}%`, background: getBarColor() }
        : { width: `${percentage}%` };

    return (
        <div className={`metric-card ${type}`}>
            <div className="metric-header">
                <span className="metric-label">{label}</span>
                <div className="metric-icon">{icon}</div>
            </div>
            <div className="metric-value">
                {displayValue}<span>{unit}</span>
            </div>
            <div className="metric-bar">
                <div className="metric-bar-fill" style={barStyle}></div>
            </div>
        </div>
    );
}

export default MetricCard;
