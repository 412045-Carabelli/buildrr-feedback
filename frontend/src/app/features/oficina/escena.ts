import * as THREE from 'three';
import { bola, caja, cilindro, en, mat, COLOR } from './piezas';
import { cohete, escritorio, lampara, monitor, planta, sala, silla, sillon } from './muebles';
import { Accesorio, Pose, Robot, crearRobot } from './robot';

export type AgenteId = 'analista' | 'experto' | 'desarrollo' | 'tester' | 'devops' | 'comercial';

interface Lugar {
  x: number;
  z: number;
  y: number;
  giro: number;
}

interface Ficha {
  accesorios: Accesorio[];
  color: number;
  puesto: Lugar;
  descanso: Lugar;
  /** Qué hace cuando no tiene trabajo. */
  ocio: 'durmiendo' | 'movil';
}

const SOFA = { x: -5.3, z: 2.2 };
/** Un lugar de descanso, medido desde el sillón. */
const en_ = (x: number, z: number, giro: number): Lugar => ({ x: SOFA.x + x, z: SOFA.z + z, y: 0, giro });

const FICHAS: Record<AgenteId, Ficha> = {
  analista: {
    accesorios: ['auriculares', 'rodete'], color: COLOR.violeta, ocio: 'movil',
    puesto: { x: -5.1, z: -2.45, y: 0.02, giro: 0.45 }, descanso: en_(-1.05, 0.7, Math.PI / 2)
  },
  experto: {
    accesorios: ['gafas', 'antena', 'corbata'], color: COLOR.violetaClaro, ocio: 'durmiendo',
    puesto: { x: -3.55, z: -2.6, y: 0.02, giro: -0.3 }, descanso: en_(0.45, -2.15, -Math.PI / 2)
  },
  desarrollo: {
    accesorios: ['auriculares'], color: COLOR.lima, ocio: 'durmiendo',
    puesto: { x: 0.55, z: 2.95, y: 0.02, giro: Math.PI - 0.25 }, descanso: en_(-1.0, -0.8, 0)
  },
  tester: {
    accesorios: ['gorra', 'auriculares'], color: COLOR.violeta, ocio: 'movil',
    puesto: { x: 0.45, z: -2.75, y: 0.12, giro: 0.1 }, descanso: en_(-1.05, 1.75, Math.PI / 2)
  },
  devops: {
    accesorios: ['antena', 'auriculares'], color: COLOR.lima, ocio: 'durmiendo',
    puesto: { x: 4.45, z: -2.55, y: 0.02, giro: -0.15 }, descanso: en_(0.95, 2.45, Math.PI / 2)
  },
  comercial: {
    accesorios: ['rodete', 'auriculares'], color: COLOR.violetaClaro, ocio: 'movil',
    puesto: { x: -1.3, z: -2.75, y: 0.12, giro: 0.35 }, descanso: en_(1.85, 0.9, -0.5)
  }
};

export const AGENTES = Object.keys(FICHAS) as AgenteId[];

interface Vivo {
  id: AgenteId;
  ficha: Ficha;
  robot: Robot;
  ocupado: boolean;
  /** Zetas que flotan mientras duerme. */
  zetas: THREE.Sprite[];
}

export interface Escena {
  ocupar(ids: ReadonlySet<AgenteId>): void;
  /** Dónde dibujar la etiqueta de cada agente, en píxeles del contenedor. */
  alDibujar(avisar: (posiciones: Record<AgenteId, { x: number; y: number }>) => void): void;
  cerrar(): void;
}

function zeta(): THREE.Sprite {
  const canvas = document.createElement('canvas');
  canvas.width = canvas.height = 64;
  const c = canvas.getContext('2d')!;
  c.font = 'bold 52px sans-serif';
  c.textAlign = 'center';
  c.textBaseline = 'middle';
  c.lineWidth = 8;
  c.strokeStyle = '#5b3391';
  c.strokeText('Z', 32, 34);
  c.fillStyle = '#ffffff';
  c.fillText('Z', 32, 34);
  return new THREE.Sprite(new THREE.SpriteMaterial({ map: new THREE.CanvasTexture(canvas), transparent: true, depthTest: false }));
}

