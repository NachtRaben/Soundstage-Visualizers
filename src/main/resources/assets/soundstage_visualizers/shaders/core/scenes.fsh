#version 330

uniform sampler2D Data;
uniform sampler2D Background;
uniform sampler2D Params;

layout(location = 0) out vec4 fragColor;

int param(int i) {
    vec4 t = texelFetch(Params, ivec2(i & 63, i >> 6), 0);
    return int(t.r * 255.0 + 0.5) * 256 + int(t.g * 255.0 + 0.5);
}

vec4 colour(int rg) {
    int a = param(rg);
    int b = param(rg + 1);
    return vec4(float(a >> 8), float(a & 255), float(b >> 8), float(b & 255)) / 255.0;
}

float cubic(float x) {
    x = abs(x);
    if (x <= 1.0) return (1.5 * x - 2.5) * x * x + 1.0;
    if (x < 2.0) return ((-0.5 * x + 2.5) * x - 4.0) * x + 2.0;
    return 0.0;
}

vec3 bicubic(ivec2 p, ivec2 card) {
    ivec2 size = textureSize(Background, 0);
    vec2 s = (vec2(p) + 0.5) * vec2(size) / vec2(card) - 0.5;
    vec2 i = floor(s);
    vec2 f = s - i;
    vec3 sum = vec3(0.0);
    for (int y = -1; y <= 2; y++) {
        float wy = cubic(float(y) - f.y);
        for (int x = -1; x <= 2; x++) {
            ivec2 at = clamp(ivec2(i) + ivec2(x, y), ivec2(0), size - 1);
            sum += cubic(float(x) - f.x) * wy * texelFetch(Background, at, 0).rgb;
        }
    }
    return clamp(sum, 0.0, 1.0);
}

float roundRect(vec2 q, vec2 origin, vec2 size, vec2 r) {
    vec2 centre = origin + size * 0.5;
    vec2 d = abs(q - centre) - (size * 0.5 - r);
    if (d.x > 0.0 && d.y > 0.0) {
        float dist = (length(d / r) - 1.0) * min(r.x, r.y);
        return clamp(0.5 - dist, 0.0, 1.0);
    }
    vec2 hi = origin + size;
    float cx = clamp(min(q.x + 0.5, hi.x) - max(q.x - 0.5, origin.x), 0.0, 1.0);
    float cy = clamp(min(q.y + 0.5, hi.y) - max(q.y - 0.5, origin.y), 0.0, 1.0);
    return cx * cy;
}

int datum(int i) {
    int t = i >> 1;
    vec4 v = texelFetch(Data, ivec2(t & 255, t >> 8), 0);
    if ((i & 1) == 0) return int(v.r * 255.0 + 0.5) * 256 + int(v.g * 255.0 + 0.5);
    return int(v.b * 255.0 + 0.5) * 256 + int(v.a * 255.0 + 0.5);
}

vec4 datumColour(int i) {
    int a = datum(i);
    int b = datum(i + 1);
    return vec4(float(a >> 8), float(a & 255), float(b >> 8), float(b & 255)) / 255.0;
}

float segDist(vec2 q, vec2 a, vec2 b) {
    vec2 qa = q - a;
    vec2 ba = b - a;
    float h = clamp(dot(qa, ba) / max(dot(ba, ba), 1e-6), 0.0, 1.0);
    return length(qa - ba * h);
}

float stroke(float d, float w) {
    return clamp(0.5 * w - d + 0.5, 0.0, min(w, 1.0));
}

vec3 hsl(float h, float s, float l) {
    vec3 k = mod(vec3(0.0, 8.0, 4.0) + h / 30.0, 12.0);
    float a = s * min(l, 1.0 - l);
    return l - a * max(vec3(-1.0), min(min(k - 3.0, 9.0 - k), vec3(1.0)));
}

