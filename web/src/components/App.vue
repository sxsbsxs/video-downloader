<template>
  <div class="admin-container">
    <header class="header">
      <h1>MediaDownloader Admin</h1>
      <span class="status-badge" :class="status">{{ status }}</span>
    </header>
    <main class="dashboard">
      <section class="stat-card">
        <h3>Memory Usage</h3>
        <div class="progress-bar"><div :style="{ width: mem + '%' }"></div></div>
      </section>
      <section class="log-viewer">
        <h3>Real-time Logs</h3>
        <ul>
          <li v-for="log in logs" :key="log.id">{{ log.msg }}</li>
        </ul>
      </section>
    </main>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue';
const status = ref('active');
const mem = ref(45);
const logs = ref([{id: 1, msg: 'System initialized'}, {id: 2, msg: 'Ktor server started on 8080'}]);

onMounted(() => {
    setInterval(() => mem.value = Math.min(100, mem.value + Math.random() * 5), 2000);
});
</script>

<style scoped>
.admin-container { padding: 20px; }
.progress-bar { height: 10px; background: #eee; border-radius: 5px; overflow: hidden; }
.progress-bar div { height: 100%; background: var(--accent); }
.status-badge { padding: 2px 8px; border-radius: 4px; font-size: 12px; }
.status-badge.active { background: #d4edda; color: #155724; }
</style>