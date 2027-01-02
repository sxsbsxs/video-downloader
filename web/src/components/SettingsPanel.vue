<template>
  <div class="settings-panel">
    <h2>Runtime Configuration</h2>
    <div class="form-group">
      <label>Max Concurrency:</label>
      <input type="range" min="1" max="256" v-model.number="concurrency" />
      <span>{{ concurrency }}</span>
    </div>
    <div class="form-group">
      <label>Proxy Mode:</label>
      <select v-model="proxyMode">
        <option value="direct">Direct Connection</option>
        <option value="socks5">SOCKS5 Proxy</option>
        <option value="http">HTTP Proxy</option>
      </select>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue';
const concurrency = ref(16);
const proxyMode = ref('direct');
</script>

<style scoped>
.settings-panel { background: #fff; padding: 20px; border-radius: 8px; margin-top: 15px; }
.form-group { margin-bottom: 12px; display: flex; align-items: center; gap: 10px; }
</style>