const vec3 P31 = vec3(96.0, 255.0, 140.0) / 255.0;
const vec3 P31_HOT = vec3(215.0, 255.0, 225.0) / 255.0;
const vec3 CH2_BLUE = vec3(110.0, 205.0, 255.0) / 255.0;
const vec3 TUBE_FACE = vec3(11.0, 34.0, 19.0) / 255.0;
const vec3 TUBE_EDGE = vec3(4.0, 15.0, 9.0) / 255.0;
const vec3 MARK = vec3(120.0, 240.0, 160.0) / 255.0;

vec3 tubeFace(vec2 q, vec2 wh) {
    float energy = float(param(73)) / 1000.0;
    float t = length(q - wh * 0.5) / (0.5 * length(wh));
    vec3 mid = (TUBE_FACE + TUBE_EDGE) * 0.5;
    if (t < 0.75) return mix(TUBE_FACE * (1.0 + 0.25 * energy), mid, t / 0.75);
    return mix(mid, TUBE_EDGE, clamp((t - 0.75) / 0.25, 0.0, 1.0));
}

float glowOf(float d, float k) {
    float a = d / (1.7 * k);
    float b = d / (3.5 * k);
    return exp(-0.5 * a * a) + 0.35 * exp(-0.5 * b * b);
}

vec3 phosphor(vec3 tint, float core, float glow) {
    return tint * (0.7 * min(core, 1.0) + 0.3 * (1.0 - exp(-0.5 * glow)))
            + P31_HOT * 0.6 * clamp(core - 0.5, 0.0, 1.5);
}

float dashed(float along, float k) {
    return mod(along, 7.0 * k) < 3.0 * k ? 1.0 : 0.0;
}

float axisTicks(float across, float alongAxis, float step, float reach, float k, float lineW) {
    float n = floor(alongAxis / step + 0.5);
    if (n == 0.0 || abs(n * step) > reach + 0.5) return 0.0;
    float len = mod(n, 5.0) < 0.5 ? 5.4 * k : 3.0 * k;
    if (abs(across) > len) return 0.0;
    return stroke(abs(alongAxis - n * step), lineW);
}

float wave(int channel, int i) {
    return (float(datum(2 * i + channel)) / 32767.5 - 1.0) * 2.0;
}

vec2 scopePoint(int j, vec2 centre, float r) {
    vec4 t = texelFetch(Data, ivec2(j & 255, j >> 8), 0);
    float l = (float(int(t.r * 255.0 + 0.5) * 256 + int(t.g * 255.0 + 0.5)) / 32767.5 - 1.0) * 2.0;
    float rr = (float(int(t.b * 255.0 + 0.5) * 256 + int(t.a * 255.0 + 0.5)) / 32767.5 - 1.0) * 2.0;
    return centre + vec2(rr - l, -(l + rr)) * 0.5 * r;
}

vec3 halo(ivec2 p, ivec2 size) {
    vec2 q = vec2(p) + 0.5;
    vec2 wh = vec2(size);
    vec3 c;
    if ((param(1) & 1) != 0) c = bicubic(p, size) * 0.34;
    else c = mix(colour(204).rgb, colour(206).rgb, q.y / wh.y);
    float m = min(wh.x, wh.y);
    vec2 centre = wh * 0.5;
    float r = m * 0.2;
    float glow = float(param(78)) / 1000.0;
    float r0 = r * 0.9;
    float r1 = r * (1.25 + 0.25 * glow);
    vec2 v = q - centre;
    float d = length(v);
    if (abs(v.x) < 2.0 * r && abs(v.y) < 2.0 * r) {
        vec4 a = colour(72);
        vec4 b = colour(74);
        float f = clamp((d - r0) / (r1 - r0), 0.0, 1.0);
        vec3 pm = mix(a.rgb * a.a, b.rgb * b.a, f);
        float alpha = mix(a.a, b.a, f);
        c = c * (1.0 - alpha) + pm;
    }
    float n = 96.0;
    float inner = r + m * 0.022;
    float lw = 6.2831853 * inner / n * 0.42;
    float cover = 0.0;
    if (d > inner - lw && d < inner + m * 0.21 + lw) {
        float fi = (atan(v.y, v.x) + 1.5707963) / 6.2831853 * n - 0.5;
        int i0 = int(floor(fi));
        for (int k = i0; k <= i0 + 1; k++) {
            int i = (k + 96) % 96;
            int band = i < 48 ? i : 95 - i;
            float a = -1.5707963 + (float(i) + 0.5) / n * 6.2831853;
            float len = m * 0.005 + float(param(16 + band)) / 4096.0 * m * 0.2;
            vec2 dir = vec2(cos(a), sin(a));
            cover = max(cover, stroke(segDist(q, centre + dir * inner, centre + dir * (inner + len)), lw));
        }
    }
    vec4 bar = colour(76);
    return mix(c, bar.rgb, bar.a * cover);
}

