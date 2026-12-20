<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref } from "vue";
import type { CarView } from "./car/scene";

/** Matches PAINTS in car/scene.ts; kept here so the buttons render before three.js loads. */
const paints = [
  { label: "White", css: "#dfe3e7" },
  { label: "Graphite", css: "#2c3238" },
  { label: "Red", css: "#7d1218" },
];

const stage = ref<HTMLElement>();
const ready = ref(false);
const unsupported = ref(false);
const paint = ref(0);
let view: CarView | undefined;

onMounted(async () => {
  try {
    const { mountCar } = await import("./car/scene");
    if (!stage.value) return;
    view = mountCar(stage.value);
    requestAnimationFrame(() => (ready.value = true));
  } catch {
    unsupported.value = true;
  }
});

onBeforeUnmount(() => view?.dispose());

function choose(i: number) {
  paint.value = i;
  view?.setPaint(i);
}
</script>

<template>
  <figure class="car-card" :class="{ ready }">
    <div ref="stage" class="stage" role="img" aria-label="Three-dimensional Omoda 5 (2023) drawn by the project, turning slowly">
      <p v-if="unsupported" class="unsupported">This drawing needs WebGL, which this browser has turned off.</p>
    </div>
    <figcaption>
      <span class="car-name">Omoda 5 (2023)</span>
      <span class="car-size">4400 × 1830 × 1588 mm, drawn in code</span>
    </figcaption>
    <span class="hint" aria-hidden="true">Drag to turn</span>
    <span class="paints" role="group" aria-label="Paint">
      <button v-for="(p, i) in paints" :key="p.label" type="button" class="swatch" :style="{ background: p.css }" :title="p.label" :aria-pressed="paint === i" @click="choose(i)">
        <span class="sr">{{ p.label }}</span>
      </button>
    </span>
  </figure>
</template>
