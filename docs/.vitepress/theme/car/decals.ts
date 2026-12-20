import {
  CanvasTexture,
  Color,
  Euler,
  Group,
  Matrix4,
  Mesh,
  MeshPhysicalMaterial,
  MeshStandardMaterial,
  Raycaster,
  RepeatWrapping,
  SRGBColorSpace,
  type Texture,
  Vector3,
} from "three";
import { DecalGeometry } from "three/addons/geometries/DecalGeometry.js";
import { HALF_L } from "./body";

type Draw = (c: CanvasRenderingContext2D, w: number, h: number) => void;

function texture(w: number, h: number, draw: Draw, colour = true): Texture {
  const canvas = document.createElement("canvas");
  canvas.width = w;
  canvas.height = h;
  draw(canvas.getContext("2d")!, w, h);
  const t = new CanvasTexture(canvas);
  if (colour) t.colorSpace = SRGBColorSpace;
  t.anisotropy = 8;
  return t;
}

function roundRect(c: CanvasRenderingContext2D, x: number, y: number, w: number, h: number, r: number) {
  c.beginPath();
  c.roundRect(x, y, w, h, r);
}

/** The diamond grille: studs grow toward the centre, the way the Omoda 5's frameless grille fades out. */
const grille: Draw = (c, w, h) => {
  c.beginPath();
  c.moveTo(w * 0.15, h * 0.04);
  c.lineTo(w * 0.85, h * 0.04);
  c.quadraticCurveTo(w * 0.9, h * 0.04, w * 0.92, h * 0.16);
  c.lineTo(w * 0.985, h * 0.86);
  c.quadraticCurveTo(w * 0.99, h * 0.97, w * 0.94, h * 0.97);
  c.lineTo(w * 0.06, h * 0.97);
  c.quadraticCurveTo(w * 0.01, h * 0.97, w * 0.015, h * 0.86);
  c.lineTo(w * 0.08, h * 0.16);
  c.quadraticCurveTo(w * 0.1, h * 0.04, w * 0.15, h * 0.04);
  c.closePath();
  c.fillStyle = "#06080a";
  c.fill();
  c.save();
  c.clip();
  const step = 18;
  for (let row = 0; row * step < h + step; row++) {
    for (let col = -1; col * step < w + step; col++) {
      const x = col * step + (row % 2 ? step / 2 : 0);
      const y = row * step * 0.9;
      const dx = (x - w / 2) / (w / 2);
      const dy = y / h;
      const s = 6.2 * Math.max(0, 1 - Math.hypot(dx * 0.9, (dy - 0.45) * 1.4) * 0.7);
      if (s < 1) continue;
      const g = c.createLinearGradient(x - s, y - s, x + s, y + s);
      g.addColorStop(0, "#c9d0d8");
      g.addColorStop(0.5, "#6e767f");
      g.addColorStop(1, "#1c2025");
      c.fillStyle = g;
      c.beginPath();
      c.moveTo(x, y - s);
      c.lineTo(x + s, y);
      c.lineTo(x, y + s);
      c.lineTo(x - s, y);
      c.closePath();
      c.fill();
    }
  }
  c.restore();
  c.lineWidth = 5;
  c.strokeStyle = "rgba(0,0,0,0.9)";
  c.stroke();
};

/** A slim black light housing; lit = the bright parts only, for the emissive map. */
const drl =
  (lit: boolean): Draw =>
  (c, w, h) => {
    if (!lit) {
      c.fillStyle = "#040506";
      roundRect(c, 0, h * 0.1, w, h * 0.8, h * 0.4);
      c.fill();
    }
    c.strokeStyle = lit ? "#ffffff" : "#e9f1ff";
    c.lineCap = "round";
    c.lineWidth = h * 0.16;
    c.beginPath();
    c.moveTo(w * 0.05, h * 0.62);
    c.quadraticCurveTo(w * 0.55, h * 0.48, w * 0.96, h * 0.3);
    c.stroke();
  };

