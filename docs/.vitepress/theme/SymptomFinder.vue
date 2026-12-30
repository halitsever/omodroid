<script setup lang="ts">
import { computed, ref } from "vue";

const GOOGLE = "https://support.google.com/androidauto/answer/";
const SAMSUNG = "https://www.samsung.com/us/support/troubleshoot/";

interface Step {
  text: string;
  from: string;
  url: string;
}

const google = (id: number, text: string): Step => ({ text, from: "Google", url: `${GOOGLE}${id}` });
const samsung = (id: string, text: string): Step => ({ text, from: "Samsung", url: `${SAMSUNG}${id}/` });

const STEPS = {
  cable: google(6348190, "Swap the USB cable. Use one under 1 metre (3 feet), with no hub or extension. If Android Auto worked before, this is the likely fix."),
  port: samsung("TSG10001557", "Try another USB port in the car, if there is one."),
  mode: samsung("TSG10001557", "Pull down the notifications on the phone, tap the USB charging one and choose Transferring files/Android Auto."),
  input: samsung("TSG10001557", "Set the car stereo to the right input, such as USB or Android Auto."),
  car: google(6348190, "Check that Android Auto is turned on in the car's own settings, then restart the car's infotainment system."),
  restart: samsung("TSG10010535", "Restart the phone."),
  cache: samsung("TSG10010535", "Clear the cache: Settings, Apps, Android Auto, Storage, Clear cache."),
  update: google(19093605, "Search for Android Auto in the Play Store and tap Update, if the button is there."),
  firmware: google(6348190, "With a Pioneer, Kenwood or other added stereo, look for a firmware update on the maker's site."),
  forget: google(
    6348190,
    "Unplug the phone. Open Settings, Connected devices, Connection preferences, Android Auto, Previously connected cars and forget the cars there. Connect again.",
  ),
  radios: google(6348029, "Turn on Bluetooth, Wi-Fi and Location on the phone, and keep the car in park while it connects."),
  repair: samsung("TSG10010535", "In the phone's Bluetooth settings, unpair the car. Then pick it from the list of devices and pair again."),
  support: google(6348019, "Check that the car supports wireless Android Auto, not just the wired kind, and that the phone has 5 GHz Wi-Fi."),
  switches: samsung("TSG10010535", "Open the phone's Bluetooth settings, tap the gear next to the car and turn on Calls and Audio."),
  volume: google(6348334, "Check every volume level in the car. Some cars set directions, music and voice separately, and the owner's manual shows where."),
  hold: google(6348334, "Hold the voice button on the steering wheel until you hear the tone, then speak. A short press can close Android Auto."),
  mic: google(6348334, "With an added stereo, check that its microphone works."),
  wake: google(10007685, "Open the missing app once on the phone. Samsung phones put unused apps to sleep, and a sleeping app does not show up in the car."),
  sleep: google(10007685, "Turn off Put unused apps to sleep or Auto disable unused apps in the phone's battery settings."),
  signin: google(6348327, "Sign in to the app on the phone before you start Android Auto. Some apps also need a paid account."),
  works: google(6348327, "Check that the app is made for Android Auto. Others never appear in the car."),
};
type Id = keyof typeof STEPS;

const SYMPTOMS: { id: string; label: string; wired: Id[]; wireless: Id[] }[] = [
  {
    id: "start",
    label: "It does not start",
    wired: ["cable", "port", "mode", "car", "input", "restart", "cache", "forget", "firmware"],
    wireless: ["radios", "car", "restart", "repair", "cache", "support", "firmware"],
  },
  {
    id: "drops",
    label: "It keeps disconnecting",
    wired: ["cable", "port", "restart", "cache", "update", "firmware"],
    wireless: ["radios", "restart", "repair", "cache", "update", "firmware"],
  },
  {
    id: "update",
    label: "It stopped after an update",
    wired: ["restart", "cache", "update", "mode", "forget", "cable"],
    wireless: ["restart", "cache", "update", "repair", "radios"],
  },
  {
    id: "sound",
    label: "No sound",
    wired: ["volume", "input", "switches", "restart", "car"],
    wireless: ["volume", "switches", "repair", "restart", "car"],
  },
  { id: "voice", label: "Voice commands fail", wired: ["hold", "mic", "volume", "restart", "update"], wireless: ["hold", "mic", "switches", "restart", "update"] },
  { id: "app", label: "An app is missing or will not play", wired: ["wake", "sleep", "signin", "works", "update"], wireless: ["wake", "sleep", "signin", "works", "update"] },
  { id: "second", label: "It fails in a second car", wired: ["forget", "car", "cable", "input"], wireless: ["forget", "car", "radios", "support"] },
];

const link = ref<"wired" | "wireless">("wired");
const symptom = ref("start");
const steps = computed(() => SYMPTOMS.find((s) => s.id === symptom.value)![link.value].map((id) => STEPS[id]));
</script>

<template>
  <section class="finder" aria-label="Find a fix for Android Auto">
    <fieldset>
      <legend>How do you connect?</legend>
      <label :class="{ on: link === 'wired' }"><input v-model="link" type="radio" name="link" value="wired" />USB cable</label>
      <label :class="{ on: link === 'wireless' }"><input v-model="link" type="radio" name="link" value="wireless" />Wireless</label>
    </fieldset>
    <fieldset>
      <legend>What goes wrong?</legend>
      <label v-for="s in SYMPTOMS" :key="s.id" :class="{ on: symptom === s.id }"><input v-model="symptom" type="radio" name="symptom" :value="s.id" />{{ s.label }}</label>
    </fieldset>
    <p class="try">Try these in order and test after each one:</p>
    <ol aria-live="polite">
      <li v-for="step in steps" :key="step.text">
        {{ step.text }} <a :href="step.url" rel="noopener">{{ step.from }}</a>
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
