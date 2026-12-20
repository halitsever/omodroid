<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref } from "vue";
import { withBase } from "vitepress";
import type { CarView } from "./car/scene";

/** Matches PAINTS in car/scene.ts; kept here so the buttons render before three.js loads. */
const paints = [
  { label: "White", css: "#dfe3e7" },
  { label: "Graphite", css: "#2c3238" },
  { label: "Red", css: "#7d1218" },
];

const source = "https://sketchfab.com/3d-models/chery-omoda-5-elegance-s-a66a5125e7e24aeb84b01ac829719f57";

const stage = ref<HTMLElement>();
const ready = ref(false);
const failed = ref("");
const paint = ref(0);
let view: CarView | undefined;

onMounted(async () => {
  try {
    const { mountCar } = await import("./car/scene");
    if (!stage.value) return;
    view = mountCar(stage.value, {
      model: withBase("/models/omoda-c5.glb"),
      onReady: () => (ready.value = true),
      onError: () => (failed.value = "The 3D model did not load. Reload the page to try again."),
    });
  } catch {
    failed.value = "This model needs WebGL, which this browser has turned off.";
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
    <div ref="stage" class="stage" role="img" aria-label="Three-dimensional Omoda 5 (2023), turning slowly">
      <p v-if="failed" class="unsupported">{{ failed }}</p>
    </div>
    <figcaption>
      <span class="car-name">Omoda 5 (2023)</span>
      <span class="car-size"> Model: <a :href="source">DR1KING100K</a>, <a href="https://creativecommons.org/licenses/by/4.0/">CC BY 4.0</a>, simplified </span>
    </figcaption>
    <span class="hint" aria-hidden="true">Drag to turn</span>
    <span class="paints" role="group" aria-label="Paint">
      <button v-for="(p, i) in paints" :key="p.label" type="button" class="swatch" :style="{ background: p.css }" :title="p.label" :aria-pressed="paint === i" @click="choose(i)">
        <span class="sr">{{ p.label }}</span>
      </button>
    </span>
  </figure>
</template>
