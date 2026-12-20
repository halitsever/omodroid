import { BufferGeometry, Float32BufferAttribute } from "three";

/** Omoda 5 (2023) in metres, from Chery's published figures: 4400 x 1830 x 1588 mm, 2630 mm wheelbase. */
export const LENGTH = 4.4;
export const WIDTH = 1.83;
export const HEIGHT = 1.588;
export const WHEELBASE = 2.63;
export const FRONT_AXLE = 1.27;
export const REAR_AXLE = FRONT_AXLE - WHEELBASE;
export const WHEEL_R = 0.347;
export const ARCH_R = 0.405;
export const TRACK = 1.6;
export const HALF_L = LENGTH / 2;
export const HALF_W = WIDTH / 2;

/** Points on the outline of one half of a cross-section, from the bottom centre over the side to the roof centre. */
export const SEGMENT_SAMPLES = 8;
const CONTROL_POINTS = 10;
export const HALF_RING = (CONTROL_POINTS - 1) * SEGMENT_SAMPLES + 1;
export const RING = HALF_RING * 2 - 1;

/** Monotone cubic through the points (Fritsch and Carlson), so the profiles never overshoot. */
function profile(points: [number, number][]) {
  const xs = points.map((p) => p[0]);
  const ys = points.map((p) => p[1]);
  const n = xs.length;
  const d: number[] = [];
  for (let i = 0; i < n - 1; i++) d.push((ys[i + 1] - ys[i]) / (xs[i + 1] - xs[i]));
  const m = [d[0]];
  for (let i = 1; i < n - 1; i++) m.push(d[i - 1] * d[i] <= 0 ? 0 : (d[i - 1] + d[i]) / 2);
  m.push(d[n - 2]);
  for (let i = 0; i < n - 1; i++) {
    if (d[i] === 0) {
      m[i] = m[i + 1] = 0;
      continue;
    }
    const a = m[i] / d[i];
    const b = m[i + 1] / d[i];
    const s = a * a + b * b;
    if (s > 9) {
      const t = 3 / Math.sqrt(s);
      m[i] = t * a * d[i];
      m[i + 1] = t * b * d[i];
    }
  }
  return (x: number) => {
    if (x <= xs[0]) return ys[0];
    if (x >= xs[n - 1]) return ys[n - 1];
    let i = 0;
    while (x > xs[i + 1]) i++;
    const h = xs[i + 1] - xs[i];
    const t = (x - xs[i]) / h;
    const t2 = t * t;
    const t3 = t2 * t;
    return (2 * t3 - 3 * t2 + 1) * ys[i] + (t3 - 2 * t2 + t) * h * m[i] + (-2 * t3 + 3 * t2) * ys[i + 1] + (t3 - t2) * h * m[i + 1];
  };
}

const smoothstep = (a: number, b: number, x: number) => {
  const t = Math.min(1, Math.max(0, (x - a) / (b - a)));
  return t * t * (3 - 2 * t);
};
const lerp = (a: number, b: number, t: number) => a + (b - a) * t;

/** Side view, rear (-x) to front (+x): the roof line, the window line and the underside. */
export const topY = profile([
  [-2.2, 1.0],
  [-2.14, 1.1],
  [-2.03, 1.24],
  [-1.9, 1.36],
  [-1.75, 1.43],
  [-1.45, 1.5],
  [-1.0, 1.555],
  [-0.4, HEIGHT],
  [0.05, 1.575],
  [0.2, 1.55],
  [0.45, 1.39],
  [0.75, 1.185],
  [1.02, 1.0],
  [1.4, 0.955],
  [1.85, 0.905],
  [2.1, 0.87],
  [2.2, 0.84],
]);

/** The window line rises toward the tail, so the side glass narrows to a point under the falling roof. */
export const beltY = profile([
  [-2.03, 1.24],
  [-1.85, 1.2],
  [-1.55, 1.15],
  [-1.0, 1.115],
  [-0.3, 1.085],
  [0.4, 1.05],
  [1.02, 1.0],
]);

export const bottomY = profile([
  [-2.2, 0.4],
  [-2.1, 0.3],
  [-1.9, 0.24],
  [-1.0, 0.2],
  [1.0, 0.19],
  [1.85, 0.22],
  [2.1, 0.26],
  [2.2, 0.31],
]);

const GLASS_START = -2.03;
const GLASS_END = 1.02;

export function greenhouse(x: number) {
  return x <= GLASS_START || x >= GLASS_END ? 0 : Math.max(0, topY(x) - beltY(x));
}