vec3 scope(ivec2 p, ivec2 size) {
    vec2 q = vec2(p) + 0.5;
    vec2 wh = vec2(size);
    float k = clamp(wh.y / 720.0, 0.75, 1.2);
    vec3 c = tubeFace(q, wh);
    vec2 centre = vec2(wh.x * 0.5, wh.y * 0.46);
    float r = min(wh.x, wh.y) * 0.41;
    vec2 qn = (q - centre) / r;
    vec2 cellSize = vec2(6.6 / 128.0, 2.9 / 64.0);
    ivec2 cell = ivec2(floor((qn - vec2(-3.3, -1.3)) / cellSize));
    float lw = 1.5 * k;
    float reach = 12.0 * k;
    float core = 0.0;
    float glow = 0.0;
    if (cell.x >= 0 && cell.y >= 0 && cell.x < 128 && cell.y < 64) {
        int ci = cell.y * 128 + cell.x;
        int start = datum(12288 + 2 * ci);
        int count = datum(12289 + 2 * ci);
        int last = -2;
        vec2 held = vec2(0.0);
        for (int n = 0; n < count; n++) {
            int j = datum(28672 + start + n);
            vec2 b = j + 1 == last ? held : scopePoint(j + 1, centre, r);
            vec2 a = scopePoint(j, centre, r);
            last = j;
            held = a;
            vec2 qa = q - a;
            vec2 ba = b - a;
            float along = dot(qa, ba) / max(dot(ba, ba), 1e-6);
            if (along >= 1.0) continue;
            float d = length(qa - ba * max(along, 0.0));
            if (d > reach) continue;
            float age = j >= 4096 ? 1.0 : exp(-float(4096 - j) / 2075.0);
            core += stroke(d, lw) * age;
            glow += glowOf(d, k) * age;
            // Past these sums the phosphor is saturated to within half a level, so later segments cannot show.
            if (core >= 3.34 && glow >= 17.0) break;
        }
    }
    c += phosphor(P31, core * 0.6, glow * 0.6);
    vec2 v = q - centre;
    float lineW = max(1.0, k);
    float mark = 0.0;
    if (abs(v.x) <= r) mark = max(mark, stroke(abs(v.y), lineW));
    if (abs(v.y) <= r) mark = max(mark, stroke(abs(v.x), lineW));
    mark = max(mark, axisTicks(v.y, v.x, r * 0.05, r * 0.9, k, lineW));
    mark = max(mark, axisTicks(v.x, v.y, r * 0.05, r * 0.9, k, lineW));
    float faint = 0.0;
    float diagonal = r * 0.7071;
    if (abs(v.x) <= diagonal && abs(v.y) <= diagonal) {
        faint = max(faint, stroke(abs(v.x - v.y) * 0.7071, lineW) * dashed((v.x + v.y) * 0.7071 + r, k));
        faint = max(faint, stroke(abs(v.x + v.y) * 0.7071, lineW) * dashed((v.x - v.y) * 0.7071 + r, k));
    }
    float d = length(v);
    float around = atan(v.y, v.x) + 3.1415927;
    faint = max(faint, stroke(abs(d - 0.5 * r), lineW) * dashed(around * 0.5 * r, k));
    faint = max(faint, stroke(abs(d - r), lineW) * dashed(around * r, k));
    c = mix(c, MARK, 0.2 * mark);
    c = mix(c, MARK, 0.12 * faint);
    return min(c, vec3(1.0));
}

