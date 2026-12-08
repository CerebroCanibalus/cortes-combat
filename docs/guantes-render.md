# Guanteletes — el modelo 3D y sus trampas

> Cómo el bbmodel se vuelve el modelo de Minecraft, y las cinco trampas que costaron varias
> vueltas. Todo verificado contra el fuente de 1.21.1 y con un rasterizador offline, no de
> memoria.

## La tubería

`models/weapon/Guanteletes.bbmodel` → `tools/bbmodel-to-json.py` → `models/weapon/guantes.json`
(y `guantes_warden.json` desde `Guantelete_warden.bbmodel`). Los seis `models/item/<tier>_guantes.json`
apuntan a uno de esos dos y sólo eligen la textura.

```
python tools/bbmodel-to-json.py <origen.bbmodel> <destino.json> <textura> [--scale=N]
```

## Trampa 1 — los UV del bbmodel están en PÍXELES

Blockbench guarda los UV en **píxeles** de la textura (0..32 para una 32×32). Minecraft los lee
**siempre en espacio 0..16**: `FaceBakery` divide por 16, y el campo `texture_size` **no existe en
1.21.1** (verificado: sólo aparece en `GlConst` y `RenderSystem`, ninguno del modelo). Sin escalar,
cada cara muestra una región **del doble de tamaño** → el modelo sale rayado y agarra zonas que no
le corresponden. El conversor multiplica cada UV por `16 / texture_size`.

## Trampa 2 — centrar en el ORIGEN no es centrar en el ORIGEN

`ItemRenderer.render` aplica `translate(-0.5,-0.5,-0.5)` **después** del `display`, y esa
traslación queda **dentro** de la rotación del display:

```
v' = T_arm + T_d + R_d · (S_d · (v − 0.5))
```

Con la geometría centrada en el **origen** (v = 0), el `−0.5` se rota y el modelo **se va con la
rotación**: con `Rx(-90)` terminaba a `Z = −0.15`, pegado a la cámara → invisible. La convención
de vanilla es centrar la geometría en **(8,8,8)** (el centro del cubo 0..16). Así el `−0.5` la deja
justo en el origen del pose: las rotaciones giran **en el lugar** y `translation` mueve la posición
directo, sin importar la rotación ni la escala.

## Trampa 3 — la textura del modelo va en `textures/item` (o `textures/block`)

El atlas `blocks` sólo cosecha los directorios declarados en su config. Una textura en
`textures/models/...` existe en el jar pero **nunca entra al atlas** → `Missing textures in model`,
siempre.

## Trampa 4 — entre primera y tercera persona cambia el marco

En primera persona, `applyItemArmTransform` pone el marco en `(0.56, −0.52, −0.72)`; en tercera,
`ItemInHandLayer` hace `translateToHand` + `Rx(-90)` + `Ry(180)` + un offset. El `display` se aplica
**encima**, así que los números de `translation` son distintos por contexto. Los del estado actual:

| contexto | rotation | translation | scale |
|---|---|---|---|
| `gui` | `[30,225,0]` | `[0,0,0]` | 1.8 |
| `firstperson_*` | `[120,0,-25]` | `[-3,2,0]` | 1.0 |
| `thirdperson_*` | `[0,0,0]` | `[0,0,0]` | 1.0 |

## Trampa 5 — el PUÑO está en el extremo `-Y`, y su dirección se calcula

`Rx(-90)` manda `+Y` a `−Z`, pero **el puño del modelo está en `-Y`** (el cubo chico, el que
protruye en X). O sea que `Rx(-90)` lo ponía mirando **al jugador**: exactamente `(0, 0, +1)`. Por
eso se leía "al revés", y no era un problema de espejo. Y la pose que en la grilla offline parecía
linda —`Rx(15)` + `Rz(25)`— lo dejaba en `(0.42, −0.88, −0.23)`: **apuñalando el piso**.

La dirección del puño sale cerrada. Con `R = Rx·Ry·Rz` (el orden del fuente: Z primero, X último) y
`Ry = 0`:

```
puño = ( sin(c), −cos(c)·cos(a), −cos(c)·sin(a) )
```

De ahí, las tres poses que costaron la ronda:

| pose | puño | se lee |
|---|---|---|
| `Rx(-90)` | `(0, 0, +1)` | al jugador ("al revés") |
| `Rx(15) Rz(25)` | `(+0.42, −0.88, −0.23)` | al piso |
| **`Rx(120) Rz(-25)`** | `(−0.42, +0.45, −0.79)` | al frente, 27° arriba y 42% a la izquierda |

**"Al frente" no es `-Z` puro.** La mano vive en `(0.56, −0.52)` y la mira queda arriba a la
izquierda; con el puño en `-Z` exacto (`Rx(90)`) la cámara vuelve a mirar el brazo **de punta** y se
ve la boca del cañón, ahora por el otro lado. La pose que se lee "puesta" es la diagonal hacia la
mira, y es la que está puesta.

- `translation.y` está **clampeada a ±5**: `5` era el techo del clamp y dejaba el guante pegado al
  borde superior. `2` lo baja.

**La mano izquierda se emite con los MISMOS números.** `ItemTransform.apply(boolean leftHand, ...)`
(fuente de 21.1.250) niega `translation.x` y **también** las rotaciones Y y Z cuando `leftHand`;
`Rx` **no** se niega. Por eso `[15,0,25]` en la mano izquierda sale `[15,0,−25]` y queda espejado
solo: es justo lo que necesita la offhand de un arma dual. (o_O)

## Trampa 6 - en tercera persona el marco del ITEM no es el del BRAZO

La tercera persona no la dibuja `ItemInHandRenderer` sino `ItemInHandLayer`, y su marco es el
del **item sostenido**: `translateToHand`, `Rx(-90)`, `Ry(180)` y un
`translate(+-1/16, 0.125, -0.625)` que empuja la pieza **0.625 bloques delante de la palma**. Cualquier
cosa dibujada ahí se lee como un objeto en el puño por más que su modelo sea un puño -- leído en el
playtest como *"los guantes se ven como si los agarrara en vez de tenerlos puestos"*.

La cura es `GloveInHandLayerMixin`, que redirige **la última** llamada de `renderArmWithItem` (el
`renderItem`) y cambia de marco en el `PoseStack`:

1. deshace el empujón, en orden inverso (`T(-t)`, `Ry(-180)`, `Rx(90)`);
2. se queda el de `translateToHand`: origen en el **hombro**, `+Y` a lo largo del brazo;
3. se apoya en la mano: `x = +-1/16` (el centro del cubo del brazo, que va de `-3..1` en el derecho
   y `-1..3` en el izquierdo), `y = 9/16` (el guante mide 5 y cubre del 6,5 al 11,5 del brazo) y
   `Rx(180)` para que el puño (que vive en `-Y`) apunte **a lo largo** del brazo y la bocamanga
   quede en la muñeca.

Y por eso el `display` de `thirdperson_*` quedó en **identidad**: cualquier traslación ahí vuelve a
separar el guante de la mano, y el guard `GloveWornWiringTest` muerde si alguien la repone (en el
JSON **y** en `tools/bbmodel-to-json.py`, que es donde se regenera). Lo que se gana: **las
animaciones del brazo son gratis**, porque `translateToHand` es el hueso.

## Verificar sin abrir el juego

`tools/gauntlet-preview.py` es el rasterizador, ya con el marco del juego adentro
(`T_arm = (0.56, −0.52, −0.72)`, fov vertical 70°, `v' = T_arm + T_d + R_d·(S_d·(v−0.5))`, z-buffer y
la textura real). Dibuja el recorte del cuadrante inferior derecho, que es donde vive la mano:

```
python tools/gauntlet-preview.py                 # la pose que dice el JSON ahora mismo
python tools/gauntlet-preview.py --candidates    # la grilla de poses para comparar
```

Escribe `tools/gauntlet-preview.png`. Así se eligió la pose actual **sin abrir el cliente**, y así se
descubrió lo de la trampa 5 (la celda "actual" era la boca del guante tapando todo). Y como el
modelo es JSON de recurso, una iteración después de arrancar el cliente **no necesita relanzar**:
se regenera y se recarga con **F3+T**. (⌒‿⌒)

## Los nombres

`WeaponFamily.GUANTES("guantes", "Guanteletes", "Gauntlets", …)`: el **id** de registro
(`guantes`) no se toca (rompe recetas y saves); lo visible es `Guanteletes` / `Gauntlets`.
