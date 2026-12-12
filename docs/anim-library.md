# Libreria de animaciones por entidad (`com.cortes.combat.anim`)

Marco minimo para que **cualquier entidad viva** reproduzca una animacion de su modelo, mandada por
el servidor. No depende de un mob concreto: el servidor manda `(entidad, clip, ticks)` y el cliente
resuelve el clip y lo aplica.

## Piezas

| Pieza | Lado | Que hace |
|---|---|---|
| `EntityAnimations` | compartida | `play(entity, clip, ticks)` / `stop(entity)`: manda el clip a quien trackea la entidad. |
| `EntityAnimationPayload` | compartida (main + v120) | `entityId`, `clip`, `ticks`; `ticks <= 0` corta la animacion. |
| `EntityAnimationClips` | cliente | Registro `id de clip -> AnimationDefinition`. |
| `EntityAnimationClient` | cliente | Estado por entidad (clip + arranque + duracion) y aplicacion al modelo. |
| `EntityAnimationRendererMixin` | cliente | **Un solo mixin** en `LivingEntityRenderer`, despues de `EntityModel#setupAnim`, para todos los seres vivos. |

## Uso en el proyecto

1. Definir el clip con `AnimationDefinition.Builder.withLength(segundos)` y keyframes sobre los
   nombres de huesos del modelo (`body`, `head`, `right_arm`, ...).
2. Registrarlo en el arranque del cliente:
   ```java
   EntityAnimationClips.register("mi_mod:mi_clip", MI_CLIP);
   ```
3. Reproducirlo desde el servidor:
   ```java
   EntityAnimations.play(entity, "mi_mod:mi_clip", ticks);
   ```
4. El mixin ya esta en la lista `client` de `cortescombat.mixins.json`.
5. Llamar `EntityAnimationClient.tick(minecraft)` en el tick del cliente y
   `EntityAnimationClient.clear()` al cambiar de mundo.

## Copiarla a otro proyecto

- Copiar el paquete `com/cortes/combat/anim` y `EntityAnimationRendererMixin`.
- Cambiar **dos lineas**:
  - el id del payload en `EntityAnimationPayload` (`ResourceIds.rl("entity_animation")` por el del
    proyecto);
  - el emisor en `EntityAnimations.play` (`CombatPackets` por el emisor del proyecto).
- Agregar el mixin a la lista `client` del `mixins.json` del proyecto.
- El resto no nombra el mod: el registro, el cliente y el mixin son genericos.

## Limites y decisiones

- **Solo seres vivos**: el enganche es `LivingEntityRenderer`. Una entidad no viva necesitaria otro
  punto de render.
- **El clip es del cliente**: el servidor no conoce la definicion, solo su nombre. Es lo que permite
  mandar tres enteros y un string en vez de la animacion entera.
- **Se suma, no reemplaza**: los canales son offsets sobre la pose de vanilla; el modelo se resetea
  antes de `setupAnim` y la libreria entra despues.
- **`ticks` manda**: el cliente tira la entrada cuando se vence aunque la definicion sea mas larga;
  el largo de la definicion tiene que estar dentro de la duracion que manda el servidor.
