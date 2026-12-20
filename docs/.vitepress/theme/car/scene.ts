import {
  ACESFilmicToneMapping,
  BackSide,
  Box3,
  CanvasTexture,
  Color,
  DoubleSide,
  Fog,
  HalfFloatType,
  type Material,
  Mesh,
  MeshBasicMaterial,
  MeshPhysicalMaterial,
  MeshStandardMaterial,
  type Object3D,
  PerspectiveCamera,
  PlaneGeometry,
  PMREMGenerator,
  Scene,
  SphereGeometry,
  SRGBColorSpace,
  Vector2,
  Vector3,
  WebGLRenderer,
  WebGLRenderTarget,
} from "three";
import { OrbitControls } from "three/addons/controls/OrbitControls.js";
import { MeshoptDecoder } from "three/addons/libs/meshopt_decoder.module.js";
import { GLTFLoader } from "three/addons/loaders/GLTFLoader.js";
import { EffectComposer } from "three/addons/postprocessing/EffectComposer.js";
import { OutputPass } from "three/addons/postprocessing/OutputPass.js";
import { RenderPass } from "three/addons/postprocessing/RenderPass.js";
import { UnrealBloomPass } from "three/addons/postprocessing/UnrealBloomPass.js";

/** The car card on the home screen; the scene fades into it. */
const BACKGROUND = "#0c0f19";

/** Chery's published length in metres. The model is drawn a little long, so it is scaled to this. */
const LENGTH = 4.4;
const HALF_L = LENGTH / 2;
const FRONT_AXLE = 1.31;
const REAR_AXLE = -1.28;

export const PAINTS = [
  { label: "White", colour: "#dfe3e7", metalness: 0.12, roughness: 0.34 },
  { label: "Graphite", colour: "#2c3238", metalness: 0.62, roughness: 0.3 },
  { label: "Red", colour: "#7d1218", metalness: 0.5, roughness: 0.28 },
];

export interface CarView {
  setPaint(index: number): void;
  dispose(): void;
}

export interface Options {
  /** URL of the GLB. */
  model: string;
  onReady?: () => void;
  onError?: (error: unknown) => void;
}

/** Shader hook shared by every car material: hide what the sweep has not reached and light the sweep edge. */
const reveal = { value: 10 };
function revealing<T extends Material>(m: T): T {
  m.onBeforeCompile = (shader) => {
    shader.uniforms.uReveal = reveal;
    shader.vertexShader = shader.vertexShader
      .replace("#include <common>", "#include <common>\nvarying vec2 vReveal;")
      .replace("#include <project_vertex>", "#include <project_vertex>\nvReveal = (modelMatrix * vec4(transformed, 1.0)).xy;");
    shader.fragmentShader = shader.fragmentShader
      .replace("#include <common>", "#include <common>\nvarying vec2 vReveal;\nuniform float uReveal;")
      .replace("void main() {", "void main() {\n  if (vReveal.x < uReveal) discard;")
      // The copy under the floor fades with depth, like a reflection on a polished floor.
      .replace("#include <fog_fragment>", "gl_FragColor.rgb *= vReveal.y < 0.0 ? smoothstep(-1.0, 0.0, vReveal.y) : 1.0;\n#include <fog_fragment>")
      .replace(
        "#include <emissivemap_fragment>",
        "#include <emissivemap_fragment>\n  totalEmissiveRadiance += vec3(0.0, 0.94, 0.88) * 6.0 * smoothstep(0.07, 0.0, vReveal.x - uReveal);",
      );
  };
  m.customProgramCacheKey = () => "reveal";
  return m;
}

