#ifdef GL_ES
precision highp float;
#endif
// Still water with a painter's broken strokes: shows the picture it is given (which lies upside down in it already) moved a little by the ripples.
varying vec4 v_color;         // r: how far below its upper edge (0 at the edge, 1 at the bottom)
varying vec2 v_texCoords;
uniform sampler2D u_texture;
uniform float u_time;         // seconds
uniform float u_run;          // how far the land has gone by, in units
uniform vec2 u_size;          // the picture's size in units
uniform vec3 u_deep;          // the colour of the water
uniform float u_calm;         // 1: a mirror, 0: ripples as they are
uniform float u_over;         // 1: the picture has empty places (the train), 0: it covers everything (the land)

float hash(vec2 p) { p = fract(p * vec2(.1031, .1030)); p += dot(p, p.yx + 33.33); return fract((p.x + p.y) * p.x); }
float noise(vec2 p) {
  vec2 i = floor(p); vec2 f = fract(p); f = f * f * (3. - 2. * f);
  return mix(mix(hash(i), hash(i + vec2(1., 0.)), f.x), mix(hash(i + vec2(0., 1.)), hash(i + vec2(1., 1.)), f.x), f.y);
}
void main() {
  float d = v_color.r; vec2 p = v_texCoords * u_size; p.x -= u_run;
  float wide = noise(vec2(p.x * .55 + u_time * .12, p.y * 5. - u_time * .55));
  float fine = noise(vec2(p.x * 1.9 - u_time * .2, p.y * 17. + u_time * .8));
  float rough = 1. - .85 * u_calm;
  vec2 at = v_texCoords + vec2((wide - .5) * (.012 + .075 * d) + (fine - .5) * (.008 + .02 * d), (fine - .5) * (.002 + .008 * d)) * rough;
  vec4 c = texture2D(u_texture, clamp(at, vec2(.001), vec2(.999)));
  float gap = smoothstep(.36, .62, wide * .55 + fine * .5);
  if (u_over > .5) {
    // The train: whole near the rails, broken into strokes further down, and gone at last.
    float keep = mix(1., .30 + .70 * gap, rough * smoothstep(.02, .45, d)) * (1. - smoothstep(.45, 1., d)) * .94;
    vec3 rgb = mix(c.rgb, u_deep * c.a, .12 + .26 * d);
    gl_FragColor = vec4(rgb, c.a) * keep;
  } else {
    float mixed = (.30 + .50 * smoothstep(0., .9, d)) * (1. - .6 * u_calm);
    vec3 rgb = mix(c.rgb, u_deep, mixed);
    // A few pale strokes where the sky lies on the ripples.
    float glint = smoothstep(.66, .72, fine * .6 + wide * .5) * (1. - d) * rough;
    rgb += glint * .10 * vec3(.75, .9, .95);
    gl_FragColor = vec4(rgb, 1.);
  }
}
