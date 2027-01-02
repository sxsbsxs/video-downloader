<template>
  <div class="card">
    <h1>System Monitor</h1>
    <p>Engine status: {{ status }}</p>
  </div>
</template>
<script setup lang="ts">
import { ref } from 'vue';
const status = ref('Operational');
</script>