vec3 osc(ivec2 p, ivec2 size) {
    vec2 q = vec2(p) + 0.5;
    vec2 wh = vec2(size);
    float k = clamp(wh.y / 720.0, 0.75, 1.2);
    vec2 centre = wh * 0.5;
    float w = wh.x * 0.8836;
    float h = wh.y * 0.792;
    vec3 c = tubeFace(q, wh);
    int trig = param(72);
    float lw = 1.5 * k;
    float reach = 12.0 * k;
    float left = centre.x - w * 0.5;
    int i0 = int(floor((q.x - left) / w * 999.0));
    int around = int(ceil(reach / max(w / 999.0, 1e-3))) + 2;
    for (int ch = 0; ch < 2; ch++) {
        float off = ch == 0 ? -h * 0.2 : h * 0.2;
        float core = 0.0;
        float glow = 0.0;
        float peak = float(param(74 + ch)) / 1000.0 * h * 0.22;
        int from = max(i0 - around, 0);
        int to = min(i0 + around, 998);
        if (from <= to && abs(q.y - centre.y - off) <= peak + reach) {
            float near = 1e9;
            vec2 a = vec2(left + float(from) / 999.0 * w, centre.y + off - wave(ch, trig + from) * h * 0.22);
            for (int i = from; i <= to; i++) {
                vec2 b = vec2(left + float(i + 1) / 999.0 * w, centre.y + off - wave(ch, trig + i + 1) * h * 0.22);
                near = min(segDist(q, a, b), near);
                a = b;
            }
            if (near <= reach) {
                core = stroke(near, lw);
                glow = glowOf(near, k);
            }
        }
        c += phosphor(ch == 0 ? P31 : CH2_BLUE, core, glow);
    }
    float lineW = max(1.0, k);
    vec2 v = q - centre;
    float grid = 0.0;
    if (abs(v.x) <= w * 0.5 + 0.5 && abs(v.y) <= h * 0.5 + 0.5) {
        float cw = w / 10.0;
        float ch = h / 8.0;
        float gx = abs(v.x - floor(v.x / cw + 0.5) * cw);
        float gy = abs(v.y - floor(v.y / ch + 0.5) * ch);
        grid = max(stroke(gx, lineW), stroke(gy, lineW));
    }
    float ticks = max(axisTicks(v.y, v.x, w / 50.0, w * 0.5, k, lineW), axisTicks(v.x, v.y, h / 40.0, h * 0.5, k, lineW));
    c = mix(c, MARK, 0.11 * grid);
    c = mix(c, MARK, 0.24 * ticks);
    return min(c, vec3(1.0));
}

vec3 inferno(float v) {
    vec3 s0 = vec3(0.0, 0.0, 4.0);
    vec3 s1 = vec3(60.0, 15.0, 110.0);
    vec3 s2 = vec3(180.0, 50.0, 90.0);
    vec3 s3 = vec3(245.0, 140.0, 30.0);
    vec3 s4 = vec3(252.0, 250.0, 190.0);
    vec3 c;
    if (v <= 0.25) c = mix(s0, s1, v / 0.25);
    else if (v <= 0.5) c = mix(s1, s2, (v - 0.25) / 0.25);
    else if (v <= 0.75) c = mix(s2, s3, (v - 0.5) / 0.25);
    else c = mix(s3, s4, (v - 0.75) / 0.25);
    return floor(c + 0.5) / 255.0;
}

