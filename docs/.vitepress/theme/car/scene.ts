import {
  ACESFilmicToneMapping,
  BackSide,
  BoxGeometry,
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
  RepeatWrapping,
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
import { FRONT_AXLE, HALF_L, HALF_W, HEIGHT, LENGTH, REAR_AXLE, WHEELBASE, WIDTH, buildBody } from "./body";
import { buildDecals } from "./decals";
import { buildParts, lineDrawing } from "./parts";

const BACKGROUND = "#141b25";
const AMBER = "#f5a524";
const LINE = "#a9b6c9";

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
        "#include <emissivemap_fragment>\n  totalEmissiveRadiance += vec3(1.0, 0.62, 0.12) * 6.0 * smoothstep(0.07, 0.0, vReveal.x - uReveal);",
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

/** A dark studio with long soft boxes, so the paint reflects light strips and one amber edge from the site. */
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
  box(2.4, 7, AMBER, 1.8, [-12, 3, 5]);
  const floor = new Mesh(new PlaneGeometry(60, 60), new MeshBasicMaterial({ color: "#2b3542" }));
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

/** The site's own sheet grid, laid on the studio floor: a line every 0.24 m and a heavier one every 1.2 m. */
function floorGrid() {
  const t = canvasTexture(600, 600, (c) => {
    c.strokeStyle = "rgba(169,182,201,0.16)";
    c.lineWidth = 2;
    for (let i = 0; i <= 5; i++) {
      c.beginPath();
      c.moveTo(i * 120, 0);
      c.lineTo(i * 120, 600);
      c.moveTo(0, i * 120);
      c.lineTo(600, i * 120);
      c.stroke();
    }
    c.strokeStyle = "rgba(169,182,201,0.32)";
    c.lineWidth = 3;
    c.strokeRect(0, 0, 600, 600);
  });
  t.wrapS = t.wrapT = RepeatWrapping;
  t.repeat.set(40 / 1.2, 40 / 1.2);
  t.anisotropy = 8;
  const grid = new Mesh(new PlaneGeometry(40, 40), new MeshBasicMaterial({ map: t, transparent: true, depthWrite: false }));
  grid.rotation.x = -Math.PI / 2;
  grid.position.y = 0.001;
  grid.renderOrder = 2;
  return grid;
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

interface Dimension {
  label: HTMLSpanElement;
  at: Vector3;
}

/** Dimension lines in the style of the site's drawings, laid out for a camera at the front right; they mirror to stay on the near side. */
function dimensions(host: HTMLElement) {
  const group = new Group();
  const amber = new MeshBasicMaterial({ color: AMBER, toneMapped: false, transparent: true, opacity: 0 });
  const thin = new MeshBasicMaterial({ color: LINE, toneMapped: false, transparent: true, opacity: 0 });
  const floorLine = (x0: number, z0: number, x1: number, z1: number, m: MeshBasicMaterial, width = 0.012) => {
    const len = Math.hypot(x1 - x0, z1 - z0);
    const mesh = new Mesh(new PlaneGeometry(len, width), m);
    mesh.rotation.set(-Math.PI / 2, 0, -Math.atan2(z1 - z0, x1 - x0));
    mesh.position.set((x0 + x1) / 2, 0.004, (z0 + z1) / 2);
    group.add(mesh);
  };
  const tick = (x: number, z: number) => {
    const mesh = new Mesh(new PlaneGeometry(0.13, 0.014), amber);
    mesh.rotation.set(-Math.PI / 2, 0, Math.PI / 4);
    mesh.position.set(x, 0.005, z);
    group.add(mesh);
  };
  const post = (x: number, y0: number, y1: number, z: number, m: MeshBasicMaterial, size = 0.012) => {
    const mesh = new Mesh(new BoxGeometry(size, y1 - y0, size), m);
    mesh.position.set(x, (y0 + y1) / 2, z);
    group.add(mesh);
  };
  const rail = (x0: number, x1: number, y: number, z: number, m: MeshBasicMaterial) => {
    const mesh = new Mesh(new BoxGeometry(x1 - x0, 0.008, 0.008), m);
    mesh.position.set((x0 + x1) / 2, y, z);
    group.add(mesh);
  };

  const zLength = HALF_W + 0.62;
  const zBase = HALF_W + 0.34;
  floorLine(-HALF_L, zLength, HALF_L, zLength, amber);
  tick(-HALF_L, zLength);
  tick(HALF_L, zLength);
  for (const x of [-HALF_L, HALF_L]) floorLine(x, HALF_W + 0.1, x, zLength + 0.08, thin, 0.006);
  floorLine(REAR_AXLE, zBase, FRONT_AXLE, zBase, amber);
  tick(REAR_AXLE, zBase);
  tick(FRONT_AXLE, zBase);
  for (const x of [REAR_AXLE, FRONT_AXLE]) floorLine(x, HALF_W + 0.05, x, zBase + 0.08, thin, 0.006);
  const xWidth = HALF_L + 0.5;
  floorLine(xWidth, -HALF_W, xWidth, HALF_W, amber);
  tick(xWidth, -HALF_W);
  tick(xWidth, HALF_W);
  for (const z of [-HALF_W, HALF_W]) floorLine(HALF_L - 0.25, z, xWidth + 0.08, z, thin, 0.006);
  const xHeight = -HALF_L - 0.45;
  post(xHeight, 0, HEIGHT, zLength, amber);
  rail(xHeight - 0.08, -0.7, HEIGHT, zLength, thin);

  const label = (text: string, at: Vector3) => {
    const span = document.createElement("span");
    span.className = "car-dim";
    span.textContent = text;
    host.append(span);
    return { label: span, at };
  };
  const labels: Dimension[] = [
    label(String(LENGTH * 1000), new Vector3(0.55, 0, zLength)),
    label(String(WHEELBASE * 1000), new Vector3((FRONT_AXLE + REAR_AXLE) / 2 - 0.3, 0, zBase)),
    label(String(WIDTH * 1000), new Vector3(xWidth, 0, 0.25)),
    label(String(HEIGHT * 1000), new Vector3(xHeight, HEIGHT * 0.6, zLength)),
  ];
  return { group, labels, materials: [amber, thin] };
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
  const dims = dimensions(host);
  scene.add(car, reflection, floor, floorGrid(), contactShadow(), drawing, dims.group);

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
    distance = Math.max(3.6 / (vertical * camera.aspect), 1.55 / vertical);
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
  let side = new Vector2(1, 1);
  let dimFade = still ? 1 : 0;
  let paintTarget = new Color(PAINTS[0].colour);
  let frame = 0;
  let last = start;
  const projected = new Vector3();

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
      dimFade = Math.min(1, dimFade + (t > 2.3 ? dt * 2 : 0));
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

    const want = new Vector2(Math.sign(camera.position.x) || 1, Math.sign(camera.position.z) || 1);
    const flipping = !want.equals(side);
    if (flipping) dimFade = Math.max(0, dimFade - dt * 5);
    if (flipping && dimFade === 0) {
      side = want;
      dims.group.scale.set(side.x, 1, side.y);
    } else if (!flipping && (still || t > 2.3)) dimFade = Math.min(1, dimFade + dt * 3);
    dims.materials[0].opacity = 0.95 * dimFade;
    dims.materials[1].opacity = 0.55 * dimFade;

    composer.render(dt);

    const w = host.clientWidth;
    const h = host.clientHeight;
    for (const d of dims.labels) {
      projected.set(d.at.x * side.x, d.at.y, d.at.z * side.y).project(camera);
      const hidden = projected.z > 1;
      d.label.style.opacity = hidden ? "0" : String(dimFade);
      d.label.style.transform = `translate(${((projected.x + 1) / 2) * w}px, ${((1 - projected.y) / 2) * h}px) translate(-50%, -50%)`;
    }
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
      for (const d of dims.labels) d.label.remove();
    },
  };
}