function mobiliario(): THREE.Group {
  const g = new THREE.Group();
  g.add(sala(), en(sillon(), SOFA.x, 0, SOFA.z));

  // Analista y experto: mesa de planos.
  g.add(en(escritorio(2.9, 1.3), -4.5, 0, -1.55));
  g.add(en(silla(COLOR.violeta), -5.3, 0, -2.55, 0.45), en(silla(COLOR.violeta), -3.75, 0, -2.7, -0.3));
  g.add(en(caja(1, 0.02, 0.6, mat(0xfbf7ff)), -4.6, 0.85, -1.5), en(caja(0.5, 0.14, 0.34, mat(COLOR.violeta)), -3.45, 0.9, -1.55, 0.2),
    en(caja(0.5, 0.08, 0.34, mat(COLOR.lima)), -3.45, 1.01, -1.55, 0.05));

  // Comercial y tester: maqueta de obra.
  g.add(en(escritorio(2.9, 1.3), -0.5, 0, -1.7));
  g.add(en(silla(COLOR.violeta), -1.4, 0.08, -2.85, 0.35), en(silla(COLOR.lima), 0.35, 0.08, -2.85, 0.1));
  g.add(en(caja(1.5, 0.05, 0.85, mat(COLOR.lima)), -0.5, 0.855, -1.65));
  [[-0.8, 0.45, -1.75], [-0.45, 0.62, -1.85], [-0.15, 0.34, -1.6]].forEach(([x, alto, z]) =>
    g.add(en(caja(0.3, alto, 0.3, mat(0xf3e6e0)), x, 0.88 + alto / 2, z)));
  [[-1.1, -1.45], [0.15, -1.45]].forEach(([x, z]) => {
    g.add(en(cilindro(0.02, 0.02, 0.18, mat(COLOR.hoja)), x, 0.96, z), en(bola(0.12, mat(COLOR.hoja)), x, 1.1, z));
  });

  // DevOps: escritorio con la pantalla del cohete detrás.
  g.add(en(escritorio(2.2, 1.1), 4.35, 0, -1.55), en(silla(COLOR.lima), 4.45, 0, -2.65, -0.15));
  g.add(en(monitor(0.75, 0.42), 3.95, 0.83, -1.5, Math.PI - 0.35));
  g.add(en(monitor(2.7, 1.6, cohete), 6.1, 0.55, -3.9, -0.3));

  // Desarrollo: doble monitor en primer plano.
  g.add(en(escritorio(3.3, 1.3), 0.7, 0, 1.9), en(silla(COLOR.lima), 0.55, 0, 3.1, Math.PI - 0.25));
  g.add(en(monitor(1.15, 0.72), 0.1, 0.83, 1.6, 0.12), en(monitor(1.15, 0.72), 1.4, 0.83, 1.62, -0.22));
  g.add(en(caja(1.1, 0.05, 0.36, mat(0x4a4068)), 0.6, 0.855, 2.25),
    en(cilindro(0.1, 0.09, 0.2, mat(COLOR.lima)), 2.05, 0.93, 2.2),
    en(cilindro(0.1, 0.09, 0.24, mat(COLOR.violeta)), -0.65, 0.95, 2.1));

  g.add(en(planta(1.1), 2.3, 0, -4.9), en(planta(0.9), 7.1, 0, 0.3), en(planta(1.2), -7.5, 0, 5.2));
  g.add(en(lampara(), -1.6, 4.1, -2), en(lampara(), 1.1, 3.8, -2.6), en(lampara(), 3.4, 4.4, -1.4));
  return g;
}

