import * as THREE from "three";
import { OrbitControls } from "three/addons/controls/OrbitControls.js";
import { RoomEnvironment } from "three/addons/environments/RoomEnvironment.js";
import { GLTFLoader } from "three/addons/loaders/GLTFLoader.js";
import { DRACOLoader } from "three/addons/loaders/DRACOLoader.js";
import { MeshoptDecoder } from "three/addons/libs/meshopt_decoder.module.js";

const THREE_BASE = new URL("./vendor/three/", document.baseURI).href;
const stage = document.getElementById("stage");
const hero = document.getElementById("hero");
const hint = document.getElementById("drag-hint");
const note = document.getElementById("studio-note");
const dropZone = document.getElementById("drop-zone");
const reduce = matchMedia("(prefers-reduced-motion: reduce)").matches;
const coarse = matchMedia("(pointer: coarse)").matches;
const esc = (s) => String(s).replace(/[&<>"']/g, (c) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c]));

/* ---------- Rendu ---------- */
const renderer = new THREE.WebGLRenderer({ antialias: true, alpha: true, powerPreference: "high-performance" });
renderer.setPixelRatio(Math.min(window.devicePixelRatio, 2));
renderer.setClearColor(0x000000, 0);
renderer.toneMapping = THREE.ACESFilmicToneMapping;
renderer.toneMappingExposure = 1.05;
renderer.domElement.setAttribute("role", "img");
renderer.domElement.setAttribute("aria-label", "Voiture en 3D. Clique et glisse pour la faire tourner.");
stage.appendChild(renderer.domElement);

const scene = new THREE.Scene();
const pmrem = new THREE.PMREMGenerator(renderer);
scene.environment = pmrem.fromScene(new RoomEnvironment(), 0.04).texture;
scene.add(new THREE.HemisphereLight(0xffffff, 0xa6b1c8, 0.6));
const key = new THREE.DirectionalLight(0xffffff, 2.2);
key.position.set(4, 8, 5);
scene.add(key);
const back = new THREE.DirectionalLight(0xffffff, 1.2);
back.position.set(-6, 4, -5);
scene.add(back);

const camera = new THREE.PerspectiveCamera(28, 1, 0.1, 100);
camera.position.set(7.4, 2.7, 8.2);
const controls = new OrbitControls(camera, renderer.domElement);
controls.target.set(0, 0.8, 0);
controls.enableZoom = false;
controls.enablePan = false;
controls.enableDamping = true;
controls.dampingFactor = 0.06;
controls.minPolarAngle = 0.95;
controls.maxPolarAngle = 1.48;
controls.autoRotate = !reduce;
controls.autoRotateSpeed = 0.8;
if (coarse) {
  controls.enabled = false;
  renderer.domElement.style.touchAction = "pan-y";
}
let resumeTimer;
controls.addEventListener("start", () => {
  if (hint) hint.classList.add("off");
  controls.autoRotate = false;
  clearTimeout(resumeTimer);
});
controls.addEventListener("end", () => {
  resumeTimer = setTimeout(() => { controls.autoRotate = !reduce; }, 2500);
});

/* ---------- Plateau du studio ---------- */
const table = new THREE.Group();
scene.add(table);
const disc = new THREE.Mesh(
  new THREE.CylinderGeometry(3.2, 3.2, 0.06, 128),
  new THREE.MeshStandardMaterial({ color: 0xf7f9fc, roughness: 0.5, metalness: 0 })
);
disc.position.y = -0.031;
table.add(disc);
const ring = new THREE.Mesh(new THREE.RingGeometry(3.02, 3.07, 128), new THREE.MeshBasicMaterial({ color: 0x9c8565 /* anneau doré */ }));
ring.rotation.x = -Math.PI / 2;
ring.position.y = 0.002;
table.add(ring);

const shadowTex = (() => {
  const c = document.createElement("canvas");
  c.width = c.height = 256;
  const g = c.getContext("2d");
  const grd = g.createRadialGradient(128, 128, 0, 128, 128, 128);
  grd.addColorStop(0, "rgba(0,0,0,0.6)");
  grd.addColorStop(0.55, "rgba(0,0,0,0.28)");
  grd.addColorStop(1, "rgba(0,0,0,0)");
  g.fillStyle = grd;
  g.fillRect(0, 0, 256, 256);
  return new THREE.CanvasTexture(c);
})();

/* ---------- Matières de la voiture simplifiée ---------- */
const M = {
  glass: new THREE.MeshPhysicalMaterial({ color: 0x121a24, metalness: 0.2, roughness: 0.05, clearcoat: 1, clearcoatRoughness: 0.03 }),
  trim: new THREE.MeshStandardMaterial({ color: 0x16181c, roughness: 0.55, metalness: 0.3 }),
  rubber: new THREE.MeshStandardMaterial({ color: 0x121315, roughness: 0.9, metalness: 0 }),
  rim: new THREE.MeshStandardMaterial({ color: 0xd3d8df, roughness: 0.2, metalness: 1 }),
  rimDark: new THREE.MeshStandardMaterial({ color: 0x2a2e35, roughness: 0.4, metalness: 0.8 }),
  head: new THREE.MeshStandardMaterial({ color: 0xffffff, emissive: 0xfff2d0, emissiveIntensity: 2.5 }),
  tail: new THREE.MeshStandardMaterial({ color: 0x400000, emissive: 0xff2414, emissiveIntensity: 2.4 }),
  shadow: new THREE.MeshBasicMaterial({ map: shadowTex, transparent: true, depthWrite: false })
};

/* ---------- Silhouettes de la voiture simplifiée (en mètres, l'avant vers +x) ---------- */
const P = {
  coupe: {
    len: 4.45, rw: 0.33, ra: 0.44, wf: 1.38, wr: -1.32, bottom: 0.2, bodyW: 1.8, cabW: 1.38,
    lower: [[2.12, 0.2], [2.2, 0.38], [2.19, 0.6], [2.0, 0.74], [1.5, 0.83], [0.8, 0.88], [0, 0.9], [-1.0, 0.92], [-1.7, 0.94], [-2.06, 0.9], [-2.19, 0.74], [-2.18, 0.4], [-2.1, 0.2]],
    cabin: [[0.95, 0.84], [0.7, 1.0], [0.36, 1.18], [0.0, 1.28], [-0.5, 1.30], [-1.0, 1.24], [-1.45, 1.06], [-1.78, 0.9], [-1.78, 0.84]],
    roof: [[0.3, 1.205], [0.0, 1.28], [-0.5, 1.30], [-0.95, 1.245]],
    bp: [-0.4, 0.92, 1.3], mirror: [0.82, 0.98], head: [2.24, 0.62], tail: [-2.25, 0.8], grille: [2.22, 0.36]
  },
  suv: {
    len: 4.7, rw: 0.38, ra: 0.5, wf: 1.42, wr: -1.38, bottom: 0.3, bodyW: 1.92, cabW: 1.62,
    lower: [[2.24, 0.3], [2.32, 0.52], [2.31, 0.86], [2.12, 1.0], [1.5, 1.06], [0.5, 1.1], [-1.0, 1.12], [-2.0, 1.13], [-2.28, 1.06], [-2.32, 0.7], [-2.25, 0.3]],
    cabin: [[1.42, 1.04], [1.12, 1.28], [0.78, 1.58], [0.42, 1.68], [-0.6, 1.70], [-1.6, 1.69], [-2.06, 1.62], [-2.2, 1.36], [-2.22, 1.08], [-2.22, 1.04]],
    roof: [[0.6, 1.64], [0.42, 1.68], [-0.6, 1.70], [-1.6, 1.69], [-2.0, 1.635]],
    bp: [-0.3, 1.1, 1.7], mirror: [1.22, 1.2], head: [2.38, 0.9], tail: [-2.38, 1.0], grille: [2.36, 0.62], rails: true
  },
  hatch: {
    len: 4.0, rw: 0.31, ra: 0.42, wf: 1.22, wr: -1.2, bottom: 0.2, bodyW: 1.72, cabW: 1.36,
    lower: [[1.92, 0.2], [1.98, 0.38], [1.96, 0.6], [1.75, 0.74], [1.2, 0.82], [0.4, 0.86], [-0.8, 0.89], [-1.6, 0.92], [-1.92, 0.86], [-1.96, 0.5], [-1.9, 0.2]],
    cabin: [[1.0, 0.82], [0.75, 1.02], [0.42, 1.3], [0.05, 1.42], [-0.9, 1.44], [-1.5, 1.4], [-1.8, 1.18], [-1.88, 0.92], [-1.88, 0.86]],
    roof: [[0.32, 1.34], [0.05, 1.42], [-0.9, 1.44], [-1.45, 1.405]],
    bp: [-0.35, 0.9, 1.44], mirror: [0.86, 0.98], head: [2.03, 0.62], tail: [-2.02, 0.84], grille: [2.02, 0.36]
  },
  pickup: {
    len: 5.4, rw: 0.39, ra: 0.51, wf: 1.62, wr: -1.56, bottom: 0.3, bodyW: 1.94, cabW: 1.64,
    lower: [[2.55, 0.3], [2.63, 0.55], [2.62, 0.92], [2.42, 1.05], [1.8, 1.11], [1.0, 1.13], [0, 1.15], [-1.5, 1.16], [-2.5, 1.16], [-2.63, 1.1], [-2.64, 0.6], [-2.57, 0.3]],
    cabin: [[1.48, 1.08], [1.16, 1.32], [0.82, 1.68], [0.46, 1.78], [-0.6, 1.80], [-0.86, 1.74], [-0.94, 1.42], [-0.95, 1.12], [-0.95, 1.08]],
    roof: [[0.62, 1.745], [0.46, 1.78], [-0.6, 1.80], [-0.8, 1.765]],
    bp: [0.1, 1.14, 1.8], mirror: [1.3, 1.24], head: [2.69, 0.95], tail: [-2.7, 0.98], grille: [2.68, 0.66], bed: true
  }
};

const V = (x, y) => new THREE.Vector2(x, y);

function lowerShape(p) {
  const s = new THREE.Shape();
  const pts = p.lower;
  s.moveTo(pts[0][0], pts[0][1]);
  s.splineThru(pts.slice(1).map(([x, y]) => V(x, y)));
  const cy = p.rw, yb = p.bottom;
  const th = Math.asin((yb - cy) / p.ra);
  s.lineTo(p.wr - p.ra * Math.cos(th), yb);
  s.absarc(p.wr, cy, p.ra, Math.PI - th, th, true);
  s.lineTo(p.wf - p.ra * Math.cos(th), yb);
  s.absarc(p.wf, cy, p.ra, Math.PI - th, th, true);
  s.lineTo(pts[0][0], pts[0][1]);
  return s;
}
function smoothShape(pts) {
  const s = new THREE.Shape();
  s.moveTo(pts[0][0], pts[0][1]);
  s.splineThru(pts.slice(1, -1).map(([x, y]) => V(x, y)));
  const l = pts[pts.length - 1];
  s.lineTo(l[0], l[1]);
  s.closePath();
  return s;
}
function roofShape(pts) {
  const up = pts.map(([x, y]) => V(x, y + 0.06));
  const lo = pts.map(([x, y]) => V(x, y - 0.04)).reverse();
  const s = new THREE.Shape();
  s.moveTo(up[0].x, up[0].y);
  s.splineThru(up.slice(1));
  s.lineTo(lo[0].x, lo[0].y);
  s.splineThru(lo.slice(1));
  s.closePath();
  return s;
}
function extrude(shape, width, bevel, mat) {
  const depth = Math.max(0.01, width - bevel * 2);
  const g = new THREE.ExtrudeGeometry(shape, {
    depth, bevelEnabled: true, bevelThickness: bevel, bevelSize: bevel * 0.7,
    bevelSegments: 6, curveSegments: 40
  });
  g.translate(0, 0, -depth / 2);
  return new THREE.Mesh(g, mat);
}
function box(w, h, d, mat, x, y, z) {
  const m = new THREE.Mesh(new THREE.BoxGeometry(w, h, d), mat);
  m.position.set(x, y, z);
  return m;
}
function wheel(rw, side) {
  const g = new THREE.Group();
  const spin = new THREE.Group();
  g.add(spin);
  const tw = 0.27;
  const tire = new THREE.Mesh(new THREE.CylinderGeometry(rw - 0.02, rw - 0.02, tw - 0.06, 48), M.rubber);
  tire.rotation.x = Math.PI / 2;
  spin.add(tire);
  [-1, 1].forEach((s) => {
    const t = new THREE.Mesh(new THREE.TorusGeometry(rw - 0.05, 0.05, 14, 48), M.rubber);
    t.position.z = s * (tw / 2 - 0.05);
    spin.add(t);
  });
  const rimR = rw * 0.64;
  const barrel = new THREE.Mesh(new THREE.CylinderGeometry(rimR, rimR, 0.04, 40), M.rimDark);
  barrel.rotation.x = Math.PI / 2;
  barrel.position.z = tw / 2 - 0.02;
  spin.add(barrel);
  for (let k = 0; k < 5; k++) {
    const a = (k * 2 * Math.PI) / 5;
    const sp = new THREE.Mesh(new THREE.BoxGeometry(0.07, rimR * 0.95, 0.035), M.rim);
    sp.position.set(-Math.sin(a) * rimR * 0.47, Math.cos(a) * rimR * 0.47, tw / 2 + 0.005);
    sp.rotation.z = a;
    spin.add(sp);
  }
  const lip = new THREE.Mesh(new THREE.TorusGeometry(rimR, 0.022, 8, 48), M.rim);
  lip.position.z = tw / 2;
  spin.add(lip);
  const hub = new THREE.Mesh(new THREE.CylinderGeometry(rw * 0.13, rw * 0.13, 0.05, 24), M.rim);
  hub.rotation.x = Math.PI / 2;
  hub.position.z = tw / 2 + 0.01;
  spin.add(hub);
  if (side < 0) g.rotation.y = Math.PI;
  return { g, spin, side };
}
function lum(hex) {
  const n = parseInt(hex.slice(1), 16);
  return (0.2126 * ((n >> 16) & 255) + 0.7152 * ((n >> 8) & 255) + 0.0722 * (n & 255)) / 255;
}

function buildToyCar(data) {
  const p = P[data.shape] || P.suv;
  const paint = new THREE.MeshPhysicalMaterial({
    color: new THREE.Color(data.color),
    metalness: lum(data.color) > 0.6 ? 0.1 : 0.5,
    roughness: 0.3, clearcoat: 1, clearcoatRoughness: 0.05
  });
  const group = new THREE.Group();
  group.add(extrude(lowerShape(p), p.bodyW, 0.1, paint));
  group.add(extrude(smoothShape(p.cabin), p.cabW, 0.05, M.glass));
  group.add(extrude(roofShape(p.roof), p.cabW + 0.05, 0.025, paint));
  group.add(box(0.1, p.bp[2] - p.bp[1], p.cabW + 0.04, paint, p.bp[0], (p.bp[1] + p.bp[2]) / 2, 0));

  const zm = p.cabW / 2 + 0.1;
  group.add(box(0.16, 0.09, 0.16, paint, p.mirror[0], p.mirror[1], zm));
  group.add(box(0.16, 0.09, 0.16, paint, p.mirror[0], p.mirror[1], -zm));

  const zh = p.bodyW / 2 - 0.3;
  group.add(box(0.1, 0.075, 0.42, M.head, p.head[0], p.head[1], zh));
  group.add(box(0.1, 0.075, 0.42, M.head, p.head[0], p.head[1], -zh));
  group.add(box(0.1, 0.06, p.bodyW - 0.24, M.tail, p.tail[0], p.tail[1], 0));
  group.add(box(0.08, 0.2, p.bodyW * 0.5, M.trim, p.grille[0], p.grille[1], 0));

  if (p.rails) {
    const y = 1.70 + 0.1;
    group.add(box(2.1, 0.04, 0.05, M.trim, -0.75, y, p.cabW / 2 - 0.12));
    group.add(box(2.1, 0.04, 0.05, M.trim, -0.75, y, -(p.cabW / 2 - 0.12)));
  }
  if (p.bed) {
    group.add(box(1.45, 0.02, p.bodyW - 0.3, M.trim, -1.76, 1.16 + 0.075, 0));
    group.add(box(0.03, 0.5, p.bodyW + 0.01, M.trim, -1.0, 0.92, 0));
  }

  const wheels = [];
  const zw = p.bodyW / 2 - 0.17;
  [[p.wf, 1], [p.wf, -1], [p.wr, 1], [p.wr, -1]].forEach(([x, side]) => {
    const w = wheel(p.rw, side);
    w.g.position.set(x, p.rw, side * zw);
    group.add(w.g);
    wheels.push({ spin: w.spin, side, r: p.rw });
  });

  const sh = new THREE.Mesh(new THREE.PlaneGeometry(1, 1), M.shadow);
  sh.rotation.x = -Math.PI / 2;
  sh.position.y = 0.004;
  sh.scale.set(p.len * 1.25, p.bodyW * 1.9, 1);
  group.add(sh);

  return { id: data.id, group, wheels, paint, toy: true };
}
function disposeToy(car) {
  car.group.traverse((o) => { if (o.isMesh && o.material !== M.shadow) o.geometry.dispose(); });
  car.paint.dispose();
}

/* ---------- Vraies voitures 3D (fichiers .glb) ---------- */
const draco = new DRACOLoader();
draco.setDecoderPath(THREE_BASE + "examples/jsm/libs/draco/gltf/");
const loader = new GLTFLoader();
loader.setDRACOLoader(draco);
loader.setMeshoptDecoder(MeshoptDecoder);

// Longueur réelle (en mètres) utilisée si "len3d" n'est pas indiqué pour la voiture.
const LEN = { suv: 4.6, hatch: 3.95, coupe: 4.45, pickup: 5.3 };
const cache = new Map(); // id de la voiture -> voiture 3D prête, ou "fail"

function showNote(html) {
  if (!html) { note.hidden = true; return; }
  note.innerHTML = html;
  note.hidden = false;
}
function progressNote(pct) {
  return 'Chargement de la voiture 3D <span class="bar3d"><i style="width:' + pct + '%"></i></span> ' + pct + " %";
}

// Met n'importe quel modèle à la bonne taille, posé au sol, au centre du plateau, l'avant vers +x.
function prepareModel(root, data) {
  const group = new THREE.Group();
  const pivot = new THREE.Group();
  pivot.add(root);
  group.add(pivot);
  const bbox = new THREE.Box3();
  const size = new THREE.Vector3();
  function measure() {
    group.updateMatrixWorld(true);
    bbox.setFromObject(pivot);
    bbox.getSize(size);
  }
  function recenter() {
    pivot.position.set(0, 0, 0);
    measure();
    const c = bbox.getCenter(new THREE.Vector3());
    pivot.position.set(-c.x, -bbox.min.y, -c.z);
    measure();
  }

  measure();
  if (size.z > size.x) pivot.rotation.y = Math.PI / 2;          // la longueur de la voiture le long de x
  measure();
  pivot.scale.setScalar((Number(data.len3d) || LEN[data.shape] || 4.5) / Math.max(size.x, 1e-6));
  recenter();
  if (guessFront(root) < 0) { pivot.rotation.y += Math.PI; recenter(); }   // l'avant vers +x
  if (Number(data.rotate3d)) { pivot.rotation.y += THREE.MathUtils.degToRad(Number(data.rotate3d)); recenter(); }

  const sh = new THREE.Mesh(new THREE.PlaneGeometry(1, 1), M.shadow);
  sh.rotation.x = -Math.PI / 2;
  sh.position.y = 0.004;
  sh.scale.set(size.x * 1.25, size.z * 1.9, 1);
  group.add(sh);

  return { id: data.id, group, wheels: findWheels(root, group), real: true, credit: data.credit3d || "", creditUrl: data.credit3dUrl || "" };
}

// Devine de quel côté est l'avant : avec le nom des roues (avant / arrière), sinon avec la place du volant.
// Renvoie 1 si l'avant est vers +x, -1 s'il est vers -x, 0 si on ne sait pas.
function guessFront(root) {
  const FRONT = ["front", "avant", "av", "avg", "avd", "fl", "fr", "lf", "rf"];
  const REAR = ["rear", "back", "arriere", "ar", "arg", "ard", "rl", "rr", "bl", "br", "lr", "lb", "rb"];
  const front = [], rear = [], b = new THREE.Box3(), c = new THREE.Vector3();
  let steer = null;
  root.traverse((o) => {
    const name = o.name || "";
    if (!name) return;
    const words = name.replace(/([a-z])([A-Z])/g, "$1 $2").toLowerCase().normalize("NFD").replace(/[\u0300-\u036f]/g, "").split(/[^a-z]+/);
    const wheelish = /wheel|tire|tyre|roue|pneu|jante/i.test(name) || /(^|[^a-z])rim/i.test(name);
    if (/steer|volant/i.test(name)) {
      b.setFromObject(o);
      if (!b.isEmpty()) steer = b.getCenter(new THREE.Vector3()).x;
      return;
    }
    if (!wheelish) return;
    b.setFromObject(o);
    if (b.isEmpty()) return;
    b.getCenter(c);
    if (words.some((w) => FRONT.includes(w))) front.push(c.x);
    else if (words.some((w) => REAR.includes(w))) rear.push(c.x);
  });
  const avg = (a) => a.reduce((s, v) => s + v, 0) / a.length;
  if (front.length && rear.length) {
    const d = avg(front) - avg(rear);
    if (Math.abs(d) > 0.3) return d > 0 ? 1 : -1;
  }
  if (steer !== null && Math.abs(steer) > 0.15) return steer > 0 ? 1 : -1;
  return 0;
}

// Cherche les roues dans le modèle (objets nommés wheel, tire, roue…) pour les faire tourner quand la voiture roule.
function findWheels(root, group) {
  const picked = [];
  const pickedSet = new Set();
  const b = new THREE.Box3(), sz = new THREE.Vector3(), ct = new THREE.Vector3();
  root.traverse((o) => {
    if (o === root) return;
    const name = o.name || "";
    const isWheel = /wheel|tire|tyre|roue|pneu|jante/i.test(name) || /(^|[^a-z])rim/i.test(name);
    if (!isWheel || /steer|volant/i.test(name)) return;
    for (let p = o.parent; p; p = p.parent) if (pickedSet.has(p)) return;
    b.setFromObject(o);
    if (b.isEmpty()) return;
    b.getSize(sz);
    b.getCenter(ct);
    const looksLikeWheel = sz.y > 0.3 && sz.y < 1.2 && sz.x < 1.3 && sz.z < 0.75 && ct.y < 0.85 && Math.abs(sz.x - sz.y) < 0.35;
    if (!looksLikeWheel) return;
    picked.push({ o, center: ct.clone(), r: sz.y / 2 });
    pickedSet.add(o);
  });
  if (!picked.length || picked.length > 16) return [];
  return picked.map(({ o, center, r }) => {
    const spin = new THREE.Group();
    spin.position.copy(center);
    group.add(spin);
    group.updateMatrixWorld(true);
    spin.attach(o);
    return { spin, side: 1, r };
  });
}

function loadModel(url) {
  return new Promise((resolve, reject) => {
    loader.load(url, (gltf) => resolve(gltf.scene), (ev) => {
      if (ev.total) showNote(progressNote(Math.round((100 * ev.loaded) / ev.total)));
    }, reject);
  });
}

// Plan B : le même modèle rangé dans un fichier .js (modeles/tucson.js).
// Une balise <script> marche même quand le site est ouvert en double-cliquant, contrairement au .glb.
function loadScript(src) {
  return new Promise((resolve, reject) => {
    const s = document.createElement("script");
    s.src = src;
    s.onload = () => { s.remove(); resolve(); };
    s.onerror = () => { s.remove(); reject(new Error("introuvable : " + src)); };
    document.head.appendChild(s);
  });
}
async function loadModelFromScript(data) {
  const src = data.model3d.replace(/\.glb$/i, ".js");
  if (src === data.model3d) throw new Error("pas de fichier .js");
  showNote("Chargement de la voiture 3D…");
  await loadScript(src);
  const store = window.CAR_MODELS || {};
  const b64 = store[data.id];
  if (!b64) throw new Error("le fichier " + src + " ne contient pas la voiture « " + data.id + " »");
  delete store[data.id];
  const bin = atob(b64);
  const bytes = new Uint8Array(bin.length);
  for (let i = 0; i < bin.length; i++) bytes[i] = bin.charCodeAt(i);
  const gltf = await loader.parseAsync(bytes.buffer, "");
  return gltf.scene;
}

const isLocal = location.protocol === "file:" || /^(localhost|127\.0\.0\.1|\[::1\])$/.test(location.hostname);

async function getCar(data) {
  const hit = cache.get(data.id);
  if (hit && hit !== "fail") return hit;
  let problem = "";
  if (data.model3d && hit !== "fail") {
    showNote(progressNote(0));
    try {
      let scene3d;
      try {
        scene3d = await loadModel(data.model3d);
      } catch (firstError) {
        scene3d = await loadModelFromScript(data);
      }
      const car = prepareModel(scene3d, data);
      cache.set(data.id, car);
      return car;
    } catch (err) {
      cache.set(data.id, "fail");
      problem = "Je ne trouve pas " + data.model3d + ". Dézippe tout le dossier, puis ouvre voitures.html qui est à côté du dossier « modeles ».";
      console.warn("[Studio 3D] " + problem, err);
    }
  } else if (data.model3d && hit === "fail") {
    problem = "Je ne trouve pas " + data.model3d + ".";
  }
  const toy = buildToyCar(data);
  toy.problem = problem;
  return toy;
}

function updateNote(car) {
  if (car.toy && car.problem && isLocal) showNote(esc(car.problem));
  else if (car.toy) showNote("Modèle 3D simplifié");
  else if (car.credit) {
    showNote("Modèle 3D : " + (car.creditUrl
      ? '<a href="' + esc(car.creditUrl) + '" target="_blank" rel="noopener">' + esc(car.credit) + "</a>"
      : esc(car.credit)));
  }
  else showNote("");
}

/* ---------- Arrivée et départ des voitures ---------- */
const drives = [];
const easeIn = (t) => t * t * t;
const easeOut = (t) => 1 - Math.pow(1 - t, 3);
let current = null, busy = false, pending = null;

function setDrive(car, x) {
  car.group.position.x = x;
  car.wheels.forEach((w) => { w.spin.rotation.z = (-w.side * x) / w.r; });
}
function removeCar(car) {
  table.remove(car.group);
  if (car.toy) disposeToy(car);
}
function drive(car, from, to, delay, dur, ease, done, brake) {
  drives.push({ car, from, to, start: performance.now() + delay, dur, ease, done, brake });
  car.group.rotation.z = 0;
  setDrive(car, from);
}
async function show(data, force) {
  if (!force && current && current.id === data.id) return;
  if (busy) { pending = data; return; }
  busy = true;
  const next = await getCar(data);
  if (next.group.parent) next.group.parent.remove(next.group);
  table.add(next.group);
  updateNote(next);
  const finish = () => {
    busy = false;
    if (pending) { const p = pending; pending = null; show(p); }
  };
  const prev = current && current !== next ? current : null;
  current = next;
  if (reduce) {
    if (prev) removeCar(prev);
    setDrive(next, 0);
    finish();
    return;
  }
  if (prev) drive(prev, 0, 12, 0, 900, easeIn, () => removeCar(prev));
  drive(next, -12, 0, prev ? 380 : 250, 1300, easeOut, finish, true);
}
function updateDrives(now) {
  for (let i = drives.length - 1; i >= 0; i--) {
    const d = drives[i];
    if (now < d.start) continue;
    const t = Math.min(1, (now - d.start) / d.dur);
    setDrive(d.car, d.from + (d.to - d.from) * d.ease(t));
    d.car.group.rotation.z = d.brake && t > 0.8 ? -0.03 * Math.sin(((t - 0.8) / 0.2) * Math.PI) : 0;
    if (t >= 1) { drives.splice(i, 1); if (d.done) d.done(); }
  }
}

/* ---------- Glisser un fichier .glb sur le studio pour l'essayer ---------- */
let dragDepth = 0;
const hasFiles = (e) => e.dataTransfer && Array.from(e.dataTransfer.types || []).includes("Files");
window.addEventListener("dragover", (e) => { if (hasFiles(e)) e.preventDefault(); });
window.addEventListener("drop", (e) => { if (hasFiles(e)) e.preventDefault(); });
hero.addEventListener("dragenter", (e) => {
  if (!hasFiles(e)) return;
  e.preventDefault();
  dragDepth++;
  const c = window.__studioCar;
  dropZone.textContent = "Dépose ton fichier .glb pour l'essayer sur " + (c ? c.brand + " " + c.model : "cette voiture") + ".";
  dropZone.hidden = false;
});
hero.addEventListener("dragleave", () => {
  dragDepth = Math.max(0, dragDepth - 1);
  if (!dragDepth) dropZone.hidden = true;
});
hero.addEventListener("drop", async (e) => {
  if (!hasFiles(e)) return;
  e.preventDefault();
  dragDepth = 0;
  dropZone.hidden = true;
  const file = e.dataTransfer.files[0];
  const data = window.__studioCar;
  if (!file || !data) return;
  if (!/\.glb$/i.test(file.name)) {
    showNote("Il faut un fichier .glb (un seul fichier, pas un .gltf avec un dossier).");
    return;
  }
  showNote("Ouverture de " + esc(file.name) + "…");
  try {
    const gltf = await loader.parseAsync(await file.arrayBuffer(), "");
    const car = prepareModel(gltf.scene, Object.assign({}, data, { credit3d: file.name + " (aperçu)", credit3dUrl: "" }));
    const old = cache.get(data.id);
    if (old && old !== "fail" && old !== current) removeCar(old);
    cache.set(data.id, car);
    show(data, true);
  } catch (err) {
    console.warn("[Studio 3D]", err);
    showNote("Ce fichier n'a pas pu être ouvert. Essaie un autre .glb.");
  }
});

/* ---------- Cadrage ---------- */
function frame() {
  const w = stage.clientWidth, h = stage.clientHeight;
  if (!w || !h) return;
  renderer.setSize(w, h, false);
  const aspect = w / h;
  camera.aspect = aspect;
  const t = Math.tan(THREE.MathUtils.degToRad(camera.fov / 2));
  const dist = Math.max(13, 8.4 / (2 * t * aspect));
  const dir = camera.position.clone().sub(controls.target).normalize();
  camera.position.copy(controls.target).addScaledVector(dir, dist);
  if (w > 820) camera.setViewOffset(w, h, -w * 0.13, -h * 0.05, w, h);
  else camera.clearViewOffset();
  camera.updateProjectionMatrix();
}
new ResizeObserver(frame).observe(stage);
frame();

let onScreen = true;
new IntersectionObserver(([e]) => { onScreen = e.isIntersecting; }).observe(hero);

let ready = false;
function tick(now) {
  requestAnimationFrame(tick);
  if (!onScreen) return;
  controls.update();
  updateDrives(now);
  renderer.render(scene, camera);
  if (!ready) { ready = true; document.body.classList.add("webgl-ready"); }
}

window.addEventListener("studio:car", (e) => show(e.detail));
if (window.__studioCar) show(window.__studioCar);
requestAnimationFrame(tick);