const headlight =
  (lit: boolean): Draw =>
  (c, w, h) => {
    if (!lit) {
      c.fillStyle = "#050607";
      roundRect(c, w * 0.02, h * 0.08, w * 0.96, h * 0.84, h * 0.3);
      c.fill();
      const g = c.createLinearGradient(0, 0, 0, h);
      g.addColorStop(0, "rgba(160,175,190,0.35)");
      g.addColorStop(0.5, "rgba(20,24,28,0)");
      c.fillStyle = g;
      c.fill();
    }
    for (let i = 0; i < 3; i++) {
      const x = w * (0.2 + i * 0.3);
      const y = h * 0.5;
      c.beginPath();
      c.arc(x, y, h * (lit ? 0.12 : 0.24), 0, Math.PI * 2);
      c.fillStyle = lit ? "#ffffff" : "#1b2026";
      c.fill();
      if (!lit) {
        c.lineWidth = 3;
        c.strokeStyle = "#8d98a3";
        c.stroke();
      }
    }
  };

/** The full-width tail light: a dark red lens with a thin lit line, wider at the corners. */
const tail =
  (lit: boolean, corner: boolean): Draw =>
  (c, w, h) => {
    if (!lit) {
      c.fillStyle = "#1a0405";
      roundRect(c, 0, h * 0.2, w, h * 0.6, h * 0.3);
      c.fill();
    }
    c.fillStyle = lit ? "#ffffff" : "#ff3b30";
    if (corner) {
      roundRect(c, w * 0.04, h * 0.38, w * 0.92, h * 0.24, h * 0.12);
      c.fill();
      roundRect(c, w * 0.6, h * 0.24, w * 0.34, h * 0.08, h * 0.04);
      c.fill();
    } else {
      c.fillRect(0, h * 0.45, w, h * 0.1);
    }
  };

const blackBand =
  (silver: boolean): Draw =>
  (c, w, h) => {
    c.fillStyle = "#0b0d10";
    roundRect(c, w * 0.01, h * 0.05, w * 0.98, h * 0.9, h * 0.3);
    c.fill();
    if (silver) {
      const g = c.createLinearGradient(0, h * 0.6, 0, h * 0.85);
      g.addColorStop(0, "#d5dbe1");
      g.addColorStop(1, "#7a838c");
      c.fillStyle = g;
      roundRect(c, w * 0.22, h * 0.62, w * 0.56, h * 0.2, h * 0.1);
      c.fill();
    }
  };

/** Door shut lines and flush handles on the right side, in metres mapped to the decal box. */
const SIDE = { x0: -1.35, x1: 1.05, y0: 0.24, y1: 1.12 };
const doors: Draw = (c, w, h) => {
  const px = (x: number) => ((x - SIDE.x0) / (SIDE.x1 - SIDE.x0)) * w;
  const py = (y: number) => (1 - (y - SIDE.y0) / (SIDE.y1 - SIDE.y0)) * h;
  c.strokeStyle = "rgba(4,5,6,0.85)";
  c.lineWidth = 4;
  c.lineCap = "round";
  const line = (points: [number, number][]) => {
    c.beginPath();
    points.forEach(([x, y], i) => (i ? c.lineTo(px(x), py(y)) : c.moveTo(px(x), py(y))));
    c.stroke();
  };
  line([
    [0.965, 1.02],
    [0.955, 0.76],
  ]);
  line([
    [-0.12, 1.06],
    [-0.08, 0.36],
  ]);
  line([
    [-1.06, 1.09],
    [-1.0, 0.86],
    [-0.93, 0.7],
  ]);
  line([
    [0.79, 0.355],
    [-0.88, 0.355],
  ]);
  for (const x of [0.28, -0.84]) {
    c.fillStyle = "rgba(6,7,8,0.75)";
    roundRect(c, px(x), py(0.945), px(x + 0.17) - px(x), py(0.92) - py(0.945), 6);
    c.fill();
    c.fillStyle = "rgba(220,226,232,0.55)";
    c.fillRect(px(x) + 6, py(0.945) + 3, px(x + 0.17) - px(x) - 12, 3);
  }
};

const decalMaterial = (map: Texture, extra: ConstructorParameters<typeof MeshPhysicalMaterial>[0] = {}) =>
  new MeshPhysicalMaterial({ map, transparent: true, depthWrite: false, polygonOffset: true, polygonOffsetFactor: -4, polygonOffsetUnits: -4, roughness: 0.25, ...extra });

const lamp = (map: Texture, lit: Texture, colour: string, intensity: number) =>
  decalMaterial(map, { emissive: new Color(colour), emissiveMap: lit, emissiveIntensity: intensity, roughness: 0.08, clearcoat: 1, metalness: 0.2 });