export function crearEscena(contenedor: HTMLElement): Escena {
  const renderer = new THREE.WebGLRenderer({ antialias: true });
  renderer.setPixelRatio(Math.min(window.devicePixelRatio, 2));
  renderer.shadowMap.enabled = true;
  renderer.shadowMap.type = THREE.PCFSoftShadowMap;
  renderer.domElement.style.display = 'block';
  contenedor.appendChild(renderer.domElement);

  const escena = new THREE.Scene();
  escena.background = new THREE.Color(0x3d2660);
  escena.add(new THREE.HemisphereLight(0xfff2ee, 0x8a62b8, 1.75));
  const sol = new THREE.DirectionalLight(0xffc07a, 2.5);
  sol.position.set(9, 10, 2);
  sol.castShadow = true;
  sol.shadow.mapSize.set(2048, 2048);
  Object.assign(sol.shadow.camera, { left: -14, right: 14, top: 14, bottom: -14, near: 1, far: 40 });
  sol.shadow.bias = -0.0004;
  sol.shadow.normalBias = 0.03;
  escena.add(sol);
  escena.add(mobiliario());

  const camara = new THREE.PerspectiveCamera(28, 1, 1, 100);
  const mira = new THREE.Vector3(-0.8, 0.85, -0.3);
  const desde = new THREE.Vector3(0.22, 0.57, 1).normalize();

  const vivos: Vivo[] = AGENTES.map((id) => {
    const ficha = FICHAS[id];
    const robot = crearRobot(ficha.accesorios, ficha.color);
    robot.grupo.position.set(ficha.descanso.x, ficha.descanso.y, ficha.descanso.z);
    robot.grupo.rotation.y = ficha.descanso.giro;
    robot.grupo.scale.setScalar(1.15);
    const zetas = [zeta(), zeta(), zeta()];
    escena.add(robot.grupo, ...zetas);
    return { id, ficha, robot, ocupado: false, zetas };
  });

  let avisar: Parameters<Escena['alDibujar']>[0] | undefined;
  const punto = new THREE.Vector3();
  const cabeza = new THREE.Vector3();

  const ajustar = () => {
    const { clientWidth: ancho, clientHeight: alto } = contenedor;
    if (!ancho || !alto) return;
    renderer.setSize(ancho, alto);
    camara.aspect = ancho / alto;
    // Se aleja lo necesario para que entre toda la sala, también en pantallas angostas.
    const medio = THREE.MathUtils.degToRad(camara.fov / 2);
    const distancia = Math.max(5.1 / Math.tan(medio), 8.8 / (Math.tan(medio) * camara.aspect));
    camara.position.copy(mira).addScaledVector(desde, distancia);
    camara.far = distancia + 60;
    camara.lookAt(mira);
    camara.updateProjectionMatrix();
  };
  const observador = new ResizeObserver(ajustar);
  observador.observe(contenedor);
  ajustar();

  const reloj = new THREE.Clock();
  renderer.setAnimationLoop(() => {
    const delta = Math.min(reloj.getDelta(), 0.1);
    const t = reloj.elapsedTime;
    const posiciones = {} as Record<AgenteId, { x: number; y: number }>;

    vivos.forEach((v, i) => {
      const meta = v.ocupado ? v.ficha.puesto : v.ficha.descanso;
      const g = v.robot.grupo;
      const dx = meta.x - g.position.x;
      const dz = meta.z - g.position.z;
      const falta = Math.hypot(dx, dz);
      let pose: Pose;
      if (falta > 0.05) {
        const paso = Math.min(falta, delta * 2.6);
        g.position.x += (dx / falta) * paso;
        g.position.z += (dz / falta) * paso;
        g.position.y = 0;
        g.rotation.y = Math.atan2(dx, dz);
        pose = 'caminando';
      } else {
        g.position.set(meta.x, meta.y, meta.z);
        g.rotation.y = meta.giro;
        pose = v.ocupado ? 'trabajando' : v.ficha.ocio;
      }
      v.robot.posar(pose, t + i * 1.7);
      v.robot.cabeza.getWorldPosition(cabeza);

      v.zetas.forEach((z, n) => {
        const fase = (t * 0.4 + n / 3 + i * 0.21) % 1;
        z.visible = pose === 'durmiendo';
        z.position.set(cabeza.x + 0.2 + fase * 0.35, cabeza.y + 0.4 + fase * 0.8, cabeza.z);
        z.scale.setScalar(0.16 + fase * 0.18);
        z.material.opacity = 1 - fase;
      });

      punto.set(cabeza.x, cabeza.y + 0.62, cabeza.z).project(camara);
      posiciones[v.id] = {
        x: ((punto.x + 1) / 2) * contenedor.clientWidth,
        y: ((1 - punto.y) / 2) * contenedor.clientHeight
      };
    });

    renderer.render(escena, camara);
    avisar?.(posiciones);
  });

  return {
    ocupar(ids) {
      vivos.forEach((v) => (v.ocupado = ids.has(v.id)));
    },
    alDibujar(fn) {
      avisar = fn;
    },
    cerrar() {
      renderer.setAnimationLoop(null);
      observador.disconnect();
      escena.traverse((o) => {
        if (o instanceof THREE.Mesh) o.geometry.dispose();
      });
      renderer.dispose();
      renderer.domElement.remove();
    }
  };
}
