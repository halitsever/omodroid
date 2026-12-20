<script setup lang="ts">
import Glyph from "./Glyph.vue";

defineProps<{ href: string; label: string; glyph: string; tone: string; current?: boolean }>();
</script>

<template>
  <a class="tile" :href="href" :aria-current="current ? 'page' : undefined">
    <span class="tile-icon" :class="tone"><Glyph :name="glyph" /></span>
    <span class="tile-label">{{ label }}</span>
  </a>
</template>
