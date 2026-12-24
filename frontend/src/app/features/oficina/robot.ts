import * as THREE from 'three';
import { bola, caja, cilindro, mat, COLOR } from './piezas';

export type Pose = 'trabajando' | 'durmiendo' | 'sentado' | 'movil' | 'caminando';
export type Accesorio = 'auriculares' | 'gafas' | 'gorra' | 'antena' | 'rodete' | 'corbata';

export interface Robot {
  grupo: THREE.Group;
  cabeza: THREE.Group;
  posar(pose: Pose, t: number): void;
}

/** Robot blanco de cabeza grande con visor, como los de la referencia. */
export function crearRobot(accesorios: Accesorio[], color: number): Robot {
  const grupo = new THREE.Group();
  const cuerpo = new THREE.Group();
  grupo.add(cuerpo);

  const blanco = mat(COLOR.robot, 0.35);
  const oscuro = mat(0x2a2340, 0.5);

  const torso = caja(0.46, 0.5, 0.34, blanco, 0.14);
  torso.position.y = 0.72;
  const pecho = caja(0.24, 0.2, 0.04, mat(color), 0.02);
  pecho.position.set(0, 0.76, 0.17);
  const cadera = caja(0.36, 0.14, 0.3, oscuro, 0.06);
  cadera.position.y = 0.44;
  cuerpo.add(torso, pecho, cadera);

  const cabeza = new THREE.Group();
  cabeza.position.y = 1.3;
  const craneo = bola(0.36, blanco);
  craneo.scale.set(1.08, 0.94, 0.98);
  const visor = caja(0.48, 0.32, 0.12, mat(0x120e22, 0.15), 0.12);
  visor.position.set(0, -0.01, 0.29);
  cabeza.add(craneo, visor);

  const ojoMat = new THREE.MeshBasicMaterial({ color: 0xd9ff6b });
  const ojos = [-0.11, 0.11].map((x) => {
    const ojo = new THREE.Mesh(new THREE.TorusGeometry(0.045, 0.016, 8, 16, Math.PI), ojoMat);
    ojo.position.set(x, -0.02, 0.36);
    cabeza.add(ojo);
    return ojo;
  });

  const lados = [-0.38, 0.38].map((x) => {
    const oreja = cilindro(0.11, 0.11, 0.09, mat(color));
    oreja.rotation.z = Math.PI / 2;
    oreja.position.set(x, 0, 0);
    cabeza.add(oreja);
    return oreja;
  });

  if (accesorios.includes('auriculares')) {
    const vincha = new THREE.Mesh(new THREE.TorusGeometry(0.39, 0.035, 8, 24, Math.PI), oscuro);
    vincha.castShadow = true;
    cabeza.add(vincha);
    lados.forEach((o) => o.scale.set(1.45, 1.4, 1.45));
  }
  if (accesorios.includes('gafas')) {
    for (const x of [-0.11, 0.11]) {
      const aro = new THREE.Mesh(new THREE.TorusGeometry(0.095, 0.028, 10, 20), mat(COLOR.lima));
      aro.position.set(x, -0.01, 0.38);
      cabeza.add(aro);
    }
  }
  if (accesorios.includes('gorra')) {
    const copa = new THREE.Mesh(new THREE.SphereGeometry(0.38, 24, 12, 0, Math.PI * 2, 0, Math.PI / 2.3), mat(color));
    copa.position.y = 0.09;
    const visera = caja(0.34, 0.04, 0.24, mat(color), 0.02);
    visera.position.set(0.05, 0.27, -0.36);
    cabeza.add(copa, visera);
  }
  if (accesorios.includes('antena')) {
    const palo = cilindro(0.014, 0.014, 0.2, oscuro);
    palo.position.y = 0.42;
    const punta = bola(0.055, mat(COLOR.lima));
    punta.position.y = 0.54;
    cabeza.add(palo, punta);
  }
  if (accesorios.includes('rodete')) {
    const rodete = bola(0.14, blanco);
    rodete.position.set(-0.06, 0.38, -0.08);
    cabeza.add(rodete);
  }
  if (accesorios.includes('corbata')) {
    const bata = caja(0.5, 0.52, 0.3, mat(0xfbf7ff, 0.8), 0.1);
    bata.position.set(0, 0.71, -0.01);
    const corbata = caja(0.07, 0.3, 0.03, mat(0x2a2340), 0.01);
    corbata.position.set(0, 0.76, 0.2);
    pecho.visible = false;
    cuerpo.add(bata, corbata);
  }
  cuerpo.add(cabeza);

  const miembro = (largo: number, radio: number, punta: THREE.Material) => {
    const pivote = new THREE.Group();
    const tubo = cilindro(radio, radio, largo, blanco);
    tubo.position.y = -largo / 2;
    const fin = bola(radio * 1.35, punta);
    fin.position.y = -largo;
    pivote.add(tubo, fin);
    cuerpo.add(pivote);
    return pivote;
  };
  const brazos = [-0.3, 0.3].map((x) => {
    const b = miembro(0.4, 0.06, mat(color));
    b.position.set(x, 0.9, 0);
    return b;
  });
  const piernas = [-0.12, 0.12].map((x) => {
    const p = miembro(0.4, 0.075, oscuro);
    p.position.set(x, 0.44, 0);
    return p;
  });

  const movil = caja(0.14, 0.24, 0.03, new THREE.MeshBasicMaterial({ color: 0xc9a6ff }), 0.02);
  movil.position.set(0, 0.82, 0.42);
  movil.rotation.x = -0.6;
  cuerpo.add(movil);

  return {
    grupo,
    cabeza,
    posar(pose, t) {
      cuerpo.position.set(0, 0, 0);
      cuerpo.rotation.set(0, 0, 0);
      cabeza.rotation.set(0, 0, 0);
      movil.visible = pose === 'movil';
      // Ojos: arco feliz despiertos, raya al dormir.
      ojos.forEach((o) => {
        o.rotation.z = pose === 'durmiendo' ? Math.PI : 0;
        o.scale.y = pose === 'durmiendo' ? 0.25 : 1;
      });

      if (pose === 'caminando') {
        const paso = Math.sin(t * 9);
        piernas[0].rotation.set(paso * 0.6, 0, 0);
        piernas[1].rotation.set(-paso * 0.6, 0, 0);
        brazos[0].rotation.set(-paso * 0.5, 0, -0.1);
        brazos[1].rotation.set(paso * 0.5, 0, 0.1);
        cuerpo.position.y = Math.abs(paso) * 0.04;
        return;
      }

      if (pose === 'durmiendo') {
        // Acostado boca arriba, con la cabeza girada para que se le vea la cara.
        const respira = Math.sin(t * 1.6);
        cuerpo.rotation.x = -Math.PI / 2;
        cuerpo.position.set(0, 0.68 + respira * 0.012, 0.6);
        piernas[0].rotation.set(0.05, 0, -0.05);
        piernas[1].rotation.set(-0.25, 0, 0.05);
        brazos[0].rotation.set(-0.5, 0, -0.2);
        brazos[1].rotation.set(-0.15, 0, 0.3);
        cabeza.rotation.set(0.25, 0, 0.2);
        return;
      }

      // Las demás poses son sentado.
      piernas.forEach((p) => p.rotation.set(-Math.PI / 2 + 0.1, 0, 0));
      if (pose === 'trabajando') {
        brazos[0].rotation.set(-1.15 + Math.sin(t * 11) * 0.09, 0, -0.05);
        brazos[1].rotation.set(-1.15 - Math.sin(t * 11) * 0.09, 0, 0.05);
        cabeza.rotation.y = Math.sin(t * 0.7) * 0.18;
      } else if (pose === 'movil') {
        brazos[0].rotation.set(-1.0, 0, 0.45);
        brazos[1].rotation.set(-1.0 + Math.max(0, Math.sin(t * 2.3)) * 0.08, 0, -0.45);
        cabeza.rotation.x = 0.28;
      } else {
        brazos[0].rotation.set(-0.35, 0, -0.25);
        brazos[1].rotation.set(-0.35, 0, 0.25);
      }
    }
  };
}