/** The front edge of the A-pillar in side view, from the base of the windscreen to the roof. */
export function pillarX(y: number) {
  return lerp(1.0, 0.13, (y - 1.0) / (1.54 - 1.0));
}

const FRONT_CORNER = { length: 0.3, power: 5.5 };
const REAR_CORNER = { length: 0.4, power: 3.4 };

/** Half width in plan view: straight sides, rounded superellipse corners front and rear. */
export function halfWidth(x: number) {
  const front = HALF_L - FRONT_CORNER.length;
  const rear = -HALF_L + REAR_CORNER.length;
  if (x > front) {
    const t = Math.min(1, (x - front) / FRONT_CORNER.length);
    return HALF_W * Math.pow(1 - Math.pow(t, FRONT_CORNER.power), 1 / FRONT_CORNER.power);
  }
  if (x < rear) {
    const t = Math.min(1, (rear - x) / REAR_CORNER.length);
    return HALF_W * Math.pow(1 - Math.pow(t, REAR_CORNER.power), 1 / REAR_CORNER.power);
  }
  return HALF_W;
}

type Point = [number, number];

/** Section control points as [share of the half width, height]. Over the bonnet the window points fold flat onto it. */
function controlPoints(x: number): Point[] {
  const yb = bottomY(x);
  const yt = topY(x);
  const gh = greenhouse(x);
  const w = smoothstep(0, 0.1, gh);
  const belt = gh > 0 ? beltY(x) : yt;
  const lowerTop = lerp(yt - 0.04, belt, w);
  const shoulder = yb + (lowerTop - yb) * 0.7;
  const bonnet: Point[] = [
    [0.93, yt - 0.016],
    [0.66, yt - 0.009],
    [0.34, yt - 0.002],
    [0, yt],
  ];
  const glass: Point[] = [
    [0.935, belt + 0.006],
    [0.7, yt - 0.115],
    [0.52, yt - 0.02],
    [0, yt],
  ];
  return [
    [0, yb],
    [0.8, yb],
    [0.955, yb + 0.05],
    [0.995, yb + 0.26],
    [1, shoulder],
    [0.985, lowerTop - 0.008],
    ...bonnet.map((b, i): Point => [lerp(b[0], glass[i][0], w), lerp(b[1], glass[i][1], w)]),
  ];
}

/** Uniform Catmull-Rom through the control points, mirrored at both ends so the halves meet smoothly. */
export function halfSection(x: number): Point[] {
  const p = controlPoints(x);
  const n = p.length;
  const at = (i: number): Point => (i < 0 ? [-p[1][0], p[1][1]] : i >= n ? [-p[n - 2][0], p[n - 2][1]] : p[i]);
  const out: Point[] = [];
  for (let i = 0; i < n - 1; i++) {
    const [p0, p1, p2, p3] = [at(i - 1), at(i), at(i + 1), at(i + 2)];
    for (let s = 0; s < SEGMENT_SAMPLES; s++) {
      const t = s / SEGMENT_SAMPLES;
      const t2 = t * t;
      const t3 = t2 * t;
      const c = (k: 0 | 1) => 0.5 * (2 * p1[k] + (-p0[k] + p2[k]) * t + (2 * p0[k] - 5 * p1[k] + 4 * p2[k] - p3[k]) * t2 + (-p0[k] + 3 * p1[k] - 3 * p2[k] + p3[k]) * t3);
      out.push([c(0), c(1)]);
    }
  }
  out.push(p[n - 1]);
  return out;
}

/** Stations along the car, dense where the rounded corners turn fastest. */
function stations() {
  const xs: number[] = [];
  const corner = (c: { length: number; power: number }, sign: 1 | -1) => {
    const out: number[] = [];
    for (let i = 0; i <= 44; i++) {
      const phi = (Math.PI / 2) * Math.pow(1 - i / 44, 1.5);
      out.push(sign * (HALF_L - c.length + c.length * Math.pow(Math.cos(phi), 2 / c.power)));
    }
    return out;
  };
  const rear = corner(REAR_CORNER, -1).reverse();
  const front = corner(FRONT_CORNER, 1);
  xs.push(...rear);
  const a = rear[rear.length - 1];
  const b = front[0];
  const steps = Math.ceil((b - a) / 0.02);
  for (let i = 1; i < steps; i++) xs.push(a + ((b - a) * i) / steps);
  xs.push(...front);
  return xs;
}

