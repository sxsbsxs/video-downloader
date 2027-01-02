/**
 * Type definitions for Media Engine
 */
export interface DownloadTask {
    id: string;
    url: string;
    progress: number;
    status: 'pending' | 'downloading' | 'completed' | 'failed';
}

export class ApiClient {
    async fetchLogs(): Promise<string[]> {
        const response = await fetch('/api/logs');
        return response.json();
    }
    
    async triggerDownload(url: string): Promise<boolean> {
        const res = await fetch('/api/download', {
            method: 'POST',
            body: JSON.stringify({ url })
        });
        return res.ok;
    }
}
