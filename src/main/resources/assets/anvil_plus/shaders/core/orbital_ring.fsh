#version 150

in vec3 eyeRay;
uniform float Orbit;
uniform vec3 SunDirection;
out vec4 fragColor;

uniform vec3 Horizon;
uniform float Theme;
uniform vec4 Climate; // density, cloud cover, wind class, seed phase

float hash(vec2 p) {
    vec3 q = fract(p.xyx * vec3(0.1031,0.1030,0.0973));
    q += dot(q,q.yzx + 33.33);
    return fract((q.x + q.y) * q.z);
}

float noise2(vec2 p) {
    vec2 i = floor(p), f = fract(p);
    f = f*f*(3.0-2.0*f);
    return mix(mix(hash(i),hash(i+vec2(1,0)),f.x),
               mix(hash(i+vec2(0,1)),hash(i+1.0),f.x), f.y);
}

vec3 stars(vec2 uv, float scale, float cutoff) {
    vec2 p = uv*scale;
    float h = hash(floor(p));
    vec2 offset = fract(vec2(231.7,619.3)*h)*0.66 + 0.17;
    float d = length(fract(p)-offset);
    float px = max(0.026,length(fwidth(p))*0.5);
    float k = smoothstep(cutoff,1.0,h);
    float r = 0.018 + 0.056*k*k;
    float spot = (1.0-smoothstep(0.0,r+px,d))*min(1.0,r/px);
    return mix(vec3(0.55,0.78,1.0),vec3(1.0,0.85,0.66),fract(31.0*h))
         * k * (spot*1.9 + 0.17*exp(-13.0*d));
}

vec3 space(vec3 ray) {
    // Stereographic coordinates have no seam across the visible hemisphere.
    vec2 p = ray.xz / (1.0 + max(ray.y,-0.5));
    float band = abs(dot(ray,normalize(vec3(0.54,0.8,-0.35))));
    float cloud = noise2(p*4.0) + 0.56*noise2(p*11.0) + 0.24*noise2(p*32.0)
                + 0.12*noise2(p*89.0);
    float gas = exp(-6.0*band)*pow(max(0.0,cloud-0.31),2.0);
    vec3 c = vec3(0.009,0.014,0.041) + vec3(0.038,0.066,0.125)*pow(1.0-max(0.0,ray.y),3.0);
    c += mix(vec3(0.1,0.27,0.42),vec3(0.28,0.13,0.38),noise2(p*7.0))*gas;
    c += stars(p,91.0,0.957) + stars(p+0.73,224.0,0.949)*0.8;
    vec3 sunDir = normalize(SunDirection);
    float d = length(ray-sunDir);
    c += vec3(1.0,0.83,0.61)*(0.012/(0.021+d*d*11.0) + 0.42*exp(-38.0*d));
    c += vec3(1.0,0.97,0.88)*(1.0-smoothstep(0.019,0.021,d));
    return c;
}