/** The model ships untextured grey, so every surface gets a material picked by the name its author gave it. */
function finishes() {
  const paint = new MeshPhysicalMaterial({ color: PAINTS[0].colour, metalness: PAINTS[0].metalness, roughness: PAINTS[0].roughness, clearcoat: 1, clearcoatRoughness: 0.03 });
  const glass = new MeshPhysicalMaterial({ color: "#05070a", roughness: 0.03, clearcoat: 1, clearcoatRoughness: 0.02, transparent: true, opacity: 0.86, envMapIntensity: 1.6 });
  const lampGlass = new MeshPhysicalMaterial({ color: "#ffffff", roughness: 0.02, clearcoat: 1, transparent: true, opacity: 0.16, depthWrite: false });
  const chrome = new MeshStandardMaterial({ color: "#e6eaee", metalness: 1, roughness: 0.08 });
  const gloss = new MeshPhysicalMaterial({ color: "#090a0c", metalness: 0.2, roughness: 0.32, clearcoat: 0.8, clearcoatRoughness: 0.1 });
  const matte = new MeshStandardMaterial({ color: "#111214", roughness: 0.72 });
  const interior = new MeshStandardMaterial({ color: "#141518", roughness: 0.85, envMapIntensity: 0.35 });
  const byName: Record<string, Material> = {
    carpaint: paint,
    body2: paint,
    body_color: paint,
    windowglass: glass,
    rear_glass: glass,
    clearglass: lampGlass,
    chrome,
    rim_chrome: chrome,
    omo_logo: chrome,
    c5_logo: chrome,
    mirror: new MeshStandardMaterial({ color: "#a7b0b8", metalness: 1, roughness: 0.02 }),
    black: gloss,
    material: matte,
    wiper: matte,
    EXT_mechanics: matte,
    rim_color: new MeshStandardMaterial({ color: "#2b2f34", metalness: 0.8, roughness: 0.35 }),
    EXT_Tyre: new MeshStandardMaterial({ color: "#101112", roughness: 0.9 }),
    EXT_Disc: new MeshStandardMaterial({ color: "#6b7075", metalness: 0.9, roughness: 0.45 }),
    EXT_Caliper: new MeshStandardMaterial({ color: "#3a3e44", metalness: 0.6, roughness: 0.4 }),
    red_tail: new MeshStandardMaterial({ color: "#3a0204", emissive: "#ff2a1f", emissiveIntensity: 2.4, roughness: 0.3 }),
    redglass: new MeshPhysicalMaterial({ color: "#8c0d12", roughness: 0.05, clearcoat: 1, transparent: true, opacity: 0.7 }),
    linza: new MeshStandardMaterial({ color: "#ffffff", emissive: "#eef4ff", emissiveIntensity: 2.2, roughness: 0.1 }),
  };
  // The model's panels face either way, as its own materials were double sided.
  for (const m of [...Object.values(byName), interior]) {
    m.side = DoubleSide;
    revealing(m);
  }
  return { paint, pick: (name: string) => byName[name] ?? interior };
}

/** A dark studio with long soft boxes, so the paint reflects light strips and a blue edge like the launcher's background. */
function studio(renderer: WebGLRenderer) {
  const env = new Scene();
  env.add(new Mesh(new SphereGeometry(30, 32, 16), new MeshBasicMaterial({ color: "#0b1016", side: BackSide })));
  const box = (w: number, h: number, colour: string, power: number, at: [number, number, number]) => {
    const m = new Mesh(new PlaneGeometry(w, h), new MeshBasicMaterial({ color: new Color(colour).multiplyScalar(power), side: DoubleSide }));
    m.position.set(...at);
    m.lookAt(0, 0, 0);
    env.add(m);
  };
  box(16, 2.6, "#ffffff", 5, [0, 10, 0]);
  box(16, 1.6, "#ffffff", 3, [0, 6, 8]);
  box(16, 1.2, "#ffffff", 2, [0, 5, -9]);
  box(3, 9, "#dfe8ff", 1.6, [13, 4, 0]);
  box(2.4, 7, "#2a6bff", 2.2, [-12, 3, 5]);
  const floor = new Mesh(new PlaneGeometry(60, 60), new MeshBasicMaterial({ color: "#1c2333" }));
  floor.rotation.x = -Math.PI / 2;
  env.add(floor);
  const pmrem = new PMREMGenerator(renderer);
  const texture = pmrem.fromScene(env, 0.03).texture;
  pmrem.dispose();
  env.traverse((o) => {
    if (o instanceof Mesh) {
      o.geometry.dispose();
      o.material.dispose();
    }
  });
  return texture;
}

function canvasTexture(w: number, h: number, draw: (c: CanvasRenderingContext2D) => void) {
  const canvas = document.createElement("canvas");
  canvas.width = w;
  canvas.height = h;
  draw(canvas.getContext("2d")!);
  return new CanvasTexture(canvas);
}