vec3 fall(ivec2 p, ivec2 size) {
    float u = float(size.y) / 720.0;
    int back = int(floor(float(size.x - 1 - p.x) / (3.0 * u)));
    if (back >= 576) return inferno(0.0);
    int column = (param(72) - back + 576) % 576;
    int row = clamp(int(floor(float(size.y - p.y) / (float(size.y) / 240.0) - 0.0001)), 0, 239);
    float v = texelFetch(Data, ivec2(column, row), 0).r;
    return inferno(floor(v * 255.0 + 0.5) / 255.0);
}

vec3 lanterns(ivec2 p, ivec2 size) {
    vec2 q = vec2(p) + 0.5;
    vec2 wh = vec2(size);
    vec3 c = mix(vec3(4.0, 6.0, 12.0), vec3(11.0, 15.0, 18.0), q.y / wh.y) / 255.0;
    float m = min(wh.x, wh.y);
    ivec2 cell = clamp(ivec2(floor(q / wh * vec2(16.0, 9.0))), ivec2(0), ivec2(15, 8));
    int ci = cell.y * 16 + cell.x;
    int first = datum(768 + 2 * ci);
    int n = datum(769 + 2 * ci);
    for (int k = 0; k < n; k++) {
        int i = datum(1056 + first + k);
        int t = i * 4;
        vec4 a = texelFetch(Data, ivec2(t & 255, t >> 8), 0);
        vec2 at = (vec2(a.r * 65280.0 + a.g * 255.0, a.b * 65280.0 + a.a * 255.0) / 65535.0 * 1.2 - 0.1) * wh;
        vec4 b = texelFetch(Data, ivec2((t + 1) & 255, (t + 1) >> 8), 0);
        float s = (b.r * 65280.0 + b.g * 255.0) / 65535.0 * 0.25 * m;
        vec2 dv = q - at;
        float d2 = dot(dv, dv);
        if (d2 >= s * s) continue;
        float f = sqrt(d2) / s;
        float alpha = (b.b * 65280.0 + b.a * 255.0) / 65535.0;
        float hue = float(datum(i * 8 + 4));
        vec3 p0 = hsl(hue, 1.0, 0.92);
        vec3 p1 = hsl(hue, 1.0, 0.70) * 0.9;
        vec3 p2 = hsl(hue, 0.95, 0.55) * 0.25;
        vec3 pm = f < 0.12 ? mix(p0, p1, f / 0.12) : f < 0.35 ? mix(p1, p2, (f - 0.12) / 0.23) : p2 * (1.0 - (f - 0.35) / 0.65);
        c += pm * alpha;
    }
    return min(c, vec3(1.0));
}

vec2 tunnelPoint(int at, vec2 centre, float rb, int i) {
    int j = (i + 96) % 96;
    int band = j < 48 ? j : 95 - j;
    float a = 1.5707963 + float(i) / 96.0 * 6.2831853;
    float rr = (1.0 + 0.38 * float(datum(at + 16 + band)) / 4096.0) * rb;
    return centre + vec2(cos(a), sin(a)) * rr;
}

