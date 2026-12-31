<script setup lang="ts">
import { computed, ref } from "vue";

const APPLE_SETUP = "https://support.apple.com/en-us/108415";
const APPLE_FIX = "https://support.apple.com/en-us/105109";
const CARLINKIT = "https://www.carlinkit.com/ccpa";
const CJ = "https://www.cjindustriesaustralia.com/blogs/setup-help/setting-up-carplay-android-auto";
const CJ_SLEEP = "https://www.cjindustriesaustralia.com/blogs/setup-help/needing-to-restart-unit-to-use-carplay-android-auto";
const SIGMA = "https://sigmacarstereo.com/carplay-instructions";

interface Step {
  text: string;
  from: string;
  url: string;
}
const step = (from: string, url: string, text: string): Step => ({ from, url, text });

const SIRI = step("Apple", APPLE_SETUP, "Turn on Siri on the iPhone. CarPlay needs it.");
const FORGET = step("Apple", APPLE_FIX, "Remove the old pairing: Settings, General, CarPlay, tap the car, Forget This Car. Then connect again.");

const UNITS = [
  { id: "app", label: "It has a CarPlay app such as Zlink" },
  { id: "none", label: "No CarPlay app on it" },
  { id: "unsure", label: "I am not sure" },
] as const;
const LINKS = [
  { id: "wireless", label: "Wireless" },
  { id: "wired", label: "USB cable" },
] as const;

const unit = ref<(typeof UNITS)[number]["id"]>("app");
const link = ref<(typeof LINKS)[number]["id"]>("wireless");
const failing = ref(false);

const lead = computed(() => {
  if (unit.value === "unsure") return "Find out first, before you buy anything:";
  if (failing.value) return "Try these in order:";
  return unit.value === "none" ? "You need a USB adapter made for Android radios, and its app:" : "No adapter needed. Set it up like this:";
});

const steps = computed<Step[]>(() => {
  const wireless = link.value === "wireless";
  if (unit.value === "unsure")
    return [
      step("CJ Industries", CJ, "Go through all pages of the unit's app list and look for ZLINK. One seller says it is usually on the last page."),
      step("CJ Industries", CJ, "If it was removed by accident, the unit's factory settings may have a CarPlay switch. The code for that menu comes from your seller."),
      step("Apple", APPLE_SETUP, "Look for CarPlay by name in the unit's manual or listing. “Works with iPhone” can mean Bluetooth calls only."),
    ];
  if (unit.value === "none") {
    const first = [
      step("CarlinKit", CARLINKIT, "Check the unit's Android version in its settings. CarlinKit's CCPA adapter asks for a version above 4.4.4."),
      step("CarlinKit", CARLINKIT, "Install the maker's AutoKit app on the unit and let its detection run. The adapter only works where that passes."),
      step(
        "node-CarPlay",
        "https://github.com/rhysmorgan134/node-CarPlay",
        "Buy the kind for Android radios. Adapters that turn wired CarPlay into wireless need a car that has CarPlay already.",
      ),
      step("CarlinKit", CARLINKIT, "Plug the adapter into the unit and open AutoKit. The iPhone needs to be an iPhone 6 or newer with iOS 10 or newer."),
    ];
    return failing.value
      ? [step("CJ Industries", CJ, "Move the adapter to the unit's other USB lead. Some units have one that only charges."), SIRI, FORGET, ...first.slice(0, 2)]
      : [...first, SIRI];
  }
  const setup = wireless
    ? [
        SIRI,
        step("CJ Industries", CJ, "Pair the iPhone in the unit's own Bluetooth or phone app first."),
        step("CJ Industries", CJ, "Then open Zlink on the unit and wait. The first connection takes the longest."),
        step("Sigma", SIGMA, "When it runs, the iPhone may show that Bluetooth as disconnected. That is normal, CarPlay has taken over."),
      ]
    : [
        SIRI,
        step("CJ Industries", CJ, "Plug the iPhone into the USB lead that carries data. Some units come with two leads, and one only charges."),
        step("CJ Industries", CJ, "Open Zlink on the unit and wait for it to connect."),
      ];
  if (!failing.value) return setup;
  const fix = wireless
    ? step("Apple", APPLE_FIX, "Check that Bluetooth and Wi-Fi are both on, and that Auto-Join is on for the CarPlay network.")
    : step("Apple", APPLE_FIX, "Try another cable and the other USB lead.");
  return [
    fix,
    SIRI,
    step("Apple", APPLE_FIX, "Check that CarPlay is allowed: Settings, Screen Time, Content & Privacy Restrictions, Allowed Apps."),
    FORGET,
    step("CJ Industries", CJ_SLEEP, "If it works only after you restart the unit, look for the sleep setting in its factory settings and let it power off fully."),
    step("Sigma", SIGMA, "Connect the unit to Wi-Fi, open Zlink and run its update."),
  ];
});
</script>

<template>
  <section class="finder" aria-label="Get CarPlay on an Android head unit">
    <fieldset>
      <legend>What does your head unit have?</legend>
      <label v-for="u in UNITS" :key="u.id" :class="{ on: unit === u.id }"><input v-model="unit" type="radio" name="unit" :value="u.id" />{{ u.label }}</label>
    </fieldset>
    <template v-if="unit !== 'unsure'">
      <fieldset v-if="unit === 'app'">
        <legend>How do you want to connect?</legend>
        <label v-for="l in LINKS" :key="l.id" :class="{ on: link === l.id }"><input v-model="link" type="radio" name="carplay-link" :value="l.id" />{{ l.label }}</label>
      </fieldset>
      <fieldset>
        <legend>Where are you?</legend>
        <label :class="{ on: !failing }"><input v-model="failing" type="radio" name="stage" :value="false" />Setting it up</label>
        <label :class="{ on: failing }"><input v-model="failing" type="radio" name="stage" :value="true" />It does not connect</label>
      </fieldset>
    </template>
    <p class="try">{{ lead }}</p>
    <ol aria-live="polite">
      <li v-for="s in steps" :key="s.text">
        {{ s.text }} <a :href="s.url" rel="noopener">{{ s.from }}</a>
      </li>
    </ol>
    <p class="park">Do this with the car parked.</p>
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
.finder ol {
  margin: 0;
}
.doc .finder .park {
  margin: 12px 0 0;
  color: var(--dim);
  font-size: 14px;
}
</style>