/** The point on the outer side of the body at height y, for parts that sit on the surface. */
export function sideZ(x: number, y: number) {
  const half = halfSection(x);
  const hw = halfWidth(x);
  for (let k = 1; k < SEGMENT_SAMPLES * 6; k++) {
    const [z0, y0] = half[k];
    const [z1, y1] = half[k + 1];
    if ((y - y0) * (y - y1) <= 0 && y1 !== y0) return lerp(z0, z1, (y - y0) / (y1 - y0)) * hw;
  }
  return hw;
}

export interface Body {
  geometry: BufferGeometry;
  /** Every station's ring of points, for the line drawing and the trims. */
  rings: Float32Array[];
  xs: number[];
}

const SIDE_GLASS_END = -1.66;
const REAR_GLASS_START = -1.8;

/**
 * Signed distances in metres to the glass and to the black pillars, positive inside. The shader turns them into
 * crisp edges, which per-triangle materials could only draw as steps.
 */
function zones(x: number, y: number) {
  const gh = greenhouse(x);
  const above = gh > 0 ? y - beltY(x) - 0.004 : -1;
  const sideTop = topY(x) - 0.115 - y;
  const pillar = pillarX(y);
  const windscreen = Math.min(above, x - pillar);
  const rearGlass = Math.min(above, REAR_GLASS_START - x);
  const side = Math.min(above, sideTop, pillar - 0.075 - x, x - SIDE_GLASS_END);
  const aPillar = Math.min(above, x - (pillar - 0.075), pillar - x, topY(x) - 0.03 - y);
  const dPillar = Math.min(above, sideTop, SIDE_GLASS_END - x, x - REAR_GLASS_START);
  return [Math.max(windscreen, rearGlass, side), Math.max(aPillar, dPillar)];
}

/** A sharp shoulder crease that rises toward the tail, with the door skin set back below it. */
function sculpt(x: number, y: number) {
  const crease = 0.8 + ((1.0 - x) / 2.8) * 0.06;
  const along = smoothstep(-2.05, -1.6, x) * (1 - smoothstep(1.5, 1.95, x));
  return 0.017 * along * (1 - smoothstep(crease - 0.008, crease + 0.004, y)) * smoothstep(0.36, 0.62, y);
}

/** Leans the nose and tail: the bumpers stand proud of the bonnet edge and the tailgate, as on the real car. */
function rake(x: number, y: number) {
  if (x > 1.75) return -(y - 0.48) * 0.15 * smoothstep(1.75, HALF_L, x);
  if (x < -1.75) return (y - 0.75) * 0.18 * smoothstep(-1.75, -HALF_L, x);
  return 0;
}

const archCut = (x: number, y: number, z: number) => Math.abs(z) > 0.42 && (Math.hypot(x - FRONT_AXLE, y - WHEEL_R) < ARCH_R || Math.hypot(x - REAR_AXLE, y - WHEEL_R) < ARCH_R);

/** One smooth shell for the whole body, lofted through the sections, with the wheel arches cut out. */
export function buildBody(): Body {
  const xs = stations();
  const rings: Float32Array[] = [];
  const positions: number[] = [];
  const zone: number[] = [];
  for (const x of xs) {
    const half = halfSection(x);
    const hw = halfWidth(x);
    const ring = new Float32Array(RING * 3);
    for (let k = 0; k < RING; k++) {
      const h = k < HALF_RING ? k : RING - 1 - k;
      const side = k < HALF_RING ? 1 : -1;
      ring[k * 3] = x + rake(x, half[h][1]);
      ring[k * 3 + 1] = half[h][1];
      ring[k * 3 + 2] = side * (half[h][0] * hw - (half[h][0] > 0.9 ? sculpt(x, half[h][1]) : 0));
      zone.push(...zones(x, half[h][1]));
    }
    rings.push(ring);
    positions.push(...ring);
  }

  const index: number[] = [];
  for (let s = 0; s < xs.length - 1; s++) {
    for (let k = 0; k < RING - 1; k++) {
      const a = s * RING + k;
      const b = (s + 1) * RING + k;
      const cx = (positions[a * 3] + positions[(b + 1) * 3]) / 2;
      const cy = (positions[a * 3 + 1] + positions[(b + 1) * 3 + 1]) / 2;
      const cz = (positions[a * 3 + 2] + positions[(b + 1) * 3 + 2]) / 2;
      if (cy < 0.85 && archCut(cx, cy, cz)) continue;
      index.push(a, b, a + 1, b, b + 1, a + 1);
    }
  }

  const geometry = new BufferGeometry();
  geometry.setAttribute("position", new Float32BufferAttribute(positions, 3));
  geometry.setAttribute("zone", new Float32BufferAttribute(zone, 2));
  geometry.setIndex(index);
  geometry.computeVertexNormals();
  return { geometry, rings, xs };
}