vec3 tunnel(ivec2 p, ivec2 size) {
    vec2 q = vec2(p) + 0.5;
    vec2 wh = vec2(size);
    vec3 c = vec3(3.0, 4.0, 9.0) / 255.0;
    int n = param(72);
    ivec2 cell = clamp(ivec2(floor(q / wh * vec2(16.0, 9.0))), ivec2(0), ivec2(15, 8));
    int ci = cell.y * 16 + cell.x;
    int first = datum(2304 + 2 * ci);
    int entries = datum(2305 + 2 * ci);
    for (int e = 0; e < entries; e++) {
        int k = datum(2592 + first + e);
        int at = k * 64;
        vec2 centre = vec2(float(datum(at)), float(datum(at + 1))) / 4.0 - 8192.0;
        float rb = float(datum(at + 2)) / 4.0;
        float lw = float(datum(at + 3)) / 64.0;
        vec2 v = q - centre;
        float d = length(v);
        bool ring = d > rb - lw - 1.0 && d < rb * 1.38 + lw + 1.0;
        bool spokes = false;
        vec2 next = vec2(0.0);
        float rbNext = 0.0;
        if (k + 1 < n && d < rb * 1.38 + 4.0) {
            next = vec2(float(datum(at + 64)), float(datum(at + 65))) / 4.0 - 8192.0;
            rbNext = float(datum(at + 66)) / 4.0;
            spokes = distance(q, next) > rbNext - 4.0;
        }
        if (!ring && !spokes) continue;
        float fi = mod((atan(v.y, v.x) - 1.5707963) / 6.2831853 * 96.0, 96.0);
        if (ring) {
            int i0 = int(floor(fi));
            float near = 1e9;
            vec2 a = tunnelPoint(at, centre, rb, i0 - 1);
            for (int i = i0 - 1; i <= i0 + 1; i++) {
                vec2 b = tunnelPoint(at, centre, rb, i + 1);
                near = min(near, segDist(q, a, b));
                a = b;
            }
            vec4 col = datumColour(at + 4);
            c += col.rgb * col.a * stroke(near, lw);
        }
        if (spokes) {
            int s0 = int(floor(fi / 6.0));
            float near = 1e9;
            for (int s = s0; s <= s0 + 1; s++) {
                int i = (s % 16) * 6;
                near = min(near, segDist(q, tunnelPoint(at, centre, rb, i), tunnelPoint(at + 64, next, rbNext, i)));
            }
            vec4 col = datumColour(at + 6);
            c += col.rgb * col.a * stroke(near, float(datum(at + 8)) / 64.0);
        }
    }
    vec2 far = vec2(float(param(73)), float(param(74))) / 4.0 - 8192.0;
    vec4 fc = colour(75);
    float f = clamp(distance(q, far) / (0.12 * min(wh.x, wh.y)), 0.0, 1.0);
    c = mix(min(c, vec3(1.0)), fc.rgb, fc.a * (1.0 - f));
    return c;
}

vec2 ridgePoint(int k, int i, float x0, float hw, float base, float amp) {
    if (i <= -2) return vec2(x0 - 2.0, base + 2.0);
    if (i == -1) return vec2(x0, base);
    if (i == 48) return vec2(x0 + 2.0 * hw, base);
    if (i >= 49) return vec2(x0 + 2.0 * hw + 2.0, base + 2.0);
    float edge = 0.35 + 0.65 * sin(3.1415927 * (float(i) + 0.5) / 48.0);
    return vec2(x0 + (float(i) + 0.5) / 48.0 * hw * 2.0, base - float(datum(k * 48 + i)) / 4096.0 * amp * edge);
}