/** A pool of light under the car, as if the screen behind it glowed onto a dark floor. */
function floorGlow() {
  const t = canvasTexture(256, 256, (c) => {
    const g = c.createRadialGradient(128, 128, 0, 128, 128, 128);
    g.addColorStop(0, "rgba(48,120,255,0.42)");
    g.addColorStop(0.45, "rgba(30,80,200,0.16)");
    g.addColorStop(1, "rgba(20,40,120,0)");
    c.fillStyle = g;
    c.fillRect(0, 0, 256, 256);
  });
  const glow = new Mesh(new PlaneGeometry(9, 5), new MeshBasicMaterial({ map: t, transparent: true, depthWrite: false }));
  glow.rotation.x = -Math.PI / 2;
  glow.position.y = 0.001;
  glow.renderOrder = 2;
  return glow;
}

function contactShadow() {
  const t = canvasTexture(512, 256, (c) => {
    const blob = (x: number, y: number, rx: number, ry: number, a: number) => {
      c.save();
      c.translate(x, y);
      c.scale(rx, ry);
      const g = c.createRadialGradient(0, 0, 0, 0, 0, 1);
      g.addColorStop(0, `rgba(0,0,0,${a})`);
      g.addColorStop(1, "rgba(0,0,0,0)");
      c.fillStyle = g;
      c.beginPath();
      c.arc(0, 0, 1, 0, Math.PI * 2);
      c.fill();
      c.restore();
    };
    blob(256, 128, 250, 110, 0.75);
    const sx = 512 / 5.2;
    const sz = 256 / 2.6;
    for (const x of [FRONT_AXLE, REAR_AXLE]) for (const z of [-0.8, 0.8]) blob(256 + x * sx, 128 + z * sz, 26, 14, 0.9);
  });
  const m = new Mesh(new PlaneGeometry(5.2, 2.6), new MeshBasicMaterial({ map: t, transparent: true, depthWrite: false }));
  m.rotation.x = -Math.PI / 2;
  m.position.y = 0.002;
  m.renderOrder = 3;
  return m;
}