/** Finds the body surface near a point, coming in along a guess of its normal, and lays a decal there facing out. */
function stick(body: Mesh, near: [number, number, number], out: [number, number, number], size: Vector3, material: MeshPhysicalMaterial | MeshStandardMaterial, spin = 0) {
  const n = new Vector3(...out).normalize();
  const from = new Vector3(...near).addScaledVector(n, 1.5);
  const hit = new Raycaster(from, n.clone().negate()).intersectObject(body, false)[0];
  if (!hit?.face) return null;
  const normal = hit.face.normal.clone();
  const look = new Matrix4().lookAt(hit.point.clone().add(normal), hit.point, new Vector3(0, 1, 0));
  const orientation = new Euler().setFromRotationMatrix(look);
  orientation.z += spin;
  return new Mesh(new DecalGeometry(body, hit.point, orientation, size), material);
}

export function buildDecals(body: Mesh) {
  const group = new Group();
  const add = (mesh: Mesh | null) => mesh && group.add(mesh);
  // Rays down the centre line would run along the seam where the two halves meet, so they keep a hair to one side.
  const c = 0.003;

  add(stick(body, [HALF_L, 0.54, c], [1, 0, 0], new Vector3(1.36, 0.4, 0.5), decalMaterial(texture(1024, 320, grille), { metalness: 0.6, roughness: 0.3, clearcoat: 0.6 })));
  add(stick(body, [HALF_L, 0.335, c], [1, 0, 0], new Vector3(1.0, 0.06, 0.4), decalMaterial(texture(512, 48, blackBand(true)), { metalness: 0.5 })));

  for (const side of [1, -1]) {
    const mirrored = (t: Texture) => {
      if (side === -1) {
        t.wrapS = RepeatWrapping;
        t.repeat.x = -1;
        t.offset.x = 1;
      }
      return t;
    };
    const drlMat = lamp(mirrored(texture(512, 64, drl(false))), mirrored(texture(512, 64, drl(true), false)), "#eef4ff", 3.2);
    add(stick(body, [2.08, 0.8, side * 0.62], [1, 0.25, side * 0.55], new Vector3(0.5, 0.075, 0.4), drlMat, side * 0.06));
    const headMat = lamp(mirrored(texture(384, 160, headlight(false))), mirrored(texture(384, 160, headlight(true), false)), "#f3f7ff", 1.2);
    add(stick(body, [2.1, 0.6, side * 0.7], [1, 0, side * 0.9], new Vector3(0.3, 0.13, 0.35), headMat));
    const cornerMat = lamp(mirrored(texture(384, 96, tail(false, true))), mirrored(texture(384, 96, tail(true, true), false)), "#ff2a1f", 2.6);
    add(stick(body, [-2.08, 0.98, side * 0.72], [-1, 0, side * 1.1], new Vector3(0.38, 0.11, 0.35), cornerMat));
    const doorMat = new MeshStandardMaterial({
      map: mirrored(texture(2048, 750, doors)),
      transparent: true,
      depthWrite: false,
      polygonOffset: true,
      polygonOffsetFactor: -4,
      polygonOffsetUnits: -4,
      roughness: 0.4,
    });
    const centre = new Vector3((SIDE.x0 + SIDE.x1) / 2, (SIDE.y0 + SIDE.y1) / 2, side * 0.9);
    const orientation = new Euler(0, side === 1 ? 0 : Math.PI, 0);
    group.add(new Mesh(new DecalGeometry(body, centre, orientation, new Vector3(SIDE.x1 - SIDE.x0, SIDE.y1 - SIDE.y0, 0.6)), doorMat));
  }

  add(
    stick(
      body,
      [-HALF_L, 0.98, c],
      [-1, 0, 0],
      new Vector3(1.2, 0.05, 0.5),
      lamp(texture(1024, 48, tail(false, false)), texture(1024, 48, tail(true, false), false), "#ff2a1f", 2.6),
    ),
  );
  add(stick(body, [-HALF_L, 0.5, c], [-1, 0, 0], new Vector3(1.4, 0.16, 0.5), decalMaterial(texture(768, 96, blackBand(true)), { metalness: 0.4 })));
  return group;
}