vec3 ridges(ivec2 p, ivec2 size) {
    vec2 q = vec2(p) + 0.5;
    vec2 wh = vec2(size);
    float u = wh.y / 720.0;
    vec3 bg = vec3(5.0, 5.0, 7.0) / 255.0;
    int rows = param(72);
    float front = wh.y * 0.93;
    float back = wh.y * 0.12;
    vec3 acc = vec3(0.0);
    float trans = 1.0;
    for (int k = 0; k < rows; k++) {
        float f = float(param(150 + k)) / 4096.0;
        float persp = 1.0 - 0.32 * f;
        float base = float(param(102 + k)) / 4.0;
        float hw = wh.x * 0.5 * persp;
        float amp = wh.y * 0.15 * persp;
        float x0 = wh.x * 0.5 - hw;
        float lw = (k == 0 ? 2.0 : 1.2) * u * persp;
        if (q.y < base - amp - lw - 1.0 || q.y > base + 3.0 + lw) continue;
        if (q.x < x0 - 3.0 - lw || q.x > x0 + 2.0 * hw + 3.0 + lw) continue;
        int b0 = int(floor((q.x - x0) / (2.0 * hw) * 48.0 - 0.5));
        int group = clamp(b0 >> 2, 0, 11);
        if (q.y < float(datum(2112 + k * 12 + group)) / 4.0 - lw - 1.0) continue;
        float near = 1e9;
        float line = base + 2.0;
        vec2 a = ridgePoint(k, b0 - 2, x0, hw, base, amp);
        for (int i = b0 - 2; i <= b0 + 2; i++) {
            vec2 b = ridgePoint(k, i + 1, x0, hw, base, amp);
            if (i >= -2 && i <= 48) {
                near = min(near, segDist(q, a, b));
                if (q.x >= a.x && q.x < b.x) line = mix(a.y, b.y, (q.x - a.x) / max(b.x - a.x, 1e-6));
            }
            a = b;
        }
        float g = clamp((q.x - x0) / (2.0 * hw), 0.0, 1.0) * 6.0;
        int stop = min(int(floor(g)), 5);
        int from = k == 0 ? 74 : 88;
        vec3 col = mix(colour(from + 2 * stop).rgb, colour(from + 2 * stop + 2).rgb, g - float(stop));
        float s = stroke(near, lw) * (k == 0 ? 1.0 : 0.85 - 0.6 * f);
        acc += trans * s * col;
        trans *= 1.0 - s;
        if (q.x >= x0 - 2.0 && q.x <= x0 + 2.0 * hw + 2.0 && q.y > line && q.y < base + 2.0) {
            acc += trans * bg;
            trans = 0.0;
            break;
        }
    }
    return acc + trans * bg;
}

vec3 hifiUpper(vec2 q, vec2 wh, float u) {
    vec3 c = mix(vec3(7.0, 8.0, 12.0), vec3(17.0, 19.0, 26.0), q.y / wh.y) / 255.0;
    float x0 = wh.x * 0.06;
    float x1 = wh.x * 0.94;
    float colW = (x1 - x0) / 48.0;
    float barW = colW * 0.72;
    float floorY = wh.y * 0.7;
    float top = wh.y * 0.12;
    float segH = (floorY - top) / 16.0;
    if (q.x >= x0 && q.x <= x1) {
        float k = clamp(floor((q.y - top) / ((floorY - top) / 4.0) + 0.5), 0.0, 4.0);
        float y = top + (floorY - top) * k / 4.0;
        c = mix(c, vec3(1.0), 0.04 * clamp(1.0 - abs(q.y - y), 0.0, 1.0));
    }
    int b = int(floor((q.x - x0) / colW));
    if (b >= 0 && b < 48) {
        float bx = x0 + float(b) * colW + (colW - barW) * 0.5;
        if (q.x >= bx && q.x < bx + barW) {
            int k = int(floor((floorY - q.y) / segH));
            if (k >= 0 && k < 16) {
                float yt = floorY - float(k + 1) * segH + segH * 0.18;
                if (q.y >= yt && q.y < yt + segH * 0.64) {
                    bool on = k < param(16 + b);
                    vec3 col = k >= 13 ? vec3(1.0, 90.0 / 255.0, 60.0 / 255.0)
                            : k >= 10 ? colour(72).rgb : vec3(240.0, 163.0, 60.0) / 255.0;
                    c = on ? col : mix(c, vec3(240.0, 163.0, 60.0) / 255.0, 0.07);
                }
            }
            float py = floorY - float(param(76 + b)) / 4096.0 * (floorY - top) - 3.0 * u;
            if (q.y >= py && q.y < py + 2.5 * u) c = vec3(1.0, 244.0 / 255.0, 226.0 / 255.0);
        }
    }
    return c;
}

