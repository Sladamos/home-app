import { Vector, lookAt, multiplied, normalized, orthographic } from './matrix';
import { SceneMesh } from './scene-mesh.service';

const VALUES_PER_POINT = 10;
const BYTES_PER_VALUE = 4;
const SHADOW_SIZE = 2048;
const SUN = normalized([-0.45, 1, 0.55]);
const SUN_DISTANCE = 20;
const SHADOW_REACH = 0.62;
const POINT_PARTS = [
  { size: 3, offset: 0 },
  { size: 3, offset: 3 },
  { size: 4, offset: 6 },
];

const SCENE_VERTEX = `#version 300 es
layout(location=0) in vec3 place;
layout(location=1) in vec3 direction;
layout(location=2) in vec4 paint;
uniform mat4 camera;
uniform mat4 light;
out vec3 worldPlace;
out vec3 worldDirection;
out vec4 surface;
out vec4 lightPlace;
void main() {
  worldPlace = place;
  worldDirection = direction;
  surface = paint;
  lightPlace = light * vec4(place, 1.0);
  gl_Position = camera * vec4(place, 1.0);
}`;

const SCENE_FRAGMENT = `#version 300 es
precision highp float;
precision highp sampler2DShadow;
in vec3 worldPlace;
in vec3 worldDirection;
in vec4 surface;
in vec4 lightPlace;
uniform sampler2DShadow shadows;
uniform vec3 sun;
uniform float daylight;
out vec4 colour;
float noise(vec2 point) {
  return fract(sin(dot(point, vec2(12.98, 78.23))) * 43758.5);
}
void main() {
  vec3 base = surface.rgb;
  float material = surface.a;
  if (material > 0.5 && material < 1.5) {
    float row = floor(worldPlace.z / 0.16);
    float board = floor((worldPlace.x + row * 0.53) / 1.1);
    base *= 0.88 + 0.2 * noise(vec2(row, board));
    vec2 edge = vec2(fract((worldPlace.x + row * 0.53) / 1.1) * 1.1, fract(worldPlace.z / 0.16) * 0.16);
    if (edge.y < 0.006 || edge.x < 0.006) base *= 0.78;
  }
  if (material > 1.5 && material < 2.5) {
    vec2 joint = fract(worldPlace.xz / 0.45) * 0.45;
    base *= 0.95 + 0.07 * noise(floor(worldPlace.xz / 0.45));
    if (joint.x < 0.008 || joint.y < 0.008) base *= 0.8;
  }
  vec3 spot = lightPlace.xyz / lightPlace.w * 0.5 + 0.5;
  float lit = 0.0;
  for (int x = -1; x <= 1; x++) {
    for (int y = -1; y <= 1; y++) {
      lit += texture(shadows, vec3(spot.xy + vec2(x, y) / 2048.0, spot.z - 0.0016));
    }
  }
  lit /= 9.0;
  if (spot.x < 0.0 || spot.x > 1.0 || spot.y < 0.0 || spot.y > 1.0) lit = 1.0;
  float ambient = daylight + 0.12 * worldDirection.y + 0.09 * worldDirection.x - 0.07 * worldDirection.z;
  float direct = max(dot(worldDirection, sun), 0.0) * lit;
  vec3 result = base * (ambient * vec3(0.92, 0.94, 1.05) + direct * vec3(0.72, 0.67, 0.58));
  if (material > 2.5) result = base * 1.05;
  if (material > 3.5) result = base * 0.93;
  colour = vec4(result, 1.0);
}`;

const SHADOW_VERTEX = `#version 300 es
layout(location=0) in vec3 place;
uniform mat4 light;
void main() { gl_Position = light * vec4(place, 1.0); }`;

const SHADOW_FRAGMENT = `#version 300 es
precision mediump float;
void main() {}`;

export interface SceneShot {
  readonly camera: Float32Array;
  readonly width: number;
  readonly height: number;
  readonly inside: boolean;
}

/** Draws a mesh with sunlight and soft shadows; needs WebGL 2. */
export class SceneRenderer {
  private readonly scene: WebGLProgram;
  private readonly shadow: WebGLProgram;
  private readonly points: WebGLVertexArrayObject;
  private readonly buffer: WebGLBuffer;
  private readonly shadowPicture: WebGLTexture;
  private readonly shadowFrame: WebGLFramebuffer;
  private mesh: SceneMesh | null = null;

  constructor(private readonly gl: WebGL2RenderingContext) {
    this.scene = this.program(SCENE_VERTEX, SCENE_FRAGMENT);
    this.shadow = this.program(SHADOW_VERTEX, SHADOW_FRAGMENT);
    this.points = gl.createVertexArray();
    this.buffer = gl.createBuffer();
    this.shadowPicture = gl.createTexture();
    this.shadowFrame = gl.createFramebuffer();
    this.describePoints();
    this.prepareShadows();
  }

  load(mesh: SceneMesh): void {
    const { gl } = this;
    this.mesh = mesh;
    gl.bindBuffer(gl.ARRAY_BUFFER, this.buffer);
    gl.bufferData(gl.ARRAY_BUFFER, mesh.data, gl.STATIC_DRAW);
  }

