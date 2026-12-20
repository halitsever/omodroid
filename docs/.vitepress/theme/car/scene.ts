import {
  ACESFilmicToneMapping,
  BackSide,
  CanvasTexture,
  Color,
  DoubleSide,
  Fog,
  Group,
  HalfFloatType,
  LineBasicMaterial,
  LineSegments,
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
import { EffectComposer } from "three/addons/postprocessing/EffectComposer.js";
import { OutputPass } from "three/addons/postprocessing/OutputPass.js";
import { RenderPass } from "three/addons/postprocessing/RenderPass.js";
import { UnrealBloomPass } from "three/addons/postprocessing/UnrealBloomPass.js";
import { FRONT_AXLE, HALF_L, LENGTH, REAR_AXLE, buildBody } from "./body";
import { buildDecals } from "./decals";
import { buildParts, lineDrawing } from "./parts";

/** The car card on the home screen; the scene fades into it. */
const BACKGROUND = "#0c0f19";
const LINE = "#8ff5ee";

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
  /** Skip the drawing-to-paint sequence and the slow turn. */
  still?: boolean;
  /** Starting angle around the car in radians, 0 = straight from the right side. */
  azimuth?: number;
}

/** Shader hook shared by every car material: hide what the sweep has not reached and light the sweep edge. */
const reveal = { value: 10 };
function revealing<T extends Material>(m: T, glow = true, zoned = false): T {
  m.onBeforeCompile = (shader) => {
    shader.uniforms.uReveal = reveal;
    shader.vertexShader = shader.vertexShader
      .replace("#include <common>", "#include <common>\nvarying vec2 vReveal;")
      .replace("#include <project_vertex>", "#include <project_vertex>\nvReveal = (modelMatrix * vec4(transformed, 1.0)).xy;");
    shader.fragmentShader = shader.fragmentShader
      .replace("#include <common>", "#include <common>\nvarying vec2 vReveal;\nuniform float uReveal;")
      .replace("void main() {", "void main() {\n  if (vReveal.x < uReveal) discard;")
      // The copy under the floor fades with depth, like a reflection on a polished floor.
      .replace("#include <fog_fragment>", "gl_FragColor.rgb *= vReveal.y < 0.0 ? smoothstep(-1.0, 0.0, vReveal.y) : 1.0;\n#include <fog_fragment>");
    if (glow)
      shader.fragmentShader = shader.fragmentShader.replace(
        "#include <emissivemap_fragment>",
        "#include <emissivemap_fragment>\n  totalEmissiveRadiance += vec3(0.0, 0.94, 0.88) * 6.0 * smoothstep(0.07, 0.0, vReveal.x - uReveal);",
      );
    if (zoned) {
      shader.vertexShader = shader.vertexShader
        .replace("#include <common>", "#include <common>\nattribute vec2 zone;\nvarying vec2 vZone;")
        .replace("#include <begin_vertex>", "#include <begin_vertex>\nvZone = zone;");
      shader.fragmentShader = shader.fragmentShader
        .replace("#include <common>", "#include <common>\nvarying vec2 vZone;\nfloat edge(float d) { return clamp(d / max(fwidth(d), 1e-5) + 0.5, 0.0, 1.0); }")
        .replace(
          "#include <color_fragment>",
          "#include <color_fragment>\n  float glassMask = edge(vZone.x);\n  float blackMask = edge(vZone.y) * (1.0 - glassMask);\n  diffuseColor.rgb = mix(mix(diffuseColor.rgb, vec3(0.0024, 0.0027, 0.0032), glassMask), vec3(0.0026, 0.0028, 0.0033), blackMask);",
        )
        .replace("#include <roughnessmap_fragment>", "#include <roughnessmap_fragment>\n  roughnessFactor = mix(mix(roughnessFactor, 0.03, glassMask), 0.18, blackMask);")
        .replace("#include <metalnessmap_fragment>", "#include <metalnessmap_fragment>\n  metalnessFactor = mix(mix(metalnessFactor, 0.0, glassMask), 0.25, blackMask);");
    }
  };
  m.customProgramCacheKey = () => `reveal-${glow}-${zoned}`;
  return m;
}

/** The drawing waits for the sweep the other way round: lines show only where the paint has not arrived yet. */
function unrevealed(m: LineBasicMaterial) {
  m.onBeforeCompile = (shader) => {
    shader.uniforms.uReveal = reveal;
    shader.vertexShader = shader.vertexShader
      .replace("#include <common>", "#include <common>\nvarying float vRevealX;")
      .replace("#include <project_vertex>", "#include <project_vertex>\nvRevealX = (modelMatrix * vec4(transformed, 1.0)).x;");
    shader.fragmentShader = shader.fragmentShader
      .replace("#include <common>", "#include <common>\nvarying float vRevealX;\nuniform float uReveal;")
      .replace("void main() {", "void main() {\n  if (vRevealX > uReveal) discard;");
  };
  m.customProgramCacheKey = () => "unrevealed";
  return m;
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
    for (const x of [FRONT_AXLE, REAR_AXLE]) for (const z of [-0.78, 0.78]) blob(256 + x * sx, 128 + z * sz, 26, 14, 0.9);
  });
  const m = new Mesh(new PlaneGeometry(5.2, 2.6), new MeshBasicMaterial({ map: t, transparent: true, depthWrite: false }));
  m.rotation.x = -Math.PI / 2;
  m.position.y = 0.002;
  m.renderOrder = 3;
  return m;
}

