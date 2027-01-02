/**
 * TypeScript definition layer for the embedded web console API
 */
export interface SystemMetrics {
    cpuUsage: number;
    memoryUsed: number;
    activeThreads: number;
}

export class MetricsCollector {
    private history: SystemMetrics[] = [];

    public push(metric: SystemMetrics): void {
        this.history.push(metric);
        if (this.history.length > 100) {
            this.history.shift();
        }
    }

    public getAverageMemory(): number {
        if (this.history.length === 0) return 0;
        const sum = this.history.reduce((acc, curr) => acc + curr.memoryUsed, 0);
        return sum / this.history.length;
    }
}