  draw({ camera, width, height, inside }: SceneShot): void {
    const { gl, mesh } = this;
    if (!mesh) {
      return;
    }
    const count = mesh.data.length / VALUES_PER_POINT;
    const light = this.lightOf(mesh);
    gl.bindVertexArray(this.points);
    gl.enable(gl.DEPTH_TEST);
    gl.bindFramebuffer(gl.FRAMEBUFFER, this.shadowFrame);
    gl.viewport(0, 0, SHADOW_SIZE, SHADOW_SIZE);
    gl.clear(gl.DEPTH_BUFFER_BIT);
    gl.bindTexture(gl.TEXTURE_2D, null);
    gl.useProgram(this.shadow);
    gl.uniformMatrix4fv(gl.getUniformLocation(this.shadow, 'light'), false, light);
    gl.drawArrays(gl.TRIANGLES, 0, count);

    gl.bindFramebuffer(gl.FRAMEBUFFER, null);
    gl.bindTexture(gl.TEXTURE_2D, this.shadowPicture);
    gl.viewport(0, 0, width, height);
    if (inside) {
      gl.clearColor(0.95, 0.945, 0.96, 1);
    } else {
      gl.clearColor(0, 0, 0, 0);
    }
    gl.clear(gl.COLOR_BUFFER_BIT | gl.DEPTH_BUFFER_BIT);
    const uniform = (name: string) => gl.getUniformLocation(this.scene, name);
    gl.useProgram(this.scene);
    gl.uniformMatrix4fv(uniform('camera'), false, camera);
    gl.uniformMatrix4fv(uniform('light'), false, light);
    gl.uniform3f(uniform('sun'), ...SUN);
    gl.uniform1i(uniform('shadows'), 0);
    gl.uniform1f(uniform('daylight'), inside ? 0.7 : 0.5);
    gl.drawArrays(gl.TRIANGLES, 0, count);
  }

  release(): void {
    this.gl.getExtension('WEBGL_lose_context')?.loseContext();
  }

  private lightOf({ middle, size }: SceneMesh): Float32Array {
    const [x, y, z] = middle;
    const eye: Vector = [
      x + SUN[0] * SUN_DISTANCE,
      y + SUN[1] * SUN_DISTANCE,
      z + SUN[2] * SUN_DISTANCE,
    ];
    return multiplied(
      orthographic(size * SHADOW_REACH, 1, 2 * SUN_DISTANCE),
      lookAt({ eye, target: middle, up: [0, 0, 1] }),
    );
  }

  private describePoints(): void {
    const { gl } = this;
    gl.bindVertexArray(this.points);
    gl.bindBuffer(gl.ARRAY_BUFFER, this.buffer);
    POINT_PARTS.forEach(({ size, offset }, location) => {
      const stride = VALUES_PER_POINT * BYTES_PER_VALUE;
      gl.enableVertexAttribArray(location);
      gl.vertexAttribPointer(location, size, gl.FLOAT, false, stride, offset * BYTES_PER_VALUE);
    });
  }

  private prepareShadows(): void {
    const { gl } = this;
    gl.bindTexture(gl.TEXTURE_2D, this.shadowPicture);
    gl.texStorage2D(gl.TEXTURE_2D, 1, gl.DEPTH_COMPONENT24, SHADOW_SIZE, SHADOW_SIZE);
    const settings = [
      [gl.TEXTURE_MIN_FILTER, gl.LINEAR],
      [gl.TEXTURE_MAG_FILTER, gl.LINEAR],
      [gl.TEXTURE_COMPARE_MODE, gl.COMPARE_REF_TO_TEXTURE],
      [gl.TEXTURE_WRAP_S, gl.CLAMP_TO_EDGE],
      [gl.TEXTURE_WRAP_T, gl.CLAMP_TO_EDGE],
    ];
    settings.forEach(([name, value]) => gl.texParameteri(gl.TEXTURE_2D, name, value));
    gl.bindFramebuffer(gl.FRAMEBUFFER, this.shadowFrame);
    gl.framebufferTexture2D(
      gl.FRAMEBUFFER,
      gl.DEPTH_ATTACHMENT,
      gl.TEXTURE_2D,
      this.shadowPicture,
      0,
    );
    gl.drawBuffers([gl.NONE]);
    gl.bindFramebuffer(gl.FRAMEBUFFER, null);
  }

  private program(vertex: string, fragment: string): WebGLProgram {
    const { gl } = this;
    const program = gl.createProgram();
    gl.attachShader(program, this.shader(gl.VERTEX_SHADER, vertex));
    gl.attachShader(program, this.shader(gl.FRAGMENT_SHADER, fragment));
    gl.linkProgram(program);
    if (!gl.getProgramParameter(program, gl.LINK_STATUS) && !gl.isContextLost()) {
      throw new Error(gl.getProgramInfoLog(program) ?? 'The scene cannot be drawn');
    }
    return program;
  }

  private shader(kind: number, source: string): WebGLShader {
    const { gl } = this;
    const shader = gl.createShader(kind);
    if (!shader) {
      throw new Error('The scene cannot be drawn');
    }
    gl.shaderSource(shader, source);
    gl.compileShader(shader);
    return shader;
  }
}
