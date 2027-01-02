import { reactive } from 'vue';

interface State {
    activeTab: string;
    downloadSpeed: number;
    tasksCount: number;
}

export const globalStore = reactive<State>({
    activeTab: 'dashboard',
    downloadSpeed: 1024 * 1024 * 3.5, // 3.5 MB/s
    tasksCount: 12
});

export function formatBytes(bytes: number): string {
    if (bytes === 0) return '0 B';
    const k = 1024;
    const sizes = ['B', 'KB', 'MB', 'GB'];
    const i = Math.floor(Math.log(bytes) / Math.log(k));
    return parseFloat((bytes / Math.pow(k, i)).toFixed(2)) + ' ' + sizes[i];
}