vec3 hifi(ivec2 p, ivec2 size) {
    vec2 q = vec2(p) + 0.5;
    vec2 wh = vec2(size);
    float u = wh.y / 720.0;
    float floorY = wh.y * 0.7;
    float top = wh.y * 0.12;
    vec3 c = hifiUpper(q, wh, u);
    if (q.y >= floorY + 6.0 * u) {
        float src = 2.0 * floorY + 6.0 * u - q.y;
        if (src >= top && src <= floorY) c = mix(c, hifiUpper(vec2(q.x, src), wh, u), 0.16);
    }
    if (q.y >= floorY + 4.0 * u) {
        float t = (q.y - floorY) / (wh.y - floorY);
        vec4 a = vec4(9.0 / 255.0, 10.0 / 255.0, 14.0 / 255.0, 0.2);
        vec4 b = vec4(13.0 / 255.0, 14.0 / 255.0, 20.0 / 255.0, 1.0);
        vec4 g = t >= 0.6 ? b : mix(a, b, t / 0.6);
        c = mix(c, g.rgb, g.a);
    }
    if (q.x >= wh.x * 0.06 && q.x <= wh.x * 0.94) {
        c = mix(c, vec3(1.0), 0.08 * clamp(1.0 - abs(q.y - (floorY + 2.0 * u)), 0.0, 1.0));
    }
    return c;
}

vec3 led(ivec2 p) {
    vec3 c = colour(79).rgb;
    int bands = param(72);
    if (bands <= 0) return c;
    int sw = param(74);
    int sh = param(75);
    int first = param(88);
    int last = param(88 + bands - 1);
    float pitch = bands > 1 ? float(last - first) / float(bands - 1) : 1.0;
    int b0 = int(floor(float(p.x - first) / pitch));
    int band = -1;
    for (int b = b0 - 1; b <= b0 + 1; b++) {
        if (b < 0 || b >= bands) continue;
        int l = param(88 + b);
        if (p.x >= l && p.x < l + sw) band = b;
    }
    if (band < 0) return c;
    int rows = param(73);
    int bottomTop = param(136);
    int topTop = param(136 + rows - 1);
    float rowPitch = rows > 1 ? float(bottomTop - topTop) / float(rows - 1) : 1.0;
    int k0 = int(floor(float(bottomTop - p.y) / rowPitch));
    int row = -1;
    for (int k = k0 - 1; k <= k0 + 2; k++) {
        if (k < 0 || k >= rows) continue;
        int t = param(136 + k);
        if (p.y >= t && p.y < t + sh) row = k;
    }
    if (row < 0) return c;
    vec2 local = vec2(p.x - param(88 + band), p.y - param(136 + row)) + 0.5;
    float radius = float(param(76)) / 256.0;
    float cover = clamp(radius - distance(local, vec2(float(sw), float(sh)) * 0.5) + 0.5, 0.0, 1.0);
    int tier = row >= param(78) ? 2 : row >= param(77) ? 1 : 0;
    int state = param(156 + band);
    bool on = row < (state & 255) || row == (state >> 8) - 1;
    float alpha = on ? 1.0 : float(param(81)) / 255.0;
    return mix(c, colour(82 + tier * 2).rgb, alpha * cover);
}

void main() {
    ivec2 p = ivec2(gl_FragCoord.xy);
    ivec2 size = ivec2(param(2), param(3));
    int mode = param(0);
    vec3 c;
    if (mode == 1) c = led(p);
    else if (mode == 3) c = halo(p, size);
    else if (mode == 4) c = scope(p, size);
    else if (mode == 5) c = osc(p, size);
    else if (mode == 6) c = fall(p, size);
    else if (mode == 7) c = lanterns(p, size);
    else if (mode == 8) c = tunnel(p, size);
    else if (mode == 9) c = ridges(p, size);
    else c = hifi(p, size);
    fragColor = vec4(c, 1.0);
}