// Project onto a curved cloud deck in world space. Integer cycles keep the orbit wrap seamless.
vec3 atmosphere(vec3 ray, vec3 background) {
    float density = Climate.x;
    float altitude = max(ray.y, 0.0);
    float visibility = smoothstep(-0.025, mix(0.04, 0.32, density), ray.y);
    // Theme is synchronized per dimension, independently of the gas giant density.
    if (Theme > 0.5) {
        vec2 uv = ray.xz / (1.0 + max(ray.y, -0.5));
        float time = Orbit * 6.2831853;
        vec2 drift = vec2(cos(time), sin(time));
        float seed = Climate.w * 31.0;
        if (Theme < 1.5) {
            // Rust-coloured wisps on the flesh planet.
            float vein = abs(noise2(uv * 6.0 + seed + drift * 0.4) - 0.48);
            background += vec3(0.65,0.09,0.04) * exp(-17.0 * vein);
        } else if (Theme < 2.5) {
            float arch = abs(dot(ray,normalize(vec3(0.4,0.7,-0.9))) - 0.22);
            background += vec3(0.24,0.13,0.5) * exp(-15.0 * arch);
        } else if (Theme < 3.5) {
            float wave = ray.y - 0.36 - 0.17 * sin(7.0 * ray.x + 3.0 * ray.z + time + seed);
            float curtain = exp(-7.0 * abs(wave)) * noise2(uv * vec2(70,9) + drift + seed);
            background += vec3(0.08,0.96,0.64) * curtain;
        } else if (Theme < 4.5) {
            vec2 cell = floor(uv * vec2(21,68));
            float glitch = step(0.93,hash(cell + seed)) * (0.6 + 0.4 * sin(time * 9.0 + cell.y));
            background += vec3(0.86,0.07,0.71) * glitch;
        } else {
            vec3 dusk = Horizon * 0.85;
            background += dusk * exp(-4.0 * abs(ray.y - 0.22));
        }
    }
    if (density == 0.0) {
        background += Horizon * (0.48 - 0.35 * altitude);
        return mix(Horizon, background, visibility);
    }

    float angle = 6.2831853 * (Orbit * (1.0 + Climate.z) + Climate.w);
    vec2 drift = vec2(cos(angle), sin(angle));
    vec2 p = ray.xz / (0.32 + altitude);
    p += 37.0 * Climate.w;
    if (Climate.z > 0.0) {
        p.y = p.y * 3.6 + 0.46 * noise2(p + drift);
        p.x *= 0.65;
    }
    p += drift * (0.33 + Climate.z * 0.19);
    float n = 0.53 * noise2(p * 2.2) + 0.28 * noise2(p * 5.3 - drift * 0.3)
            + 0.13 * noise2(p * 12.0) + 0.06 * noise2(p * 28.0);
    float threshold = 0.78 - 0.41 * Climate.y;
    float cover = smoothstep(threshold - 0.09, threshold + 0.16, n);
    float light = max(0.0, dot(ray, normalize(SunDirection)));
    vec3 air = Horizon * mix(0.94, 0.40, sqrt(altitude));
    air += vec3(1.0,0.79,0.55) * pow(light, 12.0) * 0.38;
    vec3 cloud = Horizon * (0.20 + n * 0.65) + vec3(1.0,0.89,0.77) * pow(light,4.0) * 0.28;
    // Only gas giants have a second, optically thick cloud deck.
    if (density > 1.0) {
        // Counter-moving lower bands wrap seamlessly with the orbit clock.
        vec2 lower = p * vec2(1.35, 2.1) - drift * (1.1 + 0.38 * Climate.z);
        float billow = noise2(lower + vec2(n * 0.65, 0.0));
        float veil = smoothstep(0.16, 0.77, billow * 0.56 + n * 0.44);
        float thickness = (density - 1.0) * (1.55 - 0.55 * altitude);
        vec3 haze = Horizon * mix(0.92, 0.34, sqrt(altitude));
        haze += mix(Horizon, vec3(1.0), 0.28) * pow(light, 7.0) * 0.32;
        vec3 bands = mix(Horizon * 0.28, mix(Horizon, vec3(1.0), 0.25), veil);
        bands += (Horizon + 0.3) * 0.16 * pow(light, 3.0) * n;
        vec3 deck = mix(haze, bands, 0.36 + 0.52 * cover);
        float transmission = exp(-thickness * 6.0 - cover * 1.6);
        vec3 filtered = mix(deck, background, transmission);
        return mix(Horizon, filtered, smoothstep(-0.025, 0.47, ray.y));
    }
    vec3 sky = mix(background, air, density * 0.88);
    sky = mix(sky, cloud, cover * 0.84);
    return mix(Horizon, sky, visibility);
}

void main() {
    vec3 ray = normalize(eyeRay);
    fragColor = vec4(atmosphere(ray, space(ray)), 1.0);
}