export function mountCar(host: HTMLElement, options: Options): CarView {
  const renderer = new WebGLRenderer({ antialias: false, powerPreference: "high-performance" });
  renderer.setPixelRatio(Math.min(window.devicePixelRatio, 2));
  renderer.outputColorSpace = SRGBColorSpace;
  renderer.toneMapping = ACESFilmicToneMapping;
  renderer.toneMappingExposure = 1.05;
  host.prepend(renderer.domElement);

  const scene = new Scene();
  scene.background = new Color(BACKGROUND);
  scene.fog = new Fog(BACKGROUND, 9, 19);
  scene.environment = studio(renderer);

  const floor = new Mesh(new PlaneGeometry(60, 60), new MeshBasicMaterial({ color: BACKGROUND, transparent: true, opacity: 0.8, depthWrite: false }));
  floor.rotation.x = -Math.PI / 2;
  floor.renderOrder = 1;
  scene.add(floor, floorGlow(), contactShadow());

  const { paint, pick } = finishes();
  let start = 0;

  new GLTFLoader().setMeshoptDecoder(MeshoptDecoder).load(
    options.model,
    (gltf) => {
      const model = gltf.scene;
      model.traverse((o) => {
        if (!(o instanceof Mesh)) return;
        const original = o.material as Material;
        o.userData.part = original.name;
        for (const value of Object.values(original)) if (value && (value as { isTexture?: boolean }).isTexture) (value as CanvasTexture).dispose();
        original.dispose();
        o.material = pick(o.userData.part);
      });
      // The model's front faces +Z; the scene's camera and sweep expect it along +X.
      model.rotation.y = Math.PI / 2;
      // Measured from the vertices: some parts' boxes are loose and would lift the car off the floor.
      const size = new Box3().setFromObject(model, true).getSize(new Vector3());
      model.scale.setScalar(LENGTH / Math.max(size.x, size.z));
      const box = new Box3().setFromObject(model, true);
      model.position.set(-(box.min.x + box.max.x) / 2, -box.min.y, -(box.min.z + box.max.z) / 2);
      const reflection = model.clone();
      reflection.scale.y *= -1;
      reflection.position.y = -model.position.y;
      scene.add(model, reflection);
      start = performance.now();
      options.onReady?.();
    },
    undefined,
    (error) => options.onError?.(error),
  );

  const camera = new PerspectiveCamera(26, 1, 0.1, 60);
  const target = new Vector3(0, 0.62, 0);
  const controls = new OrbitControls(camera, renderer.domElement);
  controls.target.copy(target);
  controls.enableDamping = true;
  controls.enablePan = false;
  controls.enableZoom = false;
  controls.minPolarAngle = 0.95;
  controls.maxPolarAngle = 1.49;
  controls.autoRotateSpeed = -0.55;
  renderer.domElement.style.touchAction = "pan-y";
  let idleSince = 0;
  let touched = false;
  controls.addEventListener("start", () => {
    controls.autoRotate = false;
    touched = true;
  });
  controls.addEventListener("end", () => {
    idleSince = performance.now();
  });

  /** Multisampled half-float target: the bloom needs values above 1, and the edges stay smooth. */
  const buffer = new WebGLRenderTarget(1, 1, { type: HalfFloatType, samples: 4 });
  const composer = new EffectComposer(renderer, buffer);
  composer.addPass(new RenderPass(scene, camera));
  composer.addPass(new UnrealBloomPass(new Vector2(256, 256), 0.42, 0.35, 1.0));
  composer.addPass(new OutputPass());

  let distance = 9;
  const place = (azimuth: number, polar = 1.34) => {
    camera.position.set(
      target.x + distance * Math.sin(polar) * Math.cos(azimuth),
      target.y + distance * Math.cos(polar),
      target.z + distance * Math.sin(polar) * Math.sin(azimuth),
    );
    camera.lookAt(target);
  };
  const resize = () => {
    const w = host.clientWidth;
    const h = host.clientHeight;
    if (!w || !h) return;
    renderer.setSize(w, h, false);
    composer.setSize(w, h);
    camera.aspect = w / h;
    const vertical = Math.tan((camera.fov * Math.PI) / 360);
    distance = Math.max(2.9 / (vertical * camera.aspect), 1.45 / vertical);
    camera.updateProjectionMatrix();
    const offset = camera.position.clone().sub(target).setLength(distance);
    camera.position.copy(target).add(offset);
  };
  const still = window.matchMedia("(prefers-reduced-motion: reduce)").matches;
  place(still ? 0.72 : 1.18);
  resize();
  const observer = new ResizeObserver(resize);
  observer.observe(host);

  let visible = true;
  const seen = new IntersectionObserver(([entry]) => {
    visible = entry.isIntersecting;
  });
  seen.observe(host);

  const ease = (t: number) => (t <= 0 ? 0 : t >= 1 ? 1 : t < 0.5 ? 4 * t * t * t : 1 - Math.pow(-2 * t + 2, 3) / 2);
  const span = (t: number, a: number, b: number) => ease((t - a) / (b - a));
  let paintTarget = new Color(PAINTS[0].colour);
  let frame = 0;
  let last = performance.now();

  const tick = (now: number) => {
    frame = requestAnimationFrame(tick);
    if (!visible || document.hidden) return;
    const dt = Math.min(0.05, (now - last) / 1000);
    last = now;
    const t = start ? (now - start) / 1000 : 0;

    if (still) {
      reveal.value = -10;
    } else if (start) {
      reveal.value = HALF_L + 0.3 - (LENGTH + 0.6) * span(t, 0.2, 2.1);
      if (t < 2.4 && !touched) place(1.18 - 0.42 * span(t, 0, 2.4));
      else if (t < 2.5 && !touched) controls.autoRotate = true;
      if (!controls.autoRotate && idleSince && now - idleSince > 6000) {
        controls.autoRotate = true;
        idleSince = 0;
      }
    }
    controls.update(dt);
    paint.color.lerp(paintTarget, Math.min(1, dt * 6));
    composer.render(dt);
  };
  frame = requestAnimationFrame(tick);

  return {
    setPaint(index) {
      const p = PAINTS[index];
      paintTarget = new Color(p.colour);
      paint.metalness = p.metalness;
      paint.roughness = p.roughness;
    },
    dispose() {
      cancelAnimationFrame(frame);
      observer.disconnect();
      seen.disconnect();
      controls.dispose();
      composer.dispose();
      buffer.dispose();
      const materials = new Set<Material>();
      scene.traverse((o: Object3D) => {
        if (o instanceof Mesh) {
          o.geometry.dispose();
          for (const mat of Array.isArray(o.material) ? o.material : [o.material]) materials.add(mat);
        }
      });
      for (const mat of materials) {
        for (const value of Object.values(mat)) if (value && (value as { isTexture?: boolean }).isTexture) (value as CanvasTexture).dispose();
        mat.dispose();
      }
      scene.environment?.dispose();
      renderer.dispose();
      renderer.domElement.remove();
    },
  };
}
