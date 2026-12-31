<script setup lang="ts">
import { computed, ref } from "vue";
import { ADAPTERS } from "./adapters";

const CARS = [
  { id: "aa", label: "Android Auto" },
  { id: "carplay", label: "Only CarPlay" },
  { id: "both", label: "Both" },
  { id: "none", label: "Neither" },
  { id: "wireless", label: "It is wireless already" },
] as const;
const PHONES = [
  { id: "android", label: "Android" },
  { id: "iphone", label: "iPhone" },
  { id: "two", label: "One of each" },
] as const;

const car = ref<(typeof CARS)[number]["id"]>("aa");
const phone = ref<(typeof PHONES)[number]["id"]>("android");
const needsAdapter = computed(() => car.value !== "none" && car.value !== "wireless");

const verdict = computed(() => {
  if (car.value === "wireless") return "You don't need an adapter.";
  if (car.value === "none") return "An adapter won't help.";
  if (car.value === "aa" && phone.value !== "android")
    return phone.value === "two" ? "An adapter works for the Android phone. Ask first about the iPhone." : "Ask the maker before you buy.";
  if (car.value === "carplay") return phone.value === "iphone" ? "You need a wireless CarPlay adapter." : "You need an adapter made for cars with CarPlay.";
  if (phone.value === "iphone") return "You need a wireless CarPlay adapter.";
  return phone.value === "android" ? "You need a wireless Android Auto adapter." : "You need an adapter for both systems.";
});

const text = computed(() => {
  if (car.value === "wireless")
    return "Pair the phone over Bluetooth and follow the car's screen. AAWireless says its adapters are not compatible with cars that have wireless Android Auto or CarPlay built in.";
  if (car.value === "none") return "It takes over from the cable, so there has to be Android Auto or CarPlay on the cable first. A new car stereo can add it.";
  if (car.value === "aa" && phone.value !== "android") return "None of the pages read for this guide clearly promises CarPlay in a car that has only Android Auto on the cable.";
  if (car.value === "carplay" && phone.value !== "iphone")
    return "An adapter for Android Auto cars, such as the Motorola MA1, has nothing to connect to in your car. These start from wired CarPlay:";
  return "These makers say their adapter fits:";
});

const matches = computed(() => {
  if (!needsAdapter.value) return [];
  const wants = phone.value === "two" ? (["android", "iphone"] as const) : ([phone.value] as const);
  const wanted = car.value === "aa" ? wants.filter((w) => w === "android") : wants;
  if (!wanted.length) return [];
  return ADAPTERS.filter((a) => (car.value === "both" || a.car.includes(car.value as "aa" | "carplay")) && wanted.every((w) => a.phone.includes(w)));
});
</script>

<template>
  <section class="finder" aria-label="Do you need a wireless Android Auto adapter?">
    <fieldset>
      <legend>What does your car show when a phone is plugged in?</legend>
      <label v-for="c in CARS" :key="c.id" :class="{ on: car === c.id }"><input v-model="car" type="radio" name="adapter-car" :value="c.id" />{{ c.label }}</label>
    </fieldset>
    <fieldset v-if="needsAdapter">
      <legend>Your phone</legend>
      <label v-for="p in PHONES" :key="p.id" :class="{ on: phone === p.id }"><input v-model="phone" type="radio" name="adapter-phone" :value="p.id" />{{ p.label }}</label>
    </fieldset>
    <div aria-live="polite">
      <p class="try">{{ verdict }}</p>
      <p class="why">{{ text }}</p>
      <ul v-if="matches.length">
        <li v-for="a in matches" :key="a.name">
          <a :href="a.url" rel="noopener">{{ a.name }}</a
          >: {{ a.note }}
        </li>
      </ul>
    </div>
  </section>
</template>

<style scoped>
.finder {
  margin: 28px 0;
  padding: 22px;
  border: 1px solid var(--line);
  border-radius: 18px;
  background: var(--panel);
}
fieldset {
  margin: 0 0 16px;
  padding: 0;
  border: 0;
}
legend {
  margin-bottom: 9px;
  padding: 0;
  font-weight: 500;
}
label {
  position: relative;
  display: inline-block;
  margin: 0 8px 8px 0;
  padding: 8px 15px;
  border: 1px solid var(--outline);
  border-radius: 999px;
  font-size: 15px;
  cursor: pointer;
}
label:hover {
  border-color: var(--ink);
}
label.on {
  border-color: var(--cyan);
  background: var(--cyan);
  color: #03141a;
}
label:focus-within {
  outline: 2px solid var(--ink);
  outline-offset: 2px;
}
label input {
  position: absolute;
  opacity: 0;
}
.doc .finder .try {
  margin: 4px 0 10px;
  color: var(--ink);
  font-size: 1rem;
  font-weight: 500;
}
.doc .finder .why {
  margin: 0 0 10px;
}
.finder ul {
  margin: 0;
}
</style>