export function mountCar(host: HTMLElement, options: Options = {}): CarView {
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

  const paint = revealing(
    new MeshPhysicalMaterial({ color: PAINTS[0].colour, metalness: PAINTS[0].metalness, roughness: PAINTS[0].roughness, clearcoat: 1, clearcoatRoughness: 0.035 }),
    true,
    true,
  );
  const trim = revealing(
    new MeshPhysicalMaterial({ color: PAINTS[0].colour, metalness: PAINTS[0].metalness, roughness: PAINTS[0].roughness, clearcoat: 1, clearcoatRoughness: 0.035 }),
  );
  const m = {
    paint: trim,
    glass: revealing(new MeshPhysicalMaterial({ color: "#06080a", roughness: 0.03, clearcoat: 1, clearcoatRoughness: 0.02, envMapIntensity: 1.5 })),
    black: revealing(new MeshPhysicalMaterial({ color: "#08090b", metalness: 0.3, roughness: 0.2, clearcoat: 1, clearcoatRoughness: 0.05 })),
    plastic: revealing(new MeshStandardMaterial({ color: "#0f1113", roughness: 0.72 })),
    chrome: revealing(new MeshStandardMaterial({ color: "#e4e8ec", metalness: 1, roughness: 0.07 })),
    tire: revealing(new MeshStandardMaterial({ color: "#0c0d0f", roughness: 0.88 })),
    rim: revealing(new MeshStandardMaterial({ color: "#dde2e7", metalness: 0.75, roughness: 0.26 })),
    rimDark: revealing(new MeshStandardMaterial({ color: "#202327", metalness: 0.8, roughness: 0.45, side: DoubleSide })),
    brake: revealing(new MeshStandardMaterial({ color: "#686d73", metalness: 0.9, roughness: 0.5 })),
    mirror: revealing(new MeshStandardMaterial({ color: "#9aa4ad", metalness: 1, roughness: 0.02 })),
    liner: revealing(new MeshStandardMaterial({ color: "#040506", roughness: 1, side: DoubleSide }), false),
  };

  const body = buildBody();
  const shell = new Mesh(body.geometry, paint);
  shell.updateMatrixWorld();
  const car = new Group();
  car.add(shell, buildParts(body, m));
  const decals = buildDecals(shell);
  decals.traverse((o) => {
    if (o instanceof Mesh) revealing(o.material as Material);
  });
  car.add(decals);

  const reflection = car.clone();
  reflection.scale.y = -1;
  const floor = new Mesh(new PlaneGeometry(60, 60), new MeshBasicMaterial({ color: BACKGROUND, transparent: true, opacity: 0.8, depthWrite: false }));
  floor.rotation.x = -Math.PI / 2;
  floor.renderOrder = 1;
  const drawingMaterial = unrevealed(new LineBasicMaterial({ color: LINE, transparent: true, opacity: 0, toneMapped: false }));
  const drawing = lineDrawing(body, drawingMaterial);
  scene.add(car, reflection, floor, floorGlow(), contactShadow(), drawing);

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
  const bloom = new UnrealBloomPass(new Vector2(256, 256), 0.42, 0.35, 1.0);
  composer.addPass(bloom);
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
  const still = options.still || window.matchMedia("(prefers-reduced-motion: reduce)").matches;
  place(options.azimuth ?? (still ? 0.72 : 1.18));
  resize();
  const observer = new ResizeObserver(resize);
  observer.observe(host);

  let visible = true;
  const seen = new IntersectionObserver(([entry]) => {
    visible = entry.isIntersecting;
  });
  seen.observe(host);

  const start = performance.now();
  const ease = (t: number) => (t <= 0 ? 0 : t >= 1 ? 1 : t < 0.5 ? 4 * t * t * t : 1 - Math.pow(-2 * t + 2, 3) / 2);
  const span = (t: number, a: number, b: number) => ease((t - a) / (b - a));
  let paintTarget = new Color(PAINTS[0].colour);
  let frame = 0;
  let last = start;

  const tick = (now: number) => {
    frame = requestAnimationFrame(tick);
    if (!visible || document.hidden) return;
    const dt = Math.min(0.05, (now - last) / 1000);
    last = now;
    const t = (now - start) / 1000;

    if (still) {
      reveal.value = -10;
      drawing.visible = false;
    } else {
      drawingMaterial.opacity = 0.7 * span(t, 0, 0.9);
      reveal.value = HALF_L + 0.3 - (LENGTH + 0.6) * span(t, 0.7, 2.6);
      drawing.visible = t < 2.7;
      if (t < 2.6 && !touched) place(1.18 - 0.42 * span(t, 0, 2.6));
      else if (t < 2.7 && !touched) controls.autoRotate = true;
      if (!controls.autoRotate && idleSince && now - idleSince > 6000) {
        controls.autoRotate = true;
        idleSince = 0;
      }
    }
    controls.update(dt);
    paint.color.lerp(paintTarget, Math.min(1, dt * 6));
    trim.color.copy(paint.color);

    composer.render(dt);
  };
  frame = requestAnimationFrame(tick);

  return {
    setPaint(index) {
      const p = PAINTS[index];
      paintTarget = new Color(p.colour);
      paint.metalness = trim.metalness = p.metalness;
      paint.roughness = trim.roughness = p.roughness;
    },
    dispose() {
      cancelAnimationFrame(frame);
      observer.disconnect();
      seen.disconnect();
      controls.dispose();
      composer.dispose();
      buffer.dispose();
      scene.traverse((o: Object3D) => {
        if (o instanceof Mesh || o instanceof LineSegments) {
          o.geometry.dispose();
          const mats = Array.isArray(o.material) ? o.material : [o.material];
          for (const mat of mats) {
            for (const value of Object.values(mat)) if (value && (value as { isTexture?: boolean }).isTexture) (value as CanvasTexture).dispose();
            mat.dispose();
          }
        }
      });
      scene.environment?.dispose();
      renderer.dispose();
      renderer.domElement.remove();
    },
  };
}
